package com.drinkwater.app.data.model

data class Settings(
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
    fun sanitize(): Settings {
        val validTarget = dailyTargetMl.coerceAtLeast(500)
        val validCup = cupSizeMl.coerceAtLeast(50)
        val validStep = cupStepMl.coerceAtLeast(10)
        val validStartHour = activeStartHour.coerceIn(0, 23)
        val validEndHour = activeEndHour.coerceIn(validStartHour + 1, 23)
        val interval = derivedReminderInterval(validTarget, validCup, validStartHour, validEndHour)

        return copy(
            dailyTargetMl = validTarget,
            cupSizeMl = validCup,
            cupStepMl = validStep,
            deviceId = deviceId.trim().take(128),
            displayName = displayName.trim().take(32),
            activeCircleCode = activeCircleCode.trim().uppercase().take(6),
            activeCircleName = activeCircleName.trim().take(48),
            activeStartHour = validStartHour,
            activeEndHour = validEndHour,
            reminderIntervalMinutes = interval,
            locale = if (locale == "en-US") "en-US" else "zh-CN"
        )
    }

    companion object {
        fun derivedReminderInterval(
            dailyTargetMl: Int,
            cupSizeMl: Int,
            activeStartHour: Int,
            activeEndHour: Int
        ): Int {
            val startMin = activeStartHour * 60
            val endMin = activeEndHour * 60
            val activeMin = (endMin - startMin).coerceAtLeast(60)
            val safeCup = cupSizeMl.coerceAtLeast(1)
            val drinksPerDay = ((dailyTargetMl + safeCup - 1) / safeCup).coerceAtLeast(1)
            return (activeMin / drinksPerDay).coerceAtLeast(15)
        }
    }
}
