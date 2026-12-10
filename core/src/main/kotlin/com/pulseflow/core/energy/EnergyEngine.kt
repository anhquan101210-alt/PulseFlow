package com.pulseflow.core.energy

import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.UserPreferences
import java.time.ZoneId

interface EnergyEngine {
  fun buildInitialProfile(preferences: UserPreferences): List<EnergyProfileSlot>

  fun buildProfile(
    preferences: UserPreferences,
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): List<EnergyProfileSlot> = buildInitialProfile(preferences)

  fun applyCheckIn(
    profile: List<EnergyProfileSlot>,
    slotIndex: Int,
    feeling: CheckInFeeling,
    alpha: Float = DEFAULT_ALPHA,
  ): List<EnergyProfileSlot>

  fun classifyBand(predictedEnergy: Float): EnergyBand

  companion object {
    const val DEFAULT_ALPHA = 0.25f
    const val PEAK_THRESHOLD = 0.72f
    const val STABLE_THRESHOLD = 0.45f
    const val CONFIDENCE_SAMPLE_K = 4.0f
  }
}

typealias DefaultEnergyEngine = PulseEnergyEngine

