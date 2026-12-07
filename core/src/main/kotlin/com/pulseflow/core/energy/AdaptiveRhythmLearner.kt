package com.pulseflow.core.energy

import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.FocusSessionRecord
import com.pulseflow.core.model.SessionOutcome
import com.pulseflow.core.model.UserPreferences
import com.pulseflow.core.time.TimeProvider
import kotlin.math.pow

class AdaptiveRhythmLearner {

  fun computeRecencyDecay(
    lastObservedTimestampMillis: Long?,
    nowMillis: Long,
  ): Float {
    if (lastObservedTimestampMillis == null || lastObservedTimestampMillis <= 0L || nowMillis <= 0L) {
      return 1f
    }
    val elapsedMillis = (nowMillis - lastObservedTimestampMillis).coerceAtLeast(0L)
    if (elapsedMillis == 0L) return 1f
    val daysElapsed = elapsedMillis.toDouble() / MILLIS_PER_DAY_DOUBLE
    return 0.5.pow(daysElapsed / RECENCY_HALF_LIFE_DAYS).toFloat().coerceIn(0.05f, 1f)
  }

  fun applyRecencyDecay(
    deltas: List<Float>,
    lastObservedTimestampMillis: Long?,
    nowMillis: Long,
  ): List<Float> {
    val decay = computeRecencyDecay(lastObservedTimestampMillis, nowMillis)
    return normalizeDeltas(deltas).map { (it * decay).coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA) }
  }

  fun normalizeDeltas(deltas: List<Float>): List<Float> =
    List(EnergyProfileSlot.SLOTS_PER_DAY) { idx ->
      deltas.getOrElse(idx) { 0f }
        .coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA)
    }

  fun recordCheckIn(
    currentDeltas: List<Float>,
    slotIndex: Int,
    feeling: CheckInFeeling,
    lastObservedTimestampMillis: Long? = null,
    nowMillis: Long = 0L,
  ): List<Float> {
    val clampedSlot = slotIndex.coerceIn(0, EnergyProfileSlot.SLOTS_PER_DAY - 1)
    val baseDeltas =
      if (lastObservedTimestampMillis != null && nowMillis > 0L) {
        applyRecencyDecay(currentDeltas, lastObservedTimestampMillis, nowMillis).toMutableList()
      } else {
        normalizeDeltas(currentDeltas).toMutableList()
      }
    val step =
      when (feeling) {
        CheckInFeeling.ENERGIZED -> 0.045f
        CheckInFeeling.NORMAL -> 0.006f
        CheckInFeeling.TIRED -> -0.050f
      }

    applyWeightedSpread(
      deltas = baseDeltas,
      centerSlot = clampedSlot,
      centerStep = step,
      spreadNeighbors = true,
    )
    return baseDeltas
  }

  fun recordFocusSession(
    currentDeltas: List<Float>,
    session: FocusSessionRecord,
    timeProvider: TimeProvider,
    lastObservedTimestampMillis: Long? = null,
  ): List<Float> {
    val startSlot = timeProvider.slotIndexFor(session.startedAtMillis)
    val slotSpan =
      ((session.actualMinutes.coerceAtLeast(15) + 14) / EnergyProfileSlot.SLOT_DURATION_MINUTES)
        .coerceIn(1, 4)
    val step =
      when (session.outcome) {
        SessionOutcome.COMPLETED -> 0.040f
        SessionOutcome.PARTIAL -> 0.010f
        SessionOutcome.OVERLOADED -> -0.055f
      }

    val baseDeltas =
      if (lastObservedTimestampMillis != null) {
        applyRecencyDecay(currentDeltas, lastObservedTimestampMillis, session.endedAtMillis).toMutableList()
      } else {
        normalizeDeltas(currentDeltas).toMutableList()
      }
    val perSlotStep = step / slotSpan.toFloat().coerceAtLeast(1f) * 1.15f

    for (offset in 0 until slotSpan) {
      val slot = (startSlot + offset) % EnergyProfileSlot.SLOTS_PER_DAY
      applyWeightedSpread(
        deltas = baseDeltas,
        centerSlot = slot,
        centerStep = perSlotStep,
        spreadNeighbors = offset == 0 || offset == slotSpan - 1,
      )
    }
    return baseDeltas
  }

  fun smoothDeltas(deltas: List<Float>): List<Float> {
    val normalized = normalizeDeltas(deltas)
    val count = EnergyProfileSlot.SLOTS_PER_DAY
    return List(count) { idx ->
      val prev = normalized[(idx - 1 + count) % count]
      val curr = normalized[idx]
      val next = normalized[(idx + 1) % count]
      (prev * 0.18f + curr * 0.64f + next * 0.18f)
        .coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA)
    }
  }

  fun resetLearnedDeltas(): List<Float> = UserPreferences.emptyObservedDeltas()

  private fun applyWeightedSpread(
    deltas: MutableList<Float>,
    centerSlot: Int,
    centerStep: Float,
    spreadNeighbors: Boolean,
  ) {
    val count = EnergyProfileSlot.SLOTS_PER_DAY
    val offsetsAndWeights =
      if (spreadNeighbors) {
        listOf(-2 to 0.18f, -1 to 0.50f, 0 to 1.0f, 1 to 0.50f, 2 to 0.18f)
      } else {
        listOf(0 to 1.0f)
      }

    offsetsAndWeights.forEach { (offset, weight) ->
      val target = (centerSlot + offset + count) % count
      val updated = (deltas[target] + centerStep * weight)
        .coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA)
      deltas[target] = updated
    }
  }

  companion object {
    const val RECENCY_HALF_LIFE_DAYS = 7.0
    private const val MILLIS_PER_DAY_DOUBLE = 86_400_000.0
  }
}
