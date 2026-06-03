package com.drinkwater.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.drinkwater.app.i18n.I18n
import com.drinkwater.app.i18n.Locale as AppLocale
import com.drinkwater.app.ui.theme.WaterBlue

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel()) {
    val draft by viewModel.draft.collectAsState()
    val saving by viewModel.saving.collectAsState()
    val meta by viewModel.reminderMeta.collectAsState()
    val drinksPerDay = meta.first
    val interval = meta.second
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(I18n.get("settings.title"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC))
                Text(I18n.get("settings.description"), fontSize = 13.sp, color = Color(0x99CBD5E1))

                Spacer(modifier = Modifier.height(16.dp))

                // Daily target
                SettingSlider(
                    label = I18n.get("settings.dailyTarget"),
                    value = draft.dailyTargetMl,
                    onValueChange = { v -> viewModel.updateDraft { it.copy(dailyTargetMl = v) } },
                    valueRange = 500f..4000f,
                    steps = 69,
                    formatValue = { "${I18n.formatMl(it)}" }
                )

                // Cup size
                SettingSlider(
                    label = I18n.get("settings.cupSize"),
                    value = draft.cupSizeMl,
                    onValueChange = { v -> viewModel.updateDraft { it.copy(cupSizeMl = v) } },
                    valueRange = 50f..1000f,
                    steps = 18,
                    formatValue = { "${it} ml" }
                )

                // Cup step
                SettingSlider(
                    label = I18n.get("settings.cupStep"),
                    value = draft.cupStepMl,
                    onValueChange = { v -> viewModel.updateDraft { it.copy(cupStepMl = v) } },
                    valueRange = 10f..200f,
                    steps = 18,
                    formatValue = { "${it} ml" }
                )

                // Reminder interval (read-only display)
                Text(
                    I18n.get("settings.intervalHelp", "drinks" to drinksPerDay, "minutes" to interval),
                    fontSize = 13.sp, color = Color(0x99CBD5E1),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Text(
                    "${I18n.get("settings.interval")}: ${interval} min",
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = WaterBlue
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Active hours
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(I18n.get("settings.startHour"), fontSize = 14.sp, color = Color(0xFFE2E8F0))
                        SettingNumberPicker(
                            value = draft.activeStartHour,
                            onValueChange = { v -> viewModel.updateDraft { it.copy(activeStartHour = v.coerceIn(0, 22)) } },
                            range = 0..22
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(I18n.get("settings.endHour"), fontSize = 14.sp, color = Color(0xFFE2E8F0))
                        SettingNumberPicker(
                            value = draft.activeEndHour,
                            onValueChange = { v -> viewModel.updateDraft { it.copy(activeEndHour = v.coerceIn(draft.activeStartHour + 1, 23)) } },
                            range = 1..23
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Language
                Text(I18n.get("settings.language"), fontSize = 14.sp, color = Color(0xFFE2E8F0))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = draft.locale == "zh-CN",
                        onClick = { viewModel.updateDraft { it.copy(locale = "zh-CN") } },
                        label = { Text(I18n.get("settings.languageZhCn")) }
                    )
                    FilterChip(
                        selected = draft.locale == "en-US",
                        onClick = { viewModel.updateDraft { it.copy(locale = "en-US") } },
                        label = { Text(I18n.get("settings.languageEnUs")) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Notifications
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(I18n.get("settings.notifications"), modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
                    Switch(
                        checked = draft.notificationsEnabled,
                        onCheckedChange = { v -> viewModel.updateDraft { it.copy(notificationsEnabled = v) } }
                    )
                }
            }
        }

        // Version
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(I18n.get("settings.version", "version" to "1.0.0"), fontSize = 14.sp, color = Color(0x77CBD5E1))
            }
        }

        // Save
        Button(
            onClick = { viewModel.save() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            enabled = !saving,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF38BDF8),
                contentColor = Color(0xFF0F172A)
            )
        ) {
            Text(
                if (saving) I18n.get("settings.saving") else I18n.get("settings.save"),
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(80.dp))
    }
    } // Scaffold
}

@Composable
fun SettingSlider(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    formatValue: (Int) -> String
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 14.sp, color = Color(0xFFE2E8F0))
            Text(formatValue(value), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC))
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF38BDF8),
                activeTrackColor = Color(0xFF38BDF8),
                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
            )
        )
    }
}

@Composable
fun SettingNumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { if (value > range.first) onValueChange(value - 1) }) {
            Icon(Icons.Filled.Remove, "Decrease")
        }
        Text(
            "$value",
            fontSize = 18.sp, fontWeight = FontWeight.Bold,
            color = Color(0xFFF8FAFC),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        IconButton(onClick = { if (value < range.last) onValueChange(value + 1) }) {
            Icon(Icons.Filled.Add, "Increase")
        }
    }
}
