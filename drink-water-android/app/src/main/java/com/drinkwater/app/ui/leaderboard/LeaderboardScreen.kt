package com.drinkwater.app.ui.leaderboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.drinkwater.app.data.model.LeaderboardEntry
import com.drinkwater.app.i18n.I18n
import com.drinkwater.app.ui.theme.*

@Composable
fun LeaderboardScreen(viewModel: LeaderboardViewModel = viewModel()) {
    val entries by viewModel.entries.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val circles by viewModel.circles.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val circleCodeInput by viewModel.circleCodeInput.collectAsState()
    val circleNameInput by viewModel.circleNameInput.collectAsState()
    val metric by viewModel.metric.collectAsState()
    val displayName by viewModel.displayName.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        if (toastMessage.isNotBlank()) {
            snackbarHostState.showSnackbar(toastMessage, duration = SnackbarDuration.Short)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color.Transparent
    ) { padding ->
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Leaderboard ──
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(I18n.get("leaderboard.title"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC))
                    Text(I18n.get("leaderboard.description"), fontSize = 13.sp, color = Color(0x99CBD5E1))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Metric toggle
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = metric == "intake",
                            onClick = { viewModel.setMetric("intake") },
                            label = { Text(I18n.get("leaderboard.metricIntake")) }
                        )
                        FilterChip(
                            selected = metric == "progress",
                            onClick = { viewModel.setMetric("progress") },
                            label = { Text(I18n.get("leaderboard.metricProgress")) }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.refreshLeaderboard() }) {
                            Icon(Icons.Filled.Refresh, I18n.get("leaderboard.refresh"))
                        }
                    }

                    if (loading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                    }

                    if (settings.activeCircleCode.isNotBlank()) {
                        Text(
                            I18n.get("leaderboard.activeCircle", "name" to settings.activeCircleName.ifEmpty { settings.activeCircleCode }),
                            fontSize = 14.sp,
                            color = WaterBlue,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // ── Leaderboard entries ──
        if (entries.isEmpty() && !loading) {
            item {
                Text(
                    I18n.get("leaderboard.noData"),
                    fontSize = 14.sp, color = Color(0x77CBD5E1),
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        itemsIndexed(entries) { _, entry ->
            LeaderboardEntryCard(entry, metric)
        }

        // ── Display name ──
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(I18n.get("leaderboard.displayName"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { viewModel.setDisplayName(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Name") },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.saveDisplayName() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(I18n.get("leaderboard.displayNameSave"))
                    }
                }
            }
        }

        // ── Circle management ──
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(I18n.get("leaderboard.circleCreate"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC))

                    // Joined circles
                    if (circles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(circles.size) { idx ->
                                val c = circles[idx]
                                val isActive = c.circleCode == settings.activeCircleCode
                                FilterChip(
                                    selected = isActive,
                                    onClick = { viewModel.selectCircle(c) },
                                    label = { Text(c.circleName ?: I18n.get("leaderboard.circleCode", "code" to c.circleCode)) }
                                )
                            }
                        }
                    } else {
                        Text(I18n.get("leaderboard.circleEmpty"), fontSize = 13.sp, color = Color(0x77CBD5E1))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Create circle
                    OutlinedTextField(
                        value = circleNameInput,
                        onValueChange = { viewModel.setCircleNameInput(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(I18n.get("leaderboard.circleCreateName")) },
                        singleLine = true
                    )
                    Button(
                        onClick = { viewModel.createCircle() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        enabled = circleNameInput.isNotBlank()
                    ) {
                        Text(I18n.get("leaderboard.circleCreateBtn"))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Join circle
                    OutlinedTextField(
                        value = circleCodeInput,
                        onValueChange = { viewModel.setCircleCodeInput(it.take(6).uppercase()) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(I18n.get("leaderboard.circleJoinCode")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                    )
                    Button(
                        onClick = { viewModel.joinCircle() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        enabled = circleCodeInput.length == 6
                    ) {
                        Text(I18n.get("leaderboard.circleJoinBtn"))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
    } // Scaffold
}

@Composable
fun LeaderboardEntryCard(entry: LeaderboardEntry, metric: String) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (entry.rank <= 3) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.04f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank badge
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                val rankColor = when (entry.rank) {
                    1 -> Color(0xFFFFD700)
                    2 -> Color(0xFFC0C0C0)
                    3 -> Color(0xFFCD7F32)
                    else -> Color(0x88FFFFFF)
                }
                Text(
                    "#${entry.rank}",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = rankColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(entry.displayName, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFFF1F5F9))
                if (metric == "intake") {
                    Text(I18n.get("leaderboard.intakeValue", "amount" to I18n.formatMl(entry.actualIntakeMl)), fontSize = 12.sp, color = Color(0x99CBD5E1))
                } else {
                    Text(I18n.get("leaderboard.progressValue", "percent" to entry.progressPercent.toString()), fontSize = 12.sp, color = Color(0x99CBD5E1))
                }
            }

            // Progress bar
            Column(horizontalAlignment = Alignment.End) {
                Text("${entry.progressPercent}%", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC))
                LinearProgressIndicator(
                    progress = { entry.progressPercent.coerceIn(0, 100) / 100f },
                    modifier = Modifier.width(60.dp).height(6.dp),
                    color = when {
                        entry.progressPercent >= 100 -> EmeraldGreen
                        entry.progressPercent >= 70 -> HeatmapNearGoal
                        entry.progressPercent >= 40 -> AmberOrange
                        else -> Color.White.copy(alpha = 0.3f)
                    },
                    trackColor = Color.White.copy(alpha = 0.1f),
                )
            }
        }
    }
}
