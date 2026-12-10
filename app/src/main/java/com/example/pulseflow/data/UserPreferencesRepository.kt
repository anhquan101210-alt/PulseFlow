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
import com.pulseflow.core.data.EnergyRhythmDataSource
import com.pulseflow.core.data.EnergyRhythmPreferencesRepository
import com.pulseflow.core.model.BiologicalSex
import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pulseFlowDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "pulseflow_preferences"
)

class UserPreferencesRepository(private val context: Context) : EnergyRhythmDataSource {

  private val rhythmRepository = EnergyRhythmPreferencesRepository(context.pulseFlowDataStore)

  override val preferencesFlow: Flow<UserPreferences> = rhythmRepository.preferencesFlow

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
        reduceMotion = prefs[KEY_REDUCE_MOTION] ?: false,
      )
    }

  val focusCompletionAlertsEnabledFlow: Flow<Boolean> =
    context.pulseFlowDataStore.data.map { prefs ->
      prefs[KEY_FOCUS_COMPLETION_ALERTS] ?: true
    }

  val focusNotificationPermissionPromptedFlow: Flow<Boolean> =
    context.pulseFlowDataStore.data.map { prefs ->
      prefs[KEY_FOCUS_NOTIFICATION_PERMISSION_PROMPTED] ?: false
    }

  val autoDndDuringFocusFlow: Flow<Boolean> =
    context.pulseFlowDataStore.data.map { prefs ->
      prefs[KEY_AUTO_DND_DURING_FOCUS] ?: false
    }

  val savedPreviousDndFilterFlow: Flow<Int?> =
    context.pulseFlowDataStore.data.map { prefs ->
      prefs[KEY_SAVED_PREVIOUS_DND_FILTER]
    }

  val lastCheckInFlow: Flow<Pair<CheckInFeeling, Long>?> =
    context.pulseFlowDataStore.data.map { prefs ->
      val rawFeeling = prefs[KEY_LAST_CHECKIN_FEELING] ?: return@map null
      val feeling = CheckInFeeling.entries.firstOrNull { it.name == rawFeeling } ?: return@map null
      val timestamp = prefs[KEY_LAST_CHECKIN_TIMESTAMP] ?: 0L
      feeling to timestamp
    }

  override suspend fun saveSetup(
    wakeMinutesFromMidnight: Int,
    sleepMinutesFromMidnight: Int,
    includePostLunchLowWindow: Boolean,
  ) {
    rhythmRepository.saveSetup(
      wakeMinutesFromMidnight = wakeMinutesFromMidnight,
      sleepMinutesFromMidnight = sleepMinutesFromMidnight,
      includePostLunchLowWindow = includePostLunchLowWindow,
    )
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  override suspend fun saveRhythmProfile(
    wakeMinutesFromMidnight: Int,
    sleepMinutesFromMidnight: Int,
    includePostLunchLowWindow: Boolean,
    lowEnergyStartMinutes: Int,
    lowEnergyDurationMinutes: Int,
    chronotype: Chronotype,
    ageYears: Int?,
    biologicalSex: BiologicalSex,
  ) {
    rhythmRepository.saveRhythmProfile(
      wakeMinutesFromMidnight = wakeMinutesFromMidnight,
      sleepMinutesFromMidnight = sleepMinutesFromMidnight,
      includePostLunchLowWindow = includePostLunchLowWindow,
      lowEnergyStartMinutes = lowEnergyStartMinutes,
      lowEnergyDurationMinutes = lowEnergyDurationMinutes,
      chronotype = chronotype,
      ageYears = ageYears,
      biologicalSex = biologicalSex,
    )
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  override suspend fun recordCheckInLearning(
    updatedDeltas: List<Float>,
    timestampMillis: Long,
  ) {
    rhythmRepository.recordCheckInLearning(updatedDeltas, timestampMillis)
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  override suspend fun recordFocusLearning(
    updatedDeltas: List<Float>,
    timestampMillis: Long,
  ) {
    rhythmRepository.recordFocusLearning(updatedDeltas, timestampMillis)
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  override suspend fun recordDeepFocusCompletion(
    durationMinutes: Int,
    endedAtMillis: Long,
  ) {
    rhythmRepository.recordDeepFocusCompletion(
      durationMinutes = durationMinutes,
      endedAtMillis = endedAtMillis,
    )
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  override suspend fun resetLearnedDeltas() {
    rhythmRepository.resetLearnedDeltas()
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

  suspend fun saveLastCheckInFeeling(feeling: CheckInFeeling, timestampMillis: Long) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_LAST_CHECKIN_FEELING] = feeling.name
      prefs[KEY_LAST_CHECKIN_TIMESTAMP] = timestampMillis
    }
  }

  suspend fun setThemeMode(themeMode: ThemeModePreference) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_THEME_MODE] = themeMode.name
    }
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  suspend fun setAccentPalette(accentPalette: AccentPalettePreference) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_ACCENT_PALETTE] = accentPalette.name
    }
    PulseFlowWidgetUpdater.requestUpdate(context)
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

  suspend fun setFocusCompletionAlertsEnabled(enabled: Boolean) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_FOCUS_COMPLETION_ALERTS] = enabled
    }
  }

  suspend fun markFocusNotificationPermissionPrompted() {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_FOCUS_NOTIFICATION_PERMISSION_PROMPTED] = true
    }
  }

  suspend fun setAutoDndDuringFocus(enabled: Boolean) {
    context.pulseFlowDataStore.edit { prefs ->
      prefs[KEY_AUTO_DND_DURING_FOCUS] = enabled
    }
  }

  suspend fun setSavedPreviousDndFilter(filter: Int?) {
    context.pulseFlowDataStore.edit { prefs ->
      if (filter != null) {
        prefs[KEY_SAVED_PREVIOUS_DND_FILTER] = filter
      } else {
        prefs.remove(KEY_SAVED_PREVIOUS_DND_FILTER)
      }
    }
  }

  override suspend fun restorePreferences(preferences: UserPreferences) {
    rhythmRepository.restorePreferences(preferences)
    clearActiveFocusSnapshot()
    PulseFlowWidgetUpdater.requestUpdate(context)
  }

  private companion object {
    val KEY_ACTIVE_FOCUS_SNAPSHOT = stringPreferencesKey("active_focus_session_snapshot")
    val KEY_THEME_MODE = stringPreferencesKey("appearance_theme_mode")
    val KEY_ACCENT_PALETTE = stringPreferencesKey("appearance_accent_palette")
    val KEY_DISPLAY_DENSITY = stringPreferencesKey("appearance_display_density")
    val KEY_REDUCE_MOTION = booleanPreferencesKey("appearance_reduce_motion")
    val KEY_FOCUS_COMPLETION_ALERTS = booleanPreferencesKey("focus_completion_alerts_enabled")
    val KEY_FOCUS_NOTIFICATION_PERMISSION_PROMPTED = booleanPreferencesKey("focus_notification_permission_prompted")
    val KEY_AUTO_DND_DURING_FOCUS = booleanPreferencesKey("auto_dnd_during_focus")
    val KEY_SAVED_PREVIOUS_DND_FILTER = intPreferencesKey("saved_previous_dnd_filter")
    val KEY_LAST_CHECKIN_FEELING = stringPreferencesKey("last_checkin_feeling")
    val KEY_LAST_CHECKIN_TIMESTAMP = longPreferencesKey("last_checkin_timestamp")
  }
}
