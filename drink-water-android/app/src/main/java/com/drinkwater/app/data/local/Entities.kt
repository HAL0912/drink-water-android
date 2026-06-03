package com.drinkwater.app.data.local

import androidx.room.*
import com.drinkwater.app.data.model.*

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val dailyTargetMl: Int = 2000,
    val cupSizeMl: Int = 250,
    val cupStepMl: Int = 50,
    val deviceId: String = "",
    val displayName: String = "",
    val activeCircleCode: String = "",
    val activeCircleName: String = "",
    val reminderIntervalMinutes: Int = 60,
    val activeStartHour: Int = 9,
    val activeEndHour: Int = 22,
    val notificationsEnabled: Boolean = true,
    val autostartEnabled: Boolean = false,
    val locale: String = "zh-CN"
) {
    fun toModel() = Settings(
        dailyTargetMl, cupSizeMl, cupStepMl, deviceId, displayName,
        activeCircleCode, activeCircleName, reminderIntervalMinutes,
        activeStartHour, activeEndHour, notificationsEnabled,
        autostartEnabled, locale
    )

    companion object {
        fun fromModel(s: Settings) = SettingsEntity(
            dailyTargetMl = s.dailyTargetMl,
            cupSizeMl = s.cupSizeMl,
            cupStepMl = s.cupStepMl,
            deviceId = s.deviceId,
            displayName = s.displayName,
            activeCircleCode = s.activeCircleCode,
            activeCircleName = s.activeCircleName,
            reminderIntervalMinutes = s.reminderIntervalMinutes,
            activeStartHour = s.activeStartHour,
            activeEndHour = s.activeEndHour,
            notificationsEnabled = s.notificationsEnabled,
            autostartEnabled = s.autostartEnabled,
            locale = s.locale
        )
    }
}

@Entity(tableName = "today_record")
data class TodayRecordEntity(
    @PrimaryKey val id: Int = 1,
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
    val notificationToken: Int = 0,
    val lastNotifiedToken: Int? = null,
    val snoozeUntil: String? = null,
    val updatedAt: String = "",
    // Undo snapshot fields (prefixed)
    val undoActualIntakeMl: Int? = null,
    val undoEffectiveIntakeMl: Int? = null,
    val undoDebtMl: Int? = null,
    val undoPendingSlotIndex: Int? = null,
    val undoPendingSince: String? = null,
    val undoSnoozeUntil: String? = null,
    val undoCompletedReminderSlots: Int? = null,
    val undoLastDrinkAt: String? = null,
    val undoNotificationToken: Int? = null,
    val undoLastNotifiedToken: Int? = null
) {
    fun toModel(): DailyRecord {
        val undo = if (undoActualIntakeMl != null) {
            DrinkUndoSnapshot(
                undoActualIntakeMl, undoEffectiveIntakeMl ?: 0, undoDebtMl ?: 0,
                undoPendingSlotIndex, undoPendingSince, undoSnoozeUntil,
                undoCompletedReminderSlots ?: 0, undoLastDrinkAt,
                undoNotificationToken ?: 0, undoLastNotifiedToken
            )
        } else null

        return DailyRecord(
            dayKey, targetMl, cupSizeMl, reminderIntervalMinutes,
            activeStartHour, activeEndHour, actualIntakeMl, effectiveIntakeMl,
            debtMl, totalDebtIncurredMl, completedReminderSlots,
            missedReminderSlots, pendingSlotIndex, pendingSince,
            lastSlotSpawned, lastDrinkAt, lastLoggedAmountMl,
            undo, notificationToken, lastNotifiedToken, snoozeUntil, updatedAt
        )
    }

    companion object {
        fun fromModel(r: DailyRecord): TodayRecordEntity {
            return TodayRecordEntity(
                dayKey = r.dayKey, targetMl = r.targetMl, cupSizeMl = r.cupSizeMl,
                reminderIntervalMinutes = r.reminderIntervalMinutes,
                activeStartHour = r.activeStartHour, activeEndHour = r.activeEndHour,
                actualIntakeMl = r.actualIntakeMl, effectiveIntakeMl = r.effectiveIntakeMl,
                debtMl = r.debtMl, totalDebtIncurredMl = r.totalDebtIncurredMl,
                completedReminderSlots = r.completedReminderSlots,
                missedReminderSlots = r.missedReminderSlots,
                pendingSlotIndex = r.pendingSlotIndex, pendingSince = r.pendingSince,
                lastSlotSpawned = r.lastSlotSpawned, lastDrinkAt = r.lastDrinkAt,
                lastLoggedAmountMl = r.lastLoggedAmountMl,
                notificationToken = r.notificationToken,
                lastNotifiedToken = r.lastNotifiedToken,
                snoozeUntil = r.snoozeUntil, updatedAt = r.updatedAt,
                undoActualIntakeMl = r.lastLogUndo?.actualIntakeMl,
                undoEffectiveIntakeMl = r.lastLogUndo?.effectiveIntakeMl,
                undoDebtMl = r.lastLogUndo?.debtMl,
                undoPendingSlotIndex = r.lastLogUndo?.pendingSlotIndex,
                undoPendingSince = r.lastLogUndo?.pendingSince,
                undoSnoozeUntil = r.lastLogUndo?.snoozeUntil,
                undoCompletedReminderSlots = r.lastLogUndo?.completedReminderSlots,
                undoLastDrinkAt = r.lastLogUndo?.lastDrinkAt,
                undoNotificationToken = r.lastLogUndo?.notificationToken,
                undoLastNotifiedToken = r.lastLogUndo?.lastNotifiedToken
            )
        }
    }
}

@Entity(tableName = "history_items")
data class HistoryItemEntity(
    @PrimaryKey val dayKey: String,
    val targetMl: Int,
    val actualIntakeMl: Int,
    val consumedMl: Int,
    val debtIncurredMl: Int,
    val goalMet: Boolean,
    val completedReminderSlots: Int,
    val missedReminderSlots: Int
) {
    fun toModel() = HistoryItem(dayKey, targetMl, actualIntakeMl, consumedMl, debtIncurredMl, goalMet, completedReminderSlots, missedReminderSlots)

    companion object {
        fun fromModel(h: HistoryItem) = HistoryItemEntity(h.dayKey, h.targetMl, h.actualIntakeMl, h.consumedMl, h.debtIncurredMl, h.goalMet, h.completedReminderSlots, h.missedReminderSlots)
    }
}

@Entity(tableName = "garden_seeds")
data class GardenSeedEntity(
    @PrimaryKey val seedType: String,
    val count: Int
)

@Entity(tableName = "garden_produce")
data class GardenProduceEntity(
    @PrimaryKey val cropType: String,
    val count: Int
)

@Entity(tableName = "garden_crops")
data class GardenCropEntity(
    @PrimaryKey val dayKey: String,
    val seedType: String,
    val plantedAt: String,
    val harvestedAt: String? = null,
    val boostAppliedSeconds: Int = 0
)

@Entity(tableName = "garden_collection")
data class GardenCollectionEntity(
    @PrimaryKey val cropType: String,
    val harvestCount: Int = 0,
    val firstHarvestedAt: String? = null,
    val lastHarvestedAt: String? = null
)

@Entity(tableName = "garden_rest")
data class GardenRestEntity(
    @PrimaryKey val id: Int = 1,
    val active: Boolean = false,
    val startedAt: String? = null,
    val endsAt: String? = null,
    val cooldownEndsAt: String? = null,
    val maxDurationSeconds: Int = 0,
    val plannedBoostSeconds: Int = 0
)
