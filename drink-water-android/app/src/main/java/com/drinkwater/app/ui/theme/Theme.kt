package com.drinkwater.app.ui.theme

import androidx.compose.material3.*
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val WaterBlue = Color(0xFF38BDF8)
val WaterBlueDark = Color(0xFF0EA5E9)
val EmeraldGreen = Color(0xFF34D399)
val RoseRed = Color(0xFFFB7185)
val AmberOrange = Color(0xFFFBBF24)
val SlateDark = Color(0xFF08101B)
val SlateCard = Color(0xFF0F1A2E)
val SlateSurface = Color(0xCC070D18)
val WhiteTransparent = Color(0x14FFFFFF)

private val DarkColorScheme = darkColorScheme(
    primary = WaterBlue,
    secondary = EmeraldGreen,
    tertiary = RoseRed,
    background = SlateDark,
    surface = SlateCard,
    surfaceVariant = SlateSurface,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = Color(0xFFF8F5EE),
    onSurface = Color(0xFFF8F5EE),
)

@Composable
fun DrinkWaterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = androidx.compose.material3.Typography(),
        content = content
    )
}
