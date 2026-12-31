package com.rafiq.app.domain.repository

import com.rafiq.app.domain.model.Assistant
import com.rafiq.app.domain.model.BookingRequest
import com.rafiq.app.domain.model.MatchExplanation

interface AssistantRepository {
    suspend fun findAssistants(request: BookingRequest): List<Assistant>

    /** Readable reasons an assistant was recommended for the given request. */
    fun explainMatch(assistant: Assistant, request: BookingRequest): MatchExplanation
}