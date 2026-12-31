package com.rafiq.app.data.remote.dto

import com.google.gson.annotations.SerializedName

// ---- Assistant matching ---------------------------------------------------

data class MatchAssistantsRequest(
    @SerializedName("needs") val needs: List<String>,
    @SerializedName("budgetPerHour") val budgetPerHour: Double,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null
)

data class AssistantsResponse(
    @SerializedName("assistants") val assistants: List<AssistantDto>
)

data class AssistantDto(
    @SerializedName("id") val id: String,
    @SerializedName("userId") val userId: String? = null,
    @SerializedName("displayName") val displayName: String,
    @SerializedName("specialization") val specialization: String? = null,
    @SerializedName("bio") val bio: String? = null,
    @SerializedName("skills") val skills: List<String>? = null,
    @SerializedName("hourlyPrice") val hourlyPrice: Double,
    @SerializedName("city") val city: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("serviceRadiusKm") val serviceRadiusKm: Double? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("verified") val verified: Boolean? = null,
    @SerializedName("available") val available: Boolean? = null,
    @SerializedName("ratingAvg") val ratingAvg: Double? = null,
    @SerializedName("ratingCount") val ratingCount: Int? = null,
    @SerializedName("distanceKm") val distanceKm: Double? = null,
    @SerializedName("estimatedHours") val estimatedHours: Double? = null,
    @SerializedName("score") val score: Int? = null,
    @SerializedName("matchedNeeds") val matchedNeeds: List<String>? = null,
    @SerializedName("matchesBudget") val matchesBudget: Boolean? = null
)

// ---- Bookings -------------------------------------------------------------

data class CreateBookingRequest(
    @SerializedName("assistantId") val assistantId: String,
    @SerializedName("needs") val needs: List<String>,
    @SerializedName("fromLocation") val fromLocation: String,
    @SerializedName("toLocation") val toLocation: String,
    @SerializedName("preferredDate") val preferredDate: String,
    @SerializedName("preferredTime") val preferredTime: String,
    @SerializedName("isRecurring") val isRecurring: Boolean,
    @SerializedName("distanceKm") val distanceKm: Double,
    @SerializedName("notes") val notes: String? = null
)

data class BookingAssistantDto(
    @SerializedName("id") val id: String,
    @SerializedName("displayName") val displayName: String,
    @SerializedName("specialization") val specialization: String? = null,
    @SerializedName("hourlyPrice") val hourlyPrice: Double,
    @SerializedName("verified") val verified: Boolean? = null,
    @SerializedName("ratingAvg") val ratingAvg: Double? = null,
    @SerializedName("ratingCount") val ratingCount: Int? = null
)

data class BookingDto(
    @SerializedName("id") val id: String,
    @SerializedName("reference") val reference: String? = null,
    @SerializedName("status") val status: String,
    @SerializedName("userId") val userId: String? = null,
    @SerializedName("assistantId") val assistantId: String? = null,
    @SerializedName("assistant") val assistant: BookingAssistantDto? = null,
    @SerializedName("needs") val needs: List<String>? = null,
    @SerializedName("fromLocation") val fromLocation: String,
    @SerializedName("toLocation") val toLocation: String,
    @SerializedName("preferredDate") val preferredDate: String,
    @SerializedName("preferredTime") val preferredTime: String,
    @SerializedName("isRecurring") val isRecurring: Boolean = false,
    @SerializedName("distanceKm") val distanceKm: Double = 0.0,
    @SerializedName("estimatedHours") val estimatedHours: Double,
    @SerializedName("hourlyRate") val hourlyRate: Double,
    @SerializedName("totalAmount") val totalAmount: Double,
    @SerializedName("commissionRate") val commissionRate: Double? = null,
    @SerializedName("platformFee") val platformFee: Double? = null,
    @SerializedName("assistantPayout") val assistantPayout: Double? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("myRating") val myRating: Int? = null,
    @SerializedName("myComment") val myComment: String? = null
)

data class BookingEnvelope(
    @SerializedName("booking") val booking: BookingDto
)

data class BookingsResponse(
    @SerializedName("bookings") val bookings: List<BookingDto>
)

data class RateBookingRequest(
    @SerializedName("rating") val rating: Int,
    @SerializedName("comment") val comment: String? = null
)
