package com.pulseflow.core.energy

import com.pulseflow.core.model.BiologicalSex
import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.FocusSessionRecord
import com.pulseflow.core.model.RhythmLearningState
import com.pulseflow.core.model.SessionOutcome
import com.pulseflow.core.model.UserPreferences
import com.pulseflow.core.time.DefaultJvmTimeProvider
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalizedRhythmTest {

  private val learner = AdaptiveRhythmLearner()
  private val engine = DefaultEnergyEngine(learner)
  private val summaryHelper = RhythmSummaryHelper()

  @Test
  fun `default baseline profile marks morning peak, post-lunch relaxation, and pre-sleep relaxation`() {
    val profile = engine.buildInitialProfile(UserPreferences())
    assertEquals(48, profile.size)

    // Morning peak around 09:30 (slot 19)
    assertEquals(EnergyBand.PEAK, profile[19].band)
    assertFalse(profile[19].isRelaxationWindow)

    // Post-lunch dip 13:00..14:30 (slots 26, 27, 28)
    assertEquals(EnergyBand.LOW, profile[26].band)
    assertTrue(profile[26].isRelaxationWindow)
    assertTrue(profile[27].isRelaxationWindow)

    // Pre-sleep wind-down before 23:00 (slot 44 = 22:00)
    assertEquals(EnergyBand.LOW, profile[44].band)
    assertTrue(profile[44].isRelaxationWindow)
  }

  @Test
  fun `overnight sleep schedule handles sleep past midnight cleanly`() {
    val prefs =
      UserPreferences(
        wakeMinutesFromMidnight = 10 * 60, // 10:00 (slot 20)
        sleepMinutesFromMidnight = 2 * 60, // 02:00 next day (slot 4)
        lowEnergyStartMinutes = null,
        lowEnergyEndMinutes = null,
      )
    val profile = engine.buildInitialProfile(prefs)

    // 00:30 (slot 1) is still awake before 02:00 sleep
    assertTrue(profile[1].isAwake)
    // 04:00 (slot 8) is asleep
    assertFalse(profile[8].isAwake)
    assertTrue(profile[8].isRelaxationWindow)
    // 14:00 (slot 28) is awake and should be strong without post-lunch dip
    assertTrue(profile[28].isAwake)
    assertTrue(profile[28].predictedEnergy >= 0.72f)
  }

  @Test
  fun `chronotype and optional bio age shift peak phase while null bio stays neutral`() {
    val earlyPrefs =
      UserPreferences(
        chronotype = Chronotype.EARLY_BIRD,
        ageYears = null,
        biologicalSex = BiologicalSex.UNSPECIFIED,
        lowEnergyStartMinutes = null,
        lowEnergyEndMinutes = null,
      )
    val owlPrefs =
      earlyPrefs.copy(
        chronotype = Chronotype.NIGHT_OWL,
        ageYears = 21,
      )

    val earlyProfile = engine.buildInitialProfile(earlyPrefs)
    val owlProfile = engine.buildInitialProfile(owlPrefs)

    // Early bird has higher early-morning energy at 08:00 (slot 16)
    assertTrue(earlyProfile[16].predictedEnergy > owlProfile[16].predictedEnergy)
    // Night owl sustains higher evening focus at 19:00 (slot 38)
    assertTrue(owlProfile[38].predictedEnergy > earlyProfile[38].predictedEnergy)
  }

  @Test
  fun `custom post-lunch dip start and duration updates relaxation window accurately`() {
    val start = 14 * 60 // 14:00
    val duration = 120 // 2h -> 16:00
    val prefs =
      UserPreferences(
        lowEnergyStartMinutes = start,
        lowEnergyEndMinutes = UserPreferences.computeLowWindowEnd(start, duration),
      )

    val profile = engine.buildInitialProfile(prefs)
    // 12:30 (slot 25) is outside 14:00..16:00
    assertTrue(profile[25].predictedEnergy > profile[29].predictedEnergy)
    // 14:30 (slot 29) and 15:30 (slot 31) are inside the relaxation dip
    assertEquals(EnergyBand.LOW, profile[29].band)
    assertTrue(profile[29].isRelaxationWindow)
    assertTrue(profile[31].isRelaxationWindow)
  }

  @Test
  fun `adaptive learner bounds single check-in and smooths neighbors`() {
    val initialDeltas = UserPreferences.emptyObservedDeltas()
    val afterOneTap = learner.recordCheckIn(initialDeltas, slotIndex = 20, feeling = CheckInFeeling.TIRED)

    // Bounded change: single tap cannot swing wildly beyond max delta
    assertTrue(afterOneTap[20] in -0.06f..-0.04f)
    // Neighbor slot gets partial smooth carryover
    assertTrue(afterOneTap[19] < 0f)
    assertTrue(afterOneTap[21] < 0f)
    assertTrue(kotlin.math.abs(afterOneTap[20]) > kotlin.math.abs(afterOneTap[19]))

    // Repeated taps are clamped safely within MAX_LEARNED_DELTA
    var repeated = afterOneTap
    repeat(20) {
      repeated = learner.recordCheckIn(repeated, slotIndex = 20, feeling = CheckInFeeling.TIRED)
    }
    assertTrue(repeated[20] >= -EnergyProfileSlot.MAX_LEARNED_DELTA)
  }

  @Test
  fun `adaptive learner updates deltas from focus session using TimeProvider timezone`() {
    val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    val startedAt = ZonedDateTime.of(2026, 12, 5, 15, 10, 0, 0, zone).toInstant().toEpochMilli()
    val endedAt = startedAt + 60 * 60_000L
    val timeProvider = DefaultJvmTimeProvider(clockMillis = { endedAt }, zoneProvider = { zone })

    val overloadedSession =
      FocusSessionRecord(
        id = "sess-1",
        taskId = "task-1",
        plannedMinutes = 60,
        actualMinutes = 60,
        startedAtMillis = startedAt, // 15:10 -> slot 30 & 31
        endedAtMillis = endedAt,
        outcome = SessionOutcome.OVERLOADED,
        energyBandAtStart = EnergyBand.STABLE,
      )

    val updatedDeltas =
      learner.recordFocusSession(
        currentDeltas = UserPreferences.emptyObservedDeltas(),
        session = overloadedSession,
        timeProvider = timeProvider,
      )

    assertTrue(updatedDeltas[30] < 0f)
    assertTrue(updatedDeltas[31] < 0f)

    val personalizedProfile =
      engine.buildInitialProfile(
        UserPreferences(
          observedSlotDelta = updatedDeltas,
          focusSampleCount = 1,
        )
      )
    val baselineProfile = engine.buildBaselineProfile(UserPreferences())
    assertTrue(personalizedProfile[30].predictedEnergy < baselineProfile[30].predictedEnergy)
  }

  @Test
  fun `summary helper extracts peak windows, relaxation windows, and honest learning stages`() {
    val initialPrefs = UserPreferences()
    val initialProfile = engine.buildInitialProfile(initialPrefs)
    val initialSummary = summaryHelper.summarize(initialProfile, initialPrefs, currentSlotIndex = 19)

    assertEquals(RhythmLearningState.INITIAL_ESTIMATE, initialSummary.learningState)
    assertTrue(initialSummary.peakWindows.isNotEmpty())
    assertTrue(initialSummary.relaxationWindows.isNotEmpty())

    val adaptingPrefs =
      initialPrefs.copy(
        checkInSampleCount = 3,
        focusSampleCount = 2,
        observedSlotDelta = learner.recordCheckIn(initialPrefs.observedSlotDelta, 19, CheckInFeeling.ENERGIZED),
      )
    val adaptingProfile = engine.buildInitialProfile(adaptingPrefs)
    val adaptingSummary = summaryHelper.summarize(adaptingProfile, adaptingPrefs, currentSlotIndex = 19)
    assertEquals(RhythmLearningState.ADAPTING, adaptingSummary.learningState)
    assertTrue(adaptingSummary.adaptedSlotCount >= 1)

    val personalizedPrefs = adaptingPrefs.copy(checkInSampleCount = 7, focusSampleCount = 5)
    val personalizedSummary = summaryHelper.summarize(adaptingProfile, personalizedPrefs, currentSlotIndex = 19)
    assertEquals(RhythmLearningState.PERSONALIZED, personalizedSummary.learningState)
    assertEquals(1f, personalizedSummary.learningProgress, 0.001f)
  }

  @Test
  fun `PulseEnergyEngine applies 7-day recency decay and clamps learnedAdjustment to 0_35f`() {
    val engine = PulseEnergyEngine(learner)
    val baseMillis = 1_765_000_000_000L
    val sevenDaysMillis = 7L * 86_400_000L
    val extremeDeltas = MutableList(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
      if (idx == 18 || idx == 19 || idx == 20) 0.80f else 0f
    }

    val prefs =
      UserPreferences(
        observedSlotDelta = extremeDeltas,
        checkInSampleCount = 30,
        focusSampleCount = 20,
        lastObservedTimestampMillis = baseMillis,
      )

    val freshProfile = engine.buildProfile(prefs, nowMillis = baseMillis)
    val staleProfile = engine.buildProfile(prefs, nowMillis = baseMillis + sevenDaysMillis)

    // Clamped within [-0.35f, +0.35f]
    assertTrue(freshProfile[19].learnedDelta <= EnergyProfileSlot.MAX_LEARNED_DELTA)
    assertEquals(0.35f, EnergyProfileSlot.MAX_LEARNED_DELTA, 0.001f)

    // After 7 days, learnedAdjustment decays cleanly toward ~50%
    assertTrue(staleProfile[19].learnedDelta < freshProfile[19].learnedDelta * 0.60f)
    assertTrue(staleProfile[19].learnedDelta > freshProfile[19].learnedDelta * 0.35f)
  }

  @Test
  fun `PulseEnergyEngine computes pure Kotlin 48-slot indices and respects afternoon dip option`() {
    val engine = PulseEnergyEngine(learner)
    val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    val millis = ZonedDateTime.of(2026, 12, 7, 13, 35, 0, 0, zone).toInstant().toEpochMilli()

    assertEquals(13 * 60 + 35, engine.minutesOfDayFor(millis, zone))
    assertEquals(27, engine.currentSlotIndexFor(millis, zone))

    val withDip =
      engine.buildProfileWithOptions(
        wakeMinutes = 6 * 60 + 30,
        sleepMinutes = 23 * 60,
        chronotype = Chronotype.BALANCED,
        hasAfternoonDip = true,
        afternoonDipMinutes = 13 * 60,
      )
    val withoutDip =
      engine.buildProfileWithOptions(
        wakeMinutes = 6 * 60 + 30,
        sleepMinutes = 23 * 60,
        chronotype = Chronotype.BALANCED,
        hasAfternoonDip = false,
      )

    assertEquals(EnergyBand.LOW, withDip[27].band)
    assertTrue(withoutDip[27].predictedEnergy > withDip[27].predictedEnergy)
  }
}
