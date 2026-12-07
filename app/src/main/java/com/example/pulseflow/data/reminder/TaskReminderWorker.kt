package com.example.pulseflow.data.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pulseflow.data.local.PulseFlowDatabase
import com.example.pulseflow.data.local.toDomain

class TaskReminderWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.success()
    val dao = PulseFlowDatabase.getInstance(applicationContext).taskDao()
    val entity = dao.getTaskById(taskId) ?: return Result.success()
    val task = entity.toDomain()

    if (!task.isCompleted && task.reminderEnabled) {
      TaskNotificationHelper.showTaskReminder(applicationContext, task)
    }
    return Result.success()
  }

  companion object {
    const val KEY_TASK_ID = "task_id"
  }
}
