package com.pulseflow.core.data

import com.pulseflow.core.model.BiologicalSex
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.UserPreferences
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EnergyRhythmPreferencesRepositoryTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private fun createRepository(): Pair<EnergyRhythmPreferencesRepository, CoroutineScope> {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val file = File(tempFolder.newFolder(), "energy_rhythm.preferences_pb")
    val dataStore = EnergyRhythmDataStoreFactory.create(file = file, scope = scope)
    return EnergyRhythmPreferencesRepository(dataStore) to scope
  }

  @Test
  fun saveAndLoadRhythmProfile_persistsAllFields() = runTest {
    val (repo, scope) = createRepository()
    try {
      repo.saveRhythmProfile(
        wakeMinutesFromMidnight = 6 * 60,
        sleepMinutesFromMidnight = 22 * 60 + 30,
        includePostLunchLowWindow = true,
        lowEnergyStartMinutes = 13 * 60 + 30,
        lowEnergyDurationMinutes = 90,
        chronotype = Chronotype.EARLY_BIRD,
        ageYears = 29,
        biologicalSex = BiologicalSex.FEMALE,
      )

      val loaded = repo.preferencesFlow.first()
      assertEquals(6 * 60, loaded.wakeMinutesFromMidnight)
      assertEquals(22 * 60 + 30, loaded.sleepMinutesFromMidnight)
      assertEquals(13 * 60 + 30, loaded.lowEnergyStartMinutes)
      assertEquals(15 * 60, loaded.lowEnergyEndMinutes)
      assertTrue(loaded.hasCompletedOnboarding)
      assertEquals(Chronotype.EARLY_BIRD, loaded.chronotype)
      assertEquals(29, loaded.ageYears)
      assertEquals(BiologicalSex.FEMALE, loaded.biologicalSex)
    } finally {
      scope.cancel()
    }
  }

  @Test
  fun learningSamplesAndReset_updateAndClearObservedSlotDeltas() = runTest {
    val (repo, scope) = createRepository()
    try {
      val deltas =
        MutableList(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
          if (idx == 20) 0.15f else 0f
        }
      repo.recordCheckInLearning(deltas, timestampMillis = 1_765_000_000_000L)
      repo.recordFocusLearning(deltas, timestampMillis = 1_765_001_000_000L)

      val afterLearn = repo.preferencesFlow.first()
      assertEquals(1, afterLearn.checkInSampleCount)
      assertEquals(1, afterLearn.focusSampleCount)
      assertEquals(1_765_001_000_000L, afterLearn.lastObservedTimestampMillis)
      assertEquals(0.15f, afterLearn.observedSlotDelta[20], 0.001f)

      repo.resetLearnedDeltas()
      val afterReset = repo.preferencesFlow.first()
      assertEquals(0, afterReset.checkInSampleCount)
      assertEquals(0, afterReset.focusSampleCount)
      assertNull(afterReset.lastObservedTimestampMillis)
      assertEquals(UserPreferences.emptyObservedDeltas(), afterReset.observedSlotDelta)
    } finally {
      scope.cancel()
    }
  }

  @Test
  fun restorePreferences_replacesProfileAndClampsDeltas() = runTest {
    val (repo, scope) = createRepository()
    try {
      val restored =
        UserPreferences(
          wakeMinutesFromMidnight = 8 * 60,
          sleepMinutesFromMidnight = 1 * 60,
          lowEnergyStartMinutes = null,
          lowEnergyEndMinutes = null,
          hasCompletedOnboarding = true,
          chronotype = Chronotype.NIGHT_OWL,
          ageYears = 34,
          biologicalSex = BiologicalSex.OTHER,
          observedSlotDelta =
            List(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
              if (idx == 40) 0.25f else 0f
            },
          checkInSampleCount = 5,
          focusSampleCount = 4,
          lastObservedTimestampMillis = 1_765_100_000_000L,
        )

      repo.restorePreferences(restored)
      val loaded = repo.preferencesFlow.first()
      assertEquals(8 * 60, loaded.wakeMinutesFromMidnight)
      assertEquals(1 * 60, loaded.sleepMinutesFromMidnight)
      assertNull(loaded.lowEnergyStartMinutes)
      assertNull(loaded.lowEnergyEndMinutes)
      assertEquals(Chronotype.NIGHT_OWL, loaded.chronotype)
      assertEquals(34, loaded.ageYears)
      assertEquals(BiologicalSex.OTHER, loaded.biologicalSex)
      assertEquals(0.25f, loaded.observedSlotDelta[40], 0.001f)
      assertEquals(5, loaded.checkInSampleCount)
      assertEquals(4, loaded.focusSampleCount)
    } finally {
      scope.cancel()
    }
  }
}
