package com.example.pulseflow.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.example.pulseflow.data.FocusSessionSnapshotSerializer
import com.example.pulseflow.data.TaskRepository
import com.example.pulseflow.data.UserPreferencesRepository
import com.example.pulseflow.data.local.PulseFlowDatabase
import com.example.pulseflow.data.local.toDomain
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.pulseflow.core.energy.AdaptiveRhythmLearner
import com.pulseflow.core.energy.PulseEnergyEngine
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.FocusTimerMode
import com.pulseflow.core.model.SessionOutcome
import com.pulseflow.core.tasks.FocusSessionLogic
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FocusTimerActionReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (action != FocusTimerNotificationHelper.ACTION_TOGGLE_PAUSE &&
      action != FocusTimerNotificationHelper.ACTION_COMPLETE_SESSION
    ) {
      return
    }

    val pendingResult = goAsync()
    val appContext = context.applicationContext
    receiverScope.launch {
      try {
        when (action) {
          FocusTimerNotificationHelper.ACTION_TOGGLE_PAUSE -> handleTogglePause(appContext)
          FocusTimerNotificationHelper.ACTION_COMPLETE_SESSION -> handleCompleteSession(appContext)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private suspend fun handleTogglePause(appContext: Context) {
    val prefsRepo = UserPreferencesRepository(appContext)
    val snapshot = prefsRepo.activeFocusSnapshotFlow.first()
    if (snapshot == null || snapshot.showOutcomePicker) {
      FocusTimerForegroundService.stop(appContext)
      return
    }

    val db = PulseFlowDatabase.getInstance(appContext)
    val task = db.taskDao().getTaskById(snapshot.taskId)?.toDomain()
    if (task == null || task.isCompleted) {
      prefsRepo.clearActiveFocusSnapshot()
      WorkManagerFocusCompletionController(appContext).cancelCountdownCompletion()
      FocusTimerForegroundService.stop(appContext)
      return
    }

    val nowWall = System.currentTimeMillis()
    val nowRealtime = SystemClock.elapsedRealtime()
    val elapsedMillis =
      FocusSessionSnapshotSerializer.computeElapsedMillis(
        snapshot = snapshot,
        nowWallMillis = nowWall,
        nowElapsedRealtimeMillis = nowRealtime,
      )
    val plannedMillis = snapshot.plannedMinutes * 60_000L
    val alertController = WorkManagerFocusCompletionController(appContext)

    if (!snapshot.isPaused) {
      if (snapshot.timerMode == FocusTimerMode.COUNTDOWN.name && elapsedMillis >= plannedMillis) {
        prefsRepo.saveActiveFocusSnapshot(
          snapshot.copy(
            isPaused = true,
            accumulatedElapsedMillis = elapsedMillis,
            activeSegmentStartedAtMillis = null,
            activeSegmentElapsedRealtimeMillis = null,
            showOutcomePicker = true,
            completionNotified = true,
            syncRevision = snapshot.syncRevision + 1L,
          )
        )
        alertController.cancelCountdownCompletion()
        if (prefsRepo.focusCompletionAlertsEnabledFlow.first() && !snapshot.completionNotified) {
          TaskNotificationHelper.notifyFocusSessionCompleted(
            context = appContext,
            taskTitle = task.title,
            plannedMinutes = snapshot.plannedMinutes,
          )
        }
        FocusTimerForegroundService.stop(appContext)
      } else {
        val pausedSnapshot =
          snapshot.copy(
            isPaused = true,
            accumulatedElapsedMillis = elapsedMillis,
            activeSegmentStartedAtMillis = null,
            activeSegmentElapsedRealtimeMillis = null,
            syncRevision = snapshot.syncRevision + 1L,
          )
        prefsRepo.saveActiveFocusSnapshot(pausedSnapshot)
        alertController.cancelCountdownCompletion()
        FocusDndController.restoreDndIfNeeded(appContext, prefsRepo)
        FocusTimerForegroundService.startOrSync(appContext, pausedSnapshot, task.title)
      }
    } else {
      val resumedSnapshot =
        snapshot.copy(
          isPaused = false,
          activeSegmentStartedAtMillis = nowWall,
          activeSegmentElapsedRealtimeMillis = nowRealtime,
          syncRevision = snapshot.syncRevision + 1L,
        )
      prefsRepo.saveActiveFocusSnapshot(resumedSnapshot)
      FocusDndController.activateDndIfEnabled(appContext, prefsRepo)
      if (resumedSnapshot.timerMode == FocusTimerMode.COUNTDOWN.name &&
        prefsRepo.focusCompletionAlertsEnabledFlow.first()
      ) {
        val remainingSeconds =
          ((plannedMillis - elapsedMillis).coerceAtLeast(1_000L) / 1_000L).toInt().coerceAtLeast(1)
        alertController.scheduleCountdownCompletion(
          remainingSeconds = remainingSeconds,
          taskTitle = task.title,
          plannedMinutes = resumedSnapshot.plannedMinutes,
        )
      }
      FocusTimerForegroundService.startOrSync(appContext, resumedSnapshot, task.title)
    }
    PulseFocusTileSync.requestTileUpdate(appContext)
  }

  private suspend fun handleCompleteSession(appContext: Context) {
    val prefsRepo = UserPreferencesRepository(appContext)
    val snapshot = prefsRepo.activeFocusSnapshotFlow.first()
    val alertController = WorkManagerFocusCompletionController(appContext)
    alertController.cancelCountdownCompletion()
    FocusTimerForegroundService.stop(appContext)
    FocusDndController.restoreDndIfNeeded(appContext, prefsRepo)
    prefsRepo.clearActiveFocusSnapshot()
    PulseFocusTileSync.requestTileUpdate(appContext)

    if (snapshot == null) return

    val db = PulseFlowDatabase.getInstance(appContext)
    val task = db.taskDao().getTaskById(snapshot.taskId)?.toDomain() ?: return

    val nowWall = System.currentTimeMillis()
    val nowRealtime = SystemClock.elapsedRealtime()
    val totalElapsedMillis =
      FocusSessionSnapshotSerializer.computeElapsedMillis(
        snapshot = snapshot,
        nowWallMillis = nowWall,
        nowElapsedRealtimeMillis = nowRealtime,
      )
    val elapsedSeconds = (totalElapsedMillis / 1_000L).toInt().coerceAtLeast(1)
    val plannedMinutes =
      if (snapshot.timerMode == FocusTimerMode.STOPWATCH.name) {
        ((elapsedSeconds + 59) / 60).coerceAtLeast(1)
      } else {
        snapshot.plannedMinutes
      }
    val endedAtMillis = nowWall.coerceAtLeast(snapshot.startedAtMillis)

    val focusSessionLogic = FocusSessionLogic()
    val bandAtStart =
      runCatching { EnergyBand.valueOf(snapshot.energyBandAtStart) }
        .getOrDefault(EnergyBand.STABLE)
    val record =
      focusSessionLogic.createSessionRecord(
        sessionId = UUID.randomUUID().toString(),
        task = task,
        plannedMinutes = plannedMinutes,
        elapsedSeconds = elapsedSeconds,
        startedAtMillis = snapshot.startedAtMillis,
        endedAtMillis = endedAtMillis,
        outcome = SessionOutcome.COMPLETED,
        energyBandAtStart = bandAtStart,
      )
    val updatedTask = focusSessionLogic.applyOutcomeToTask(task, SessionOutcome.COMPLETED, endedAtMillis)

    val prefs = prefsRepo.preferencesFlow.first()
    val timeProvider = AndroidTimeProvider()
    val learner = AdaptiveRhythmLearner()
    val energyEngine = PulseEnergyEngine(learner)
    val profile = energyEngine.buildProfile(prefs, nowMillis = endedAtMillis, zoneId = ZoneId.systemDefault())
    val updatedDeltas =
      learner.recordFocusSession(
        currentDeltas = prefs.observedSlotDelta,
        session = record,
        timeProvider = timeProvider,
        lastObservedTimestampMillis = prefs.lastObservedTimestampMillis,
      )

    val taskRepository =
      TaskRepository(
        taskDao = db.taskDao(),
        focusSessionDao = db.focusSessionDao(),
        reminderScheduler = TaskReminderScheduler(appContext, timeProvider = timeProvider),
        timeProvider = timeProvider,
        appContext = appContext,
        database = db,
      )
    taskRepository.recordFocusSessionAndUpdateTask(
      session = record,
      updatedTask = updatedTask,
      energyProfile = profile,
    )
    prefsRepo.recordFocusLearning(
      updatedDeltas = updatedDeltas,
      timestampMillis = endedAtMillis,
    )
    if (task.load == com.pulseflow.core.model.CognitiveLoad.DEEP &&
      record.actualMinutes >= PulseEnergyEngine.DEEP_FOCUS_RECOVERY_THRESHOLD_MINUTES
    ) {
      prefsRepo.recordDeepFocusCompletion(
        durationMinutes = record.actualMinutes,
        endedAtMillis = endedAtMillis,
      )
    }
  }

  private companion object {
    val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  }
}
