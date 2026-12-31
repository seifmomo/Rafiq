package com.rafiq.app.data.remote.api

import com.rafiq.app.data.remote.dto.AssistantsResponse
import com.rafiq.app.data.remote.dto.BookingEnvelope
import com.rafiq.app.data.remote.dto.BookingsResponse
import com.rafiq.app.data.remote.dto.CreateBookingRequest
import com.rafiq.app.data.remote.dto.MatchAssistantsRequest
import com.rafiq.app.data.remote.dto.RateBookingRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** Marketplace endpoints: assistant matching and the booking lifecycle. */
interface MarketplaceApi {

    @POST("assistants/match")
    suspend fun matchAssistants(@Body request: MatchAssistantsRequest): AssistantsResponse

    @GET("assistants")
    suspend fun listAssistants(): AssistantsResponse

    @POST("bookings")
    suspend fun createBooking(@Body request: CreateBookingRequest): BookingEnvelope

    @GET("bookings")
    suspend fun myBookings(): BookingsResponse

    @POST("bookings/{id}/rate")
    suspend fun rateBooking(
        @Path("id") bookingId: String,
        @Body request: RateBookingRequest
    ): BookingEnvelope
}
