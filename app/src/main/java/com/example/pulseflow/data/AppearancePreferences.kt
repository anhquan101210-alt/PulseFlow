package com.example.pulseflow.data

import androidx.compose.runtime.Immutable

enum class ThemeModePreference {
  SYSTEM,
  LIGHT,
  DARK;

  companion object {
    fun fromStorageName(raw: String?): ThemeModePreference =
      entries.firstOrNull { it.name == raw } ?: SYSTEM
  }
}

enum class AccentPalettePreference {
  EXPRESSIVE_PURPLE,
  DYNAMIC,
  CALM_TEAL,
  WARM_AMBER;

  companion object {
    fun fromStorageName(raw: String?): AccentPalettePreference =
      entries.firstOrNull { it.name == raw } ?: EXPRESSIVE_PURPLE
  }
}

enum class DisplayDensityPreference {
  COMFORTABLE,
  COMPACT;

  companion object {
    fun fromStorageName(raw: String?): DisplayDensityPreference =
      entries.firstOrNull { it.name == raw } ?: COMFORTABLE
  }
}

@Immutable
data class AppearancePreferences(
  val themeMode: ThemeModePreference = ThemeModePreference.SYSTEM,
  val accentPalette: AccentPalettePreference = AccentPalettePreference.EXPRESSIVE_PURPLE,
  val displayDensity: DisplayDensityPreference = DisplayDensityPreference.COMFORTABLE,
  val reduceMotion: Boolean = false,
)
