package com.rafiq.app.data.repository

import com.rafiq.app.data.local.TokenManager
import com.rafiq.app.data.local.UserPreferences
import com.rafiq.app.data.remote.api.AuthApi
import com.rafiq.app.data.remote.api.UserApi
import com.google.gson.JsonParser
import com.rafiq.app.data.remote.dto.*
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val userApi: UserApi,
    private val tokenManager: TokenManager,
    private val userPreferences: UserPreferences
) {
    sealed class Result<out T> {
        data class Success<T>(val data: T) : Result<T>()
        data class Error(val message: String, val code: String? = null) : Result<Nothing>()
    }

    suspend fun login(email: String, password: String): Result<AuthResponse> {
        return try {
            val response = authApi.login(LoginRequest(email, password))
            if (response.isSuccessful) {
                val body = response.body()!!
                tokenManager.saveToken(body.token, body.user.id, body.user.email)
                userPreferences.setLoggedIn(true)
                Result.Success(body)
            } else {
                parseError(response.errorBody()?.string(), "Login failed")
            }
        } catch (e: Exception) {
            Result.Error(networkErrorMessage(e))
        }
    }

    suspend fun register(email: String, password: String, displayName: String = ""): Result<AuthResponse> {
        return try {
            val response = authApi.register(RegisterRequest(email, password, displayName))
            if (response.isSuccessful) {
                val body = response.body()!!
                tokenManager.saveToken(body.token, body.user.id, body.user.email)
                userPreferences.setLoggedIn(true)
                Result.Success(body)
            } else {
                parseError(response.errorBody()?.string(), "Registration failed")
            }
        } catch (e: Exception) {
            Result.Error(networkErrorMessage(e))
        }
    }

    suspend fun guestLogin(): Result<AuthResponse> {
        return try {
            val response = authApi.guestLogin(GuestRequest(true))
            if (response.isSuccessful) {
                val body = response.body()!!
                tokenManager.saveToken(body.token, body.user.id, body.user.email)
                userPreferences.setLoggedIn(true)
                Result.Success(body)
            } else {
                parseError(response.errorBody()?.string(), "Guest login failed")
            }
        } catch (e: Exception) {
            Result.Error(networkErrorMessage(e))
        }
    }

    suspend fun logout() {
        tokenManager.clearToken()
        userPreferences.setLoggedIn(false)
        userPreferences.setWhatsNewVersion(0)
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<String> {
        return try {
            val response = authApi.changePassword(PasswordChangeRequest(currentPassword, newPassword))
            if (response.isSuccessful) {
                Result.Success(response.body()!!.message)
            } else {
                parseError(response.errorBody()?.string(), "Failed to change password")
            }
        } catch (e: Exception) {
            Result.Error(networkErrorMessage(e))
        }
    }

    suspend fun deleteAccount(): Result<String> {
        return try {
            val response = authApi.deleteAccount()
            if (response.isSuccessful) {
                tokenManager.clearToken()
                userPreferences.setLoggedIn(false)
                Result.Success("Account deleted")
            } else {
                parseError(response.errorBody()?.string(), "Failed to delete account")
            }
        } catch (e: Exception) {
            Result.Error(networkErrorMessage(e))
        }
    }

    suspend fun updateProfile(request: UpdateProfileRequest): Result<UserDto> {
        return try {
            val response = userApi.updateProfile(request)
            if (response.isSuccessful) {
                Result.Success(response.body()!!.user)
            } else {
                parseError(response.errorBody()?.string(), "Failed to update profile")
            }
        } catch (e: Exception) {
            Result.Error(networkErrorMessage(e))
        }
    }

    /** Turns low-level socket/DNS failures into a message users can act on. */
    private fun networkErrorMessage(e: Exception): String =
        if (e is IOException) {
            "Can't reach the RAFIQ server. Check your internet connection and try again."
        } else {
            e.localizedMessage ?: "Network error"
        }

    private fun parseError(errorBody: String?, fallback: String): Result.Error {
        val body = errorBody ?: return Result.Error(fallback)
        return try {
            val parsed = JsonParser.parseString(body)
            if (!parsed.isJsonObject) {
                return Result.Error(if (body.isBlank()) fallback else body)
            }
            val json = parsed.asJsonObject
            val message = json.get("error")?.takeIf { it.isJsonPrimitive }?.asString
                ?.ifBlank { null } ?: fallback
            val code = json.get("code")?.takeIf { it.isJsonPrimitive }?.asString?.ifBlank { null }
            Result.Error(message, code)
        } catch (e: Exception) {
            Result.Error(if (body.isBlank()) fallback else body)
        }
    }
}
