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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.pulseflow.data.AccentPalettePreference
import com.example.pulseflow.data.AppearancePreferences
import com.example.pulseflow.data.DisplayDensityPreference
import com.example.pulseflow.data.SurfaceStylePreference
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

@androidx.compose.runtime.Immutable
data class PulseSurfaceTokens(
  val isLiquidGlass: Boolean,
  val useAmbientBackdrop: Boolean,
  val navBarBaseColor: Color,
  val navBarHighlightColor: Color,
  val navBarBorderTopColor: Color,
  val navPillContainerColor: Color,
  val sheetContainerColor: Color,
  val sheetRimTopColor: Color,
  val cardSurfaceColor: Color,
  val elevatedCardColor: Color,
  val fabContainerColor: Color,
  val fabRimTopColor: Color,
  val dialogContainerColor: Color,
  val backdropGlowPrimary: Color,
  val backdropGlowTertiary: Color,
  val specularRimHighlight: Color,
  val specularRimShadow: Color,
) {
  companion object {
    val DefaultLight: PulseSurfaceTokens by lazy {
      from(
        surfaceStyle = SurfaceStylePreference.DEFAULT,
        colorScheme = PulseLightColorScheme,
        darkTheme = false,
        reduceMotion = false,
      )
    }

    fun from(
      surfaceStyle: SurfaceStylePreference,
      colorScheme: ColorScheme,
      darkTheme: Boolean,
      reduceMotion: Boolean,
    ): PulseSurfaceTokens {
      if (surfaceStyle != SurfaceStylePreference.LIQUID_GLASS) {
        return PulseSurfaceTokens(
          isLiquidGlass = false,
          useAmbientBackdrop = false,
          navBarBaseColor = colorScheme.surfaceContainer,
          navBarHighlightColor = Color.Transparent,
          navBarBorderTopColor = Color.Transparent,
          navPillContainerColor = colorScheme.secondaryContainer,
          sheetContainerColor = colorScheme.surfaceContainerLow,
          sheetRimTopColor = Color.Transparent,
          cardSurfaceColor = colorScheme.surfaceContainerLow,
          elevatedCardColor = colorScheme.surfaceContainer,
          fabContainerColor = colorScheme.primary,
          fabRimTopColor = Color.Transparent,
          dialogContainerColor = colorScheme.surfaceContainerHigh,
          backdropGlowPrimary = Color.Transparent,
          backdropGlowTertiary = Color.Transparent,
          specularRimHighlight = Color.Transparent,
          specularRimShadow = Color.Transparent,
        )
      }

      return if (!darkTheme) {
        val frostAlpha = if (reduceMotion) 0.93f else 0.78f
        val navAlpha = if (reduceMotion) 0.94f else 0.80f
        PulseSurfaceTokens(
          isLiquidGlass = true,
          useAmbientBackdrop = !reduceMotion,
          navBarBaseColor =
            lerp(colorScheme.surfaceContainerLowest, colorScheme.primaryContainer, 0.14f)
              .copy(alpha = navAlpha),
          navBarHighlightColor = Color.White.copy(alpha = if (reduceMotion) 0.24f else 0.48f),
          navBarBorderTopColor = Color.White.copy(alpha = if (reduceMotion) 0.42f else 0.76f),
          navPillContainerColor =
            lerp(colorScheme.secondaryContainer, Color.White, 0.24f)
              .copy(alpha = if (reduceMotion) 0.92f else 0.76f),
          sheetContainerColor =
            lerp(colorScheme.surfaceContainerLowest, colorScheme.primaryContainer, 0.10f)
              .copy(alpha = if (reduceMotion) 0.95f else 0.89f),
          sheetRimTopColor = Color.White.copy(alpha = if (reduceMotion) 0.44f else 0.82f),
          cardSurfaceColor =
            lerp(colorScheme.surfaceContainerLow, colorScheme.primaryContainer, 0.10f)
              .copy(alpha = frostAlpha),
          elevatedCardColor =
            lerp(colorScheme.surfaceContainer, Color.White, 0.26f)
              .copy(alpha = if (reduceMotion) 0.92f else 0.74f),
          fabContainerColor =
            lerp(colorScheme.primary, colorScheme.primaryContainer, 0.16f)
              .copy(alpha = if (reduceMotion) 0.96f else 0.88f),
          fabRimTopColor = Color.White.copy(alpha = if (reduceMotion) 0.36f else 0.72f),
          dialogContainerColor =
            lerp(colorScheme.surfaceContainerLowest, colorScheme.primaryContainer, 0.12f)
              .copy(alpha = if (reduceMotion) 0.96f else 0.91f),
          backdropGlowPrimary = colorScheme.primary.copy(alpha = 0.11f),
          backdropGlowTertiary = colorScheme.tertiary.copy(alpha = 0.08f),
          specularRimHighlight = Color.White.copy(alpha = if (reduceMotion) 0.40f else 0.78f),
          specularRimShadow = colorScheme.outlineVariant.copy(alpha = if (reduceMotion) 0.42f else 0.34f),
        )
      } else {
        val frostAlpha = if (reduceMotion) 0.93f else 0.74f
        val navAlpha = if (reduceMotion) 0.94f else 0.78f
        PulseSurfaceTokens(
          isLiquidGlass = true,
          useAmbientBackdrop = !reduceMotion,
          navBarBaseColor =
            lerp(colorScheme.surfaceContainer, colorScheme.primaryContainer, 0.18f)
              .copy(alpha = navAlpha),
          navBarHighlightColor = colorScheme.primary.copy(alpha = if (reduceMotion) 0.06f else 0.14f),
          navBarBorderTopColor = Color.White.copy(alpha = if (reduceMotion) 0.14f else 0.24f),
          navPillContainerColor =
            lerp(colorScheme.secondaryContainer, colorScheme.primary, 0.20f)
              .copy(alpha = if (reduceMotion) 0.90f else 0.72f),
          sheetContainerColor =
            lerp(colorScheme.surfaceContainerLow, colorScheme.primaryContainer, 0.14f)
              .copy(alpha = if (reduceMotion) 0.96f else 0.89f),
          sheetRimTopColor = Color.White.copy(alpha = if (reduceMotion) 0.16f else 0.28f),
          cardSurfaceColor =
            lerp(colorScheme.surfaceContainerLow, colorScheme.primaryContainer, 0.16f)
              .copy(alpha = frostAlpha),
          elevatedCardColor =
            lerp(colorScheme.surfaceContainerHigh, colorScheme.primaryContainer, 0.18f)
              .copy(alpha = if (reduceMotion) 0.92f else 0.72f),
          fabContainerColor =
            lerp(colorScheme.primary, colorScheme.primaryContainer, 0.12f)
              .copy(alpha = if (reduceMotion) 0.96f else 0.86f),
          fabRimTopColor = Color.White.copy(alpha = if (reduceMotion) 0.20f else 0.42f),
          dialogContainerColor =
            lerp(colorScheme.surfaceContainerHigh, colorScheme.primaryContainer, 0.15f)
              .copy(alpha = if (reduceMotion) 0.96f else 0.91f),
          backdropGlowPrimary = colorScheme.primary.copy(alpha = 0.15f),
          backdropGlowTertiary = colorScheme.tertiary.copy(alpha = 0.11f),
          specularRimHighlight = Color.White.copy(alpha = if (reduceMotion) 0.16f else 0.28f),
          specularRimShadow = colorScheme.outlineVariant.copy(alpha = if (reduceMotion) 0.42f else 0.30f),
        )
      }
    }
  }
}

val LocalPulseFlowDisplayDensity = staticCompositionLocalOf { DisplayDensityPreference.COMFORTABLE }
val LocalPulseFlowDensityMetrics = staticCompositionLocalOf { PulseDensityMetrics.Comfortable }
val LocalPulseFlowSurfaceStyle = staticCompositionLocalOf { SurfaceStylePreference.DEFAULT }
val LocalPulseFlowSurfaceTokens = staticCompositionLocalOf { PulseSurfaceTokens.DefaultLight }
val LocalPulseFlowReduceMotion = staticCompositionLocalOf { false }

private val PulseDarkColorScheme =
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

private val PulseLightColorScheme =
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

private val CalmTealLightColorScheme =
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

private val CalmTealDarkColorScheme =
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

private val WarmAmberLightColorScheme =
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

private val WarmAmberDarkColorScheme =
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

  val surfaceTokens =
    remember(appearance.surfaceStyle, colorScheme, darkTheme, appearance.reduceMotion) {
      PulseSurfaceTokens.from(
        surfaceStyle = appearance.surfaceStyle,
        colorScheme = colorScheme,
        darkTheme = darkTheme,
        reduceMotion = appearance.reduceMotion,
      )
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
    LocalPulseFlowSurfaceStyle provides appearance.surfaceStyle,
    LocalPulseFlowSurfaceTokens provides surfaceTokens,
    LocalPulseFlowReduceMotion provides appearance.reduceMotion,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = PulseFlowTypography,
      shapes = PulseFlowShapes,
      content = content,
    )
  }
}
