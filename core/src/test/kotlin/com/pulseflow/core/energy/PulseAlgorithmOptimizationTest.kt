package com.pulseflow.core.energy

import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.TaskItem
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.TaskStatus
import com.pulseflow.core.model.UserPreferences
import com.pulseflow.core.tasks.FitNowFilter
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PulseAlgorithmOptimizationTest {

  private val learner = AdaptiveRhythmLearner()
  private val engine = PulseEnergyEngine(learner)
  private val fitNowFilter = FitNowFilter()

  @Test
  fun `circular midnight smoothing keeps 23_30 to 00_00 continuous without sharp jumps`() {
    val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    val deltas =
      MutableList(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
        if (idx == 47 || idx == 0) 0.18f else 0f
      }
    val prefs =
      UserPreferences(
        wakeMinutesFromMidnight = 11 * 60, // 11:00
        sleepMinutesFromMidnight = 3 * 60, // 03:00 overnight
        lowEnergyStartMinutes = null,
        lowEnergyEndMinutes = null,
        chronotype = Chronotype.NIGHT_OWL,
        observedSlotDelta = deltas,
        checkInSampleCount = 6,
      )

    val profile = engine.buildProfile(prefs, nowMillis = 1_765_000_000_000L, zoneId = zone)
    val slot2330 = profile[47]
    val slot0000 = profile[0]

    assertTrue(slot2330.isAwake)
    assertTrue(slot0000.isAwake)
    assertTrue(
      "Expected smooth midnight transition, got diff=${abs(slot2330.predictedEnergy - slot0000.predictedEnergy)}",
      abs(slot2330.predictedEnergy - slot0000.predictedEnergy) < 0.08f,
    )
  }

  @Test
  fun `exponential recency decay fades 14-day old data below 7-day data`() {
    val baseMillis = 1_765_000_000_000L
    val dayMillis = 86_400_000L
    val deltas = MutableList(EnergyProfileSlot.SLOTS_PER_DAY) { idx -> if (idx == 19) 0.30f else 0f }
    val prefs =
      UserPreferences(
        observedSlotDelta = deltas,
        checkInSampleCount = 12,
        lastObservedTimestampMillis = baseMillis,
      )

    val fresh = engine.buildProfile(prefs, nowMillis = baseMillis)
    val weekOld = engine.buildProfile(prefs, nowMillis = baseMillis + 7L * dayMillis)
    val twoWeeksOld = engine.buildProfile(prefs, nowMillis = baseMillis + 14L * dayMillis)

    assertTrue(weekOld[19].learnedDelta < fresh[19].learnedDelta)
    assertTrue(twoWeeksOld[19].learnedDelta < weekOld[19].learnedDelta * 0.60f)
    assertTrue(twoWeeksOld[19].learnedDelta > 0f)
  }

  @Test
  fun `post-focus dip triggers after deep 45m+ session and marks immediate recovery slots`() {
    val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    val sessionEnd = ZonedDateTime.of(2026, 12, 8, 9, 35, 0, 0, zone).toInstant().toEpochMilli() // slot 19
    val checkNow = sessionEnd + 10 * 60_000L // 09:45

    val baselinePrefs = UserPreferences(hasCompletedOnboarding = true)
    val deepCompletedPrefs =
      baselinePrefs.copy(
        lastDeepFocusEndedAtMillis = sessionEnd,
        lastDeepFocusDurationMinutes = 60,
      )
    val shortSessionPrefs =
      baselinePrefs.copy(
        lastDeepFocusEndedAtMillis = sessionEnd,
        lastDeepFocusDurationMinutes = 25,
      )

    val baselineProfile = engine.buildProfile(baselinePrefs, nowMillis = checkNow, zoneId = zone)
    val postDeepProfile = engine.buildProfile(deepCompletedPrefs, nowMillis = checkNow, zoneId = zone)
    val postShortProfile = engine.buildProfile(shortSessionPrefs, nowMillis = checkNow, zoneId = zone)

    assertTrue(postDeepProfile[20].predictedEnergy < baselineProfile[20].predictedEnergy - 0.08f)
    assertTrue(postDeepProfile[20].isRelaxationWindow)
    assertTrue(postDeepProfile[21].predictedEnergy < baselineProfile[21].predictedEnergy)
    assertEquals(baselineProfile[20].predictedEnergy, postShortProfile[20].predictedEnergy, 0.0001f)
  }

  @Test
  fun `pre-sleep 60-minute wind-down handles standard and overnight mod-1440 schedules`() {
    val standardPrefs =
      UserPreferences(
        wakeMinutesFromMidnight = 6 * 60 + 30,
        sleepMinutesFromMidnight = 23 * 60, // 23:00
      )
    assertFalse(engine.isInPreSleepWindDownWindow(21 * 60 + 50, standardPrefs))
    assertTrue(engine.isInPreSleepWindDownWindow(22 * 60 + 5, standardPrefs))
    assertTrue(engine.isInPreSleepWindDownWindow(22 * 60 + 55, standardPrefs))
    assertFalse(engine.isInPreSleepWindDownWindow(23 * 60 + 10, standardPrefs))

    val overnightPrefs =
      UserPreferences(
        wakeMinutesFromMidnight = 10 * 60,
        sleepMinutesFromMidnight = 1 * 60 + 30, // 01:30
      )
    assertFalse(engine.isInPreSleepWindDownWindow(0 * 60 + 15, overnightPrefs))
    assertTrue(engine.isInPreSleepWindDownWindow(0 * 60 + 40, overnightPrefs))
    assertTrue(engine.isInPreSleepWindDownWindow(1 * 60 + 20, overnightPrefs))
    assertFalse(engine.isInPreSleepWindDownWindow(2 * 60 + 0, overnightPrefs))
  }

  @Test
  fun `FitNowFilter multi-factor scoring prefers tasks fitting remaining window and light wind-down tasks`() {
    val profile =
      List(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
        val band = if (idx == 18) EnergyBand.PEAK else EnergyBand.LOW
        val energy = if (idx == 18) 0.80f else 0.35f
        EnergyProfileSlot(
          slotIndex = idx,
          predictedEnergy = energy,
          confidence = 0.7f,
          band = band,
          isRelaxationWindow = band == EnergyBand.LOW,
          isAwake = true,
        )
      }

    val longDeepTask =
      TaskItem(
        id = "deep-90",
        title = "Thiết kế kiến trúc lớn",
        load = CognitiveLoad.DEEP,
        durationMinutes = 90,
        priority = TaskPriority.HIGH,
        status = TaskStatus.PENDING,
        createdAtMillis = 1_000L,
        updatedAtMillis = 1_000L,
      )
    val shortDeepTask =
      TaskItem(
        id = "deep-20",
        title = "Rà soát API cốt lõi",
        load = CognitiveLoad.DEEP,
        durationMinutes = 20,
        priority = TaskPriority.MEDIUM,
        status = TaskStatus.PENDING,
        createdAtMillis = 1_000L,
        updatedAtMillis = 1_000L,
      )
    val lightTask =
      TaskItem(
        id = "light-15",
        title = "Dọn ghi chú cuối ngày",
        load = CognitiveLoad.LIGHT,
        durationMinutes = 15,
        priority = TaskPriority.MEDIUM,
        status = TaskStatus.PENDING,
        createdAtMillis = 1_000L,
        updatedAtMillis = 1_000L,
      )

    // At 09:05 (slot 18), only 25 minutes remain in PEAK before slot 19 drops to LOW.
    val rankedPeak =
      fitNowFilter.rankTasksForCurrentEnergy(
        tasks = listOf(longDeepTask, shortDeepTask, lightTask),
        profile = profile,
        currentSlotIndex = 18,
        minutesOfDay = 9 * 60 + 5,
        nowMillis = 1_765_000_000_000L,
      )
    assertEquals("deep-20", rankedPeak.first().task.id)
    assertTrue(rankedPeak.first().fitsRemainingWindow)

    // During pre-sleep wind-down, LIGHT task beats DEEP tasks.
    val rankedWindDown =
      fitNowFilter.rankTasksForCurrentEnergy(
        tasks = listOf(longDeepTask, shortDeepTask, lightTask),
        profile = profile,
        currentSlotIndex = 18,
        minutesOfDay = 22 * 60 + 15,
        nowMillis = 1_765_000_000_000L,
        isPreSleepWindDown = true,
      )
    assertEquals("light-15", rankedWindDown.first().task.id)
  }

  @Test
  fun `PulseEnergyEngine O(48) memoization cache returns cached result well under 1ms`() {
    val prefs =
      UserPreferences(
        chronotype = Chronotype.BALANCED,
        checkInSampleCount = 5,
        lastObservedTimestampMillis = 1_765_000_000_000L,
      )
    val first = engine.buildProfile(prefs, nowMillis = 1_765_000_010_000L)

    val startNs = System.nanoTime()
    var last = first
    repeat(100) {
      last = engine.buildProfile(prefs, nowMillis = 1_765_000_020_000L)
    }
    val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
    assertEquals(first, last)
    assertTrue("Expected 100 cached reads < 5ms, was ${elapsedMs}ms", elapsedMs < 5.0)
  }
}
