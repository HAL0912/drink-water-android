package com.drinkwater.app.ui.history

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.drinkwater.app.data.model.*
import com.drinkwater.app.domain.DrinkWaterEngine
import com.drinkwater.app.i18n.I18n
import com.drinkwater.app.ui.theme.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = viewModel()) {
    val history by viewModel.history.collectAsState()
    val gardenState by viewModel.gardenState.collectAsState()
    val restRemainingSeconds by viewModel.restRemainingSeconds.collectAsState()
    val restCooldownRemainingSeconds by viewModel.restCooldownRemainingSeconds.collectAsState()
    val showRestDurationDialog by viewModel.showRestDurationDialog.collectAsState()
    val selectedSeedType by viewModel.selectedSeedType.collectAsState()
    val availableSeeds by viewModel.availableSeeds.collectAsState()
    val selectedProduceForExchange by viewModel.selectedProduceForExchange.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        if (toastMessage.isNotBlank()) {
            snackbarHostState.showSnackbar(toastMessage, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(Unit) { viewModel.refresh() }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color.Transparent
    ) { padding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Heatmap (desktop-style) ──
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(I18n.get("history.title"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC))
                Text(I18n.get("history.description"), fontSize = 13.sp, color = Color(0x99CBD5E1))
                Spacer(modifier = Modifier.height(12.dp))

                if (history.isNotEmpty()) {
                    val today = LocalDate.now()
                    val days = (0 until 28).map { today.minusDays(it.toLong()) }
                    val dayKeys = days.map { it.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) }
                    val activeCrops = gardenState.crops.filter { it.harvestedAt == null }
                    val cropsByDay = activeCrops.associateBy { it.dayKey }
                    val seedCount = availableSeeds.sumOf { it.second }
                    val harvestCount = gardenState.collection.sumOf { it.harvestCount }
                    val plantableCount = dayKeys.count { dk ->
                        val item = history.find { it.dayKey == dk }
                        item != null && item.actualIntakeMl > 0 && cropsByDay[dk] == null
                    }

                    // ── Stats row ──
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBadge(
                            label = I18n.get("garden.seedStock"),
                            value = I18n.get("garden.seedCount", "count" to seedCount),
                            color = EmeraldGreen,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadge(
                            label = I18n.get("garden.harvested"),
                            value = I18n.get("garden.harvestCount", "count" to harvestCount),
                            color = AmberOrange,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadge(
                            label = "Plantable",
                            value = plantableCount.toString(),
                            color = WaterBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // ── Seed selector ──
                    if (availableSeeds.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            availableSeeds.forEach { (seedType, count) ->
                                val isSelected = seedType == selectedSeedType
                                val emoji = DrinkWaterEngine.seedEmoji(seedType)
                                val name = DrinkWaterEngine.seedDisplayName(
                                    seedType, I18n.locale.name.lowercase().replace("_", "-")
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) WaterBlue.copy(alpha = 0.2f)
                                            else Color.Transparent
                                        )
                                        .then(
                                            if (isSelected) Modifier.border(
                                                1.dp, WaterBlue.copy(alpha = 0.5f), RoundedCornerShape(10.dp)
                                            )
                                            else Modifier.border(
                                                1.dp, Color.Transparent, RoundedCornerShape(10.dp)
                                            )
                                        )
                                        .clickable { viewModel.setSelectedSeedType(seedType) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$emoji ×$count", fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // ── 4-week grid: 28 cells (7×4) ──
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        modifier = Modifier.height(56.dp * 4),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        userScrollEnabled = false
                    ) {
                        items(28) { index ->
                            val day = days.getOrNull(index)
                            val dayKey = dayKeys.getOrNull(index) ?: ""
                            val item = dayKey.let { history.find { h -> h.dayKey == it } }
                            val crop = cropsByDay[dayKey]
                            val fillRatio = if (item != null && item.targetMl > 0)
                                (item.actualIntakeMl.toFloat() / item.targetMl).coerceIn(0f, 1f)
                            else 0f

                            val hasSeeds = availableSeeds.isNotEmpty()
                            val canPlant = item != null && item.actualIntakeMl > 0 && crop == null && hasSeeds
                            val canHarvest = crop != null && item != null &&
                                DrinkWaterEngine.cropGrowthPercent(crop, item, LocalDateTime.now()) >= 100

                            val cellBg = if (item == null || item.actualIntakeMl <= 0) HeatmapNone
                            else Color(0xFF1E293B) // base dark

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cellBg)
                                    .then(
                                        if (canPlant || canHarvest) Modifier.clickable {
                                            when {
                                                canHarvest -> viewModel.harvestCrop(dayKey)
                                                canPlant -> viewModel.plantSeed(dayKey, selectedSeedType)
                                            }
                                        }
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                // Fill bar from bottom
                                if (fillRatio > 0f) {
                                    val fillColor = when {
                                        fillRatio >= 1f -> HeatmapGoalMet
                                        fillRatio >= 0.7f -> HeatmapNearGoal
                                        fillRatio >= 0.4f -> HeatmapLow
                                        fillRatio >= 0.2f -> AmberOrange
                                        else -> HeatmapVeryLow
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(fillRatio)
                                            .align(Alignment.BottomCenter)
                                            .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                                            .background(fillColor)
                                    )
                                }

                                // Crop icon (planted)
                                if (crop != null) {
                                    val cropType = GardenState.cropTypeForSeed(crop.seedType)
                                    Text(
                                        DrinkWaterEngine.cropEmoji(cropType),
                                        fontSize = 16.sp,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }

                                // Harvest indicator (green dot, top-left)
                                if (canHarvest) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(3.dp)
                                            .size(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0xFFBEF264))
                                    )
                                }

                                // Plantable indicator (blue dot, top-right)
                                if (canPlant && !canHarvest) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                            .size(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(WaterBlue)
                                    )
                                }

                                // Empty cell icon (no water logged)
                                if (item == null || item.actualIntakeMl <= 0) {
                                    Text("·", fontSize = 16.sp, color = Color.White.copy(alpha = 0.15f),
                                        modifier = Modifier.align(Alignment.Center))
                                }
                            }
                        }
                    }

                    // Legend
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf(
                            I18n.get("history.goalMet") to HeatmapGoalMet,
                            I18n.get("history.nearGoal") to HeatmapNearGoal,
                            I18n.get("history.low") to HeatmapLow,
                            I18n.get("history.veryLow") to HeatmapVeryLow
                        ).forEach { (label, color) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(label, fontSize = 10.sp, color = Color(0x99CBD5E1))
                            }
                        }
                    }
                }
            }
        }

        // ── Recent 7 days ──
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(I18n.get("history.recentTitle"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC))
                Spacer(modifier = Modifier.height(8.dp))

                history.take(7).forEach { item ->
                    val pct = if (item.targetMl > 0) (item.actualIntakeMl * 100 / item.targetMl) else 0
                    val barColor = when {
                        item.actualIntakeMl == 0 -> Color.White.copy(alpha = 0.1f)
                        pct >= 100 -> EmeraldGreen
                        pct >= 70 -> HeatmapNearGoal
                        pct >= 40 -> AmberOrange
                        else -> RoseRed
                    }

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                I18n.formatShortDay(item.dayKey),
                                fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier.width(48.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(barColor.copy(alpha = 0.3f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(pct.coerceIn(0, 100) / 100f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(barColor)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(72.dp)) {
                                Text(
                                    "${I18n.formatMl(item.actualIntakeMl)}",
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFF1F5F9)
                                )
                                if (!item.goalMet && item.actualIntakeMl > 0) {
                                    Text(
                                        I18n.get("history.shortfall", "amount" to I18n.formatMl(item.targetMl - item.actualIntakeMl)),
                                        fontSize = 11.sp, color = RoseRed
                                    )
                                } else if (item.actualIntakeMl > 0) {
                                    Text(I18n.get("history.met"), fontSize = 11.sp, color = EmeraldGreen)
                                }
                            }

                            // Garden actions for this day
                            val crop = gardenState.crops.find { it.dayKey == item.dayKey }
                            val now = LocalDateTime.now()
                            val growthPct = if (crop != null) DrinkWaterEngine.cropGrowthPercent(crop, item, now) else null

                            if (crop != null && growthPct != null && growthPct >= 100) {
                                IconButton(onClick = { viewModel.harvestCrop(item.dayKey) }) {
                                    Icon(Icons.Filled.Yard, "Harvest", tint = EmeraldGreen)
                                }
                            } else if (crop != null) {
                                Text(
                                    I18n.get("garden.growing", "percent" to growthPct.toString()),
                                    fontSize = 11.sp, color = Color(0x99CBD5E1)
                                )
                            } else if (item.actualIntakeMl > 0 && crop == null) {
                                val hasSeeds = availableSeeds.isNotEmpty()
                                if (hasSeeds) {
                                    TextButton(onClick = { viewModel.plantSeed(item.dayKey, selectedSeedType) }) {
                                        Text(
                                            "${DrinkWaterEngine.seedEmoji(selectedSeedType)} ${I18n.get("garden.plantAction")}",
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Garden: Seed inventory ──
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(I18n.get("garden.inventoryTitle"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC))
                Spacer(modifier = Modifier.height(8.dp))

                // Seeds
                Text(I18n.get("garden.seedStock"), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFFE2E8F0))
                if (gardenState.seeds.isEmpty()) {
                    Text(I18n.get("garden.noSeeds"), fontSize = 13.sp, color = Color(0x77CBD5E1))
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(gardenState.seeds.size) { idx ->
                            val seed = gardenState.seeds[idx]
                            val name = DrinkWaterEngine.seedDisplayName(seed.seedType, I18n.locale.name.lowercase().replace("_", "-"))
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("🌱", fontSize = 18.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(name, fontSize = 13.sp, color = Color(0xFFF1F5F9))
                                        Text(I18n.get("garden.seedCount", "count" to seed.count), fontSize = 11.sp, color = Color(0x99CBD5E1))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Produce (for exchange)
                Text("Produce", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFFE2E8F0))
                if (gardenState.produce.isEmpty()) {
                    Text(I18n.get("garden.produceEmpty"), fontSize = 13.sp, color = Color(0x77CBD5E1))
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(gardenState.produce.size) { idx ->
                            val produce = gardenState.produce[idx]
                            val name = DrinkWaterEngine.cropDisplayName(produce.cropType, I18n.locale.name.lowercase().replace("_", "-"))
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
                                onClick = { viewModel.showExchangeDialog(produce.cropType) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("🥬", fontSize = 18.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(name, fontSize = 13.sp, color = Color(0xFFF1F5F9))
                                        Text("${produce.count}×", fontSize = 11.sp, color = Color(0x99CBD5E1))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Rest break ──
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(I18n.get("garden.restTitle"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC))
                Spacer(modifier = Modifier.height(8.dp))

                if (gardenState.rest.active) {
                    // ── Active rest break ──
                    val boostHours = gardenState.rest.plannedBoostSeconds / 3600
                    val progress = if (gardenState.rest.maxDurationSeconds > 0) {
                        (gardenState.rest.maxDurationSeconds - restRemainingSeconds).toFloat() / gardenState.rest.maxDurationSeconds
                    } else 0f

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier.size(48.dp),
                            color = AmberOrange,
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                I18n.get("garden.restRemaining", "seconds" to restRemainingSeconds.toString()),
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AmberOrange
                            )
                            Text(
                                I18n.get("garden.restBoostValue", "hours" to boostHours.toString()),
                                fontSize = 13.sp, color = Color(0x99CBD5E1)
                            )
                        }
                        TextButton(onClick = { viewModel.cancelRestBreak() }) {
                            Text(I18n.get("garden.restCancel"), color = RoseRed, fontSize = 13.sp)
                        }
                    }
                } else {
                    val onCooldown = restCooldownRemainingSeconds > 0
                    val cooldownMinutes = (restCooldownRemainingSeconds + 59) / 60

                    if (onCooldown) {
                        // ── Cooldown display ──
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White.copy(alpha = 0.3f),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                I18n.get("garden.restCooldownLabel", "minutes" to cooldownMinutes.toString()),
                                fontSize = 14.sp, color = Color(0x99CBD5E1)
                            )
                        }
                    } else {
                        // ── Ready to start ──
                        Text(
                            I18n.get("garden.restReady"),
                            fontSize = 13.sp, color = EmeraldGreen,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Button(
                            onClick = { viewModel.showRestDurationDialog() },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberOrange,
                                contentColor = Color(0xFF0F172A)
                            )
                        ) {
                            Text(I18n.get("garden.restStart"), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // ── Collection ──
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(I18n.get("garden.collectionTitle"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC))
                if (gardenState.collection.isEmpty()) {
                    Text(I18n.get("garden.collectionEmpty"), fontSize = 13.sp, color = Color(0x77CBD5E1))
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(gardenState.collection.size) { idx ->
                            val col = gardenState.collection[idx]
                            val name = DrinkWaterEngine.cropDisplayName(col.cropType, I18n.locale.name.lowercase().replace("_", "-"))
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🏆", fontSize = 24.sp)
                                    Text(name, fontSize = 12.sp, color = Color(0xFFF1F5F9))
                                    Text(I18n.get("garden.harvestCount", "count" to col.harvestCount), fontSize = 11.sp, color = Color(0x99CBD5E1))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(80.dp))
    }
    } // Scaffold

    // ── Exchange dialog ──
    if (selectedProduceForExchange != null) {
        val sourceCrop = selectedProduceForExchange!!
        val sourceTier = GardenState.cropTier(sourceCrop)
        AlertDialog(
            onDismissRequest = { viewModel.dismissExchangeDialog() },
            title = { Text(I18n.get("garden.exchangeTitle")) },
            text = {
                Column {
                    Text(I18n.get("garden.exchangeRule"))
                    Spacer(modifier = Modifier.height(8.dp))
                    val allSeedTypes = listOf(
                        "potatoSeed", "bellPepperSeed", "carrotSeed", "napaCabbageSeed",
                        "gardenPeaSeed", "broccoliSeed", "radishSeed", "onionSeed",
                        "pumpkinSeed", "eggplantSeed"
                    )
                    allSeedTypes.forEach { seedType ->
                        val targetCrop = GardenState.cropTypeForSeed(seedType)
                        if (targetCrop == sourceCrop) return@forEach
                        val targetTier = GardenState.seedTier(seedType)
                        val cost = when {
                            targetTier == sourceTier -> 1
                            targetTier == sourceTier + 1 -> 3
                            else -> return@forEach
                        }
                        val name = DrinkWaterEngine.seedDisplayName(seedType, I18n.locale.name.lowercase().replace("_", "-"))
                        val srcName = DrinkWaterEngine.cropDisplayName(sourceCrop, I18n.locale.name.lowercase().replace("_", "-"))
                        TextButton(
                            onClick = { viewModel.exchangeProduce(sourceCrop, seedType) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(I18n.get("garden.exchangeCost", "cost" to cost, "source" to srcName, "target" to name))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.dismissExchangeDialog() }) {
                    Text(I18n.get("common.cancel"))
                }
            }
        )
    }

    // ── Rest duration picker dialog ──
    if (showRestDurationDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestDurationDialog() },
            title = { Text(I18n.get("garden.restDurationTitle"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(I18n.get("garden.restDurationDesc"), fontSize = 14.sp, color = Color(0x99CBD5E1))
                    Spacer(modifier = Modifier.height(8.dp))
                    viewModel.restBreakOptions.forEach { (breakSecs, boostHours) ->
                        val label = when (breakSecs) {
                            GardenState.REST_SHORT_BREAK_SECONDS -> I18n.get("garden.restShort")
                            GardenState.REST_MEDIUM_BREAK_SECONDS -> I18n.get("garden.restMedium")
                            else -> I18n.get("garden.restLong")
                        }
                        val icon = when (breakSecs) {
                            GardenState.REST_SHORT_BREAK_SECONDS -> "☕"
                            GardenState.REST_MEDIUM_BREAK_SECONDS -> "🍵"
                            else -> "🧘"
                        }
                        Button(
                            onClick = { viewModel.startRestBreak(breakSecs) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when (breakSecs) {
                                    GardenState.REST_LONG_BREAK_SECONDS -> AmberOrange.copy(alpha = 0.3f)
                                    GardenState.REST_MEDIUM_BREAK_SECONDS -> AmberOrange.copy(alpha = 0.2f)
                                    else -> AmberOrange.copy(alpha = 0.15f)
                                },
                                contentColor = Color(0xFFF1F5F9)
                            )
                        ) {
                            Text("$icon  $label")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.dismissRestDurationDialog() }) {
                    Text(I18n.get("common.cancel"))
                }
            }
        )
    }
}

@Composable
fun StatBadge(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column {
            Text(label, fontSize = 11.sp, color = color.copy(alpha = 0.8f))
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
