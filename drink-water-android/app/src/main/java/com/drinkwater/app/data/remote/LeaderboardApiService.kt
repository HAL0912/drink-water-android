package com.drinkwater.app.data.remote

import com.drinkwater.app.data.model.AppUpdateInfo
import com.drinkwater.app.data.model.CircleSummary
import com.drinkwater.app.data.model.LeaderboardEntry
import retrofit2.http.*

interface LeaderboardApiService {
    @POST("/api/bootstrap")
    suspend fun bootstrap(@Body body: BootstrapRequest): BootstrapResponse

    @POST("/api/profile")
    suspend fun updateProfile(@Body body: ProfileRequest): BootstrapResponse.UserResponse

    @POST("/api/circle/create")
    suspend fun createCircle(@Body body: CreateCircleRequest): CreateCircleResponse

    @POST("/api/circle/join")
    suspend fun joinCircle(@Body body: JoinCircleRequest): CreateCircleResponse

    @GET("/api/circles")
    suspend fun listCircles(@Query("deviceId") deviceId: String): CirclesResponse

    @POST("/api/stats/upsert")
    suspend fun upsertStats(@Body body: UpsertStatsRequest): Map<String, Boolean>

    @GET("/api/leaderboard")
    suspend fun getLeaderboard(
        @Query("circleCode") circleCode: String,
        @Query("dayKey") dayKey: String,
        @Query("metric") metric: String = "intake"
    ): LeaderboardResponse

    @GET("/api/update-check")
    suspend fun checkUpdate(
        @Query("appId") appId: String,
        @Query("platform") platform: String,
        @Query("channel") channel: String = "stable",
        @Query("currentVersion") currentVersion: String
    ): AppUpdateInfo
}

// Request/Response DTOs
data class BootstrapRequest(
    val deviceId: String,
    val displayName: String?
)

data class BootstrapResponse(
    val user: UserResponse,
    val circles: List<CircleSummary>
) {
    data class UserResponse(
        val deviceId: String,
        val displayName: String?
    )
}

data class ProfileRequest(
    val deviceId: String,
    val displayName: String
)

data class CreateCircleRequest(
    val deviceId: String,
    val circleName: String?
)

data class JoinCircleRequest(
    val deviceId: String,
    val circleCode: String
)

data class CreateCircleResponse(
    val circleCode: String,
    val circleName: String?
)

data class CirclesResponse(
    val circles: List<CircleSummary>
)

data class UpsertStatsRequest(
    val deviceId: String,
    val circleCode: String,
    val dayKey: String,
    val actualIntakeMl: Int,
    val targetMl: Int
)

data class LeaderboardResponse(
    val circleCode: String,
    val circleName: String?,
    val dayKey: String,
    val metric: String,
    val leaderboard: List<LeaderboardEntry>
)
