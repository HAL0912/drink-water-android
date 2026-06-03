package com.drinkwater.app.data.model

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class DailyRecord(
    val dayKey: String = "",
    val targetMl: Int = 2000,
    val cupSizeMl: Int = 250,
    val reminderIntervalMinutes: Int = 60,
    val activeStartHour: Int = 9,
    val activeEndHour: Int = 22,
    val actualIntakeMl: Int = 0,
    val effectiveIntakeMl: Int = 0,
    val debtMl: Int = 0,
    val totalDebtIncurredMl: Int = 0,
    val completedReminderSlots: Int = 0,
    val missedReminderSlots: Int = 0,
    val pendingSlotIndex: Int? = null,
    val pendingSince: String? = null,
    val lastSlotSpawned: Int? = null,
    val lastDrinkAt: String? = null,
    val lastLoggedAmountMl: Int? = null,
    val lastLogUndo: DrinkUndoSnapshot? = null,
    val notificationToken: Int = 0,
    val lastNotifiedToken: Int? = null,
    val snoozeUntil: String? = null,
    val updatedAt: String = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
) {
    fun summary(): HistoryItem = HistoryItem(
        dayKey = dayKey,
        targetMl = targetMl,
        actualIntakeMl = actualIntakeMl,
        consumedMl = actualIntakeMl,
        debtIncurredMl = totalDebtIncurredMl,
        goalMet = actualIntakeMl >= targetMl,
        completedReminderSlots = completedReminderSlots,
        missedReminderSlots = missedReminderSlots
    )

    companion object {
        fun create(now: LocalDateTime, settings: Settings): DailyRecord {
            val dayKey = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            return DailyRecord(
                dayKey = dayKey,
                targetMl = settings.dailyTargetMl,
                cupSizeMl = settings.cupSizeMl,
                reminderIntervalMinutes = settings.reminderIntervalMinutes,
                activeStartHour = settings.activeStartHour,
                activeEndHour = settings.activeEndHour,
                updatedAt = now.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            )
        }
    }
}

data class DrinkUndoSnapshot(
    val actualIntakeMl: Int = 0,
    val effectiveIntakeMl: Int = 0,
    val debtMl: Int = 0,
    val pendingSlotIndex: Int? = null,
    val pendingSince: String? = null,
    val snoozeUntil: String? = null,
    val completedReminderSlots: Int = 0,
    val lastDrinkAt: String? = null,
    val notificationToken: Int = 0,
    val lastNotifiedToken: Int? = null
)

