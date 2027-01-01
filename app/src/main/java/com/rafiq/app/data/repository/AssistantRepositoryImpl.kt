package com.rafiq.app.data.repository

import com.google.gson.JsonParser
import com.rafiq.app.data.remote.api.MarketplaceApi
import com.rafiq.app.data.remote.dto.AssistantDto
import com.rafiq.app.data.remote.dto.MatchAssistantsRequest
import com.rafiq.app.domain.model.Assistant
import com.rafiq.app.domain.model.BookingRequest
import com.rafiq.app.domain.model.DisabilityNeed
import com.rafiq.app.domain.model.MatchExplanation
import com.rafiq.app.domain.repository.AssistantRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Assistant matching. The backend's matching engine is the source of truth:
 * assistants, prices, and availability all come from approved profiles on the
 * server. Network or server failures are surfaced to the caller as friendly
 * [IllegalStateException] messages instead of inventing local results.
 */
class AssistantRepositoryImpl @Inject constructor(
    private val api: MarketplaceApi
) : AssistantRepository {

    override suspend fun findAssistants(request: BookingRequest): List<Assistant> {
        val response = try {
            api.matchAssistants(
                MatchAssistantsRequest(
                    needs = request.needs.map { it.name },
                    budgetPerHour = request.budgetPerHour,
                    latitude = request.latitude,
                    longitude = request.longitude
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            throw IllegalStateException(
                apiErrorMessage(e) ?: "Couldn't load assistants right now (HTTP ${e.code()})."
            )
        } catch (e: IOException) {
            throw IllegalStateException(
                "Couldn't reach RAFIQ servers. Check your connection and try again."
            )
        }

        return response.assistants.map { it.toDomain() }
    }

    override fun explainMatch(assistant: Assistant, request: BookingRequest): MatchExplanation {
        val needs = request.needs.ifEmpty { setOf(DisabilityNeed.MULTIPLE) }
        val matched = needs.filter { assistant.supports(it) }
        val withinBudget = assistant.hourlyPrice <= request.budgetPerHour
        return MatchExplanation(
            assistant = assistant,
            matchedNeeds = matched,
            matchesBudget = withinBudget,
            score = matched.size
        )
    }

    private fun AssistantDto.toDomain(): Assistant = Assistant(
        id = id,
        name = displayName,
        rating = ratingAvg ?: 0.0,
        reviews = ratingCount ?: 0,
        specialization = specialization.orEmpty(),
        skills = skills.orEmpty(),
        distanceKm = distanceKm ?: 0.0,
        hourlyPrice = hourlyPrice,
        verified = verified ?: false
    )

    private fun apiErrorMessage(e: HttpException): String? = try {
        val body = e.response()?.errorBody()?.string().orEmpty()
        if (body.isBlank()) {
            null
        } else {
            val parsed = JsonParser.parseString(body)
            if (parsed.isJsonObject) {
                parsed.asJsonObject.get("error")?.takeIf { it.isJsonPrimitive }?.asString?.ifBlank { null }
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }

    companion object {
        /** Rough estimate: 15 km covered per hour of assistance, minimum 1 hour. */
        fun estimateHours(distanceKm: Double): Double {
            val tripHours = distanceKm / 15.0
            return (tripHours.coerceAtLeast(1.0) * 2).roundToInt() / 2.0
        }
    }
}
