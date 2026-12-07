package com.example.pulseflow.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.pulseflow.widget.PulseFlowWidgetUpdater
import com.pulseflow.core.model.BiologicalSex
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.UserPreferences
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pulseFlowDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "pulseflow_preferences"
)

class UserPreferencesRepository(private val context: Context) {

  val preferencesFlow: Flow<UserPreferences> =
    context.pulseFlowDataStore.data.map { prefs ->
      val wake = prefs[KEY_WAKE_MINUTES] ?: UserPreferences.DEFAULT_WAKE_MINUTES
      val sleep = prefs[KEY_SLEEP_MINUTES] ?: UserPreferences.DEFAULT_SLEEP_MINUTES
      val lowEnabled = prefs[KEY_LOW_WINDOW_ENABLED] ?: true
      val lowStart =
        if (lowEnabled) prefs[KEY_LOW_START_MINUTES] ?: UserPreferences.DEFAULT_LOW_START_MINUTES
        else null
      val lowEnd =
        if (lowEnabled) prefs[KEY_LOW_END_MINUTES] ?: UserPreferences.DEFAULT_LOW_END_MINUTES
        else null
      val chronotype =
        prefs[KEY_CHRONOTYPE]
          ?.let { name -> Chronotype.entries.firstOrNull { it.name == name } }
          ?: Chronotype.BALANCED
      val ageYears =
        prefs[KEY_AGE_YEARS]?.takeIf {
          it in UserPreferences.MIN_AGE_YEARS..UserPreferences.MAX_AGE_YEARS
        }
      val biologicalSex =
        prefs[KEY_BIOLOGICAL_SEX]
          ?.let { name -> BiologicalSex.entries.firstOrNull { it.name == name } }
          ?: BiologicalSex.UNSPECIFIED
      val observedDeltas = parseDeltas(prefs[KEY_OBSERVED_DELTAS])

      UserPreferences(
        wakeMinutesFromMidnight = wake,
        sleepMinutesFromMidnight = sleep,
        lowEnergyStartMinutes = lowStart,
        lowEnergyEndMinutes = lowEnd,
        hasCompletedOnboarding = prefs[KEY_ONBOARDING_DONE] ?: false,
        chronotype = chronotype,
        ageYears = ageYears,
        biologicalSex = biologicalSex,
        observedSlotDelta = observedDeltas,
        checkInSampleCount = prefs[KEY_CHECKIN_COUNT] ?: 0,
        focusSampleCount = prefs[KEY_FOCUS_SAMPLE_COUNT] ?: 0,
        lastObservedTimestampMillis = prefs[KEY_LAST_OBSERVED_MS],
      )
    }

  val activeFocusSnapshotFlow: Flow<PersistedFocusSessionSnapshot?> =
    context.pulseFlowDataStore.data.map { prefs ->
      FocusSessionSnapshotSerializer.decodeOrNull(prefs[KEY_ACTIVE_FOCUS_SNAPSHOT])
    }

  val appearancePreferencesFlow: Flow<AppearancePreferences> =
    context.pulseFlowDataStore.data.map { prefs ->
      AppearancePreferences(
        themeMode = ThemeModePreference.fromStorageName(prefs[KEY_THEME_MODE]),
        accentPalette = AccentPalettePreference.fromStorageName(prefs[KEY_ACCENT_PALETTE]),
        displayDensity = DisplayDensityPreference.fromStorageName(prefs[KEY_DISPLAY_DENSITY]),
        surfaceStyle = SurfaceStylePreference.fromStorageName(prefs[KEY_SURFACE_STYLE]),
        reduceMotion = prefs[KEY_REDUCE_MOTION] ?: false,
      )
    }

  suspend fun saveSetup(
    wakeMinutesFromMidnight: Int,
    sleepMinutesFromMidnight: Int,
    includePostLunchLowWindow: Boolean,
  ) {
    saveRhythmProfile(
      wakeMinutesFromMidnight = wakeMinutesFromMidnight,
      sleepMinutesFromMidnight = sleepMinutesFromMidnight,
      includePostLunchLowWindow = includePostLunchLowWindow,
      lowEnergyStartMinutes = UserPreferences.DEFAULT_LOW_START_MINUTES,
      lowEnergyDurationMinutes = UserPreferences.DEFAULT_LOW_DURATION_MINUTES,
      chronotype = Chronotype.BALANCED,
      ageYears = null,
      biologicalSex = BiologicalSex.UNSPECIFIED,
    )
  }

  suspend fun saveRhythmProfile(
    wakeMinutesFromMidnight: Int,
    sleepMinutesFromMidnight: Int,
    includePostLunchLowWindow: Boolean,
    lowEnergyStartMinutes: Int,
    lowEnergyDurationMinutes: Int,
    chronotype: Chronotype,
    ageYears: Int?,
    biologicalSex: BiologicalSex,
  ) {
    val clampedStart = lowEnergyStartMinutes.coerceIn(0, UserPreferences.MINUTES_PER_DAY - 30)
    val clampedDuration = lowEnergyDurationMinutes.coerceIn(30, 240)
    val computedEnd = UserPreferences.computeLowWindowEnd(clampedStart, clampedDuration)

    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_WAKE_MINUTES] = wakeMinutesFromMidnight.coerceIn(0, UserPreferences.MINUTES_PER_DAY - 30)
      prefs[KEY_SLEEP_MINUTES] = sleepMinutesFromMidnight.coerceIn(0, UserPreferences.MINUTES_PER_DAY - 30)
      prefs[KEY_LOW_WINDOW_ENABLED] = includePostLunchLowWindow
      prefs[KEY_LOW_START_MINUTES] = clampedStart
      prefs[KEY_LOW_END_MINUTES] = computedEnd
      prefs[KEY_CHRONOTYPE] = chronotype.name
      if (ageYears != null && ageYears in UserPreferences.MIN_AGE_YEARS..UserPreferences.MAX_AGE_YEARS) {
        prefs[KEY_AGE_YEARS] = ageYears
      } else {
        prefs.remove(KEY_AGE_YEARS)
      }
      prefs[KEY_BIOLOGICAL_SEX] = biologicalSex.name
      prefs[KEY_ONBOARDING_DONE] = true
    }
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  suspend fun recordCheckInLearning(
    updatedDeltas: List<Float>,
    timestampMillis: Long,
  ) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_OBSERVED_DELTAS] = serializeDeltas(updatedDeltas)
      prefs[KEY_CHECKIN_COUNT] = (prefs[KEY_CHECKIN_COUNT] ?: 0) + 1
      prefs[KEY_LAST_OBSERVED_MS] = timestampMillis
    }
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  suspend fun recordFocusLearning(
    updatedDeltas: List<Float>,
    timestampMillis: Long,
  ) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_OBSERVED_DELTAS] = serializeDeltas(updatedDeltas)
      prefs[KEY_FOCUS_SAMPLE_COUNT] = (prefs[KEY_FOCUS_SAMPLE_COUNT] ?: 0) + 1
      prefs[KEY_LAST_OBSERVED_MS] = timestampMillis
    }
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  suspend fun resetLearnedDeltas() {
    context.pulseFlowDataStore.edit { prefs ->
      prefs.remove(KEY_OBSERVED_DELTAS)
      prefs[KEY_CHECKIN_COUNT] = 0
      prefs[KEY_FOCUS_SAMPLE_COUNT] = 0
      prefs.remove(KEY_LAST_OBSERVED_MS)
    }
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  suspend fun saveActiveFocusSnapshot(snapshot: PersistedFocusSessionSnapshot) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_ACTIVE_FOCUS_SNAPSHOT] = FocusSessionSnapshotSerializer.encode(snapshot)
    }
  }

  suspend fun clearActiveFocusSnapshot() {
    context.pulseFlowDataStore.edit { prefs ->
      prefs.remove(KEY_ACTIVE_FOCUS_SNAPSHOT)
    }
  }

  suspend fun setThemeMode(themeMode: ThemeModePreference) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_THEME_MODE] = themeMode.name
    }
  }

  suspend fun setAccentPalette(accentPalette: AccentPalettePreference) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_ACCENT_PALETTE] = accentPalette.name
    }
  }

  suspend fun setDisplayDensity(displayDensity: DisplayDensityPreference) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_DISPLAY_DENSITY] = displayDensity.name
    }
  }

  suspend fun setReduceMotion(reduceMotion: Boolean) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_REDUCE_MOTION] = reduceMotion
    }
  }

  suspend fun setSurfaceStyle(surfaceStyle: SurfaceStylePreference) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_SURFACE_STYLE] = surfaceStyle.name
    }
  }

  suspend fun restorePreferences(preferences: UserPreferences) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_WAKE_MINUTES] =
        preferences.wakeMinutesFromMidnight.coerceIn(0, UserPreferences.MINUTES_PER_DAY - 30)
      prefs[KEY_SLEEP_MINUTES] =
        preferences.sleepMinutesFromMidnight.coerceIn(0, UserPreferences.MINUTES_PER_DAY - 30)
      val lowStart = preferences.lowEnergyStartMinutes
      val lowEnd = preferences.lowEnergyEndMinutes
      if (lowStart != null && lowEnd != null) {
        prefs[KEY_LOW_WINDOW_ENABLED] = true
        prefs[KEY_LOW_START_MINUTES] = lowStart.coerceIn(0, UserPreferences.MINUTES_PER_DAY - 30)
        prefs[KEY_LOW_END_MINUTES] = lowEnd.coerceIn(0, UserPreferences.MINUTES_PER_DAY - 1)
      } else {
        prefs[KEY_LOW_WINDOW_ENABLED] = false
        prefs.remove(KEY_LOW_START_MINUTES)
        prefs.remove(KEY_LOW_END_MINUTES)
      }
      prefs[KEY_ONBOARDING_DONE] = preferences.hasCompletedOnboarding
      prefs[KEY_CHRONOTYPE] = preferences.chronotype.name
      val age = preferences.ageYears
      if (age != null && age in UserPreferences.MIN_AGE_YEARS..UserPreferences.MAX_AGE_YEARS) {
        prefs[KEY_AGE_YEARS] = age
      } else {
        prefs.remove(KEY_AGE_YEARS)
      }
      prefs[KEY_BIOLOGICAL_SEX] = preferences.biologicalSex.name
      prefs[KEY_OBSERVED_DELTAS] = serializeDeltas(preferences.observedSlotDelta)
      prefs[KEY_CHECKIN_COUNT] = preferences.checkInSampleCount.coerceAtLeast(0)
      prefs[KEY_FOCUS_SAMPLE_COUNT] = preferences.focusSampleCount.coerceAtLeast(0)
      val lastObs = preferences.lastObservedTimestampMillis
      if (lastObs != null && lastObs > 0L) {
        prefs[KEY_LAST_OBSERVED_MS] = lastObs
      } else {
        prefs.remove(KEY_LAST_OBSERVED_MS)
      }
      prefs.remove(KEY_ACTIVE_FOCUS_SNAPSHOT)
    }
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  private fun serializeDeltas(deltas: List<Float>): String =
    List(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
      val v =
        deltas.getOrElse(idx) { 0f }
          .coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA)
      String.format(Locale.US, "%.4f", v)
    }.joinToString(separator = ",")

  private fun parseDeltas(raw: String?): List<Float> {
    if (raw.isNullOrBlank()) return UserPreferences.emptyObservedDeltas()
    val parts = raw.split(',')
    return List(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
      parts.getOrNull(idx)?.toFloatOrNull()
        ?.coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA)
        ?: 0f
    }
  }

  private companion object {
    val KEY_WAKE_MINUTES = intPreferencesKey("wake_minutes")
    val KEY_SLEEP_MINUTES = intPreferencesKey("sleep_minutes")
    val KEY_LOW_WINDOW_ENABLED = booleanPreferencesKey("low_window_enabled")
    val KEY_LOW_START_MINUTES = intPreferencesKey("low_start_minutes")
    val KEY_LOW_END_MINUTES = intPreferencesKey("low_end_minutes")
    val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val KEY_CHRONOTYPE = stringPreferencesKey("chronotype")
    val KEY_AGE_YEARS = intPreferencesKey("age_years")
    val KEY_BIOLOGICAL_SEX = stringPreferencesKey("biological_sex")
    val KEY_OBSERVED_DELTAS = stringPreferencesKey("observed_slot_deltas")
    val KEY_CHECKIN_COUNT = intPreferencesKey("checkin_sample_count")
    val KEY_FOCUS_SAMPLE_COUNT = intPreferencesKey("focus_sample_count")
    val KEY_LAST_OBSERVED_MS = longPreferencesKey("last_observed_timestamp_ms")
    val KEY_ACTIVE_FOCUS_SNAPSHOT = stringPreferencesKey("active_focus_session_snapshot")
    val KEY_THEME_MODE = stringPreferencesKey("appearance_theme_mode")
    val KEY_ACCENT_PALETTE = stringPreferencesKey("appearance_accent_palette")
    val KEY_DISPLAY_DENSITY = stringPreferencesKey("appearance_display_density")
    val KEY_SURFACE_STYLE = stringPreferencesKey("appearance_surface_style")
    val KEY_REDUCE_MOTION = booleanPreferencesKey("appearance_reduce_motion")
  }
}
