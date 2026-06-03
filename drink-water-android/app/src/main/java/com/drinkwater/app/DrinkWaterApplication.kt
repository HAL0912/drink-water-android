package com.drinkwater.app

import android.app.Application
import com.drinkwater.app.worker.NotificationHelper
import com.drinkwater.app.worker.ReminderWorker

class DrinkWaterApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        ReminderWorker.schedule(this)
    }
}
