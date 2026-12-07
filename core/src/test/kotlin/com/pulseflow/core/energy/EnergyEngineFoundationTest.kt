package com.pulseflow.core.energy

import com.pulseflow.core.insights.DefaultRhythmInsightsEngine
import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.ConfidenceStage
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnergyEngineFoundationTest {

  private val engine = DefaultEnergyEngine()
  private val insights = DefaultRhythmInsightsEngine()

  @Test
  fun `initial profile always contains 48 half-hour slots`() {
    val profile = engine.buildInitialProfile(UserPreferences())
    assertEquals(EnergyProfileSlot.SLOTS_PER_DAY, profile.size)
    assertEquals(0, profile.first().slotIndex)
    assertEquals(47, profile.last().slotIndex)
  }

  @Test
  fun `optional post-lunch low window produces LOW energy band`() {
    val prefs = UserPreferences(
      wakeMinutesFromMidnight = 6 * 60 + 30,
      sleepMinutesFromMidnight = 23 * 60,
      lowEnergyStartMinutes = 13 * 60,
      lowEnergyEndMinutes = 14 * 60 + 30,
    )
    val profile = engine.buildInitialProfile(prefs)
    val slot1300 = profile[26] // 13:00
    assertEquals(EnergyBand.LOW, slot1300.band)
  }

  @Test
  fun `conservative EMA check-in adjusts energy gradually without overreacting`() {
    val initial = engine.buildInitialProfile(UserPreferences())
    val targetSlot = 18 // 09:00
    val before = initial[targetSlot].predictedEnergy

    val updated = engine.applyCheckIn(initial, targetSlot, CheckInFeeling.TIRED, alpha = 0.25f)
    val after = updated[targetSlot].predictedEnergy

    assertTrue(after < before)
    assertTrue(after > CheckInFeeling.TIRED.observedScore)
  }

  @Test
  fun `confidence stages follow observation day thresholds`() {
    assertEquals(ConfidenceStage.LEARNING, insights.confidenceStageFor(0))
    assertEquals(ConfidenceStage.LEARNING, insights.confidenceStageFor(4))
    assertEquals(ConfidenceStage.PRELIMINARY, insights.confidenceStageFor(5))
    assertEquals(ConfidenceStage.PRELIMINARY, insights.confidenceStageFor(13))
    assertEquals(ConfidenceStage.PERSONALIZED, insights.confidenceStageFor(14))
  }
}
