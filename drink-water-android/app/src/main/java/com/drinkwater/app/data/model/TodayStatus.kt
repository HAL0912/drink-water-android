package com.drinkwater.app.data.model

data class TodayStatus(
    val targetMl: Int,
    val expectedMl: Int,
    val consumedMl: Int,
    val actualIntakeMl: Int,
    val debtMl: Int,
    val remainingMl: Int,
    val nextReminderAt: String?,
    val autostartEnabled: Boolean,
    val pendingReminder: Boolean,
    val pendingSince: String?,
    val completedReminderSlots: Int,
    val missedReminderSlots: Int,
    val canUndoLastDrink: Boolean,
    val lastLoggedAmountMl: Int?
)
