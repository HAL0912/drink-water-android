package com.drinkwater.app.worker

import android.content.Context
import android.util.Log
import androidx.work.*
import com.drinkwater.app.data.local.AppDatabase
import com.drinkwater.app.data.repository.WaterRepository
import com.drinkwater.app.domain.DrinkWaterEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getInstance(applicationContext)
            val repo = WaterRepository(db)

            val settings = repo.getSettings()
            if (!settings.notificationsEnabled) return@withContext Result.success()

            val record = repo.getTodayRecord()
            val now = LocalDateTime.now()
            val (reconciled, changed) = DrinkWaterEngine.reconcile(record, settings, now)

            if (changed) {
                repo.getTodayStatus() // This saves the reconciled state
            }

            val shouldNotify = reconciled.pendingSlotIndex != null &&
                    reconciled.lastNotifiedToken != reconciled.notificationToken

            val shouldSnoozeNotify = reconciled.pendingSlotIndex != null &&
                    reconciled.snoozeUntil == null &&
                    changed

            if (shouldNotify || shouldSnoozeNotify) {
                val locale = settings.locale
                val (title, body) = if (shouldSnoozeNotify) {
                    if (locale == "zh-CN") "再次提醒你" to "稍后提醒时间到了，现在可以顺手把这杯水补上。"
                    else "Reminder again" to "Your snooze has ended. This is a good time to catch up on that cup."
                } else {
                    if (locale == "zh-CN") "该喝水了" to "新的喝水提醒已经开始了，记得按时补一杯水。"
                    else "Time to drink water" to "A new reminder window has started. Try to drink a cup now."
                }

                NotificationHelper.showDrinkReminder(applicationContext, title, body)
            }

            Result.success()
        } catch (e: Exception) {
            Log.e("ReminderWorker", "Error in reminder check", e)
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "drink_water_periodic_check"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .build()

            val request = PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}

class BootReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: android.content.Intent) {
        if (intent.action == android.content.Intent.ACTION_BOOT_COMPLETED) {
            ReminderWorker.schedule(context)
        }
    }
}
