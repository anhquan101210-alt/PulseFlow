package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.pulseflow.data.AccentPalettePreference
import com.example.pulseflow.data.AppearancePreferences
import com.example.pulseflow.data.DisplayDensityPreference
import com.example.pulseflow.data.ThemeModePreference

@androidx.compose.runtime.Immutable
data class PulseDensityMetrics(
  val isCompact: Boolean,
  val screenHorizontalPadding: Dp,
  val screenVerticalPadding: Dp,
  val sectionSpacing: Dp,
  val cardPadding: Dp,
  val cardInnerSpacing: Dp,
  val chartHeight: Dp,
  val chipGap: Dp,
) {
  companion object {
    val Comfortable =
      PulseDensityMetrics(
        isCompact = false,
        screenHorizontalPadding = 20.dp,
        screenVerticalPadding = 16.dp,
        sectionSpacing = 16.dp,
        cardPadding = 20.dp,
        cardInnerSpacing = 12.dp,
        chartHeight = 210.dp,
        chipGap = 8.dp,
      )

    val Compact =
      PulseDensityMetrics(
        isCompact = true,
        screenHorizontalPadding = 16.dp,
        screenVerticalPadding = 12.dp,
        sectionSpacing = 10.dp,
        cardPadding = 14.dp,
        cardInnerSpacing = 8.dp,
        chartHeight = 188.dp,
        chipGap = 6.dp,
      )

    fun forPreference(density: DisplayDensityPreference): PulseDensityMetrics =
      when (density) {
        DisplayDensityPreference.COMFORTABLE -> Comfortable
        DisplayDensityPreference.COMPACT -> Compact
      }
  }
}

val LocalPulseFlowDisplayDensity = staticCompositionLocalOf { DisplayDensityPreference.COMFORTABLE }
val LocalPulseFlowDensityMetrics = staticCompositionLocalOf { PulseDensityMetrics.Comfortable }
val LocalPulseFlowReduceMotion = staticCompositionLocalOf { false }

internal val PulseDarkColorScheme =
  darkColorScheme(
    primary = PulsePurpleDark,
    onPrimary = PulseDeepNavy,
    primaryContainer = PulseLavenderContainerDark,
    onPrimaryContainer = Color(0xFFF0E8FF),
    inversePrimary = PulsePurple,
    secondary = PulseSecondaryDark,
    onSecondary = PulseOnSecondaryDark,
    secondaryContainer = PulseSecondaryContainerDark,
    onSecondaryContainer = PulseOnSecondaryContainerDark,
    tertiary = PulseCoralAccentDark,
    onTertiary = PulseCoralOnDark,
    tertiaryContainer = PulseCoralContainerDark,
    onTertiaryContainer = PulseCoralOnContainerDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = PulsePurpleDark,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    error = PulseErrorDark,
    onError = PulseOnErrorDark,
    errorContainer = PulseErrorContainerDark,
    onErrorContainer = PulseOnErrorContainerDark,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    scrim = DarkScrim,
  )

internal val PulseLightColorScheme =
  lightColorScheme(
    primary = PulsePurple,
    onPrimary = Color.White,
    primaryContainer = PulseLavenderContainer,
    onPrimaryContainer = PulseDeepNavy,
    inversePrimary = PulsePurpleDark,
    secondary = PulseSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = PulseSecondaryContainerLight,
    onSecondaryContainer = PulseOnSecondaryContainerLight,
    tertiary = PulseCoralAccent,
    onTertiary = Color.White,
    tertiaryContainer = PulseCoralContainerLight,
    onTertiaryContainer = PulseCoralOnContainerLight,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceTint = PulsePurple,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    error = PulseErrorLight,
    onError = Color.White,
    errorContainer = PulseErrorContainerLight,
    onErrorContainer = PulseOnErrorContainerLight,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    scrim = LightScrim,
  )

internal val CalmTealLightColorScheme =
  lightColorScheme(
    primary = CalmTealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = CalmTealPrimaryContainerLight,
    onPrimaryContainer = CalmTealOnPrimaryContainerLight,
    inversePrimary = CalmTealPrimaryDark,
    secondary = CalmTealSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = CalmTealSecondaryContainerLight,
    onSecondaryContainer = CalmTealOnSecondaryContainerLight,
    tertiary = CalmTealTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = CalmTealTertiaryContainerLight,
    onTertiaryContainer = CalmTealOnTertiaryContainerLight,
    background = CalmTealLightBackground,
    onBackground = CalmTealLightOnSurface,
    surface = CalmTealLightBackground,
    onSurface = CalmTealLightOnSurface,
    surfaceVariant = CalmTealLightSurfaceVariant,
    onSurfaceVariant = CalmTealLightOnSurfaceVariant,
    surfaceTint = CalmTealPrimaryLight,
    inverseSurface = CalmTealLightInverseSurface,
    inverseOnSurface = CalmTealLightInverseOnSurface,
    error = PulseErrorLight,
    onError = Color.White,
    errorContainer = PulseErrorContainerLight,
    onErrorContainer = PulseOnErrorContainerLight,
    surfaceDim = CalmTealLightSurfaceDim,
    surfaceBright = CalmTealLightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = CalmTealLightSurfaceContainerLow,
    surfaceContainer = CalmTealLightSurfaceContainer,
    surfaceContainerHigh = CalmTealLightSurfaceContainerHigh,
    surfaceContainerHighest = CalmTealLightSurfaceContainerHighest,
    outline = CalmTealLightOutline,
    outlineVariant = CalmTealLightOutlineVariant,
    scrim = LightScrim,
  )

internal val CalmTealDarkColorScheme =
  darkColorScheme(
    primary = CalmTealPrimaryDark,
    onPrimary = CalmTealOnPrimaryDark,
    primaryContainer = CalmTealPrimaryContainerDark,
    onPrimaryContainer = CalmTealOnPrimaryContainerDark,
    inversePrimary = CalmTealPrimaryLight,
    secondary = CalmTealSecondaryDark,
    onSecondary = CalmTealOnSecondaryDark,
    secondaryContainer = CalmTealSecondaryContainerDark,
    onSecondaryContainer = CalmTealOnSecondaryContainerDark,
    tertiary = CalmTealTertiaryDark,
    onTertiary = CalmTealOnTertiaryDark,
    tertiaryContainer = CalmTealTertiaryContainerDark,
    onTertiaryContainer = CalmTealOnTertiaryContainerDark,
    background = CalmTealDarkBackground,
    onBackground = CalmTealDarkOnSurface,
    surface = CalmTealDarkBackground,
    onSurface = CalmTealDarkOnSurface,
    surfaceVariant = CalmTealDarkSurfaceVariant,
    onSurfaceVariant = CalmTealDarkOnSurfaceVariant,
    surfaceTint = CalmTealPrimaryDark,
    inverseSurface = CalmTealDarkInverseSurface,
    inverseOnSurface = CalmTealDarkInverseOnSurface,
    error = PulseErrorDark,
    onError = PulseOnErrorDark,
    errorContainer = PulseErrorContainerDark,
    onErrorContainer = PulseOnErrorContainerDark,
    surfaceDim = CalmTealDarkBackground,
    surfaceBright = CalmTealDarkSurfaceBright,
    surfaceContainerLowest = CalmTealDarkSurfaceContainerLowest,
    surfaceContainerLow = CalmTealDarkSurfaceContainerLow,
    surfaceContainer = CalmTealDarkSurfaceContainer,
    surfaceContainerHigh = CalmTealDarkSurfaceContainerHigh,
    surfaceContainerHighest = CalmTealDarkSurfaceContainerHighest,
    outline = CalmTealDarkOutline,
    outlineVariant = CalmTealDarkOutlineVariant,
    scrim = DarkScrim,
  )

internal val WarmAmberLightColorScheme =
  lightColorScheme(
    primary = WarmAmberPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = WarmAmberPrimaryContainerLight,
    onPrimaryContainer = WarmAmberOnPrimaryContainerLight,
    inversePrimary = WarmAmberPrimaryDark,
    secondary = WarmAmberSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = WarmAmberSecondaryContainerLight,
    onSecondaryContainer = WarmAmberOnSecondaryContainerLight,
    tertiary = WarmAmberTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = WarmAmberTertiaryContainerLight,
    onTertiaryContainer = WarmAmberOnTertiaryContainerLight,
    background = WarmAmberLightBackground,
    onBackground = WarmAmberLightOnSurface,
    surface = WarmAmberLightBackground,
    onSurface = WarmAmberLightOnSurface,
    surfaceVariant = WarmAmberLightSurfaceVariant,
    onSurfaceVariant = WarmAmberLightOnSurfaceVariant,
    surfaceTint = WarmAmberPrimaryLight,
    inverseSurface = WarmAmberLightInverseSurface,
    inverseOnSurface = WarmAmberLightInverseOnSurface,
    error = PulseErrorLight,
    onError = Color.White,
    errorContainer = PulseErrorContainerLight,
    onErrorContainer = PulseOnErrorContainerLight,
    surfaceDim = WarmAmberLightSurfaceDim,
    surfaceBright = WarmAmberLightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = WarmAmberLightSurfaceContainerLow,
    surfaceContainer = WarmAmberLightSurfaceContainer,
    surfaceContainerHigh = WarmAmberLightSurfaceContainerHigh,
    surfaceContainerHighest = WarmAmberLightSurfaceContainerHighest,
    outline = WarmAmberLightOutline,
    outlineVariant = WarmAmberLightOutlineVariant,
    scrim = LightScrim,
  )

internal val WarmAmberDarkColorScheme =
  darkColorScheme(
    primary = WarmAmberPrimaryDark,
    onPrimary = WarmAmberOnPrimaryDark,
    primaryContainer = WarmAmberPrimaryContainerDark,
    onPrimaryContainer = WarmAmberOnPrimaryContainerDark,
    inversePrimary = WarmAmberPrimaryLight,
    secondary = WarmAmberSecondaryDark,
    onSecondary = WarmAmberOnSecondaryDark,
    secondaryContainer = WarmAmberSecondaryContainerDark,
    onSecondaryContainer = WarmAmberOnSecondaryContainerDark,
    tertiary = WarmAmberTertiaryDark,
    onTertiary = WarmAmberOnTertiaryDark,
    tertiaryContainer = WarmAmberTertiaryContainerDark,
    onTertiaryContainer = WarmAmberOnTertiaryContainerDark,
    background = WarmAmberDarkBackground,
    onBackground = WarmAmberDarkOnSurface,
    surface = WarmAmberDarkBackground,
    onSurface = WarmAmberDarkOnSurface,
    surfaceVariant = WarmAmberDarkSurfaceVariant,
    onSurfaceVariant = WarmAmberDarkOnSurfaceVariant,
    surfaceTint = WarmAmberPrimaryDark,
    inverseSurface = WarmAmberDarkInverseSurface,
    inverseOnSurface = WarmAmberDarkInverseOnSurface,
    error = PulseErrorDark,
    onError = PulseOnErrorDark,
    errorContainer = PulseErrorContainerDark,
    onErrorContainer = PulseOnErrorContainerDark,
    surfaceDim = WarmAmberDarkBackground,
    surfaceBright = WarmAmberDarkSurfaceBright,
    surfaceContainerLowest = WarmAmberDarkSurfaceContainerLowest,
    surfaceContainerLow = WarmAmberDarkSurfaceContainerLow,
    surfaceContainer = WarmAmberDarkSurfaceContainer,
    surfaceContainerHigh = WarmAmberDarkSurfaceContainerHigh,
    surfaceContainerHighest = WarmAmberDarkSurfaceContainerHighest,
    outline = WarmAmberDarkOutline,
    outlineVariant = WarmAmberDarkOutlineVariant,
    scrim = DarkScrim,
  )

@Composable
fun PulseFlowTheme(
  appearance: AppearancePreferences = AppearancePreferences(),
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val systemDark = isSystemInDarkTheme()
  val darkTheme =
    when (appearance.themeMode) {
      ThemeModePreference.SYSTEM -> systemDark
      ThemeModePreference.LIGHT -> false
      ThemeModePreference.DARK -> true
    }

  val colorScheme: ColorScheme =
    remember(appearance.accentPalette, darkTheme, context) {
      when (appearance.accentPalette) {
        AccentPalettePreference.EXPRESSIVE_PURPLE ->
          if (darkTheme) PulseDarkColorScheme else PulseLightColorScheme
        AccentPalettePreference.DYNAMIC ->
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
          } else {
            if (darkTheme) PulseDarkColorScheme else PulseLightColorScheme
          }
        AccentPalettePreference.CALM_TEAL ->
          if (darkTheme) CalmTealDarkColorScheme else CalmTealLightColorScheme
        AccentPalettePreference.WARM_AMBER ->
          if (darkTheme) WarmAmberDarkColorScheme else WarmAmberLightColorScheme
      }
    }

  val semanticColors =
    remember(colorScheme.primary, darkTheme) {
      val baseSemantic = if (darkTheme) DarkEnergySemanticColors else LightEnergySemanticColors
      baseSemantic.harmonizedWith(primaryTint = colorScheme.primary, darkTheme = darkTheme)
    }

  val densityMetrics =
    remember(appearance.displayDensity) {
      PulseDensityMetrics.forPreference(appearance.displayDensity)
    }

  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !darkTheme
      controller.isAppearanceLightNavigationBars = !darkTheme
    }
  }

  CompositionLocalProvider(
    LocalPulseFlowSemanticColors provides semanticColors,
    LocalPulseFlowDisplayDensity provides appearance.displayDensity,
    LocalPulseFlowDensityMetrics provides densityMetrics,
    LocalPulseFlowReduceMotion provides appearance.reduceMotion,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = PulseExpressiveTypography,
      shapes = PulseExpressiveShapes,
      content = content,
    )
  }
}
