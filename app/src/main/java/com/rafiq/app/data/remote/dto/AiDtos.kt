package com.rafiq.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class AiHistoryItem(
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: String
)

data class AiChatRequest(
    @SerializedName("prompt") val prompt: String,
    @SerializedName("history") val history: List<AiHistoryItem>? = null
)

data class AiChatResponse(
    @SerializedName("reply") val reply: String?
)
