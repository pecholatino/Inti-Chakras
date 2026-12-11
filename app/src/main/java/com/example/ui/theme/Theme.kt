package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TutaKillaColorScheme =
  darkColorScheme(
    primary = MoonGold,
    onPrimary = NightIndigoBg,
    primaryContainer = SlateCardSurface,
    onPrimaryContainer = CreamText,
    secondary = HealingGreenDarkEnd,
    onSecondary = HealingGreenText,
    tertiary = RecordCoral,
    onTertiary = Color.White,
    background = NightIndigoBg,
    onBackground = CreamText,
    surface = SlateCardSurface,
    onSurface = CreamText,
    surfaceVariant = DeepNightCard,
    onSurfaceVariant = MutedLavender,
    outline = MoonAmber,
  )

@Composable
fun TutaKillaTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = TutaKillaColorScheme,
    typography = Typography,
    content = content,
  )
}
