package com.rafiq.app.data.repository

import com.rafiq.app.data.local.BookingRecordDao
import com.rafiq.app.data.local.BookingRecordEntity
import com.rafiq.app.data.remote.api.MarketplaceApi
import com.rafiq.app.data.remote.dto.AssistantDto
import com.rafiq.app.data.remote.dto.AssistantsResponse
import com.rafiq.app.data.remote.dto.BookingAssistantDto
import com.rafiq.app.data.remote.dto.BookingDto
import com.rafiq.app.data.remote.dto.BookingEnvelope
import com.rafiq.app.data.remote.dto.BookingsResponse
import com.rafiq.app.data.remote.dto.CreateBookingRequest
import com.rafiq.app.data.remote.dto.MatchAssistantsRequest
import com.rafiq.app.data.remote.dto.RateBookingRequest
import com.rafiq.app.domain.model.Assistant
import com.rafiq.app.domain.model.Booking
import com.rafiq.app.domain.model.BookingRequest
import com.rafiq.app.domain.model.DisabilityNeed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class BookingRepositoryImplTest {

    private class InMemoryBookingDao : BookingRecordDao {
        val rows = MutableStateFlow<List<BookingRecordEntity>>(emptyList())

        override suspend fun insert(record: BookingRecordEntity) {
            rows.value = rows.value.filterNot { it.id == record.id } + record
        }

        override fun observeAll(): Flow<List<BookingRecordEntity>> = rows

        override suspend fun getById(id: String): BookingRecordEntity? = rows.value.firstOrNull { it.id == id }

        override suspend fun updateRating(id: String, rating: Int) {
            rows.value = rows.value.map { if (it.id == id) it.copy(rating = rating) else it }
        }

        override suspend fun deleteById(id: String) {
            rows.value = rows.value.filterNot { it.id == id }
        }

        override suspend fun averageRatingFor(assistantId: String): Double? =
            rows.value.mapNotNull { if (it.assistantId == assistantId) it.rating else null }
                .takeIf { it.isNotEmpty() }?.average()
    }

    private class FakeMarketplaceApi(
        private val onCreateBooking: (CreateBookingRequest) -> BookingEnvelope = { throw IOException("offline") },
        private val onRate: (String, RateBookingRequest) -> BookingEnvelope = { _, _ -> throw IOException("offline") }
    ) : MarketplaceApi {
        var createCalls = 0
        var rateCalls = 0

        override suspend fun matchAssistants(request: MatchAssistantsRequest): AssistantsResponse = throw NotImplementedError()
        override suspend fun listAssistants(): AssistantsResponse = throw NotImplementedError()
        override suspend fun createBooking(request: CreateBookingRequest): BookingEnvelope {
            createCalls++
            return onCreateBooking(request)
        }

        override suspend fun myBookings(): BookingsResponse = throw NotImplementedError()
        override suspend fun rateBooking(bookingId: String, request: RateBookingRequest): BookingEnvelope {
            rateCalls++
            return onRate(bookingId, request)
        }
    }

    private val serverAssistantId = "11111111-2222-3333-4444-555555555555"
    private val bookingId = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"

    private fun booking(assistantId: String) = Booking(
        id = "RAFIQ-LOCAL",
        assistant = Assistant(
            id = assistantId, name = "Hassan", rating = 4.9, reviews = 10,
            specialization = "Mobility Support", skills = listOf("Wheelchair"),
            distanceKm = 4.0, hourlyPrice = 150.0, verified = true
        ),
        request = BookingRequest(
            needs = setOf(DisabilityNeed.WHEELCHAIR),
            fromLocation = "Nasr City", toLocation = "Tahrir",
            preferredDate = "2027-01-02", preferredTime = "10:00",
            budgetPerHour = 200.0
        ),
        estimatedHours = 1.0,
        estimatedCost = 150.0
    )

    private fun serverBookingDto() = BookingDto(
        id = bookingId,
        reference = "RAFIQ-20270102-ABC123",
        status = "requested",
        assistant = BookingAssistantDto(
            id = serverAssistantId, displayName = "Hassan (server)",
            specialization = "Mobility Support", hourlyPrice = 150.0, verified = true
        ),
        needs = listOf("WHEELCHAIR"),
        fromLocation = "Nasr City", toLocation = "Tahrir",
        preferredDate = "2027-01-02", preferredTime = "10:00",
        estimatedHours = 1.0, hourlyRate = 150.0, totalAmount = 225.0
    )

    @Test
    fun saveBooking_serverAssistant_createsRemoteBookingAndCachesIt() = runBlocking {
        val dao = InMemoryBookingDao()
        var sent: CreateBookingRequest? = null
        val api = FakeMarketplaceApi(onCreateBooking = { req ->
            sent = req
            BookingEnvelope(serverBookingDto())
        })
        val repository = BookingRepositoryImpl(dao, api)

        val saved = repository.saveBooking(booking(serverAssistantId))

        assertEquals(bookingId, saved.id)
        assertEquals("Hassan (server)", saved.assistantName)
        assertEquals(225.0, saved.estimatedCost, 0.001)
        assertEquals(listOf(DisabilityNeed.WHEELCHAIR), saved.needs)
        assertEquals(1, api.createCalls)
        assertEquals(serverAssistantId, sent!!.assistantId)
        assertEquals(listOf("WHEELCHAIR"), sent!!.needs)
        assertEquals(4.0, sent!!.distanceKm, 0.001)
        assertEquals(1, dao.rows.value.size)
        assertEquals(bookingId, dao.rows.value.single().id)
    }

    @Test
    fun saveBooking_serverRejects_surfacesServerMessage() {
        val dao = InMemoryBookingDao()
        val body = "{\"error\":\"This assistant is not accepting bookings right now\"}"
            .toResponseBody("application/json".toMediaType())
        val api = FakeMarketplaceApi(onCreateBooking = {
            throw HttpException(Response.error<Any>(409, body))
        })
        val repository = BookingRepositoryImpl(dao, api)

        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking { repository.saveBooking(booking(serverAssistantId)) }
        }
        assertEquals("This assistant is not accepting bookings right now", error.message)
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun saveBooking_networkFailure_doesNotFakeConfirmation() {
        val dao = InMemoryBookingDao()
        val api = FakeMarketplaceApi(onCreateBooking = { throw IOException("no route to host") })
        val repository = BookingRepositoryImpl(dao, api)

        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking { repository.saveBooking(booking(serverAssistantId)) }
        }
        assertTrue(error.message!!.contains("Couldn't reach RAFIQ servers"))
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun saveBooking_offlineDemoAssistant_staysOnDevice() = runBlocking {
        val dao = InMemoryBookingDao()
        val api = FakeMarketplaceApi()
        val repository = BookingRepositoryImpl(dao, api)

        val saved = repository.saveBooking(booking("a1"))

        assertEquals("RAFIQ-LOCAL", saved.id)
        assertEquals(0, api.createCalls)
        assertEquals(1, dao.rows.value.size)
    }

    @Test
    fun rateBooking_serverBooking_updatesLocalAndCallsServer() = runBlocking {
        val dao = InMemoryBookingDao()
        dao.insert(
            BookingRecordEntity(
                id = bookingId, assistantId = serverAssistantId, assistantName = "Hassan",
                assistantSpecialization = "Mobility", assistantHourlyPrice = 150.0,
                assistantVerified = true, needs = "WHEELCHAIR", fromLocation = "A", toLocation = "B",
                preferredDate = "2027-01-02", preferredTime = "10:00", budgetPerHour = 200.0,
                estimatedHours = 1.0, estimatedCost = 150.0
            )
        )
        val api = FakeMarketplaceApi(onRate = { _, _ -> BookingEnvelope(serverBookingDto()) })
        val repository = BookingRepositoryImpl(dao, api)

        repository.rateBooking(bookingId, 7) // clamped to 5

        assertEquals(5, dao.rows.value.single().rating)
        assertEquals(1, api.rateCalls)
    }
}
