package com.rafiq.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class LeaderboardResponse(
    @SerializedName("leaderboard") val leaderboard: List<LeaderboardEntryDto>,
    @SerializedName("total") val total: Int,
    @SerializedName("limit") val limit: Int,
    @SerializedName("offset") val offset: Int
)

data class LeaderboardEntryDto(
    @SerializedName("id") val id: String,
    @SerializedName("display_name") val displayName: String?,
    @SerializedName("total_points") val totalPoints: Int
)

data class MyRankResponse(
    @SerializedName("rank") val rank: Int,
    @SerializedName("totalPoints") val totalPoints: Int,
    @SerializedName("nearbyAbove") val nearbyAbove: List<LeaderboardEntryDto>,
    @SerializedName("nearbyBelow") val nearbyBelow: List<LeaderboardEntryDto>
)

/** Action names the server prices; clients never send raw point values. */
object ScoreActions {
    const val CHAT_MESSAGE = "chat_message"
    const val VOICE_COMMAND = "voice_command"
    const val ADD_PLACE = "add_place"
}

data class AddPointsRequest(
    @SerializedName("action") val action: String
)

data class AddPointsResponse(
    @SerializedName("totalPoints") val totalPoints: Int,
    @SerializedName("pointsAdded") val pointsAdded: Int
)
