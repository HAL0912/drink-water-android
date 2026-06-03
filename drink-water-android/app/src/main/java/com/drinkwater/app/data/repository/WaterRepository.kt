package com.drinkwater.app.data.repository

import com.drinkwater.app.data.local.*
import com.drinkwater.app.data.model.*
import com.drinkwater.app.domain.DrinkWaterEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime

class WaterRepository(private val db: AppDatabase) {

    private val settingsDao = db.settingsDao()
    private val todayDao = db.todayRecordDao()
    private val historyDao = db.historyDao()
    private val gardenDao = db.gardenDao()

    // ── Settings ────────────────────────────────────────────────

    fun observeSettings(): Flow<Settings?> = settingsDao.observe().map { it?.toModel() }

    suspend fun getSettings(): Settings {
        val entity = settingsDao.get()
        val settings = entity?.let {
            val s = it.toModel()
            if (s.reminderIntervalMinutes < 15) s.copy(reminderIntervalMinutes = Settings.derivedReminderInterval(s.dailyTargetMl, s.cupSizeMl, s.activeStartHour, s.activeEndHour))
            else s
        }?.sanitize() ?: Settings().sanitize()

        // Auto-generate deviceId on first run (mirrors desktop crypto.randomUUID())
        return if (settings.deviceId.isBlank()) {
            val newSettings = settings.copy(deviceId = java.util.UUID.randomUUID().toString())
            saveSettings(newSettings)
            newSettings
        } else {
            settings
        }
    }

    suspend fun saveSettings(settings: Settings): Settings {
        val sanitized = settings.sanitize()
        settingsDao.save(SettingsEntity.fromModel(sanitized))

        // Update today's pacing settings
        val today = getTodayRecord()
        todayDao.save(TodayRecordEntity.fromModel(today.copy(
            targetMl = sanitized.dailyTargetMl,
            cupSizeMl = sanitized.cupSizeMl,
            reminderIntervalMinutes = sanitized.reminderIntervalMinutes,
            activeStartHour = sanitized.activeStartHour,
            activeEndHour = sanitized.activeEndHour
        )))
        return sanitized
    }

    // ── Today record ────────────────────────────────────────────

    fun observeTodayRecord(): Flow<DailyRecord?> = todayDao.observe().map { it?.toModel() }

    suspend fun getTodayRecord(): DailyRecord {
        val entity = todayDao.get()
        return entity?.toModel() ?: DailyRecord.create(LocalDateTime.now(), getSettings())
    }

    private suspend fun saveTodayRecord(record: DailyRecord) {
        todayDao.save(TodayRecordEntity.fromModel(record))
    }

    suspend fun getTodayStatus(): TodayStatus {
        val settings = getSettings()
        var today = getTodayRecord()
        val now = LocalDateTime.now()

        val (newToday, changed) = DrinkWaterEngine.reconcile(today, settings, now)
        if (newToday.dayKey != today.dayKey) {
            // Day rollover: save old day to history
            val oldSummary = today.summary()
            if (oldSummary.actualIntakeMl > 0 || oldSummary.missedReminderSlots > 0) {
                historyDao.save(HistoryItemEntity.fromModel(oldSummary))
            }
            // Trim history to 90 days
            val allHistory = historyDao.getRecent(90)
            if (allHistory.size >= 90) {
                allHistory.drop(90).forEach { historyDao.delete(it.dayKey) }
            }
        }
        if (changed) {
            saveTodayRecord(newToday)
        } else if (newToday != today) {
            saveTodayRecord(newToday)
        }

        return DrinkWaterEngine.toTodayStatus(settings, newToday, now)
    }

    suspend fun logDrink(amountMl: Int): TodayStatus {
        val settings = getSettings()
        var today = getTodayRecord()
        val now = LocalDateTime.now()

        val (reconciled, _) = DrinkWaterEngine.reconcile(today, settings, now)
        val updated = DrinkWaterEngine.logDrink(reconciled, amountMl, now)
        saveTodayRecord(updated)

        return DrinkWaterEngine.toTodayStatus(settings, updated, now)
    }

    suspend fun undoLastDrink(): TodayStatus {
        val settings = getSettings()
        var today = getTodayRecord()
        val now = LocalDateTime.now()

        val (reconciled, _) = DrinkWaterEngine.reconcile(today, settings, now)
        val updated = DrinkWaterEngine.undoLastDrink(reconciled, now)
        saveTodayRecord(updated)

        return DrinkWaterEngine.toTodayStatus(settings, updated, now)
    }

    suspend fun dismissOrSnooze(): TodayStatus {
        val settings = getSettings()
        var today = getTodayRecord()
        val now = LocalDateTime.now()

        val (reconciled, _) = DrinkWaterEngine.reconcile(today, settings, now)
        val updated = DrinkWaterEngine.dismissOrSnooze(reconciled, now)
        saveTodayRecord(updated)

        return DrinkWaterEngine.toTodayStatus(settings, updated, now)
    }

    // ── History ─────────────────────────────────────────────────

    suspend fun getHistory(days: Int = 90): List<HistoryItem> {
        val entities = historyDao.getRecent(days)
        val today = getTodayRecord()
        val items = entities.map { it.toModel() }.toMutableList()
        items.add(0, today.summary())
        return DrinkWaterEngine.normalizeHistory(items).sortedByDescending { it.dayKey }
    }

    suspend fun logYesterdayDrink(amountMl: Int) {
        val now = LocalDateTime.now()
        val history = getHistory(90)
        val updated = DrinkWaterEngine.applyYesterdayCatchUp(history, now, amountMl)
        // Save back the updated yesterday entry
        val yesterday = now.toLocalDate().minusDays(1).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        val item = updated.find { it.dayKey == yesterday }
        if (item != null) {
            historyDao.save(HistoryItemEntity.fromModel(item))
        }
    }

    // ── Garden ──────────────────────────────────────────────────

    suspend fun getGardenState(): GardenState {
        val seeds = gardenDao.getAllSeeds().map { SeedInventoryItem(it.seedType, it.count) }
        val produce = gardenDao.getAllProduce().map { ProduceInventoryItem(it.cropType, it.count) }
        val crops = gardenDao.getAllCrops().map { PlantedCrop(it.dayKey, it.seedType, it.plantedAt, it.harvestedAt, it.boostAppliedSeconds) }
        val collection = gardenDao.getAllCollection().map { GardenCollectionItem(it.cropType, it.harvestCount, it.firstHarvestedAt, it.lastHarvestedAt) }
        val restEntity = gardenDao.getRest()
        val rest = if (restEntity != null) RestState(restEntity.active, restEntity.startedAt, restEntity.endsAt, restEntity.cooldownEndsAt, restEntity.maxDurationSeconds, restEntity.plannedBoostSeconds) else RestState()

        val garden = GardenState(
            initialGrantClaimed = true,
            seeds = seeds.ifEmpty { listOf(SeedInventoryItem(GardenState.BASIC_SEED_TYPE, GardenState.INITIAL_BASIC_SEEDS)) },
            produce = produce,
            crops = crops,
            collection = collection,
            rest = rest
        )

        // Auto-complete rest break if time is up
        if (garden.rest.active) {
            val now = LocalDateTime.now()
            if (DrinkWaterEngine.isRestFinished(garden, now)) {
                val completed = DrinkWaterEngine.completeRestBreak(garden, now)
                saveGardenState(completed)
                return completed
            }
        }

        return garden
    }

    private suspend fun saveGardenState(garden: GardenState) {
        gardenDao.clearSeeds()
        gardenDao.clearProduce()
        gardenDao.clearCrops()
        gardenDao.clearCollection()
        garden.seeds.forEach { gardenDao.saveSeed(GardenSeedEntity(it.seedType, it.count)) }
        garden.produce.forEach { gardenDao.saveProduce(GardenProduceEntity(it.cropType, it.count)) }
        garden.crops.forEach { gardenDao.saveCrop(GardenCropEntity(it.dayKey, it.seedType, it.plantedAt, it.harvestedAt, it.boostAppliedSeconds)) }
        garden.collection.forEach { gardenDao.saveCollectionItem(GardenCollectionEntity(it.cropType, it.harvestCount, it.firstHarvestedAt, it.lastHarvestedAt)) }
        val r = garden.rest
        gardenDao.saveRest(GardenRestEntity(1, r.active, r.startedAt, r.endsAt, r.cooldownEndsAt, r.maxDurationSeconds, r.plannedBoostSeconds))
    }

    suspend fun plantSeed(dayKey: String, seedType: String): GardenState {
        val history = getHistory(90)
        val item = history.find { it.dayKey == dayKey }
            ?: throw IllegalStateException("This day has no water record")
        if (item.actualIntakeMl == 0) throw IllegalStateException("This day has no water record")

        val garden = getGardenState()
        if (garden.crops.any { it.dayKey == dayKey }) throw IllegalStateException("This day is already planted")

        val updated = DrinkWaterEngine.plantSeed(garden, dayKey, seedType, LocalDateTime.now())
        saveGardenState(updated)
        return updated
    }

    suspend fun harvestCrop(dayKey: String): GardenState {
        val history = getHistory(90)
        val item = history.find { it.dayKey == dayKey }
            ?: throw IllegalStateException("This day has no water record")

        val garden = getGardenState()
        val updated = DrinkWaterEngine.harvestCrop(garden, dayKey, item, LocalDateTime.now())
        saveGardenState(updated)
        return updated
    }

    suspend fun exchangeProduce(sourceCropType: String, targetSeedType: String): GardenState {
        val garden = getGardenState()
        val updated = DrinkWaterEngine.exchangeProduce(garden, sourceCropType, targetSeedType)
        saveGardenState(updated)
        return updated
    }

    suspend fun startRestBreak(chosenDurationSeconds: Int? = null): GardenState {
        val garden = getGardenState()
        val updated = DrinkWaterEngine.startRestBreak(garden, LocalDateTime.now(), chosenDurationSeconds)
        saveGardenState(updated)
        return updated
    }

    suspend fun cancelRestBreak(): GardenState {
        val garden = getGardenState()
        val updated = DrinkWaterEngine.cancelRestBreak(garden)
        saveGardenState(updated)
        return updated
    }

    suspend fun completeRestBreak(): GardenState {
        val garden = getGardenState()
        val updated = DrinkWaterEngine.completeRestBreak(garden, LocalDateTime.now())
        saveGardenState(updated)
        return updated
    }
}
