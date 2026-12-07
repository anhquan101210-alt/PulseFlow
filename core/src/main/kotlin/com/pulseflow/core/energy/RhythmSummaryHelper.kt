package com.pulseflow.core.energy

import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.RhythmLearningState
import com.pulseflow.core.model.UserPreferences
import kotlin.math.abs

data class EnergyTimeWindow(
  val startSlot: Int,
  val endSlotExclusive: Int,
  val band: EnergyBand,
  val isRelaxation: Boolean,
)

data class DailyRhythmSummary(
  val peakWindows: List<EnergyTimeWindow>,
  val relaxationWindows: List<EnergyTimeWindow>,
  val currentBand: EnergyBand,
  val isCurrentRelaxation: Boolean,
  val learningState: RhythmLearningState,
  val totalObservedSamples: Int,
  val adaptedSlotCount: Int,
  val learningProgress: Float,
)

class RhythmSummaryHelper {

  fun summarize(
    profile: List<EnergyProfileSlot>,
    preferences: UserPreferences,
    currentSlotIndex: Int,
  ): DailyRhythmSummary {
    val clampedCurrent =
      currentSlotIndex.coerceIn(0, (profile.size - 1).coerceAtLeast(0))
    val currentSlot = profile.getOrNull(clampedCurrent)

    val peakWindows =
      extractMergedWindows(
        profile = profile,
        predicate = { it.isAwake && it.band == EnergyBand.PEAK },
        band = EnergyBand.PEAK,
        isRelaxation = false,
      )

    val relaxationWindows =
      extractMergedWindows(
        profile = profile,
        predicate = { it.isAwake && it.isRelaxationWindow },
        band = EnergyBand.LOW,
        isRelaxation = true,
      )

    val totalSamples = preferences.totalObservedSamples
    val adaptedSlots = preferences.observedSlotDelta.count { abs(it) >= 0.008f }
    val learningState =
      when {
        totalSamples <= 0 && adaptedSlots == 0 -> RhythmLearningState.INITIAL_ESTIMATE
        totalSamples < PERSONALIZED_SAMPLE_THRESHOLD -> RhythmLearningState.ADAPTING
        else -> RhythmLearningState.PERSONALIZED
      }
    val progress =
      (totalSamples.toFloat() / PERSONALIZED_SAMPLE_THRESHOLD.toFloat()).coerceIn(0f, 1f)

    return DailyRhythmSummary(
      peakWindows = peakWindows,
      relaxationWindows = relaxationWindows,
      currentBand = currentSlot?.band ?: EnergyBand.STABLE,
      isCurrentRelaxation = currentSlot?.isRelaxationWindow ?: false,
      learningState = learningState,
      totalObservedSamples = totalSamples,
      adaptedSlotCount = adaptedSlots,
      learningProgress = progress,
    )
  }

  private fun extractMergedWindows(
    profile: List<EnergyProfileSlot>,
    predicate: (EnergyProfileSlot) -> Boolean,
    band: EnergyBand,
    isRelaxation: Boolean,
  ): List<EnergyTimeWindow> {
    if (profile.isEmpty()) return emptyList()
    val windows = mutableListOf<EnergyTimeWindow>()
    var runStart: Int? = null

    profile.forEachIndexed { idx, slot ->
      val start = runStart
      if (predicate(slot)) {
        if (start == null) {
          runStart = idx
        }
      } else if (start != null) {
        windows.add(
          EnergyTimeWindow(
            startSlot = start,
            endSlotExclusive = idx,
            band = band,
            isRelaxation = isRelaxation,
          )
        )
        runStart = null
      }
    }

    val trailingStart = runStart
    if (trailingStart != null) {
      windows.add(
        EnergyTimeWindow(
          startSlot = trailingStart,
          endSlotExclusive = profile.size,
          band = band,
          isRelaxation = isRelaxation,
        )
      )
    }

    return windows
  }

  private companion object {
    const val PERSONALIZED_SAMPLE_THRESHOLD = 10
  }
}
