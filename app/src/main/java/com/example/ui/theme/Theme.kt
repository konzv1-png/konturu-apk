package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val KuramanimeDarkScheme =
  darkColorScheme(
    primary = KuramaGreen,
    onPrimary = DarkBackground,
    primaryContainer = KuramaGreenContainer,
    onPrimaryContainer = KuramaGreenBright,
    secondary = KuramaGold,
    onSecondary = DarkBackground,
    secondaryContainer = KuramaGoldContainer,
    onSecondaryContainer = KuramaGold,
    tertiary = KuramaEnhanceViolet,
    onTertiary = TextPrimary,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = BorderSubtle,
    error = KuramaRedBadge,
    onError = TextPrimary,
  )

@Composable
fun KuramanimeTheme(content: @Composable () -> Unit) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = false
          isAppearanceLightNavigationBars = false
        }
      }
    }
  }

  MaterialTheme(
    colorScheme = KuramanimeDarkScheme,
    typography = KuramanimeTypography,
    content = content,
  )
}
