package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
  primary = LabTealBright,
  onPrimary = Color(0xFF042F2E),
  primaryContainer = LabTealContainerDark,
  onPrimaryContainer = Color(0xFF99F6E4),
  secondary = LabAmberBright,
  onSecondary = Color(0xFF451A03),
  secondaryContainer = LabAmberContainerDark,
  onSecondaryContainer = Color(0xFFFDE68A),
  tertiary = LabSkyBright,
  onTertiary = Color(0xFF082F49),
  error = LabCoralBright,
  onError = Color(0xFF450A0A),
  errorContainer = LabCoralContainerDark,
  onErrorContainer = Color(0xFFFECACA),
  background = DarkBg,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
)

private val LightColorScheme = lightColorScheme(
  primary = LabTeal,
  onPrimary = Color.White,
  primaryContainer = LabTealContainerLight,
  onPrimaryContainer = Color(0xFF134E4A),
  secondary = LabAmber,
  onSecondary = Color.White,
  secondaryContainer = LabAmberContainerLight,
  onSecondaryContainer = Color(0xFF78350F),
  tertiary = LabSky,
  onTertiary = Color.White,
  error = LabCoral,
  onError = Color.White,
  errorContainer = LabCoralContainerLight,
  onErrorContainer = Color(0xFF7F1D1D),
  background = LightBg,
  onBackground = LightOnSurface,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  outline = LightOutline,
)

@Composable
fun PulseMlTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    content = content,
  )
}
