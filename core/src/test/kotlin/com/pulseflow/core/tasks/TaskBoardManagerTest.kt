package com.pulseflow.core.tasks

import com.pulseflow.core.energy.DefaultEnergyEngine
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.DeadlineUrgency
import com.pulseflow.core.model.ReminderOffsetType
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskFilter
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.TaskSortOrder
import com.pulseflow.core.model.TaskStatus
import com.pulseflow.core.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskBoardManagerTest {

  private val manager = TaskBoardManager()
  private val energyEngine = DefaultEnergyEngine()

  @Test
  fun `validateDraft rejects blank title and missing deadline for deadline-based reminder`() {
    val emptyTitle = manager.validateDraft(
      title = "   ",
      notes = "",
      durationMinutes = 25,
      deadlineMillis = null,
      reminderEnabled = false,
      reminderOffset = ReminderOffsetType.BEFORE_15_MIN,
    )
    assertTrue(emptyTitle is TaskValidationResult.Invalid)
    assertEquals(
      TaskValidationError.EMPTY_TITLE,
      (emptyTitle as TaskValidationResult.Invalid).error,
    )

    val missingDeadline = manager.validateDraft(
      title = "Ôn tập thuật toán",
      notes = "Chương đồ thị",
      durationMinutes = 45,
      deadlineMillis = null,
      reminderEnabled = true,
      reminderOffset = ReminderOffsetType.BEFORE_15_MIN,
    )
    assertTrue(missingDeadline is TaskValidationResult.Invalid)
    assertEquals(
      TaskValidationError.DEADLINE_REQUIRED_FOR_REMINDER,
      (missingDeadline as TaskValidationResult.Invalid).error,
    )
  }

  @Test
  fun `validateDraft allows ENERGY_WINDOW reminder without deadline`() {
    val valid = manager.validateDraft(
      title = "  Viết tài liệu kiến trúc  ",
      notes = "  Tập trung sáng  ",
      durationMinutes = 90,
      deadlineMillis = null,
      reminderEnabled = true,
      reminderOffset = ReminderOffsetType.ENERGY_WINDOW,
    )
    assertTrue(valid is TaskValidationResult.Valid)
    val ok = valid as TaskValidationResult.Valid
    assertEquals("Viết tài liệu kiến trúc", ok.sanitizedTitle)
    assertEquals("Tập trung sáng", ok.sanitizedNotes)
  }

  @Test
  fun `evaluateDeadlineUrgency distinguishes OVERDUE, UPCOMING, and ON_TRACK`() {
    val now = 1_700_000_000_000L
    val overdueTask = sampleTask("1", deadline = now - 60_000L)
    val upcomingTask = sampleTask("2", deadline = now + 2 * 60 * 60_000L)
    val laterTask = sampleTask("3", deadline = now + 72 * 60 * 60_000L)

    assertEquals(DeadlineUrgency.OVERDUE, manager.evaluateDeadlineUrgency(overdueTask, now))
    assertEquals(DeadlineUrgency.UPCOMING, manager.evaluateDeadlineUrgency(upcomingTask, now))
    assertEquals(DeadlineUrgency.ON_TRACK, manager.evaluateDeadlineUrgency(laterTask, now))
  }

  @Test
  fun `summarizeDistribution aggregates load counts, durations, priorities, and urgency`() {
    val now = 1_700_000_000_000L
    val tasks =
      listOf(
        sampleTask("1", load = CognitiveLoad.DEEP, duration = 90, priority = TaskPriority.URGENT, deadline = now - 10_000L),
        sampleTask("2", load = CognitiveLoad.MEDIUM, duration = 45, priority = TaskPriority.HIGH, deadline = now + 3_600_000L),
        sampleTask("3", load = CognitiveLoad.LIGHT, duration = 25, priority = TaskPriority.LOW),
        sampleTask("4", load = CognitiveLoad.DEEP, duration = 45, status = TaskStatus.COMPLETED),
      )

    val stats = manager.summarizeDistribution(tasks, now)
    assertEquals(3, stats.totalActiveCount)
    assertEquals(1, stats.totalCompletedCount)
    assertEquals(160, stats.totalActiveMinutes)
    assertEquals(1, stats.countByLoad[CognitiveLoad.DEEP])
    assertEquals(90, stats.minutesByLoad[CognitiveLoad.DEEP])
    assertEquals(1, stats.overdueCount)
    assertEquals(1, stats.upcomingCount)
    assertEquals(1, stats.countByPriority[TaskPriority.URGENT])
  }

  @Test
  fun `computeReminderTriggerMillis schedules deadline offset and energy window accurately`() {
    val dayStart = 1_700_000_000_000L
    val now = dayStart + 6 * 60 * 60_000L // 06:00
    val profile = energyEngine.buildInitialProfile(UserPreferences())

    val deadlineTask = sampleTask(
      id = "1",
      deadline = now + 2 * 60 * 60_000L,
      reminderEnabled = true,
      reminderOffset = ReminderOffsetType.BEFORE_15_MIN,
    )
    val trigger = manager.computeReminderTriggerMillis(deadlineTask, profile, dayStart, now)
    assertEquals(now + 105 * 60_000L, trigger)

    val energyTask = sampleTask(
      id = "2",
      load = CognitiveLoad.DEEP,
      reminderEnabled = true,
      reminderOffset = ReminderOffsetType.ENERGY_WINDOW,
    )
    val energyTrigger = manager.computeReminderTriggerMillis(energyTask, profile, dayStart, now)
    assertNotNull(energyTrigger)
    assertTrue(energyTrigger!! > now)

    val disabled = energyTask.copy(reminderEnabled = false)
    assertNull(manager.computeReminderTriggerMillis(disabled, profile, dayStart, now))
  }

  @Test
  fun `filterAndSort puts higher importance first when sorting by IMPORTANCE`() {
    val now = 1_700_000_000_000L
    val low = sampleTask("low", priority = TaskPriority.LOW)
    val urgent = sampleTask("urgent", priority = TaskPriority.URGENT)
    val result = manager.filterAndSort(listOf(low, urgent), TaskFilter.ACTIVE, TaskSortOrder.IMPORTANCE, now)
    assertEquals(listOf("urgent", "low"), result.map { it.id })
  }

  private fun sampleTask(
    id: String,
    load: CognitiveLoad = CognitiveLoad.MEDIUM,
    duration: Int = 45,
    priority: TaskPriority = TaskPriority.MEDIUM,
    deadline: Long? = null,
    status: TaskStatus = TaskStatus.PENDING,
    reminderEnabled: Boolean = false,
    reminderOffset: ReminderOffsetType = ReminderOffsetType.BEFORE_15_MIN,
  ) =
    Task(
      id = id,
      title = "Task $id",
      load = load,
      durationMinutes = duration,
      deadlineMillis = deadline,
      priority = priority,
      status = status,
      reminderEnabled = reminderEnabled,
      reminderOffset = reminderOffset,
      createdAtMillis = 1_000L,
      updatedAtMillis = 1_000L,
    )
}
