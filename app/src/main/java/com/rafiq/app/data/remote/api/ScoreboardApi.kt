package com.rafiq.app.data.remote.api

import com.rafiq.app.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

interface ScoreboardApi {
    @GET("scoreboard")
    suspend fun getLeaderboard(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<LeaderboardResponse>

    @GET("scoreboard/my-rank")
    suspend fun getMyRank(): Response<MyRankResponse>

    @POST("scoreboard/points")
    suspend fun addPoints(@Body request: AddPointsRequest): Response<AddPointsResponse>
}
