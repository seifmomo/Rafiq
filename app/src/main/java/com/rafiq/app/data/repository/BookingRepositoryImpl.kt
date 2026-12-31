package com.rafiq.app.data.repository

import com.rafiq.app.data.local.BookingRecordDao
import com.rafiq.app.data.local.BookingRecordEntity
import com.rafiq.app.data.remote.api.MarketplaceApi
import com.rafiq.app.data.remote.dto.CreateBookingRequest
import com.rafiq.app.data.remote.dto.RateBookingRequest
import com.rafiq.app.domain.model.Booking
import com.rafiq.app.domain.model.BookingRecord
import com.rafiq.app.domain.model.DisabilityNeed
import com.rafiq.app.domain.model.toRecord
import com.rafiq.app.domain.repository.BookingRepository
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/**
 * Bookings: created on the server (authoritative pricing + an assistant who can
 * actually accept them) and cached locally in Room for history/invoices.
 * Assistants from the bundled offline demo pool (non-UUID ids) are stored
 * on-device only.
 */
class BookingRepositoryImpl @Inject constructor(
    private val bookingRecordDao: BookingRecordDao,
    private val api: MarketplaceApi
) : BookingRepository {

    override fun observeBookings(): Flow<List<BookingRecord>> =
        bookingRecordDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun saveBooking(booking: Booking): BookingRecord {
        if (!UUID_PATTERN.matches(booking.assistant.id)) {
            // Offline demo assistant: keep the old on-device-only behaviour.
            val local = booking.toRecord()
            bookingRecordDao.insert(local.toEntity())
            return local
        }

        val request = CreateBookingRequest(
            assistantId = booking.assistant.id,
            needs = booking.request.needs.map { it.name },
            fromLocation = booking.request.fromLocation,
            toLocation = booking.request.toLocation,
            preferredDate = booking.request.preferredDate,
            preferredTime = booking.request.preferredTime,
            isRecurring = booking.request.isRecurring,
            distanceKm = booking.assistant.distanceKm
        )

        val dto = try {
            api.createBooking(request).booking
        } catch (e: HttpException) {
            throw IllegalStateException(apiErrorMessage(e) ?: "Booking was rejected by the server (${e.code()})")
        } catch (e: IOException) {
            throw IllegalStateException("Couldn't reach RAFIQ servers. Check your connection and try again.")
        }

        val serverAssistant = dto.assistant
        val record = BookingRecord(
            id = dto.id,
            assistantId = serverAssistant?.id ?: booking.assistant.id,
            assistantName = serverAssistant?.displayName ?: booking.assistant.name,
            assistantSpecialization = serverAssistant?.specialization ?: booking.assistant.specialization,
            assistantHourlyPrice = serverAssistant?.hourlyPrice ?: booking.assistant.hourlyPrice,
            assistantVerified = serverAssistant?.verified ?: booking.assistant.verified,
            needs = dto.needs.orEmpty().mapNotNull { name ->
                DisabilityNeed.entries.firstOrNull { it.name == name }
            },
            fromLocation = dto.fromLocation,
            toLocation = dto.toLocation,
            preferredDate = dto.preferredDate,
            preferredTime = dto.preferredTime,
            budgetPerHour = booking.request.budgetPerHour,
            estimatedHours = dto.estimatedHours,
            estimatedCost = dto.totalAmount,
            isRecurring = dto.isRecurring,
            rating = dto.myRating,
            confirmedAt = System.currentTimeMillis()
        )
        bookingRecordDao.insert(record.toEntity())
        return record
    }

    override suspend fun rateBooking(bookingId: String, rating: Int) {
        val safe = rating.coerceIn(1, 5)
        bookingRecordDao.updateRating(bookingId, safe)
        if (UUID_PATTERN.matches(bookingId)) {
            // Server-side reviews are accepted once the booking is completed
            // (the assistant marks it complete); a rejection here must not lose
            // the local rating the user just gave.
            runCatching { api.rateBooking(bookingId, RateBookingRequest(safe)) }
        }
    }

    override suspend fun deleteBooking(bookingId: String) {
        bookingRecordDao.deleteById(bookingId)
    }

    override suspend fun averageRatingFor(assistantId: String): Double? =
        bookingRecordDao.averageRatingFor(assistantId)

    private fun apiErrorMessage(e: HttpException): String? = try {
        val body = e.response()?.errorBody()?.string().orEmpty()
        if (body.isBlank()) {
            null
        } else {
            // Gson (not org.json) so this is also testable on the plain JVM.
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

    private fun BookingRecordEntity.toDomain(): BookingRecord = BookingRecord(
        id = id,
        assistantId = assistantId,
        assistantName = assistantName,
        assistantSpecialization = assistantSpecialization,
        assistantHourlyPrice = assistantHourlyPrice,
        assistantVerified = assistantVerified,
        needs = needs.split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { label -> DisabilityNeed.entries.firstOrNull { it.name == label } },
        fromLocation = fromLocation,
        toLocation = toLocation,
        preferredDate = preferredDate,
        preferredTime = preferredTime,
        budgetPerHour = budgetPerHour,
        estimatedHours = estimatedHours,
        estimatedCost = estimatedCost,
        isRecurring = isRecurring,
        rating = rating,
        confirmedAt = confirmedAt
    )

    private fun BookingRecord.toEntity(): BookingRecordEntity = BookingRecordEntity(
        id = id,
        assistantId = assistantId,
        assistantName = assistantName,
        assistantSpecialization = assistantSpecialization,
        assistantHourlyPrice = assistantHourlyPrice,
        assistantVerified = assistantVerified,
        needs = needs.joinToString(",") { it.name },
        fromLocation = fromLocation,
        toLocation = toLocation,
        preferredDate = preferredDate,
        preferredTime = preferredTime,
        budgetPerHour = budgetPerHour,
        estimatedHours = estimatedHours,
        estimatedCost = estimatedCost,
        isRecurring = isRecurring,
        rating = rating,
        confirmedAt = confirmedAt
    )

    companion object {
        private val UUID_PATTERN =
            Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    }
}
