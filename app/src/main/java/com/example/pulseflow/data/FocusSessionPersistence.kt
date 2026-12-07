package com.example.pulseflow.data

import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.FocusTimerMode
import com.pulseflow.core.model.Task
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PersistedFocusSessionSnapshot(
  val taskId: String,
  val suggestedMinutes: Int,
  val plannedMinutes: Int,
  val timerMode: String,
  val isPaused: Boolean,
  val startedAtMillis: Long,
  val accumulatedElapsedMillis: Long,
  val activeSegmentStartedAtMillis: Long? = null,
  val energyBandAtStart: String,
  val showOutcomePicker: Boolean = false,
)

data class InterruptedFocusRecovery(
  val task: Task,
  val suggestedMinutes: Int,
  val plannedMinutes: Int,
  val remainingSeconds: Int,
  val elapsedSeconds: Int,
  val timerMode: FocusTimerMode,
  val startedAtMillis: Long,
  val accumulatedElapsedMillis: Long,
  val energyBandAtStart: EnergyBand,
  val expiredWhileAway: Boolean,
)

object FocusSessionSnapshotSerializer {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = false
  }

  fun encode(snapshot: PersistedFocusSessionSnapshot): String =
    json.encodeToString(snapshot)

  fun decodeOrNull(raw: String?): PersistedFocusSessionSnapshot? {
    if (raw.isNullOrBlank()) return null
    val parsed =
      runCatching { json.decodeFromString<PersistedFocusSessionSnapshot>(raw) }.getOrNull()
        ?: return null
    if (parsed.taskId.isBlank()) return null
    if (parsed.suggestedMinutes !in 5..180 || parsed.plannedMinutes !in 5..180) return null
    if (parsed.startedAtMillis <= 0L || parsed.accumulatedElapsedMillis < 0L) return null
    if (FocusTimerMode.entries.none { it.name == parsed.timerMode }) return null
    if (EnergyBand.entries.none { it.name == parsed.energyBandAtStart }) return null
    return parsed
  }

  fun reconstructRecovery(
    snapshot: PersistedFocusSessionSnapshot,
    task: Task,
    nowMillis: Long,
  ): InterruptedFocusRecovery {
    val mode = FocusTimerMode.valueOf(snapshot.timerMode)
    val band = EnergyBand.valueOf(snapshot.energyBandAtStart)
    val runningDelta =
      if (!snapshot.isPaused && !snapshot.showOutcomePicker && snapshot.activeSegmentStartedAtMillis != null) {
        (nowMillis - snapshot.activeSegmentStartedAtMillis).coerceAtLeast(0L)
      } else {
        0L
      }
    val totalElapsedMillis = (snapshot.accumulatedElapsedMillis + runningDelta).coerceAtLeast(0L)
    val totalElapsedSeconds = (totalElapsedMillis / 1_000L).toInt()
    val plannedSeconds = snapshot.plannedMinutes * 60

    return if (mode == FocusTimerMode.STOPWATCH) {
      InterruptedFocusRecovery(
        task = task,
        suggestedMinutes = snapshot.suggestedMinutes,
        plannedMinutes = snapshot.plannedMinutes,
        remainingSeconds = 0,
        elapsedSeconds = totalElapsedSeconds,
        timerMode = mode,
        startedAtMillis = snapshot.startedAtMillis,
        accumulatedElapsedMillis = totalElapsedMillis,
        energyBandAtStart = band,
        expiredWhileAway = snapshot.showOutcomePicker,
      )
    } else {
      val remaining = (plannedSeconds - totalElapsedSeconds).coerceAtLeast(0)
      val expired = snapshot.showOutcomePicker || remaining == 0
      InterruptedFocusRecovery(
        task = task,
        suggestedMinutes = snapshot.suggestedMinutes,
        plannedMinutes = snapshot.plannedMinutes,
        remainingSeconds = remaining,
        elapsedSeconds = if (expired) plannedSeconds.coerceAtLeast(totalElapsedSeconds) else totalElapsedSeconds,
        timerMode = mode,
        startedAtMillis = snapshot.startedAtMillis,
        accumulatedElapsedMillis = totalElapsedMillis,
        energyBandAtStart = band,
        expiredWhileAway = expired,
      )
    }
  }
}
