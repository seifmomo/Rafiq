package com.rafiq.app.data.repository

import com.rafiq.app.data.remote.api.MarketplaceApi
import com.rafiq.app.data.remote.dto.AssistantDto
import com.rafiq.app.data.remote.dto.AssistantsResponse
import com.rafiq.app.data.remote.dto.BookingEnvelope
import com.rafiq.app.data.remote.dto.BookingsResponse
import com.rafiq.app.data.remote.dto.CreateBookingRequest
import com.rafiq.app.data.remote.dto.MatchAssistantsRequest
import com.rafiq.app.data.remote.dto.RateBookingRequest
import com.rafiq.app.domain.model.Assistant
import com.rafiq.app.domain.model.BookingRequest
import com.rafiq.app.domain.model.DisabilityNeed
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class AssistantRepositoryImplTest {

    private class FakeMarketplaceApi(
        private val onMatch: (MatchAssistantsRequest) -> AssistantsResponse = { throw IOException("offline") }
    ) : MarketplaceApi {
        var lastMatchRequest: MatchAssistantsRequest? = null

        override suspend fun matchAssistants(request: MatchAssistantsRequest): AssistantsResponse {
            lastMatchRequest = request
            return onMatch(request)
        }

        override suspend fun listAssistants(): AssistantsResponse = throw NotImplementedError()
        override suspend fun createBooking(request: CreateBookingRequest): BookingEnvelope = throw NotImplementedError()
        override suspend fun myBookings(): BookingsResponse = throw NotImplementedError()
        override suspend fun rateBooking(bookingId: String, request: RateBookingRequest): BookingEnvelope =
            throw NotImplementedError()
    }

    private val repository = AssistantRepositoryImpl(FakeMarketplaceApi())

    private val mobilityAssistant = Assistant(
        id = "a1", name = "Hassan", rating = 4.9, reviews = 132,
        specialization = "Mobility Support",
        skills = listOf("Wheelchair", "Mobility", "Physical Support"),
        distanceKm = 1.8, hourlyPrice = 150.0, verified = true
    )

    private val hearingAssistant = Assistant(
        id = "a2", name = "Nour", rating = 4.8, reviews = 41,
        specialization = "Hearing Support",
        skills = listOf("Hearing", "Telecoil", "Lip Reading"),
        distanceKm = 4.3, hourlyPrice = 160.0, verified = true
    )

    private fun request(
        needs: Set<DisabilityNeed>,
        budget: Double = 200.0,
        latitude: Double? = null,
        longitude: Double? = null
    ) = BookingRequest(
        needs = needs,
        fromLocation = "A", toLocation = "B",
        preferredDate = "2026-01-01", preferredTime = "10:00",
        budgetPerHour = budget,
        latitude = latitude,
        longitude = longitude
    )

    @Test
    fun estimateHours_minimumOne() {
        assertEquals(1.0, AssistantRepositoryImpl.estimateHours(0.5), 0.001)
        assertEquals(1.0, AssistantRepositoryImpl.estimateHours(1.0), 0.001)
    }

    @Test
    fun estimateHours_quarterHourRounding() {
        assertEquals(1.0, AssistantRepositoryImpl.estimateHours(15.0), 0.001)
        assertEquals(2.0, AssistantRepositoryImpl.estimateHours(30.0), 0.001)
        assertEquals(1.5, AssistantRepositoryImpl.estimateHours(22.5), 0.001)
    }

    @Test
    fun estimateHours_longDistance() {
        assertEquals(4.0, AssistantRepositoryImpl.estimateHours(60.0), 0.001)
    }

    @Test
    fun explainMatch_matchedNeeds_correct() {
        val explanation = repository.explainMatch(
            mobilityAssistant,
            request(setOf(DisabilityNeed.WHEELCHAIR, DisabilityNeed.HEARING))
        )
        assertEquals(1, explanation.score)
        assertTrue(explanation.matchedNeeds.contains(DisabilityNeed.WHEELCHAIR))
        assertFalse(explanation.matchedNeeds.contains(DisabilityNeed.HEARING))
        assertTrue(explanation.matchesBudget)
    }

    @Test
    fun explainMatch_noBudgetMatch() {
        val explanation = repository.explainMatch(hearingAssistant, request(setOf(DisabilityNeed.HEARING), budget = 100.0))
        assertTrue(explanation.matchedNeeds.contains(DisabilityNeed.HEARING))
        assertFalse(explanation.matchesBudget)
    }

    @Test
    fun explainMatch_summary_containsWords() {
        val explanation = repository.explainMatch(mobilityAssistant, request(setOf(DisabilityNeed.WHEELCHAIR)))
        assertTrue(explanation.summary.contains("supports"))
        assertTrue(explanation.summary.contains("within your"))
    }

    @Test
    fun findAssistants_remoteSuccess_mapsServerResultsAndSendsCoordinates() = runBlocking {
        val api = FakeMarketplaceApi { req ->
            AssistantsResponse(
                listOf(
                    AssistantDto(
                        id = "11111111-2222-3333-4444-555555555555",
                        displayName = "Server Hassan",
                        specialization = "Mobility Support",
                        skills = listOf("Wheelchair"),
                        hourlyPrice = 150.0,
                        verified = true,
                        ratingAvg = 4.9,
                        ratingCount = 12,
                        distanceKm = 2.4
                    )
                )
            )
        }
        val repo = AssistantRepositoryImpl(api)
        val results = repo.findAssistants(
            request(setOf(DisabilityNeed.WHEELCHAIR), budget = 180.0, latitude = 30.04, longitude = 31.23)
        )

        assertEquals(1, results.size)
        val assistant = results.single()
        assertEquals("11111111-2222-3333-4444-555555555555", assistant.id)
        assertEquals("Server Hassan", assistant.name)
        assertEquals(4.9, assistant.rating, 0.001)
        assertEquals(12, assistant.reviews)
        assertEquals(2.4, assistant.distanceKm, 0.001)
        assertTrue(assistant.verified)

        val sent = api.lastMatchRequest!!
        assertEquals(listOf("WHEELCHAIR"), sent.needs)
        assertEquals(180.0, sent.budgetPerHour, 0.001)
        assertEquals(30.04, sent.latitude!!, 0.001)
        assertEquals(31.23, sent.longitude!!, 0.001)
    }

    @Test
    fun findAssistants_networkFailure_propagatesFriendlyError() {
        val repo = AssistantRepositoryImpl(FakeMarketplaceApi { throw IOException("server down") })

        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking { repo.findAssistants(request(setOf(DisabilityNeed.WHEELCHAIR), budget = 200.0)) }
        }
        assertTrue(error.message!!.contains("Couldn't reach RAFIQ servers"))
    }

    @Test
    fun findAssistants_serverRejects_surfacesServerMessage() {
        val body = "{\"error\":\"Invalid needs\"}".toResponseBody("application/json".toMediaType())
        val repo = AssistantRepositoryImpl(FakeMarketplaceApi {
            throw HttpException(Response.error<Any>(400, body))
        })

        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking { repo.findAssistants(request(setOf(DisabilityNeed.WHEELCHAIR), budget = 200.0)) }
        }
        assertEquals("Invalid needs", error.message)
    }

    @Test
    fun findAssistants_emptyServerResult_staysEmpty() = runBlocking {
        val repo = AssistantRepositoryImpl(FakeMarketplaceApi { AssistantsResponse(emptyList()) })
        val results = repo.findAssistants(request(setOf(DisabilityNeed.HEARING), budget = 200.0))
        assertTrue(results.isEmpty())
    }
}
