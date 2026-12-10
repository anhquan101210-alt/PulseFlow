package com.pulseflow.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.pulseflow.core.model.BiologicalSex
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.UserPreferences
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Pure Kotlin/JVM Data Layer trong `:core` quản lý và lưu trữ dữ liệu nhịp năng lượng
 * (energy rhythm) theo khung giờ trong ngày bằng Jetpack DataStore Preferences.
 */
interface EnergyRhythmDataSource {
  val preferencesFlow: Flow<UserPreferences>

  suspend fun saveSetup(
    wakeMinutesFromMidnight: Int,
    sleepMinutesFromMidnight: Int,
    includePostLunchLowWindow: Boolean,
  )

  suspend fun saveRhythmProfile(
    wakeMinutesFromMidnight: Int,
    sleepMinutesFromMidnight: Int,
    includePostLunchLowWindow: Boolean,
    lowEnergyStartMinutes: Int,
    lowEnergyDurationMinutes: Int,
    chronotype: Chronotype,
    ageYears: Int?,
    biologicalSex: BiologicalSex,
  )

  suspend fun recordCheckInLearning(
    updatedDeltas: List<Float>,
    timestampMillis: Long,
  )

  suspend fun recordFocusLearning(
    updatedDeltas: List<Float>,
    timestampMillis: Long,
  )

  suspend fun recordDeepFocusCompletion(
    durationMinutes: Int,
    endedAtMillis: Long,
  ) {}

  suspend fun resetLearnedDeltas()

  suspend fun restorePreferences(preferences: UserPreferences)
}

object EnergyRhythmDataStoreFactory {
  fun create(
    file: File,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
  ): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
      scope = scope,
      produceFile = { file },
    )
}

class EnergyRhythmPreferencesRepository(
  private val dataStore: DataStore<Preferences>,
) : EnergyRhythmDataSource {

  override val preferencesFlow: Flow<UserPreferences> =
    dataStore.data.map { prefs ->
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
        lastDeepFocusEndedAtMillis = prefs[KEY_LAST_DEEP_FOCUS_ENDED_MS],
        lastDeepFocusDurationMinutes = prefs[KEY_LAST_DEEP_FOCUS_MINUTES] ?: 0,
      )
    }

  override suspend fun saveSetup(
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
    val clampedStart = lowEnergyStartMinutes.coerceIn(0, UserPreferences.MINUTES_PER_DAY - 30)
    val clampedDuration = lowEnergyDurationMinutes.coerceIn(30, 240)
    val computedEnd = UserPreferences.computeLowWindowEnd(clampedStart, clampedDuration)

    dataStore.edit { prefs ->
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
  }

  override suspend fun recordCheckInLearning(
    updatedDeltas: List<Float>,
    timestampMillis: Long,
  ) {
    dataStore.edit { prefs ->
      prefs[KEY_OBSERVED_DELTAS] = serializeDeltas(updatedDeltas)
      prefs[KEY_CHECKIN_COUNT] = (prefs[KEY_CHECKIN_COUNT] ?: 0) + 1
      prefs[KEY_LAST_OBSERVED_MS] = timestampMillis
    }
  }

  override suspend fun recordFocusLearning(
    updatedDeltas: List<Float>,
    timestampMillis: Long,
  ) {
    dataStore.edit { prefs ->
      prefs[KEY_OBSERVED_DELTAS] = serializeDeltas(updatedDeltas)
      prefs[KEY_FOCUS_SAMPLE_COUNT] = (prefs[KEY_FOCUS_SAMPLE_COUNT] ?: 0) + 1
      prefs[KEY_LAST_OBSERVED_MS] = timestampMillis
    }
  }

  override suspend fun recordDeepFocusCompletion(
    durationMinutes: Int,
    endedAtMillis: Long,
  ) {
    dataStore.edit { prefs ->
      prefs[KEY_LAST_DEEP_FOCUS_ENDED_MS] = endedAtMillis.coerceAtLeast(0L)
      prefs[KEY_LAST_DEEP_FOCUS_MINUTES] = durationMinutes.coerceAtLeast(0)
    }
  }

  override suspend fun resetLearnedDeltas() {
    dataStore.edit { prefs ->
      prefs.remove(KEY_OBSERVED_DELTAS)
      prefs[KEY_CHECKIN_COUNT] = 0
      prefs[KEY_FOCUS_SAMPLE_COUNT] = 0
      prefs.remove(KEY_LAST_OBSERVED_MS)
      prefs.remove(KEY_LAST_DEEP_FOCUS_ENDED_MS)
      prefs.remove(KEY_LAST_DEEP_FOCUS_MINUTES)
    }
  }

  override suspend fun restorePreferences(preferences: UserPreferences) {
    dataStore.edit { prefs ->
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
      val lastDeepEnded = preferences.lastDeepFocusEndedAtMillis
      if (lastDeepEnded != null && lastDeepEnded > 0L && preferences.lastDeepFocusDurationMinutes > 0) {
        prefs[KEY_LAST_DEEP_FOCUS_ENDED_MS] = lastDeepEnded
        prefs[KEY_LAST_DEEP_FOCUS_MINUTES] = preferences.lastDeepFocusDurationMinutes
      } else {
        prefs.remove(KEY_LAST_DEEP_FOCUS_ENDED_MS)
        prefs.remove(KEY_LAST_DEEP_FOCUS_MINUTES)
      }
    }
  }

  companion object {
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
    val KEY_LAST_DEEP_FOCUS_ENDED_MS = longPreferencesKey("last_deep_focus_ended_ms")
    val KEY_LAST_DEEP_FOCUS_MINUTES = intPreferencesKey("last_deep_focus_minutes")

    fun serializeDeltas(deltas: List<Float>): String =
      List(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
        val v =
          deltas.getOrElse(idx) { 0f }
            .coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA)
        String.format(Locale.US, "%.4f", v)
      }.joinToString(separator = ",")

    fun parseDeltas(raw: String?): List<Float> {
      if (raw.isNullOrBlank()) return UserPreferences.emptyObservedDeltas()
      val parts = raw.split(',')
      return List(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
        parts.getOrNull(idx)?.toFloatOrNull()
          ?.coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA)
          ?: 0f
      }
    }
  }
}
