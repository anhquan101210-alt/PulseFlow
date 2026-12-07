package com.example.pulseflow.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.Task
import com.pulseflow.core.tasks.TaskBoardManager
import com.pulseflow.core.time.TimeProvider
import java.util.concurrent.TimeUnit

class TaskReminderScheduler(
  context: Context,
  private val timeProvider: TimeProvider = AndroidTimeProvider(),
  private val taskBoardManager: TaskBoardManager = TaskBoardManager(),
) {
  private val workManager = WorkManager.getInstance(context.applicationContext)

  fun scheduleOrCancel(
    task: Task,
    energyProfile: List<EnergyProfileSlot>,
  ) {
    val nowMillis = timeProvider.nowMillis()
    val triggerMillis =
      taskBoardManager.computeReminderTriggerMillis(
        task = task,
        energyProfile = energyProfile,
        timeProvider = timeProvider,
      )

    val uniqueName = uniqueWorkName(task.id)
    if (triggerMillis == null) {
      workManager.cancelUniqueWork(uniqueName)
      return
    }

    val delayMillis = (triggerMillis - nowMillis).coerceAtLeast(1_000L)
    val request =
      OneTimeWorkRequestBuilder<TaskReminderWorker>()
        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        .setInputData(workDataOf(TaskReminderWorker.KEY_TASK_ID to task.id))
        .addTag(TAG_REMINDER)
        .build()

    workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
  }

  fun cancel(taskId: String) {
    workManager.cancelUniqueWork(uniqueWorkName(taskId))
  }

  private fun uniqueWorkName(taskId: String): String = "pulseflow_reminder_$taskId"

  private companion object {
    const val TAG_REMINDER = "pulseflow_task_reminder"
  }
}
