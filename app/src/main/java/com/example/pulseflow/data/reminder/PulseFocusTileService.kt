package com.example.pulseflow.data.reminder

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.R
import com.example.pulseflow.data.FocusSessionSnapshotSerializer
import com.example.pulseflow.data.PersistedFocusSessionSnapshot
import com.example.pulseflow.data.UserPreferencesRepository
import com.example.pulseflow.data.local.PulseFlowDatabase
import com.example.pulseflow.data.local.toDomain
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.pulseflow.core.energy.AdaptiveRhythmLearner
import com.pulseflow.core.energy.PulseEnergyEngine
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.FocusTimerMode
import com.pulseflow.core.tasks.FitNowFilter
import com.pulseflow.core.tasks.FocusSessionLogic
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object PulseFocusTileSync {
  fun requestTileUpdate(context: Context) {
    val appContext = context.applicationContext
    runCatching {
      TileService.requestListeningState(
        appContext,
        ComponentName(appContext, PulseFocusTileService::class.java),
      )
    }
  }
}

class PulseFocusTileService : TileService() {

  private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onStartListening() {
    super.onStartListening()
    tileScope.launch {
      refreshTileState()
    }
  }

  override fun onClick() {
    super.onClick()
    val unlockAction = {
      tileScope.launch {
        toggleFocusFromTile()
      }
      Unit
    }
    if (isLocked) {
      unlockAndRun(unlockAction)
    } else {
      unlockAction()
    }
  }

  private suspend fun refreshTileState() {
    val tile = qsTile ?: return
    val appContext = applicationContext
    val prefsRepo = UserPreferencesRepository(appContext)
    val snapshot = prefsRepo.activeFocusSnapshotFlow.first()
    val db = PulseFlowDatabase.getInstance(appContext)

    if (snapshot != null && !snapshot.showOutcomePicker) {
      val task = db.taskDao().getTaskById(snapshot.taskId)?.toDomain()
      if (task != null && !task.isCompleted) {
        if (!snapshot.isPaused) {
          tile.state = Tile.STATE_ACTIVE
          tile.label = getString(R.string.qs_tile_active_label)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = task.title
          }
        } else {
          tile.state = Tile.STATE_INACTIVE
          tile.label = getString(R.string.qs_tile_paused_label)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = task.title
          }
        }
        tile.updateTile()
        return
      }
    }

    tile.state = Tile.STATE_INACTIVE
    tile.label = getString(R.string.qs_tile_idle_label)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      tile.subtitle = getString(R.string.qs_tile_idle_subtitle)
    }
    tile.updateTile()
  }

  private suspend fun toggleFocusFromTile() {
    val appContext = applicationContext
    val prefsRepo = UserPreferencesRepository(appContext)
    val db = PulseFlowDatabase.getInstance(appContext)
    val snapshot = prefsRepo.activeFocusSnapshotFlow.first()
    val alertController = WorkManagerFocusCompletionController(appContext)
    val nowWall = System.currentTimeMillis()
    val nowRealtime = SystemClock.elapsedRealtime()

    if (snapshot != null && !snapshot.showOutcomePicker) {
      val task = db.taskDao().getTaskById(snapshot.taskId)?.toDomain()
      if (task == null || task.isCompleted) {
        prefsRepo.clearActiveFocusSnapshot()
        alertController.cancelCountdownCompletion()
        FocusTimerForegroundService.stop(appContext)
        FocusDndController.restoreDndIfNeeded(appContext, prefsRepo)
        refreshTileState()
        return
      }

      val elapsedMillis =
        FocusSessionSnapshotSerializer.computeElapsedMillis(
          snapshot = snapshot,
          nowWallMillis = nowWall,
          nowElapsedRealtimeMillis = nowRealtime,
        )
      val plannedMillis = snapshot.plannedMinutes * 60_000L

      if (!snapshot.isPaused) {
        // Turn OFF (pause safely preserving elapsed progress) & restore DND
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
      } else {
        // Turn ON (resume) & activate DND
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
      refreshTileState()
      return
    }

    // No active Focus session -> select best matching active task and start immediately.
    val tasks = db.taskDao().observeAllTasks().first().map { it.toDomain() }.filter { !it.isCompleted }
    if (tasks.isEmpty()) {
      openAddTaskActivity()
      refreshTileState()
      return
    }

    val timeSnapshot = AndroidTimeProvider().currentTimeSnapshot()
    val zoneId = runCatching { ZoneId.of(timeSnapshot.zoneId) }.getOrElse { ZoneId.systemDefault() }
    val prefs = prefsRepo.preferencesFlow.first()
    val engine = PulseEnergyEngine(AdaptiveRhythmLearner())
    val profile = engine.buildProfile(prefs, nowMillis = timeSnapshot.nowMillis, zoneId = zoneId)
    val minutesOfDay = engine.minutesOfDayFor(timeSnapshot.nowMillis, zoneId)
    val isWindDown = engine.isInPreSleepWindDownWindow(minutesOfDay, prefs)
    val isPostFocusRecovery = engine.isInPostFocusRecoveryWindow(prefs, timeSnapshot.nowMillis)
    val bestTask =
      FitNowFilter()
        .rankTasksForCurrentEnergy(
          tasks = tasks,
          profile = profile,
          currentSlotIndex = timeSnapshot.currentSlotIndex,
          minutesOfDay = minutesOfDay,
          nowMillis = timeSnapshot.nowMillis,
          isPreSleepWindDown = isWindDown,
          isPostFocusRecovery = isPostFocusRecovery,
        )
        .firstOrNull()
        ?.task
        ?: tasks.first()

    val suggestedMinutes = FocusSessionLogic().suggestedDurationMinutes(bestTask)
    val currentBand = profile.getOrNull(timeSnapshot.currentSlotIndex)?.band ?: EnergyBand.STABLE
    val startedSnapshot =
      PersistedFocusSessionSnapshot(
        taskId = bestTask.id,
        suggestedMinutes = suggestedMinutes,
        plannedMinutes = suggestedMinutes,
        timerMode = FocusTimerMode.COUNTDOWN.name,
        isPaused = false,
        startedAtMillis = nowWall,
        accumulatedElapsedMillis = 0L,
        activeSegmentStartedAtMillis = nowWall,
        energyBandAtStart = currentBand.name,
        showOutcomePicker = false,
        completionNotified = false,
        activeSegmentElapsedRealtimeMillis = nowRealtime,
        syncRevision = (snapshot?.syncRevision ?: 0L) + 1L,
      )

    prefsRepo.saveActiveFocusSnapshot(startedSnapshot)
    FocusDndController.activateDndIfEnabled(appContext, prefsRepo)
    if (prefsRepo.focusCompletionAlertsEnabledFlow.first()) {
      alertController.scheduleCountdownCompletion(
        remainingSeconds = suggestedMinutes * 60,
        taskTitle = bestTask.title,
        plannedMinutes = suggestedMinutes,
      )
    }
    FocusTimerForegroundService.startOrSync(appContext, startedSnapshot, bestTask.title)
    refreshTileState()
  }

  private fun openAddTaskActivity() {
    val intent =
      Intent(applicationContext, MainActivity::class.java).apply {
        action = ACTION_SHORTCUT_ADD_TASK
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      val pendingIntent =
        PendingIntent.getActivity(
          applicationContext,
          REQ_TILE_OPEN_ADD_TASK,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      runCatching { startActivityAndCollapse(pendingIntent) }
    } else {
      @Suppress("DEPRECATION")
      runCatching { startActivityAndCollapse(intent) }
    }
  }

  override fun onDestroy() {
    tileScope.cancel()
    super.onDestroy()
  }

  companion object {
    const val ACTION_SHORTCUT_CHECKIN = "com.example.pulseflow.shortcut.CHECKIN"
    const val ACTION_SHORTCUT_QUICK_FOCUS = "com.example.pulseflow.shortcut.QUICK_FOCUS"
    const val ACTION_SHORTCUT_ADD_TASK = "com.example.pulseflow.shortcut.ADD_TASK"
    private const val REQ_TILE_OPEN_ADD_TASK = 90_510
  }
}
