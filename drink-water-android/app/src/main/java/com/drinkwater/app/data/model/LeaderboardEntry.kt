package com.drinkwater.app.data.model

data class LeaderboardEntry(
    val rank: Int,
    val deviceId: String,
    val displayName: String,
    val actualIntakeMl: Int,
    val targetMl: Int,
    val progressPercent: Int
)

data class CircleSummary(
    val circleCode: String,
    val circleName: String?
)

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val hasUpdate: Boolean,
    val releaseUrl: String,
    val notes: String?,
    val publishedAt: String
)
