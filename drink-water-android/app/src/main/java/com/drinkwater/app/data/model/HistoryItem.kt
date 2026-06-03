package com.drinkwater.app.data.model

data class HistoryItem(
    val dayKey: String,
    val targetMl: Int,
    val actualIntakeMl: Int,
    val consumedMl: Int,
    val debtIncurredMl: Int,
    val goalMet: Boolean,
    val completedReminderSlots: Int,
    val missedReminderSlots: Int
)
