package com.example.pulseflow.data.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.pulseflow.data.FocusSessionSnapshotSerializer
import com.example.pulseflow.data.UserPreferencesRepository
import com.example.pulseflow.data.local.PulseFlowDatabase
import com.example.pulseflow.data.local.toDomain
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.pulseflow.core.model.FocusTimerMode
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FocusCompletionWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val prefsRepo = UserPreferencesRepository(applicationContext)
    val alertsEnabled = prefsRepo.focusCompletionAlertsEnabledFlow.first()
    if (!alertsEnabled) return Result.success()

    val snapshot = prefsRepo.activeFocusSnapshotFlow.first() ?: return Result.success()
    if (snapshot.isPaused || snapshot.showOutcomePicker || snapshot.completionNotified) {
      return Result.success()
    }
    if (snapshot.timerMode != FocusTimerMode.COUNTDOWN.name) {
      return Result.success()
    }

    val now = AndroidTimeProvider().nowMillis()
    val dao = PulseFlowDatabase.getInstance(applicationContext).taskDao()
    val entity = dao.getTaskById(snapshot.taskId) ?: return Result.success()
    val task = entity.toDomain()
    if (task.isCompleted) return Result.success()

    val recovery = FocusSessionSnapshotSerializer.reconstructRecovery(snapshot, task, now)
    if (!recovery.expiredWhileAway) {
      return Result.success()
    }

    prefsRepo.saveActiveFocusSnapshot(
      snapshot.copy(
        isPaused = true,
        accumulatedElapsedMillis = recovery.accumulatedElapsedMillis,
        activeSegmentStartedAtMillis = null,
        activeSegmentElapsedRealtimeMillis = null,
        showOutcomePicker = true,
        completionNotified = true,
        syncRevision = snapshot.syncRevision + 1L,
      )
    )

    FocusTimerForegroundService.stop(applicationContext)
    FocusDndController.restoreDndIfNeeded(applicationContext, prefsRepo)
    PulseFocusTileSync.requestTileUpdate(applicationContext)
    TaskNotificationHelper.notifyFocusSessionCompleted(
      context = applicationContext,
      taskTitle = task.title,
      plannedMinutes = snapshot.plannedMinutes,
    )
    return Result.success()
  }
}

interface FocusCompletionAlertController {
  fun scheduleCountdownCompletion(
    remainingSeconds: Int,
    taskTitle: String,
    plannedMinutes: Int,
  )

  fun cancelCountdownCompletion()

  fun notifyCountdownCompletedNow(
    taskTitle: String,
    plannedMinutes: Int,
  )

  fun syncLiveTimerService(
    snapshot: com.example.pulseflow.data.PersistedFocusSessionSnapshot,
    taskTitle: String,
  ) = Unit

  fun stopLiveTimerService() = Unit
}

class WorkManagerFocusCompletionController(
  context: Context,
) : FocusCompletionAlertController {
  private val appContext = context.applicationContext
  private val workManager = WorkManager.getInstance(appContext)

  override fun scheduleCountdownCompletion(
    remainingSeconds: Int,
    taskTitle: String,
    plannedMinutes: Int,
  ) {
    val delayMillis = (remainingSeconds.toLong() * 1_000L).coerceAtLeast(1_000L)
    val request =
      OneTimeWorkRequestBuilder<FocusCompletionWorker>()
        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        .setInputData(
          workDataOf(
            KEY_TASK_TITLE to taskTitle,
            KEY_PLANNED_MINUTES to plannedMinutes,
          )
        )
        .addTag(TAG_FOCUS_COMPLETION)
        .build()
    workManager.enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
  }

  override fun cancelCountdownCompletion() {
    workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
  }

  override fun notifyCountdownCompletedNow(
    taskTitle: String,
    plannedMinutes: Int,
  ) {
    workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
    FocusTimerForegroundService.stop(appContext)
    TaskNotificationHelper.notifyFocusSessionCompleted(
      context = appContext,
      taskTitle = taskTitle,
      plannedMinutes = plannedMinutes,
    )
  }

  private val prefsRepo = UserPreferencesRepository(appContext)
  private val controllerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun syncLiveTimerService(
    snapshot: com.example.pulseflow.data.PersistedFocusSessionSnapshot,
    taskTitle: String,
  ) {
    FocusTimerForegroundService.startOrSync(appContext, snapshot, taskTitle)
    controllerScope.kotlinxLaunchSafely {
      if (!snapshot.isPaused && !snapshot.showOutcomePicker) {
        FocusDndController.activateDndIfEnabled(appContext, prefsRepo)
      } else {
        FocusDndController.restoreDndIfNeeded(appContext, prefsRepo)
      }
      PulseFocusTileSync.requestTileUpdate(appContext)
    }
  }

  override fun stopLiveTimerService() {
    FocusTimerForegroundService.stop(appContext)
    controllerScope.kotlinxLaunchSafely {
      FocusDndController.restoreDndIfNeeded(appContext, prefsRepo)
      PulseFocusTileSync.requestTileUpdate(appContext)
    }
  }

  companion object {
    private const val UNIQUE_WORK_NAME = "pulseflow_focus_completion"
    private const val TAG_FOCUS_COMPLETION = "pulseflow_focus_completion_tag"
    private const val KEY_TASK_TITLE = "focus_task_title"
    private const val KEY_PLANNED_MINUTES = "focus_planned_minutes"

    private fun CoroutineScope.kotlinxLaunchSafely(block: suspend () -> Unit) {
      launch {
        runCatching { block() }
      }
    }
  }
}

object NoOpFocusCompletionAlertController : FocusCompletionAlertController {
  override fun scheduleCountdownCompletion(remainingSeconds: Int, taskTitle: String, plannedMinutes: Int) = Unit
  override fun cancelCountdownCompletion() = Unit
  override fun notifyCountdownCompletedNow(taskTitle: String, plannedMinutes: Int) = Unit
}
