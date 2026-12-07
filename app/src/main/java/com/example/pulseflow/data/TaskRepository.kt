package com.example.pulseflow.data

import android.content.Context
import com.example.pulseflow.data.local.FocusSessionDao
import com.example.pulseflow.data.local.PulseFlowDatabase
import com.example.pulseflow.data.local.TaskDao
import com.example.pulseflow.data.local.toDomain
import com.example.pulseflow.data.local.toEntity
import com.example.pulseflow.data.reminder.TaskReminderScheduler
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.example.pulseflow.widget.PulseFlowWidgetUpdater
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.FocusSessionRecord
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskStatus
import com.pulseflow.core.time.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TaskRepository(
  private val taskDao: TaskDao,
  private val focusSessionDao: FocusSessionDao,
  private val reminderScheduler: TaskReminderScheduler,
  private val timeProvider: TimeProvider = AndroidTimeProvider(),
  private val appContext: Context? = null,
  private val database: PulseFlowDatabase? = null,
) {
  val tasksFlow: Flow<List<Task>> =
    taskDao.observeAllTasks().map { entities -> entities.map { it.toDomain() } }

  val focusSessionsFlow: Flow<List<FocusSessionRecord>> =
    focusSessionDao.observeAllSessions().map { entities -> entities.map { it.toDomain() } }

  suspend fun saveTask(
    task: Task,
    energyProfile: List<EnergyProfileSlot>,
  ) {
    taskDao.upsertTask(task.toEntity())
    reminderScheduler.scheduleOrCancel(task, energyProfile)
    appContext?.let { PulseFlowWidgetUpdater.requestUpdate(it) }
  }

  suspend fun recordFocusSessionAndUpdateTask(
    session: FocusSessionRecord,
    updatedTask: Task,
    energyProfile: List<EnergyProfileSlot>,
  ) {
    focusSessionDao.insertSession(session.toEntity())
    taskDao.upsertTask(updatedTask.toEntity())
    reminderScheduler.scheduleOrCancel(updatedTask, energyProfile)
    appContext?.let { PulseFlowWidgetUpdater.requestUpdate(it) }
  }

  suspend fun toggleCompletion(
    task: Task,
    energyProfile: List<EnergyProfileSlot>,
  ) {
    val now = timeProvider.nowMillis()
    val updated =
      if (task.isCompleted) {
        task.copy(
          status = TaskStatus.PENDING,
          completedAtMillis = null,
          updatedAtMillis = now,
        )
      } else {
        task.copy(
          status = TaskStatus.COMPLETED,
          completedAtMillis = now,
          updatedAtMillis = now,
        )
      }
    taskDao.upsertTask(updated.toEntity())
    reminderScheduler.scheduleOrCancel(updated, energyProfile)
    appContext?.let { PulseFlowWidgetUpdater.requestUpdate(it) }
  }

  suspend fun resyncAllActiveReminders(energyProfile: List<EnergyProfileSlot>) {
    val tasks = tasksFlow.first()
    tasks.forEach { task ->
      if (!task.isCompleted && task.reminderEnabled) {
        reminderScheduler.scheduleOrCancel(task, energyProfile)
      }
    }
  }

  suspend fun deleteTask(taskId: String) {
    taskDao.deleteTaskById(taskId)
    reminderScheduler.cancel(taskId)
    appContext?.let { PulseFlowWidgetUpdater.requestUpdate(it) }
  }

  suspend fun replaceAllData(
    tasks: List<Task>,
    sessions: List<FocusSessionRecord>,
    energyProfile: List<EnergyProfileSlot>,
  ) {
    val existingTasks = tasksFlow.first()
    existingTasks.forEach { oldTask ->
      reminderScheduler.cancel(oldTask.id)
    }

    val taskEntities = tasks.map { it.toEntity() }
    val sessionEntities = sessions.map { it.toEntity() }
    val db = database ?: appContext?.let { PulseFlowDatabase.getInstance(it) }
    if (db != null) {
      db.replaceAllData(taskEntities, sessionEntities)
    } else {
      focusSessionDao.deleteAllSessions()
      taskDao.deleteAllTasks()
      if (taskEntities.isNotEmpty()) {
        taskDao.upsertTasks(taskEntities)
      }
      if (sessionEntities.isNotEmpty()) {
        focusSessionDao.insertSessions(sessionEntities)
      }
    }

    tasks.forEach { task ->
      if (!task.isCompleted && task.reminderEnabled) {
        reminderScheduler.scheduleOrCancel(task, energyProfile)
      }
    }
    appContext?.let { PulseFlowWidgetUpdater.requestUpdate(it) }
  }
}
