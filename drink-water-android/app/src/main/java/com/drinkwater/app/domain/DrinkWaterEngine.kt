package com.drinkwater.app.domain

import com.drinkwater.app.data.model.*
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Core engine ported from the Rust lib.rs — all business logic lives here.
 */
object DrinkWaterEngine {

    private val dayKeyFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val rfcFmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    private const val SNOOZE_MINUTES = 10L
    private const val DAY_SECONDS = 86400L

    // ── Reconciliation ──────────────────────────────────────────

    fun reconcile(record: DailyRecord, settings: Settings, now: LocalDateTime): ReconciledState {
        var r = record
        var changed = false
        val currentDay = dayKey(now)

        // Day rollover
        if (r.dayKey != currentDay) {
            r = finalizeToday(r)  // caller must save history separately
            r = DailyRecord.create(now, settings)
            changed = true
        }

        // Spawn missed slots
        val maxSlot = latestSlotIndex(settings, now)
        if (maxSlot != null) {
            val start = (r.lastSlotSpawned?.plus(1) ?: 0)
            for (slotIdx in start..maxSlot) {
                if (r.pendingSlotIndex != null) {
                    r = markPendingAsMissed(r)
                }
                r = r.copy(
                    pendingSlotIndex = slotIdx,
                    pendingSince = slotTimeForDay(r.dayKey, settings, slotIdx)?.format(rfcFmt),
                    lastSlotSpawned = slotIdx,
                    notificationToken = r.notificationToken + 1,
                    snoozeUntil = null
                )
                changed = true
            }
        }

        // Snooze expiry
        if (r.snoozeUntil != null) {
            val snoozeTime = parseDateTime(r.snoozeUntil)
            if (snoozeTime != null && !snoozeTime.isAfter(now)) {
                r = r.copy(
                    snoozeUntil = null,
                    notificationToken = r.notificationToken + 1
                )
                changed = true
            }
        }

        r = r.copy(effectiveIntakeMl = r.actualIntakeMl)
        return ReconciledState(r, changed)
    }

    private fun finalizeToday(record: DailyRecord): DailyRecord {
        var r = record
        if (r.pendingSlotIndex != null) {
            r = markPendingAsMissed(r)
        }
        return r
    }

    private fun markPendingAsMissed(record: DailyRecord): DailyRecord {
        return record.copy(
            pendingSlotIndex = null,
            pendingSince = null,
            snoozeUntil = null,
            missedReminderSlots = record.missedReminderSlots + 1,
            totalDebtIncurredMl = record.totalDebtIncurredMl + record.cupSizeMl,
            lastLogUndo = null,
            lastLoggedAmountMl = null,
            lastNotifiedToken = null
        )
    }

    // ── Slot math ───────────────────────────────────────────────

    fun latestSlotIndex(settings: Settings, now: LocalDateTime): Int? {
        val minuteOfDay = now.hour * 60 + now.minute
        val startMin = settings.activeStartHour * 60
        val endMin = settings.activeEndHour * 60
        if (minuteOfDay < startMin || minuteOfDay >= endMin) return null
        return (minuteOfDay - startMin) / settings.reminderIntervalMinutes
    }

    fun slotTimeForDay(dayKey: String, settings: Settings, slotIndex: Int): LocalDateTime? {
        return try {
            val date = LocalDate.parse(dayKey, dayKeyFmt)
            val totalMin = settings.activeStartHour * 60 + slotIndex * settings.reminderIntervalMinutes
            val time = LocalTime.of(totalMin / 60, totalMin % 60)
            LocalDateTime.of(date, time)
        } catch (_: Exception) { null }
    }

    fun nextReminderTime(settings: Settings, now: LocalDateTime): LocalDateTime? {
        val startMin = settings.activeStartHour * 60
        val endMin = settings.activeEndHour * 60
        val minuteOfDay = now.hour * 60 + now.minute
        val today = now.toLocalDate()

        val nextMin: Int? = when {
            minuteOfDay < startMin -> startMin
            minuteOfDay >= endMin -> null
            else -> {
                val elapsed = minuteOfDay - startMin
                val nextIdx = elapsed / settings.reminderIntervalMinutes + 1
                val candidate = startMin + nextIdx * settings.reminderIntervalMinutes
                if (candidate < endMin) candidate else null
            }
        }

        if (nextMin != null) {
            val time = LocalTime.of(nextMin / 60, nextMin % 60)
            return LocalDateTime.of(today, time)
        }

        // Tomorrow morning
        val tomorrow = today.plusDays(1)
        return LocalDateTime.of(tomorrow, LocalTime.of(settings.activeStartHour, 0))
    }

    // ── Expected intake ─────────────────────────────────────────

    fun expectedIntakeMl(settings: Settings, now: LocalDateTime): Int {
        val secondOfDay = now.hour * 3600 + now.minute * 60 + now.second
        val startSec = settings.activeStartHour * 3600
        val endSec = settings.activeEndHour * 3600

        return when {
            secondOfDay <= startSec -> 0
            secondOfDay >= endSec -> settings.dailyTargetMl
            else -> {
                val activeSec = (endSec - startSec).coerceAtLeast(1)
                val elapsed = secondOfDay - startSec
                val expected = (settings.dailyTargetMl.toLong() * elapsed + activeSec - 1) / activeSec
                expected.coerceAtMost(settings.dailyTargetMl.toLong()).toInt()
            }
        }
    }

    // ── Today status ────────────────────────────────────────────

    fun toTodayStatus(settings: Settings, today: DailyRecord, now: LocalDateTime = LocalDateTime.now()): TodayStatus {
        val expected = expectedIntakeMl(settings, now)
        return TodayStatus(
            targetMl = today.targetMl,
            expectedMl = expected,
            consumedMl = today.actualIntakeMl.coerceAtMost(expected),
            actualIntakeMl = today.actualIntakeMl,
            debtMl = (expected - today.actualIntakeMl).coerceAtLeast(0),
            remainingMl = (today.targetMl - today.actualIntakeMl).coerceAtLeast(0),
            nextReminderAt = nextReminderTime(settings, now)?.format(rfcFmt),
            autostartEnabled = settings.autostartEnabled,
            pendingReminder = today.pendingSlotIndex != null,
            pendingSince = today.pendingSince,
            completedReminderSlots = today.completedReminderSlots,
            missedReminderSlots = today.missedReminderSlots,
            canUndoLastDrink = today.lastLogUndo != null,
            lastLoggedAmountMl = today.lastLoggedAmountMl
        )
    }

    // ── Drink logging ───────────────────────────────────────────

    fun logDrink(today: DailyRecord, amountMl: Int, now: LocalDateTime): DailyRecord {
        val amount = amountMl.coerceAtLeast(1)
        val undo = DrinkUndoSnapshot(
            actualIntakeMl = today.actualIntakeMl,
            effectiveIntakeMl = today.effectiveIntakeMl,
            debtMl = today.debtMl,
            pendingSlotIndex = today.pendingSlotIndex,
            pendingSince = today.pendingSince,
            snoozeUntil = today.snoozeUntil,
            completedReminderSlots = today.completedReminderSlots,
            lastDrinkAt = today.lastDrinkAt,
            notificationToken = today.notificationToken,
            lastNotifiedToken = today.lastNotifiedToken
        )

        var r = today.copy(
            lastLogUndo = undo,
            lastLoggedAmountMl = amount,
            actualIntakeMl = today.actualIntakeMl + amount,
            lastDrinkAt = now.format(rfcFmt),
            updatedAt = now.format(rfcFmt)
        )

        if (r.pendingSlotIndex != null) {
            r = r.copy(
                pendingSlotIndex = null,
                pendingSince = null,
                snoozeUntil = null,
                completedReminderSlots = r.completedReminderSlots + 1
            )
        }

        r = r.copy(effectiveIntakeMl = r.actualIntakeMl, debtMl = 0)
        return r
    }

    fun undoLastDrink(today: DailyRecord, now: LocalDateTime): DailyRecord {
        val snapshot = today.lastLogUndo ?: throw IllegalStateException("Nothing to undo")
        return today.copy(
            actualIntakeMl = snapshot.actualIntakeMl,
            effectiveIntakeMl = snapshot.effectiveIntakeMl,
            debtMl = snapshot.debtMl,
            pendingSlotIndex = snapshot.pendingSlotIndex,
            pendingSince = snapshot.pendingSince,
            snoozeUntil = snapshot.snoozeUntil,
            completedReminderSlots = snapshot.completedReminderSlots,
            lastDrinkAt = snapshot.lastDrinkAt,
            notificationToken = snapshot.notificationToken,
            lastNotifiedToken = snapshot.lastNotifiedToken,
            lastLoggedAmountMl = null,
            lastLogUndo = null,
            updatedAt = now.format(rfcFmt)
        )
    }

    fun dismissOrSnooze(today: DailyRecord, now: LocalDateTime): DailyRecord {
        if (today.pendingSlotIndex != null) {
            val snoozeUntil = now.plusMinutes(SNOOZE_MINUTES)
            return today.copy(
                snoozeUntil = snoozeUntil.format(rfcFmt),
                updatedAt = now.format(rfcFmt)
            )
        }
        return today
    }

    // ── Garden ──────────────────────────────────────────────────

    fun seedDisplayName(seedType: String, locale: String): String {
        return when (seedType) {
            "potatoSeed" -> if (locale == "zh-CN") "土豆" else "Potato"
            "bellPepperSeed" -> if (locale == "zh-CN") "青椒" else "Bell Pepper"
            "carrotSeed" -> if (locale == "zh-CN") "胡萝卜" else "Carrot"
            "napaCabbageSeed" -> if (locale == "zh-CN") "大白菜" else "Napa Cabbage"
            "broccoliSeed" -> if (locale == "zh-CN") "西兰花" else "Broccoli"
            "radishSeed" -> if (locale == "zh-CN") "萝卜" else "Radish"
            "pumpkinSeed" -> if (locale == "zh-CN") "南瓜" else "Pumpkin"
            "onionSeed" -> if (locale == "zh-CN") "洋葱" else "Onion"
            "eggplantSeed" -> if (locale == "zh-CN") "茄子" else "Eggplant"
            "gardenPeaSeed" -> if (locale == "zh-CN") "豌豆" else "Pea"
            else -> if (locale == "zh-CN") "土豆" else "Potato"
        }
    }

    fun cropDisplayName(cropType: String, locale: String): String {
        return seedDisplayName(GardenState.seedTypeForCrop(cropType), locale)
    }

    fun cropEmoji(cropType: String): String = when (cropType) {
        "potato" -> "🥔"
        "bellPepper" -> "🫑"
        "carrot" -> "🥕"
        "napaCabbage" -> "🥬"
        "gardenPea" -> "🫛"
        "broccoli" -> "🥦"
        "radish" -> "🌿"
        "pumpkin" -> "🎃"
        "onion" -> "🧅"
        "eggplant" -> "🍆"
        else -> "🌱"
    }

    fun seedEmoji(seedType: String): String = cropEmoji(GardenState.cropTypeForSeed(seedType))

    fun requiredGrowthDays(item: HistoryItem): Int {
        if (item.actualIntakeMl == 0) return 0
        if (item.targetMl == 0) return 1
        val pct = (item.actualIntakeMl.toLong() * 100) / item.targetMl
        return when {
            pct >= 100 -> 1
            pct >= 70 -> 2
            pct >= 40 -> 3
            else -> 4
        }
    }

    fun cropGrowthPercent(crop: PlantedCrop, item: HistoryItem, now: LocalDateTime): Int {
        val required = requiredGrowthDays(item)
        if (required == 0) return 0
        val plantedAt = parseDateTime(crop.plantedAt) ?: return 0
        val elapsed = Duration.between(plantedAt, now).seconds.coerceAtLeast(0)
        val boosted = elapsed + crop.boostAppliedSeconds
        val requiredSeconds = required * DAY_SECONDS
        return ((boosted * 100) / requiredSeconds).toInt().coerceIn(0, 100)
    }

    fun canPlant(historyItem: HistoryItem?, gardenState: GardenState, dayKey: String): Boolean {
        if (historyItem == null || historyItem.actualIntakeMl == 0) return false
        return gardenState.crops.none { it.dayKey == dayKey }
    }

    fun plantSeed(garden: GardenState, dayKey: String, seedType: String, now: LocalDateTime): GardenState {
        val seeds = garden.seeds.toMutableList()
        val idx = seeds.indexOfFirst { it.seedType == seedType }
        if (idx == -1 || seeds[idx].count == 0) throw IllegalStateException("No seeds available")

        seeds[idx] = seeds[idx].copy(count = seeds[idx].count - 1)
        val crop = PlantedCrop(dayKey, seedType, now.format(rfcFmt))
        return garden.copy(
            seeds = seeds.filter { it.count > 0 },
            crops = garden.crops + crop
        )
    }

    fun harvestCrop(garden: GardenState, dayKey: String, historyItem: HistoryItem, now: LocalDateTime): GardenState {
        val cropIdx = garden.crops.indexOfFirst { it.dayKey == dayKey }
        if (cropIdx == -1) throw IllegalStateException("No crop planted for this day")
        val crop = garden.crops[cropIdx]

        if (cropGrowthPercent(crop, historyItem, now) < 100) {
            throw IllegalStateException("Crop is not mature yet")
        }

        val cropType = GardenState.cropTypeForSeed(crop.seedType)
        val harvestedAt = now.format(rfcFmt)
        val newCrops = garden.crops.toMutableList().apply { removeAt(cropIdx) }

        // Add produce
        val produce = garden.produce.toMutableList()
        val pIdx = produce.indexOfFirst { it.cropType == cropType }
        if (pIdx != -1) produce[pIdx] = produce[pIdx].copy(count = produce[pIdx].count + 1)
        else produce.add(ProduceInventoryItem(cropType, 1))

        // Update collection
        val collection = garden.collection.toMutableList()
        val cIdx = collection.indexOfFirst { it.cropType == cropType }
        if (cIdx != -1) {
            val c = collection[cIdx]
            collection[cIdx] = c.copy(
                harvestCount = c.harvestCount + 1,
                firstHarvestedAt = c.firstHarvestedAt ?: harvestedAt,
                lastHarvestedAt = harvestedAt
            )
        } else {
            collection.add(GardenCollectionItem(cropType, 1, harvestedAt, harvestedAt))
        }

        // Random seed reward (1-2 seeds)
        val entropy = now.nano.toLong().let { if (it < 0) -it.toLong() else it }
        val cropBias = cropType.sumOf { it.code.toLong() }
        val reward = ((entropy + cropBias + collection.size) % 2 + 1).toInt()
        val rewardedSeedType = GardenState.seedTypeForCrop(cropType)
        val seeds = garden.seeds.toMutableList()
        val sIdx = seeds.indexOfFirst { it.seedType == rewardedSeedType }
        if (sIdx != -1) seeds[sIdx] = seeds[sIdx].copy(count = seeds[sIdx].count + reward)
        else seeds.add(SeedInventoryItem(rewardedSeedType, reward))

        return garden.copy(seeds = seeds, produce = produce, crops = newCrops, collection = collection)
    }

    fun exchangeProduce(garden: GardenState, sourceCropType: String, targetSeedType: String): GardenState {
        val sourceTier = GardenState.cropTier(sourceCropType)
        val targetTier = GardenState.seedTier(targetSeedType)
        val targetCropType = GardenState.cropTypeForSeed(targetSeedType)
        if (sourceCropType == targetCropType) throw IllegalStateException("Cannot exchange into same crop")

        val cost = when {
            targetTier == sourceTier -> 1
            targetTier == sourceTier + 1 -> 3
            else -> throw IllegalStateException("Invalid exchange target")
        }

        // Spend produce
        val produce = garden.produce.toMutableList()
        val pIdx = produce.indexOfFirst { it.cropType == sourceCropType }
        if (pIdx == -1 || produce[pIdx].count < cost) throw IllegalStateException("Not enough produce")
        produce[pIdx] = produce[pIdx].copy(count = produce[pIdx].count - cost)

        // Add seed
        val seeds = garden.seeds.toMutableList()
        val sIdx = seeds.indexOfFirst { it.seedType == targetSeedType }
        if (sIdx != -1) seeds[sIdx] = seeds[sIdx].copy(count = seeds[sIdx].count + 1)
        else seeds.add(SeedInventoryItem(targetSeedType, 1))

        return garden.copy(seeds = seeds, produce = produce.filter { it.count > 0 })
    }

    // ── Rest breaks ─────────────────────────────────────────────

    fun restBreakPolicy(now: LocalDateTime, lastCooldownEnd: LocalDateTime?): Pair<Int, Int> {
        val minutesSince = if (lastCooldownEnd != null) {
            Duration.between(lastCooldownEnd, now).toMinutes().coerceAtLeast(0)
        } else 120L

        return when {
            minutesSince >= 120 -> GardenState.REST_LONG_BREAK_SECONDS to GardenState.REST_LONG_BOOST_SECONDS
            minutesSince >= 60 -> GardenState.REST_MEDIUM_BREAK_SECONDS to GardenState.REST_MEDIUM_BOOST_SECONDS
            else -> GardenState.REST_SHORT_BREAK_SECONDS to GardenState.REST_SHORT_BOOST_SECONDS
        }
    }

    /**
     * Start a rest break with a user-chosen duration (in seconds).
     * When [chosenDurationSeconds] is null, the auto-policy (based on cooldown history) is used.
     * Maps chosen duration to the corresponding boost tier.
     */
    fun startRestBreak(garden: GardenState, now: LocalDateTime, chosenDurationSeconds: Int? = null): GardenState {
        if (garden.rest.active) throw IllegalStateException("Rest break already active")

        val cooldownEnd = garden.rest.cooldownEndsAt?.let { parseDateTime(it) }
        if (cooldownEnd != null && cooldownEnd.isAfter(now)) {
            throw IllegalStateException("Rest break still on cooldown")
        }

        val maxDuration: Int
        val plannedBoost: Int
        if (chosenDurationSeconds != null) {
            // Map chosen break duration to boost tier
            maxDuration = chosenDurationSeconds
            plannedBoost = when (chosenDurationSeconds) {
                GardenState.REST_LONG_BREAK_SECONDS -> GardenState.REST_LONG_BOOST_SECONDS
                GardenState.REST_MEDIUM_BREAK_SECONDS -> GardenState.REST_MEDIUM_BOOST_SECONDS
                else -> GardenState.REST_SHORT_BOOST_SECONDS  // default / REST_SHORT_BREAK_SECONDS
            }
        } else {
            val policy = restBreakPolicy(now, cooldownEnd)
            maxDuration = policy.first
            plannedBoost = policy.second
        }

        val endsAt = now.plusSeconds(maxDuration.toLong())
        return garden.copy(rest = RestState(
            active = true,
            startedAt = now.format(rfcFmt),
            endsAt = endsAt.format(rfcFmt),
            cooldownEndsAt = now.plusMinutes(GardenState.REST_COOLDOWN_MINUTES).format(rfcFmt),
            maxDurationSeconds = maxDuration,
            plannedBoostSeconds = plannedBoost
        ))
    }

    /** Available rest break options as (duration_seconds, boost_hours) pairs */
    fun restBreakOptions(): List<Pair<Int, Int>> = listOf(
        GardenState.REST_SHORT_BREAK_SECONDS to (GardenState.REST_SHORT_BOOST_SECONDS / 3600),
        GardenState.REST_MEDIUM_BREAK_SECONDS to (GardenState.REST_MEDIUM_BOOST_SECONDS / 3600),
        GardenState.REST_LONG_BREAK_SECONDS to (GardenState.REST_LONG_BOOST_SECONDS / 3600)
    )

    fun cancelRestBreak(garden: GardenState): GardenState {
        if (!garden.rest.active) throw IllegalStateException("No active rest break")
        return garden.copy(rest = RestState())
    }

    fun completeRestBreak(garden: GardenState, now: LocalDateTime): GardenState {
        if (!garden.rest.active) throw IllegalStateException("No active rest break")
        val endsAt = garden.rest.endsAt?.let { parseDateTime(it) }
            ?: throw IllegalStateException("Invalid rest break timing")
        if (now < endsAt) throw IllegalStateException("Rest break not finished yet")

        val boost = garden.rest.plannedBoostSeconds
        val newCrops = garden.crops.map { it.copy(boostAppliedSeconds = it.boostAppliedSeconds + boost) }
        return garden.copy(crops = newCrops, rest = RestState())
    }

    fun isRestFinished(garden: GardenState, now: LocalDateTime): Boolean {
        if (!garden.rest.active) return false
        val endsAt = garden.rest.endsAt?.let { parseDateTime(it) } ?: return false
        return !now.isBefore(endsAt)
    }

    // ── Yesterday catch-up ──────────────────────────────────────

    fun applyYesterdayCatchUp(history: List<HistoryItem>, now: LocalDateTime, amountMl: Int): List<HistoryItem> {
        val yesterday = now.toLocalDate().minusDays(1).format(dayKeyFmt)
        val idx = history.indexOfFirst { it.dayKey == yesterday }
        if (idx == -1) throw IllegalStateException("No yesterday record")
        val item = history[idx]
        val updated = item.copy(
            actualIntakeMl = item.actualIntakeMl + amountMl.coerceAtLeast(50),
            consumedMl = item.actualIntakeMl + amountMl.coerceAtLeast(50),
            goalMet = (item.actualIntakeMl + amountMl.coerceAtLeast(50)) >= item.targetMl
        )
        return history.toMutableList().apply { set(idx, updated) }
    }

    // ── History normalization ───────────────────────────────────

    fun normalizeHistory(items: List<HistoryItem>): List<HistoryItem> {
        return items.map { it.copy(consumedMl = it.actualIntakeMl, goalMet = it.actualIntakeMl >= it.targetMl) }
    }

    // ── Seed/crop name normalization (legacy compat) ────────────

    fun canonicalSeedType(raw: String): String? = when (raw.trim()) {
        "potatoSeed", "bokChoy", "bokChoySeed" -> "potatoSeed"
        "bellPepperSeed", "cabbageSeed" -> "bellPepperSeed"
        "carrotSeed", "peaSeed" -> "carrotSeed"
        "napaCabbageSeed" -> "napaCabbageSeed"
        "broccoliSeed", "tomatoSeed" -> "broccoliSeed"
        "radishSeed", "cornSeed" -> "radishSeed"
        "pumpkinSeed" -> "pumpkinSeed"
        "onionSeed" -> "onionSeed"
        "eggplantSeed" -> "eggplantSeed"
        "gardenPeaSeed" -> "gardenPeaSeed"
        else -> null
    }

    fun canonicalCropType(raw: String): String? = when (raw.trim()) {
        "potato", "bokChoy" -> "potato"
        "bellPepper", "cabbage" -> "bellPepper"
        "carrot", "pea" -> "carrot"
        "napaCabbage" -> "napaCabbage"
        "broccoli", "tomato" -> "broccoli"
        "radish", "corn" -> "radish"
        "pumpkin" -> "pumpkin"
        "onion" -> "onion"
        "eggplant" -> "eggplant"
        "gardenPea" -> "gardenPea"
        else -> null
    }

    // ── Utilities ───────────────────────────────────────────────

    fun dayKey(now: LocalDateTime): String = now.format(dayKeyFmt)

    fun parseDateTime(value: String?): LocalDateTime? {
        if (value.isNullOrBlank()) return null
        return try {
            // Handle both ISO formats
            if (value.contains("T")) {
                LocalDateTime.parse(value.replace(" ", "T").substringBefore("+").substringBefore("Z"))
            } else {
                LocalDateTime.parse(value, rfcFmt)
            }
        } catch (_: Exception) { null }
    }

    data class ReconciledState(
        val record: DailyRecord,
        val changed: Boolean
    )
}
