package com.rafiq.app.data.remote.api

import com.rafiq.app.data.remote.dto.AiChatRequest
import com.rafiq.app.data.remote.dto.AiChatResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/** AI replies are proxied through the RAFIQ backend; provider keys never ship in the app. */
interface AiApi {
    @POST("ai/chat")
    suspend fun chat(@Body request: AiChatRequest): Response<AiChatResponse>
}
