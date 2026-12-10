package com.example.pulseflow.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import androidx.glance.unit.ColorProvider
import com.example.pulseflow.data.AccentPalettePreference
import com.example.pulseflow.data.AppearancePreferences
import com.example.pulseflow.data.ThemeModePreference
import com.example.ui.theme.CalmTealDarkColorScheme
import com.example.ui.theme.CalmTealLightColorScheme
import com.example.ui.theme.DarkEnergySemanticColors
import com.example.ui.theme.LightEnergySemanticColors
import com.example.ui.theme.PulseDarkColorScheme
import com.example.ui.theme.PulseFlowSemanticColors
import com.example.ui.theme.PulseLightColorScheme
import com.example.ui.theme.WarmAmberDarkColorScheme
import com.example.ui.theme.WarmAmberLightColorScheme
import com.pulseflow.core.model.EnergyBand

internal data class WidgetSemanticVisuals(
  val semanticColors: PulseFlowSemanticColors,
  val bandColorProvider: ColorProvider,
  val bandContainerProvider: ColorProvider,
  val onBandContainerProvider: ColorProvider,
  val accentCheckInContainer: ColorProvider,
  val accentCheckInContent: ColorProvider,
)

@Composable
internal fun PulseFlowGlanceTheme(
  context: Context,
  appearance: AppearancePreferences,
  content: @Composable () -> Unit,
) {
  if (
    appearance.accentPalette == AccentPalettePreference.DYNAMIC &&
    appearance.themeMode == ThemeModePreference.SYSTEM &&
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  ) {
    GlanceTheme(content = content)
    return
  }

  val (lightScheme, darkScheme) =
    when (appearance.accentPalette) {
      AccentPalettePreference.EXPRESSIVE_PURPLE ->
        PulseLightColorScheme to PulseDarkColorScheme
      AccentPalettePreference.CALM_TEAL ->
        CalmTealLightColorScheme to CalmTealDarkColorScheme
      AccentPalettePreference.WARM_AMBER ->
        WarmAmberLightColorScheme to WarmAmberDarkColorScheme
      AccentPalettePreference.DYNAMIC ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          dynamicLightColorScheme(context) to dynamicDarkColorScheme(context)
        } else {
          PulseLightColorScheme to PulseDarkColorScheme
        }
    }

  val providers =
    when (appearance.themeMode) {
      ThemeModePreference.LIGHT -> ColorProviders(light = lightScheme, dark = lightScheme)
      ThemeModePreference.DARK -> ColorProviders(light = darkScheme, dark = darkScheme)
      ThemeModePreference.SYSTEM -> ColorProviders(light = lightScheme, dark = darkScheme)
    }

  GlanceTheme(colors = providers, content = content)
}

internal fun resolveWidgetDarkTheme(
  context: Context,
  appearance: AppearancePreferences,
): Boolean =
  when (appearance.themeMode) {
    ThemeModePreference.DARK -> true
    ThemeModePreference.LIGHT -> false
    ThemeModePreference.SYSTEM ->
      (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
  }

internal fun resolveWidgetSchemeForBitmap(
  context: Context,
  appearance: AppearancePreferences,
): ColorScheme {
  val isDark = resolveWidgetDarkTheme(context, appearance)
  return when (appearance.accentPalette) {
    AccentPalettePreference.EXPRESSIVE_PURPLE ->
      if (isDark) PulseDarkColorScheme else PulseLightColorScheme
    AccentPalettePreference.CALM_TEAL ->
      if (isDark) CalmTealDarkColorScheme else CalmTealLightColorScheme
    AccentPalettePreference.WARM_AMBER ->
      if (isDark) WarmAmberDarkColorScheme else WarmAmberLightColorScheme
    AccentPalettePreference.DYNAMIC ->
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      } else {
        if (isDark) PulseDarkColorScheme else PulseLightColorScheme
      }
  }
}

internal fun resolveWidgetSemanticVisuals(
  context: Context,
  appearance: AppearancePreferences,
  band: EnergyBand,
): WidgetSemanticVisuals {
  val lightScheme =
    when (appearance.accentPalette) {
      AccentPalettePreference.EXPRESSIVE_PURPLE -> PulseLightColorScheme
      AccentPalettePreference.CALM_TEAL -> CalmTealLightColorScheme
      AccentPalettePreference.WARM_AMBER -> WarmAmberLightColorScheme
      AccentPalettePreference.DYNAMIC ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicLightColorScheme(context)
        else PulseLightColorScheme
    }
  val darkScheme =
    when (appearance.accentPalette) {
      AccentPalettePreference.EXPRESSIVE_PURPLE -> PulseDarkColorScheme
      AccentPalettePreference.CALM_TEAL -> CalmTealDarkColorScheme
      AccentPalettePreference.WARM_AMBER -> WarmAmberDarkColorScheme
      AccentPalettePreference.DYNAMIC ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicDarkColorScheme(context)
        else PulseDarkColorScheme
    }

  val lightSem = LightEnergySemanticColors.harmonizedWith(lightScheme.primary, darkTheme = false)
  val darkSem = DarkEnergySemanticColors.harmonizedWith(darkScheme.primary, darkTheme = true)

  val (lightBand, lightContainer, lightOnContainer) = bandTriple(lightSem, band)
  val (darkBand, darkContainer, darkOnContainer) = bandTriple(darkSem, band)

  fun pickProvider(day: Color, night: Color): ColorProvider =
    when (appearance.themeMode) {
      ThemeModePreference.LIGHT -> ColorProvider(day)
      ThemeModePreference.DARK -> ColorProvider(night)
      ThemeModePreference.SYSTEM ->
        androidx.glance.color.ColorProvider(day = day, night = night)
    }

  val isDarkNow = resolveWidgetDarkTheme(context, appearance)
  val activeSem = if (isDarkNow) darkSem else lightSem

  return WidgetSemanticVisuals(
    semanticColors = activeSem,
    bandColorProvider = pickProvider(lightBand, darkBand),
    bandContainerProvider = pickProvider(lightContainer, darkContainer),
    onBandContainerProvider = pickProvider(lightOnContainer, darkOnContainer),
    accentCheckInContainer = pickProvider(lightScheme.secondaryContainer, darkScheme.secondaryContainer),
    accentCheckInContent = pickProvider(lightScheme.onSecondaryContainer, darkScheme.onSecondaryContainer),
  )
}

private fun bandTriple(
  semantic: PulseFlowSemanticColors,
  band: EnergyBand,
): Triple<Color, Color, Color> =
  when (band) {
    EnergyBand.PEAK -> Triple(semantic.peak, semantic.peakContainer, semantic.onPeakContainer)
    EnergyBand.STABLE -> Triple(semantic.stable, semantic.stableContainer, semantic.onStableContainer)
    EnergyBand.LOW -> Triple(semantic.low, semantic.lowContainer, semantic.onLowContainer)
  }
