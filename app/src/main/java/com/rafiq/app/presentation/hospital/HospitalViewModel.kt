package com.rafiq.app.presentation.hospital

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.rafiq.app.data.hardware.UserLocationProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Hospital(
    val id: String,
    val name: String,
    val address: String,
    val phone: String,
    val distanceKm: Double,
    val isWheelchairAccessible: Boolean
)

sealed interface HospitalUiState {
    data object Loading : HospitalUiState
    data class Success(val hospitals: List<Hospital>) : HospitalUiState
    data class Error(val message: String) : HospitalUiState
}

/**
 * Finds hospitals around the user with a live OpenStreetMap Overpass query.
 * Results are sorted by straight-line distance and limited to the search radius.
 */
@HiltViewModel
class HospitalViewModel @Inject constructor(
    private val locationProvider: UserLocationProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow<HospitalUiState>(HospitalUiState.Loading)
    val uiState: StateFlow<HospitalUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = HospitalUiState.Loading

            val location = locationProvider.lastKnownLocation()
            if (location == null) {
                _uiState.value = HospitalUiState.Error(
                    "Location is unavailable. Turn on location access and try again."
                )
                return@launch
            }

            _uiState.value = withContext(Dispatchers.IO) {
                loadNearbyHospitals(location.first, location.second)
            }
        }
    }

    private fun loadNearbyHospitals(lat: Double, lng: Double): HospitalUiState {
        return try {
            val query = """
                [out:json][timeout:25];
                (
                  node["amenity"="hospital"](around:$SEARCH_RADIUS_M,$lat,$lng);
                  way["amenity"="hospital"](around:$SEARCH_RADIUS_M,$lat,$lng);
                  relation["amenity"="hospital"](around:$SEARCH_RADIUS_M,$lat,$lng);
                );
                out center $MAX_RESULTS;
            """.trimIndent()

            val request = Request.Builder()
                .url(OVERPASS_URL)
                .header("User-Agent", USER_AGENT)
                .post(
                    ("data=" + java.net.URLEncoder.encode(query, "UTF-8"))
                        .toRequestBody("application/x-www-form-urlencoded".toMediaType())
                )
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return HospitalUiState.Error(
                        "The hospital directory is busy right now (HTTP ${response.code}). Please try again."
                    )
                }
                val body = response.body?.string().orEmpty()
                HospitalUiState.Success(parseHospitals(body, lat, lng))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            HospitalUiState.Error(
                "Couldn't reach the hospital directory. Check your internet connection and try again."
            )
        } catch (e: Exception) {
            HospitalUiState.Error("Couldn't load nearby hospitals. Please try again.")
        }
    }

    private fun parseHospitals(body: String, userLat: Double, userLng: Double): List<Hospital> {
        val root = runCatching { JsonParser.parseString(body).asJsonObject }.getOrNull()
            ?: return emptyList()
        val elements = root.get("elements")
            ?.takeIf { it.isJsonArray }?.asJsonArray
            ?: return emptyList()

        return elements.mapNotNull { element ->
            if (!element.isJsonObject) return@mapNotNull null
            val obj = element.asJsonObject
            val tags = obj.get("tags")?.takeIf { it.isJsonObject }?.asJsonObject
                ?: return@mapNotNull null
            val name = tags.stringOrNull("name") ?: return@mapNotNull null

            val lat = obj.doubleOrNull("lat") ?: obj.centerDouble("lat") ?: return@mapNotNull null
            val lng = obj.doubleOrNull("lon") ?: obj.centerDouble("lon") ?: return@mapNotNull null

            val street = listOfNotNull(
                tags.stringOrNull("addr:housenumber"),
                tags.stringOrNull("addr:street")
            ).joinToString(" ")
            val address = listOfNotNull(
                street.takeIf { it.isNotBlank() },
                tags.stringOrNull("addr:city")
            ).joinToString(", ")

            Hospital(
                id = "${obj.stringOrNull("type").orEmpty()}/${obj.stringOrNull("id").orEmpty()}",
                name = name,
                address = address,
                phone = tags.stringOrNull("contact:phone") ?: tags.stringOrNull("phone").orEmpty(),
                distanceKm = distanceKm(userLat, userLng, lat, lng),
                isWheelchairAccessible = tags.stringOrNull("wheelchair") == "yes"
            )
        }
            .distinctBy { "${it.name}|${"%.3f".format(it.distanceKm)}" }
            .sortedBy { it.distanceKm }
            .take(MAX_RESULTS)
    }

    private fun JsonObject.stringOrNull(key: String): String? {
        val value = get(key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()
        return value?.takeIf { it.isNotEmpty() }
    }

    private fun JsonObject.doubleOrNull(key: String): Double? {
        val value = get(key)?.takeIf { it.isJsonPrimitive } ?: return null
        return runCatching { value.asDouble }.getOrNull()
    }

    private fun JsonObject.centerDouble(key: String): Double? =
        get("center")?.takeIf { it.isJsonObject }?.asJsonObject?.doubleOrNull(key)

    private fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        return EARTH_RADIUS_KM * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    private companion object {
        const val OVERPASS_URL = "https://overpass-api.de/api/interpreter"
        const val USER_AGENT = "RAFIQ-Android/1.0 (https://github.com/seifmomo/Rafiq)"
        const val SEARCH_RADIUS_M = 15000
        const val MAX_RESULTS = 40
        const val EARTH_RADIUS_KM = 6371.0

        val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build()
        }
    }
}
