package com.pulseflow.core.tasks

import com.pulseflow.core.classification.DefaultTaskClassifier
import com.pulseflow.core.classification.TaskClassifier
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.DeadlineUrgency
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.ReminderOffsetType
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskFilter
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.TaskSortOrder
import com.pulseflow.core.model.TaskStatus

sealed interface TaskValidationResult {
  data class Valid(
    val sanitizedTitle: String,
    val sanitizedNotes: String,
    val durationMinutes: Int,
  ) : TaskValidationResult

  data class Invalid(val error: TaskValidationError) : TaskValidationResult
}

enum class TaskValidationError {
  EMPTY_TITLE,
  TITLE_TOO_LONG,
  INVALID_DURATION,
  DEADLINE_REQUIRED_FOR_REMINDER,
}

data class TaskDistributionStats(
  val totalActiveCount: Int,
  val totalCompletedCount: Int,
  val totalActiveMinutes: Int,
  val countByLoad: Map<CognitiveLoad, Int>,
  val minutesByLoad: Map<CognitiveLoad, Int>,
  val countByPriority: Map<TaskPriority, Int>,
  val overdueCount: Int,
  val upcomingCount: Int,
) {
  fun loadShare(load: CognitiveLoad): Float =
    if (totalActiveCount == 0) 0f
    else (countByLoad[load] ?: 0).toFloat() / totalActiveCount.toFloat()

  fun durationShare(load: CognitiveLoad): Float =
    if (totalActiveMinutes == 0) 0f
    else (minutesByLoad[load] ?: 0).toFloat() / totalActiveMinutes.toFloat()
}

class TaskBoardManager(
  private val classifier: TaskClassifier = DefaultTaskClassifier(),
) {

  fun validateDraft(
    title: String,
    notes: String,
    durationMinutes: Int,
    deadlineMillis: Long?,
    reminderEnabled: Boolean,
    reminderOffset: ReminderOffsetType,
  ): TaskValidationResult {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
      return TaskValidationResult.Invalid(TaskValidationError.EMPTY_TITLE)
    }
    if (cleanTitle.length > MAX_TITLE_LENGTH) {
      return TaskValidationResult.Invalid(TaskValidationError.TITLE_TOO_LONG)
    }
    if (durationMinutes !in MIN_DURATION_MINUTES..MAX_DURATION_MINUTES) {
      return TaskValidationResult.Invalid(TaskValidationError.INVALID_DURATION)
    }
    if (
      reminderEnabled &&
        reminderOffset != ReminderOffsetType.ENERGY_WINDOW &&
        deadlineMillis == null
    ) {
      return TaskValidationResult.Invalid(TaskValidationError.DEADLINE_REQUIRED_FOR_REMINDER)
    }
    return TaskValidationResult.Valid(
      sanitizedTitle = cleanTitle,
      sanitizedNotes = notes.trim().take(MAX_NOTES_LENGTH),
      durationMinutes = durationMinutes,
    )
  }

  fun evaluateDeadlineUrgency(task: Task, nowMillis: Long): DeadlineUrgency {
    val deadline = task.deadlineMillis ?: return DeadlineUrgency.NONE
    if (task.isCompleted) return DeadlineUrgency.NONE
    val diff = deadline - nowMillis
    return when {
      diff < 0L -> DeadlineUrgency.OVERDUE
      diff <= UPCOMING_WINDOW_MILLIS -> DeadlineUrgency.UPCOMING
      else -> DeadlineUrgency.ON_TRACK
    }
  }

  fun filterAndSort(
    tasks: List<Task>,
    filter: TaskFilter,
    sortOrder: TaskSortOrder,
    nowMillis: Long,
  ): List<Task> {
    val filtered =
      when (filter) {
        TaskFilter.ACTIVE -> tasks.filter { !it.isCompleted }
        TaskFilter.COMPLETED -> tasks.filter { it.isCompleted }
        TaskFilter.ALL -> tasks
      }

    return when (sortOrder) {
      TaskSortOrder.SMART_PRIORITY ->
        filtered.sortedWith(
          compareBy<Task> { it.isCompleted }
            .thenByDescending { smartScore(it, nowMillis) }
            .thenBy { it.deadlineMillis ?: Long.MAX_VALUE }
            .thenByDescending { it.createdAtMillis }
        )
      TaskSortOrder.DEADLINE ->
        filtered.sortedWith(
          compareBy<Task> { it.isCompleted }
            .thenBy { it.deadlineMillis ?: Long.MAX_VALUE }
            .thenByDescending { it.priority.weight }
        )
      TaskSortOrder.IMPORTANCE ->
        filtered.sortedWith(
          compareBy<Task> { it.isCompleted }
            .thenByDescending { it.priority.weight }
            .thenBy { it.deadlineMillis ?: Long.MAX_VALUE }
        )
      TaskSortOrder.COGNITIVE_LOAD ->
        filtered.sortedWith(
          compareBy<Task> { it.isCompleted }
            .thenBy { loadOrder(it.load) }
            .thenByDescending { it.priority.weight }
        )
    }
  }

  fun summarizeDistribution(tasks: List<Task>, nowMillis: Long): TaskDistributionStats {
    val active = tasks.filter { !it.isCompleted }
    val completed = tasks.count { it.isCompleted }

    val countByLoad = CognitiveLoad.entries.associateWith { load -> active.count { it.load == load } }
    val minutesByLoad =
      CognitiveLoad.entries.associateWith { load ->
        active.filter { it.load == load }.sumOf { it.durationMinutes }
      }
    val countByPriority =
      TaskPriority.entries.associateWith { priority -> active.count { it.priority == priority } }

    var overdue = 0
    var upcoming = 0
    active.forEach { task ->
      when (evaluateDeadlineUrgency(task, nowMillis)) {
        DeadlineUrgency.OVERDUE -> overdue++
        DeadlineUrgency.UPCOMING -> upcoming++
        else -> Unit
      }
    }

    return TaskDistributionStats(
      totalActiveCount = active.size,
      totalCompletedCount = completed,
      totalActiveMinutes = active.sumOf { it.durationMinutes },
      countByLoad = countByLoad,
      minutesByLoad = minutesByLoad,
      countByPriority = countByPriority,
      overdueCount = overdue,
      upcomingCount = upcoming,
    )
  }

  fun recommendTasksForCurrentSlot(
    tasks: List<Task>,
    slot: EnergyProfileSlot?,
    nowMillis: Long,
    limit: Int = 3,
  ): List<Task> {
    val active = tasks.filter { !it.isCompleted }
    if (active.isEmpty()) return emptyList()
    val currentBand = slot?.band
    return active
      .sortedWith(
        compareByDescending<Task> { task ->
          val bandMatchBonus =
            if (currentBand != null && classifier.preferredBandFor(task.load) == currentBand) 100
            else 0
          bandMatchBonus + smartScore(task, nowMillis)
        }.thenBy { it.deadlineMillis ?: Long.MAX_VALUE }
      )
      .take(limit)
  }

  fun computeReminderTriggerMillis(
    task: Task,
    energyProfile: List<EnergyProfileSlot>,
    timeProvider: com.pulseflow.core.time.TimeProvider,
  ): Long? {
    val nowMillis = timeProvider.nowMillis()
    if (!task.reminderEnabled || task.isCompleted) return null

    if (task.reminderOffset == ReminderOffsetType.ENERGY_WINDOW) {
      if (energyProfile.size != EnergyProfileSlot.SLOTS_PER_DAY) return null
      val preferredBand = classifier.preferredBandFor(task.load)
      val candidates = mutableListOf<Pair<Long, EnergyProfileSlot>>()
      for (dayOffset in 0..1) {
        for (slot in energyProfile) {
          val trigger = timeProvider.timestampForSlot(dayOffset, slot.slotIndex)
          if (trigger > nowMillis + MIN_FUTURE_LEAD_MILLIS) {
            candidates.add(trigger to slot)
          }
        }
      }
      val matched = candidates.firstOrNull { (_, slot) -> slot.band == preferredBand }
      if (matched != null) return matched.first
      return candidates.maxByOrNull { (_, slot) -> slot.predictedEnergy }?.first
    }

    val deadline = task.deadlineMillis ?: return null
    val minutesBefore = task.reminderOffset.minutesBeforeDeadline ?: 0
    val trigger = deadline - minutesBefore * 60_000L
    return when {
      trigger > nowMillis -> trigger
      deadline > nowMillis -> nowMillis + IMMEDIATE_FALLBACK_LEAD_MILLIS
      else -> null
    }
  }

  fun computeReminderTriggerMillis(
    task: Task,
    energyProfile: List<EnergyProfileSlot>,
    dayStartMillis: Long,
    nowMillis: Long,
  ): Long? {
    if (!task.reminderEnabled || task.isCompleted) return null

    if (task.reminderOffset == ReminderOffsetType.ENERGY_WINDOW) {
      if (energyProfile.size != EnergyProfileSlot.SLOTS_PER_DAY) return null
      val preferredBand = classifier.preferredBandFor(task.load)
      val slotDurationMillis = EnergyProfileSlot.SLOT_DURATION_MINUTES * 60_000L
      val dayMillis = EnergyProfileSlot.SLOTS_PER_DAY * slotDurationMillis

      val candidates = mutableListOf<Pair<Long, EnergyProfileSlot>>()
      for (dayOffset in 0..1) {
        val base = dayStartMillis + dayOffset * dayMillis
        for (slot in energyProfile) {
          val trigger = base + slot.slotIndex * slotDurationMillis
          if (trigger > nowMillis + MIN_FUTURE_LEAD_MILLIS) {
            candidates.add(trigger to slot)
          }
        }
      }
      val matched = candidates.firstOrNull { (_, slot) -> slot.band == preferredBand }
      if (matched != null) return matched.first
      return candidates.maxByOrNull { (_, slot) -> slot.predictedEnergy }?.first
    }

    val deadline = task.deadlineMillis ?: return null
    val minutesBefore = task.reminderOffset.minutesBeforeDeadline ?: 0
    val trigger = deadline - minutesBefore * 60_000L
    return when {
      trigger > nowMillis -> trigger
      deadline > nowMillis -> nowMillis + IMMEDIATE_FALLBACK_LEAD_MILLIS
      else -> null
    }
  }

  private fun smartScore(task: Task, nowMillis: Long): Int {
    val urgencyBoost =
      when (evaluateDeadlineUrgency(task, nowMillis)) {
        DeadlineUrgency.OVERDUE -> 50
        DeadlineUrgency.UPCOMING -> 30
        DeadlineUrgency.ON_TRACK -> 10
        DeadlineUrgency.NONE -> 0
      }
    return task.priority.weight * 15 + urgencyBoost
  }

  private fun loadOrder(load: CognitiveLoad): Int =
    when (load) {
      CognitiveLoad.DEEP -> 0
      CognitiveLoad.MEDIUM -> 1
      CognitiveLoad.LIGHT -> 2
    }

  companion object {
    const val MAX_TITLE_LENGTH = 120
    const val MAX_NOTES_LENGTH = 500
    const val MIN_DURATION_MINUTES = 5
    const val MAX_DURATION_MINUTES = 480
    const val UPCOMING_WINDOW_MILLIS = 24L * 60L * 60L * 1000L
    private const val MIN_FUTURE_LEAD_MILLIS = 60_000L
    private const val IMMEDIATE_FALLBACK_LEAD_MILLIS = 15_000L
  }
}
