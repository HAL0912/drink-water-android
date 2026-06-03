package com.drinkwater.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drinkwater.app.i18n.I18n
import com.drinkwater.app.ui.history.HistoryScreen
import com.drinkwater.app.ui.leaderboard.LeaderboardScreen
import com.drinkwater.app.ui.settings.SettingsScreen
import com.drinkwater.app.ui.theme.DrinkWaterTheme
import com.drinkwater.app.ui.today.TodayScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DrinkWaterTheme {
                MainApp()
            }
        }
    }
}

enum class Tab(val icon: ImageVector, val outlinedIcon: ImageVector) {
    Today(Icons.Filled.WaterDrop, Icons.Outlined.WaterDrop),
    History(Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    Leaderboard(Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    Settings(Icons.Filled.Settings, Icons.Outlined.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp() {
    var selectedTab by remember { mutableStateOf(Tab.Today) }
    val tabLabels = remember {
        mapOf(
            Tab.Today to I18n.get("tabs.today"),
            Tab.History to I18n.get("tabs.history"),
            Tab.Leaderboard to I18n.get("tabs.leaderboard"),
            Tab.Settings to I18n.get("tabs.settings")
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xDD070D18),
                contentColor = Color(0xFFF8FAFC),
                tonalElevation = 0.dp,
                modifier = Modifier.height(72.dp)
            ) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == tab) tab.icon else tab.outlinedIcon,
                                contentDescription = tabLabels[tab]
                            )
                        },
                        label = {
                            Text(
                                tabLabels[tab] ?: "",
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == tab) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF38BDF8),
                            selectedTextColor = Color(0xFF38BDF8),
                            unselectedIconColor = Color(0x88CBD5E1),
                            unselectedTextColor = Color(0x88CBD5E1),
                            indicatorColor = Color(0x1838BDF8)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF08101B),
                            Color(0xFF0F1A2E),
                            Color(0xFF08101B)
                        )
                    )
                )
        ) {
            when (selectedTab) {
                Tab.Today -> TodayScreen()
                Tab.History -> HistoryScreen()
                Tab.Leaderboard -> LeaderboardScreen()
                Tab.Settings -> SettingsScreen()
            }
        }
    }
}
