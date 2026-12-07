package com.pulseflow.core.tasks

import com.pulseflow.core.classification.DefaultTaskClassifier
import com.pulseflow.core.classification.TaskClassifier
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.DurationPreset
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.FocusSessionRecord
import com.pulseflow.core.model.RecoveryOptionType
import com.pulseflow.core.model.RecoverySuggestion
import com.pulseflow.core.model.ReminderOffsetType
import com.pulseflow.core.model.SessionOutcome
import com.pulseflow.core.model.TaskItem
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.TaskStatus

class FocusSessionLogic {

  fun suggestedDurationMinutes(task: TaskItem): Int =
    when (task.load) {
      CognitiveLoad.DEEP ->
        when {
          task.durationMinutes >= 75 -> DurationPreset.DEEP_90.minutes
          task.durationMinutes >= 35 -> DurationPreset.MEDIUM_45.minutes
          else -> DurationPreset.SHORT_25.minutes
        }
      CognitiveLoad.MEDIUM ->
        if (task.durationMinutes >= 60) DurationPreset.MEDIUM_45.minutes
        else if (task.durationMinutes <= 30) DurationPreset.SHORT_25.minutes
        else DurationPreset.MEDIUM_45.minutes
      CognitiveLoad.LIGHT -> DurationPreset.SHORT_25.minutes
    }

  fun createSessionRecord(
    sessionId: String,
    task: TaskItem,
    plannedMinutes: Int,
    elapsedSeconds: Int,
    startedAtMillis: Long,
    endedAtMillis: Long,
    outcome: SessionOutcome,
    energyBandAtStart: EnergyBand,
  ): FocusSessionRecord {
    val actualMinutes = (elapsedSeconds / 60).coerceAtLeast(if (elapsedSeconds > 0) 1 else 0)
    return FocusSessionRecord(
      id = sessionId,
      taskId = task.id,
      plannedMinutes = plannedMinutes.coerceAtLeast(1),
      actualMinutes = actualMinutes,
      startedAtMillis = startedAtMillis,
      endedAtMillis = endedAtMillis.coerceAtLeast(startedAtMillis),
      outcome = outcome,
      energyBandAtStart = energyBandAtStart,
    )
  }

  fun applyOutcomeToTask(
    task: TaskItem,
    outcome: SessionOutcome,
    nowMillis: Long,
  ): TaskItem =
    when (outcome) {
      SessionOutcome.COMPLETED ->
        task.copy(
          status = TaskStatus.COMPLETED,
          completedAtMillis = nowMillis,
          updatedAtMillis = nowMillis,
        )
      SessionOutcome.PARTIAL ->
        task.copy(
          status = TaskStatus.IN_PROGRESS,
          updatedAtMillis = nowMillis,
        )
      SessionOutcome.OVERLOADED ->
        task.copy(
          status = TaskStatus.POSTPONED,
          updatedAtMillis = nowMillis,
        )
    }
}

class PlanRecoveryEngine(
  private val classifier: TaskClassifier = DefaultTaskClassifier(),
) {

  fun selectCandidatesForLowerLoad(
    tasks: List<TaskItem>,
    nowMillis: Long,
  ): List<TaskItem> {
    val active = tasks.filter { !it.isCompleted }
    if (active.isEmpty()) return emptyList()

    // Prioritize overdue or heavy non-urgent tasks first while preserving urgent tasks if possible.
    val missedOrHeavy =
      active.filter { task ->
        val isMissed = task.deadlineMillis != null && task.deadlineMillis < nowMillis
        isMissed || task.load != CognitiveLoad.LIGHT
      }
    val pool = missedOrHeavy.ifEmpty { active }
    return pool.sortedWith(
      compareByDescending<TaskItem> {
        it.deadlineMillis != null && it.deadlineMillis < nowMillis
      }
        .thenByDescending { it.load == CognitiveLoad.DEEP }
        .thenBy { it.priority.weight }
        .thenBy { it.deadlineMillis ?: Long.MAX_VALUE }
    )
  }

  fun buildSuggestions(
    task: TaskItem,
    energyProfile: List<EnergyProfileSlot>,
    timeProvider: com.pulseflow.core.time.TimeProvider,
  ): List<RecoverySuggestion> {
    val preferredBand = classifier.preferredBandFor(task.load)
    val targetSlotIndex = selectTomorrowAwakeSlotIndex(energyProfile, preferredBand)
    val tomorrowTargetMillis = timeProvider.timestampForSlot(dayOffset = 1, slotIndex = targetSlotIndex)

    return buildSuggestionsWithTarget(task, preferredBand, targetSlotIndex, tomorrowTargetMillis)
  }

  fun buildSuggestions(
    task: TaskItem,
    energyProfile: List<EnergyProfileSlot>,
    tomorrowStartMillis: Long,
  ): List<RecoverySuggestion> {
    val preferredBand = classifier.preferredBandFor(task.load)
    val targetSlotIndex = selectTomorrowAwakeSlotIndex(energyProfile, preferredBand)
    val slotDurationMillis = EnergyProfileSlot.SLOT_DURATION_MINUTES * 60_000L
    val tomorrowTargetMillis = tomorrowStartMillis + targetSlotIndex * slotDurationMillis

    return buildSuggestionsWithTarget(task, preferredBand, targetSlotIndex, tomorrowTargetMillis)
  }

  private fun selectTomorrowAwakeSlotIndex(
    energyProfile: List<EnergyProfileSlot>,
    preferredBand: EnergyBand,
  ): Int {
    if (energyProfile.isEmpty()) return 18
    val awakeSlots = energyProfile.filter { it.isAwake }
    val basePool =
      if (awakeSlots.isNotEmpty()) {
        val daytimeAwake = awakeSlots.filter { it.slotIndex >= EARLY_MORNING_CUTOFF_SLOT }
        daytimeAwake.ifEmpty { awakeSlots }
      } else {
        energyProfile.filter { it.slotIndex in 14..42 }.ifEmpty { energyProfile }
      }

    val matchingBand =
      basePool
        .filter { it.band == preferredBand }
        .maxByOrNull { it.predictedEnergy }
    val bestAwake =
      matchingBand
        ?: basePool.maxByOrNull { it.predictedEnergy }
    return bestAwake?.slotIndex ?: 18
  }

  private fun buildSuggestionsWithTarget(
    task: TaskItem,
    preferredBand: EnergyBand,
    targetSlotIndex: Int,
    tomorrowTargetMillis: Long,
  ): List<RecoverySuggestion> {
    val bandLabel =
      when (preferredBand) {
        EnergyBand.PEAK -> "Sung sức"
        EnergyBand.STABLE -> "Ổn định"
        EnergyBand.LOW -> "Nhẹ nhàng"
      }
    val rescheduleSuggestion =
      RecoverySuggestion(
        task = task,
        optionType = RecoveryOptionType.RESCHEDULE_TOMORROW,
        targetDeadlineMillis = tomorrowTargetMillis,
        targetSlotIndex = targetSlotIndex,
        resultingDurationMinutes = task.durationMinutes,
        resultingLoad = task.load,
        reasonSummary = "Dời sang khung $bandLabel tỉnh táo ngày mai",
      )

    val lightDuration = minOf(task.durationMinutes, DurationPreset.SHORT_25.minutes)
    val convertSuggestion =
      RecoverySuggestion(
        task = task,
        optionType = RecoveryOptionType.CONVERT_TO_LIGHT,
        targetDeadlineMillis = task.deadlineMillis,
        targetSlotIndex = null,
        resultingDurationMinutes = lightDuration,
        resultingLoad = CognitiveLoad.LIGHT,
        reasonSummary = "Chuyển thành việc nhẹ ($lightDuration phút) để giữ đà mà không quá sức",
      )

    return listOf(rescheduleSuggestion, convertSuggestion)
  }

  private companion object {
    const val EARLY_MORNING_CUTOFF_SLOT = 10 // 05:00
  }

  fun applyRecovery(
    task: TaskItem,
    suggestion: RecoverySuggestion,
    nowMillis: Long,
  ): TaskItem =
    when (suggestion.optionType) {
      RecoveryOptionType.RESCHEDULE_TOMORROW ->
        task.copy(
          deadlineMillis = suggestion.targetDeadlineMillis,
          status = TaskStatus.POSTPONED,
          reminderEnabled = true,
          reminderOffset = ReminderOffsetType.BEFORE_15_MIN,
          updatedAtMillis = nowMillis,
        )
      RecoveryOptionType.CONVERT_TO_LIGHT -> {
        val compactNotePrefix = "[Bước nhẹ] "
        val updatedNotes =
          if (task.notes.startsWith(compactNotePrefix) || task.notes.isBlank()) {
            if (task.notes.isBlank()) "Chia nhỏ thành bước nhẹ dễ bắt đầu."
            else task.notes
          } else {
            compactNotePrefix + task.notes
          }
        task.copy(
          load = CognitiveLoad.LIGHT,
          durationMinutes = suggestion.resultingDurationMinutes,
          notes = updatedNotes.take(TaskBoardManager.MAX_NOTES_LENGTH),
          status = TaskStatus.PENDING,
          updatedAtMillis = nowMillis,
        )
      }
    }
}

data class FitNowFilterResult(
  val exactMatches: List<TaskItem>,
  val fallbackSuggestions: List<TaskItem>,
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
}
