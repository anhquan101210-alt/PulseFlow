package com.pulseflow.core.tasks

import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.DurationPreset
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.TaskItem
import com.pulseflow.core.model.TaskPriority

data class FitNowFilterResult(
  val exactMatches: List<TaskItem>,
  val fallbackSuggestions: List<TaskItem>,
)

data class RankedFitTask(
  val task: TaskItem,
  val score: Float,
  val fitsRemainingWindow: Boolean,
  val remainingWindowMinutes: Int,
  val reasonSummary: String,
)

class FitNowFilter {

  fun filterMatchingTasks(
    tasks: List<TaskItem>,
    currentBand: EnergyBand,
  ): List<TaskItem> {
    val active = tasks.filter { !it.isCompleted }
    return when (currentBand) {
      EnergyBand.PEAK ->
        active.filter { it.load == CognitiveLoad.DEEP }
      EnergyBand.STABLE ->
        active.filter { it.load == CognitiveLoad.MEDIUM }
      EnergyBand.LOW ->
        active.filter {
          it.load == CognitiveLoad.LIGHT || it.durationMinutes <= DurationPreset.SHORT_25.minutes
        }
    }
  }

  fun filterWithFallback(
    tasks: List<TaskItem>,
    currentBand: EnergyBand,
    fallbackLimit: Int = 2,
  ): FitNowFilterResult {
    val active = tasks.filter { !it.isCompleted }
    val exactMatches = filterMatchingTasks(active, currentBand)
    if (exactMatches.isNotEmpty() || fallbackLimit <= 0) {
      return FitNowFilterResult(
        exactMatches = exactMatches,
        fallbackSuggestions = emptyList(),
      )
    }

    val lightOrShort =
      active
        .filter { it.load == CognitiveLoad.LIGHT || it.durationMinutes <= 30 }
        .sortedWith(
          compareByDescending<TaskItem> { it.load == CognitiveLoad.LIGHT }
            .thenBy { it.durationMinutes }
            .thenByDescending { it.priority.weight }
            .thenBy { it.deadlineMillis ?: Long.MAX_VALUE }
        )
        .take(fallbackLimit)

    return FitNowFilterResult(
      exactMatches = emptyList(),
      fallbackSuggestions = lightOrShort,
    )
  }

  /**
   * Computes remaining minutes in the current contiguous EnergyBand window on the 48-slot ring.
   */
  fun remainingBandWindowMinutes(
    profile: List<EnergyProfileSlot>,
    currentSlotIndex: Int,
    minutesOfDay: Int,
  ): Int {
    if (profile.size != EnergyProfileSlot.SLOTS_PER_DAY) return EnergyProfileSlot.SLOT_DURATION_MINUTES
    val clampedSlot = currentSlotIndex.coerceIn(0, EnergyProfileSlot.SLOTS_PER_DAY - 1)
    val currentSlot = profile[clampedSlot]
    val targetBand = currentSlot.band
    val slotDuration = EnergyProfileSlot.SLOT_DURATION_MINUTES
    val slotMinuteOffset = ((minutesOfDay % slotDuration) + slotDuration) % slotDuration
    var remainingMinutes = (slotDuration - slotMinuteOffset).coerceIn(1, slotDuration)

    for (step in 1 until EnergyProfileSlot.SLOTS_PER_DAY) {
      val nextSlot = profile[(clampedSlot + step) % EnergyProfileSlot.SLOTS_PER_DAY]
      if (!nextSlot.isAwake || nextSlot.band != targetBand) {
        break
      }
      remainingMinutes += slotDuration
    }
    return remainingMinutes
  }

  /**
   * Multi-factor scoring ranking active tasks by:
   * 1) Cognitive load match with current energy state (plus light-task boost during wind-down/recovery)
   * 2) Remaining duration of current energy band window before decline
   * 3) Deadline urgency and task priority
   */
  fun rankTasksForCurrentEnergy(
    tasks: List<TaskItem>,
    profile: List<EnergyProfileSlot>,
    currentSlotIndex: Int,
    minutesOfDay: Int,
    nowMillis: Long,
    isPreSleepWindDown: Boolean = false,
    isPostFocusRecovery: Boolean = false,
  ): List<RankedFitTask> {
    val active = tasks.filter { !it.isCompleted }
    if (active.isEmpty()) return emptyList()

    val currentSlot =
      profile.getOrNull(currentSlotIndex.coerceIn(0, EnergyProfileSlot.SLOTS_PER_DAY - 1))
    val currentBand = currentSlot?.band ?: EnergyBand.STABLE
    val isRelaxation = currentSlot?.isRelaxationWindow == true || currentBand == EnergyBand.LOW
    val remainingWindowMinutes =
      remainingBandWindowMinutes(
        profile = profile,
        currentSlotIndex = currentSlotIndex,
        minutesOfDay = minutesOfDay,
      )

    return active
      .map { task ->
        val cognitiveScore =
          scoreCognitiveFit(
            load = task.load,
            currentBand = currentBand,
            isRelaxation = isRelaxation,
            isPreSleepWindDown = isPreSleepWindDown,
            isPostFocusRecovery = isPostFocusRecovery,
          )
        val fitsWindow = task.durationMinutes <= remainingWindowMinutes
        val durationScore =
          scoreDurationFit(
            durationMinutes = task.durationMinutes,
            load = task.load,
            remainingWindowMinutes = remainingWindowMinutes,
          )
        val urgencyScore = scoreUrgencyAndPriority(task, nowMillis)
        val totalScore = cognitiveScore + durationScore + urgencyScore

        val reason =
          when {
            isPreSleepWindDown && task.load == CognitiveLoad.LIGHT ->
              "Nhẹ nhàng trước giờ nghỉ"
            isPostFocusRecovery && task.load == CognitiveLoad.LIGHT ->
              "Phục hồi nhẹ sau phiên sâu"
            fitsWindow ->
              "Vừa khung còn ${remainingWindowMinutes}p"
            else ->
              "Ưu tiên theo nhịp năng lượng"
          }

        RankedFitTask(
          task = task,
          score = totalScore,
          fitsRemainingWindow = fitsWindow,
          remainingWindowMinutes = remainingWindowMinutes,
          reasonSummary = reason,
        )
      }
      .sortedWith(
        compareByDescending<RankedFitTask> { it.score }
          .thenByDescending { it.fitsRemainingWindow }
          .thenBy { it.task.durationMinutes }
          .thenBy { it.task.deadlineMillis ?: Long.MAX_VALUE }
      )
  }

  private fun scoreCognitiveFit(
    load: CognitiveLoad,
    currentBand: EnergyBand,
    isRelaxation: Boolean,
    isPreSleepWindDown: Boolean,
    isPostFocusRecovery: Boolean,
  ): Float {
    if (isPreSleepWindDown || isPostFocusRecovery || isRelaxation) {
      return when (load) {
        CognitiveLoad.LIGHT -> 48f
        CognitiveLoad.MEDIUM -> 12f
        CognitiveLoad.DEEP -> -32f
      }
    }
    return when (currentBand) {
      EnergyBand.PEAK ->
        when (load) {
          CognitiveLoad.DEEP -> 46f
          CognitiveLoad.MEDIUM -> 22f
          CognitiveLoad.LIGHT -> 8f
        }
      EnergyBand.STABLE ->
        when (load) {
          CognitiveLoad.MEDIUM -> 46f
          CognitiveLoad.LIGHT -> 26f
          CognitiveLoad.DEEP -> 10f
        }
      EnergyBand.LOW ->
        when (load) {
          CognitiveLoad.LIGHT -> 48f
          CognitiveLoad.MEDIUM -> 16f
          CognitiveLoad.DEEP -> -24f
        }
    }
  }

  private fun scoreDurationFit(
    durationMinutes: Int,
    load: CognitiveLoad,
    remainingWindowMinutes: Int,
  ): Float {
    val diff = durationMinutes - remainingWindowMinutes
    return when {
      diff <= 0 -> {
        val cleanHeadroomBonus = if (durationMinutes <= 30) 6f else 2f
        26f + cleanHeadroomBonus
      }
      diff <= 15 -> 8f
      else -> {
        val overflowFactor = ((diff - 15).toFloat() / 30f).coerceIn(0.25f, 1.5f)
        val penaltyMultiplier = if (load == CognitiveLoad.LIGHT) 8f else 18f
        -(penaltyMultiplier * overflowFactor)
      }
    }
  }

  private fun scoreUrgencyAndPriority(
    task: TaskItem,
    nowMillis: Long,
  ): Float {
    val priorityScore =
      when (task.priority) {
        TaskPriority.URGENT -> 18f
        TaskPriority.HIGH -> 14f
        TaskPriority.MEDIUM -> 7f
        TaskPriority.LOW -> 2f
      }
    val deadline = task.deadlineMillis ?: return priorityScore
    val diffMillis = deadline - nowMillis
    val urgencyScore =
      when {
        diffMillis < 0L -> 20f
        diffMillis <= 6L * 60L * 60_000L -> 15f
        diffMillis <= 24L * 60L * 60_000L -> 9f
        else -> 3f
      }
    return priorityScore + urgencyScore
  }
}
