package com.drinkwater.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.drinkwater.app.i18n.I18n
import com.drinkwater.app.ui.theme.*

@Composable
fun TodayScreen(viewModel: TodayViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsState()
    val status by viewModel.status.collectAsState()
    val quickAmount by viewModel.quickAmount.collectAsState()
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
        // ── Progress Card ──
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            I18n.get("today.title"),
                            fontSize = 28.sp, fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "${I18n.get("today.nextReminder")} ",
                            fontSize = 12.sp, color = Color(0x99CBD5E1)
                        )
                        Text(
                            I18n.formatTime(status?.nextReminderAt),
                            fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF8FAFC)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(I18n.get("today.progress"), fontSize = 12.sp, color = Color(0x99CBD5E1))
                            Text(
                                "${status?.let { ((it.actualIntakeMl.toFloat() / it.targetMl.coerceAtLeast(1)) * 100).toInt().coerceIn(0, 100) } ?: 0}%",
                                fontSize = 32.sp, fontWeight = FontWeight.Bold,
                                color = Color(0xFFF8FAFC)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Progress bars
                if (status != null) {
                    val s = status!!
                    val expectedW = (s.expectedMl.toFloat() / s.targetMl.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val actualW = (s.actualIntakeMl.toFloat() / s.targetMl.coerceAtLeast(1)).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                    ) {
                        // Expected bar
                        if (expectedW > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(expectedW)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0x5938BDF8), Color(0x593EA5E9))
                                        )
                                    )
                            )
                        }
                        // Debt bar
                        if (expectedW > actualW) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(expectedW - actualW)
                                    .padding(start = (actualW * 1000).toInt().dp / 1000)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFFB7185), Color(0xE6EF4444))
                                        )
                                    )
                            )
                        }
                        // Actual bar
                        if (actualW > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(actualW)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF34D399), Color(0xFF10B981))
                                        )
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Stats grid
                    val stats = listOf(
                        Triple(I18n.get("today.target", "amount" to I18n.formatMl(s.targetMl)), Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.25f)),
                        Triple(I18n.get("today.expected", "amount" to I18n.formatMl(s.expectedMl)), WaterBlue.copy(alpha = 0.8f), WaterBlue.copy(alpha = 0.1f)),
                        Triple(I18n.get("today.actual", "amount" to I18n.formatMl(s.actualIntakeMl)), EmeraldGreen, EmeraldGreen.copy(alpha = 0.1f)),
                        Triple(I18n.get("today.debt", "amount" to I18n.formatMl(s.debtMl)), RoseRed, RoseRed.copy(alpha = 0.1f)),
                        Triple(I18n.get("today.remaining", "amount" to I18n.formatMl(s.remainingMl)), Color(0xCCCBD5E1), Color.White.copy(alpha = 0.08f)),
                    )

                    repeat(2) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val start = row * 3
                            val end = minOf(start + if (row == 0) 3 else 2, stats.size)
                            for (i in start until end) {
                                val (label, dotColor, bgColor) = stats[i]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(bgColor)
                                        .padding(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(dotColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(label, fontSize = 12.sp, color = Color(0xFFF1F5F9))
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        // ── Quick Log Card ──
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC070D18)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(I18n.get("today.quickLog"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC))
                Text(I18n.get("today.quickLogHelp"), fontSize = 13.sp, color = Color(0x99CBD5E1))

                Spacer(modifier = Modifier.height(12.dp))

                // Amount selector
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Amount", fontSize = 12.sp, color = Color(0x99CBD5E1))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Current", fontSize = 11.sp, color = Color(0x88CBD5E1))
                                Text(
                                    "${quickAmount} ml",
                                    fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFF8FAFC)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val step = settings.cupStepMl.coerceAtLeast(10)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.setQuickAmount(quickAmount - step) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f))
                            ) { Text("-${step} ml", color = Color(0xFFF1F5F9)) }

                            OutlinedButton(
                                onClick = { viewModel.setQuickAmount(settings.cupSizeMl) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                border = ButtonDefaults.outlinedButtonBorder.copy(brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.1f))))
                            ) { Text(I18n.get("today.resetToCup"), color = Color(0xFFE2E8F0)) }

                            Button(
                                onClick = { viewModel.setQuickAmount(quickAmount + step) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f))
                            ) { Text("+${step} ml", color = Color(0xFFF1F5F9)) }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Log buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.logDrink(settings.cupSizeMl) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF38BDF8),
                            contentColor = Color(0xFF0F172A)
                        )
                    ) {
                        Column {
                            Text("Default", fontSize = 11.sp, color = Color(0x990F172A))
                            Text(I18n.get("today.logOneCup", "amount" to I18n.formatMl(settings.cupSizeMl)), fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Button(
                        onClick = { viewModel.logDrink(quickAmount) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.1f),
                            contentColor = Color(0xFFF8FAFC)
                        )
                    ) {
                        Column {
                            Text("Adjusted", fontSize = 11.sp, color = Color(0x88CBD5E1))
                            Text(I18n.get("today.logAmount", "amount" to I18n.formatMl(quickAmount)), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Undo button
                TextButton(
                    onClick = { viewModel.undoLastDrink() },
                    enabled = status?.canUndoLastDrink == true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RoseRed, disabledContentColor = RoseRed.copy(alpha = 0.4f))
                ) {
                    val undoAmount = status?.lastLoggedAmountMl
                    Text(
                        if (undoAmount != null) I18n.get("today.undoAmount", "amount" to I18n.formatMl(undoAmount))
                        else I18n.get("today.undoLastLog")
                    )
                }

                // Snooze button
                if (status?.pendingReminder == true) {
                    OutlinedButton(
                        onClick = { viewModel.snooze() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(I18n.get("today.snooze"))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(80.dp))
    }
    } // Scaffold
}
