package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// PulseFlow Expressive Lavender Brand Palette (paired with Deep Plum & Coral contrast)
val PulsePurple = Color(0xFF6B35D6)
val PulsePurpleDark = Color(0xFFD7C2FF)
val PulseLavender = Color(0xFF9673F5)
val PulseLavenderContainer = Color(0xFFE7DAFF)
val PulseLavenderContainerDark = Color(0xFF42277A)
val PulseDeepNavy = Color(0xFF22094A)

val PulseSecondaryLight = Color(0xFF5E4B8B)
val PulseSecondaryContainerLight = Color(0xFFEBE1FF)
val PulseOnSecondaryContainerLight = Color(0xFF211447)
val PulseSecondaryDark = Color(0xFFCDBEFF)
val PulseOnSecondaryDark = Color(0xFF25174E)
val PulseSecondaryContainerDark = Color(0xFF352A58)
val PulseOnSecondaryContainerDark = Color(0xFFECE2FF)

val PulseCoralAccent = Color(0xFFD94B57)
val PulseCoralAccentDark = Color(0xFFFFB3B8)
val PulseCoralOnDark = Color(0xFF5F111A)
val PulseCoralContainerLight = Color(0xFFFFE2DF)
val PulseCoralOnContainerLight = Color(0xFF69121B)
val PulseCoralContainerDark = Color(0xFF5A1D24)
val PulseCoralOnContainerDark = Color(0xFFFFDAD6)

val PulseErrorLight = Color(0xFFBA1A1A)
val PulseErrorContainerLight = Color(0xFFFFDAD6)
val PulseOnErrorContainerLight = Color(0xFF410002)
val PulseErrorDark = Color(0xFFFFB4AB)
val PulseOnErrorDark = Color(0xFF690005)
val PulseErrorContainerDark = Color(0xFF93000A)
val PulseOnErrorContainerDark = Color(0xFFFFDAD6)

// Layered Tonal Surfaces — Light (airy lavender wash with crisp floating cards)
val LightBackground = Color(0xFFF6F1FF)
val LightSurface = Color(0xFFF6F1FF)
val LightSurfaceDim = Color(0xFFE0D2FA)
val LightSurfaceBright = Color(0xFFFCF9FF)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFFCF9FF)
val LightSurfaceContainer = Color(0xFFF0E7FF)
val LightSurfaceContainerHigh = Color(0xFFE5D7FE)
val LightSurfaceContainerHighest = Color(0xFFD8C5FC)
val LightSurfaceVariant = Color(0xFFE9DDFC)
val LightOnSurface = Color(0xFF1B142E)
val LightOnSurfaceVariant = Color(0xFF534A6E)
val LightOutline = Color(0xFF7D729B)
val LightOutlineVariant = Color(0xFFCFC2E8)
val LightInverseSurface = Color(0xFF2E2547)
val LightInverseOnSurface = Color(0xFFF6F1FF)
val LightScrim = Color(0xFF140D26)

// Layered Tonal Surfaces — Dark (rich indigo-plum-lavender hierarchy with crisp readability)
val DarkBackground = Color(0xFF100C1E)
val DarkSurface = Color(0xFF100C1E)
val DarkSurfaceDim = Color(0xFF100C1E)
val DarkSurfaceBright = Color(0xFF332A54)
val DarkSurfaceContainerLowest = Color(0xFF0A0714)
val DarkSurfaceContainerLow = Color(0xFF18132C)
val DarkSurfaceContainer = Color(0xFF211B3A)
val DarkSurfaceContainerHigh = Color(0xFF2B234A)
val DarkSurfaceContainerHighest = Color(0xFF362D5B)
val DarkSurfaceVariant = Color(0xFF292147)
val DarkOnSurface = Color(0xFFF2ECFF)
val DarkOnSurfaceVariant = Color(0xFFC4B9DF)
val DarkOutline = Color(0xFF9489B3)
val DarkOutlineVariant = Color(0xFF433868)
val DarkInverseSurface = Color(0xFFEBE2FF)
val DarkInverseOnSurface = Color(0xFF1E1733)
val DarkScrim = Color(0xFF07040F)

// Calm Teal Palette — Light
val CalmTealPrimaryLight = Color(0xFF0E746C)
val CalmTealPrimaryContainerLight = Color(0xFFCBF2EC)
val CalmTealOnPrimaryContainerLight = Color(0xFF032E2A)
val CalmTealSecondaryLight = Color(0xFF3F6662)
val CalmTealSecondaryContainerLight = Color(0xFFD8EBE7)
val CalmTealOnSecondaryContainerLight = Color(0xFF132D2A)
val CalmTealTertiaryLight = Color(0xFF3E5F8A)
val CalmTealTertiaryContainerLight = Color(0xFFDCE9FF)
val CalmTealOnTertiaryContainerLight = Color(0xFF102847)
val CalmTealLightBackground = Color(0xFFF2FAF8)
val CalmTealLightSurfaceDim = Color(0xFFD4E7E2)
val CalmTealLightSurfaceBright = Color(0xFFF8FCFB)
val CalmTealLightSurfaceContainerLow = Color(0xFFF7FCFA)
val CalmTealLightSurfaceContainer = Color(0xFFE7F3F0)
val CalmTealLightSurfaceContainerHigh = Color(0xFFDBEBE7)
val CalmTealLightSurfaceContainerHighest = Color(0xFFCEE2DD)
val CalmTealLightSurfaceVariant = Color(0xFFDAEBE7)
val CalmTealLightOnSurface = Color(0xFF11201E)
val CalmTealLightOnSurfaceVariant = Color(0xFF425956)
val CalmTealLightOutline = Color(0xFF6B8480)
val CalmTealLightOutlineVariant = Color(0xFFBBD1CD)
val CalmTealLightInverseSurface = Color(0xFF233835)
val CalmTealLightInverseOnSurface = Color(0xFFF0FAF8)

// Calm Teal Palette — Dark
val CalmTealPrimaryDark = Color(0xFF7BE4D7)
val CalmTealOnPrimaryDark = Color(0xFF003732)
val CalmTealPrimaryContainerDark = Color(0xFF0A524B)
val CalmTealOnPrimaryContainerDark = Color(0xFFCFF7F1)
val CalmTealSecondaryDark = Color(0xFFA7CCC6)
val CalmTealOnSecondaryDark = Color(0xFF143531)
val CalmTealSecondaryContainerDark = Color(0xFF23423E)
val CalmTealOnSecondaryContainerDark = Color(0xFFD6EDE9)
val CalmTealTertiaryDark = Color(0xFFAAC7FF)
val CalmTealOnTertiaryDark = Color(0xFF0B2B52)
val CalmTealTertiaryContainerDark = Color(0xFF26446C)
val CalmTealOnTertiaryContainerDark = Color(0xFFDCE9FF)
val CalmTealDarkBackground = Color(0xFF0B1615)
val CalmTealDarkSurfaceBright = Color(0xFF2B4340)
val CalmTealDarkSurfaceContainerLowest = Color(0xFF060E0D)
val CalmTealDarkSurfaceContainerLow = Color(0xFF12211F)
val CalmTealDarkSurfaceContainer = Color(0xFF182A28)
val CalmTealDarkSurfaceContainerHigh = Color(0xFF213633)
val CalmTealDarkSurfaceContainerHighest = Color(0xFF2B4340)
val CalmTealDarkSurfaceVariant = Color(0xFF213633)
val CalmTealDarkOnSurface = Color(0xFFE6F4F2)
val CalmTealDarkOnSurfaceVariant = Color(0xFFAEC7C3)
val CalmTealDarkOutline = Color(0xFF7E9894)
val CalmTealDarkOutlineVariant = Color(0xFF334C49)
val CalmTealDarkInverseSurface = Color(0xFFDCF0EC)
val CalmTealDarkInverseOnSurface = Color(0xFF142422)

// Warm Amber Palette — Light
val WarmAmberPrimaryLight = Color(0xFFB35C00)
val WarmAmberPrimaryContainerLight = Color(0xFFFFE1C2)
val WarmAmberOnPrimaryContainerLight = Color(0xFF3B1B00)
val WarmAmberSecondaryLight = Color(0xFF7A593C)
val WarmAmberSecondaryContainerLight = Color(0xFFFBE6D2)
val WarmAmberOnSecondaryContainerLight = Color(0xFF2E1B0A)
val WarmAmberTertiaryLight = Color(0xFF9C4234)
val WarmAmberTertiaryContainerLight = Color(0xFFFFDFD8)
val WarmAmberOnTertiaryContainerLight = Color(0xFF3E110B)
val WarmAmberLightBackground = Color(0xFFFFF8F0)
val WarmAmberLightSurfaceDim = Color(0xFFF0DFCD)
val WarmAmberLightSurfaceBright = Color(0xFFFFFCF8)
val WarmAmberLightSurfaceContainerLow = Color(0xFFFFFBF7)
val WarmAmberLightSurfaceContainer = Color(0xFFFAEDE0)
val WarmAmberLightSurfaceContainerHigh = Color(0xFFF3E2D0)
val WarmAmberLightSurfaceContainerHighest = Color(0xFFEBD6C0)
val WarmAmberLightSurfaceVariant = Color(0xFFF5E5D5)
val WarmAmberLightOnSurface = Color(0xFF23180F)
val WarmAmberLightOnSurfaceVariant = Color(0xFF634E3D)
val WarmAmberLightOutline = Color(0xFF8C7460)
val WarmAmberLightOutlineVariant = Color(0xFFDCC8B6)
val WarmAmberLightInverseSurface = Color(0xFF38281B)
val WarmAmberLightInverseOnSurface = Color(0xFFFFF5EB)

// Warm Amber Palette — Dark
val WarmAmberPrimaryDark = Color(0xFFFFB870)
val WarmAmberOnPrimaryDark = Color(0xFF4B2400)
val WarmAmberPrimaryContainerDark = Color(0xFF6E3800)
val WarmAmberOnPrimaryContainerDark = Color(0xFFFFE5CA)
val WarmAmberSecondaryDark = Color(0xFFE4C1A1)
val WarmAmberOnSecondaryDark = Color(0xFF422C18)
val WarmAmberSecondaryContainerDark = Color(0xFF473220)
val WarmAmberOnSecondaryContainerDark = Color(0xFFFBE6D2)
val WarmAmberTertiaryDark = Color(0xFFFFB4A6)
val WarmAmberOnTertiaryDark = Color(0xFF56180E)
val WarmAmberTertiaryContainerDark = Color(0xFF63251B)
val WarmAmberOnTertiaryContainerDark = Color(0xFFFFDFD8)
val WarmAmberDarkBackground = Color(0xFF19120B)
val WarmAmberDarkSurfaceBright = Color(0xFF423325)
val WarmAmberDarkSurfaceContainerLowest = Color(0xFF100B06)
val WarmAmberDarkSurfaceContainerLow = Color(0xFF221910)
val WarmAmberDarkSurfaceContainer = Color(0xFF2B2016)
val WarmAmberDarkSurfaceContainerHigh = Color(0xFF36291D)
val WarmAmberDarkSurfaceContainerHighest = Color(0xFF423325)
val WarmAmberDarkSurfaceVariant = Color(0xFF36291D)
val WarmAmberDarkOnSurface = Color(0xFFFAEDE0)
val WarmAmberDarkOnSurfaceVariant = Color(0xFFD5BEAA)
val WarmAmberDarkOutline = Color(0xFFA08B78)
val WarmAmberDarkOutlineVariant = Color(0xFF524030)
val WarmAmberDarkInverseSurface = Color(0xFFF5E6D6)
val WarmAmberDarkInverseOnSurface = Color(0xFF291D12)

// Semantic Energy & Task Priority Colors (high WCAG contrast in Light & Dark, paired with icon + text)
@Immutable
data class PulseFlowSemanticColors(
  val peak: Color,
  val peakContainer: Color,
  val onPeakContainer: Color,
  val stable: Color,
  val stableContainer: Color,
  val onStableContainer: Color,
  val low: Color,
  val lowContainer: Color,
  val onLowContainer: Color,
  val priorityLow: Color,
  val priorityLowContainer: Color,
  val onPriorityLowContainer: Color,
  val priorityMedium: Color,
  val priorityMediumContainer: Color,
  val onPriorityMediumContainer: Color,
  val priorityHigh: Color,
  val priorityHighContainer: Color,
  val onPriorityHighContainer: Color,
  val priorityUrgent: Color,
  val priorityUrgentContainer: Color,
  val onPriorityUrgentContainer: Color,
) {
  fun harmonizedWith(primaryTint: Color, darkTheme: Boolean): PulseFlowSemanticColors {
    val accentRatio = if (darkTheme) 0.08f else 0.06f
    val containerRatio = if (darkTheme) 0.09f else 0.07f
    return copy(
      peak = lerp(peak, primaryTint, accentRatio),
      peakContainer = lerp(peakContainer, primaryTint, containerRatio),
      stable = lerp(stable, primaryTint, accentRatio),
      stableContainer = lerp(stableContainer, primaryTint, containerRatio),
      low = lerp(low, primaryTint, accentRatio),
      lowContainer = lerp(lowContainer, primaryTint, containerRatio),
      priorityLow = lerp(priorityLow, primaryTint, accentRatio),
      priorityLowContainer = lerp(priorityLowContainer, primaryTint, containerRatio),
      priorityMedium = lerp(priorityMedium, primaryTint, accentRatio),
      priorityMediumContainer = lerp(priorityMediumContainer, primaryTint, containerRatio),
      priorityHigh = lerp(priorityHigh, primaryTint, accentRatio),
      priorityHighContainer = lerp(priorityHighContainer, primaryTint, containerRatio),
      priorityUrgent = lerp(priorityUrgent, primaryTint, accentRatio),
      priorityUrgentContainer = lerp(priorityUrgentContainer, primaryTint, containerRatio),
    )
  }
}

val LightEnergySemanticColors =
  PulseFlowSemanticColors(
    peak = Color(0xFF127138),
    peakContainer = Color(0xFFD2F5DF),
    onPeakContainer = Color(0xFF063719),
    stable = Color(0xFF1B4BC4),
    stableContainer = Color(0xFFD8E6FF),
    onStableContainer = Color(0xFF0D256C),
    low = Color(0xFFB34E09),
    lowContainer = Color(0xFFFEEAC2),
    onLowContainer = Color(0xFF5B2302),
    priorityLow = Color(0xFF475569),
    priorityLowContainer = Color(0xFFE6EAF2),
    onPriorityLowContainer = Color(0xFF1E293B),
    priorityMedium = Color(0xFF1D4ED8),
    priorityMediumContainer = Color(0xFFDBEAFE),
    onPriorityMediumContainer = Color(0xFF172F75),
    priorityHigh = Color(0xFFB45309),
    priorityHighContainer = Color(0xFFFEF0C7),
    onPriorityHighContainer = Color(0xFF692D05),
    priorityUrgent = Color(0xFFBE123C),
    priorityUrgentContainer = Color(0xFFFFE4E8),
    onPriorityUrgentContainer = Color(0xFF7D0D2B),
  )

val DarkEnergySemanticColors =
  PulseFlowSemanticColors(
    peak = Color(0xFF4ADE80),
    peakContainer = Color(0xFF103B28),
    onPeakContainer = Color(0xFFDCFCE7),
    stable = Color(0xFF7CB8FF),
    stableContainer = Color(0xFF163161),
    onStableContainer = Color(0xFFE0EEFF),
    low = Color(0xFFFBBF24),
    lowContainer = Color(0xFF442C0C),
    onLowContainer = Color(0xFFFEF3C7),
    priorityLow = Color(0xFF94A3B8),
    priorityLowContainer = Color(0xFF212C40),
    onPriorityLowContainer = Color(0xFFE2E8F0),
    priorityMedium = Color(0xFF7CB8FF),
    priorityMediumContainer = Color(0xFF17345E),
    onPriorityMediumContainer = Color(0xFFDBEAFE),
    priorityHigh = Color(0xFFFBBF24),
    priorityHighContainer = Color(0xFF452908),
    onPriorityHighContainer = Color(0xFFFEF3C7),
    priorityUrgent = Color(0xFFFB7185),
    priorityUrgentContainer = Color(0xFF4D1023),
    onPriorityUrgentContainer = Color(0xFFFFE4E8),
  )

val LocalPulseFlowSemanticColors = staticCompositionLocalOf { LightEnergySemanticColors }
