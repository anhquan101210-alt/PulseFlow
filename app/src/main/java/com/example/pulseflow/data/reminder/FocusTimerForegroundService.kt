package com.example.pulseflow.data.reminder

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.pulseflow.data.FocusSessionSnapshotSerializer
import com.example.pulseflow.data.PersistedFocusSessionSnapshot
import com.example.pulseflow.data.UserPreferencesRepository
import com.example.pulseflow.data.local.PulseFlowDatabase
import com.pulseflow.core.model.FocusTimerMode
import com.pulseflow.core.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FocusTimerForegroundService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var snapshotObserverJob: Job? = null
  private var countdownCompletionJob: Job? = null
  private var progressRefreshJob: Job? = null
  private var isInForeground = false
  private var cachedTaskTitles = mutableMapOf<String, String>()

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP_SERVICE) {
      stopServiceCleanly()
      return START_NOT_STICKY
    }

    val rawSnapshot = intent?.getStringExtra(EXTRA_SNAPSHOT_JSON)
    val extraTaskTitle = intent?.getStringExtra(EXTRA_TASK_TITLE)
    val initialSnapshot = FocusSessionSnapshotSerializer.decodeOrNull(rawSnapshot)

    if (initialSnapshot != null && !initialSnapshot.showOutcomePicker) {
      if (!extraTaskTitle.isNullOrBlank()) {
        cachedTaskTitles[initialSnapshot.taskId] = extraTaskTitle
      }
      val notification = buildNotificationForSnapshot(initialSnapshot, extraTaskTitle)
      promoteForeground(notification)
    } else if (!isInForeground) {
      // Ensure Android FGS foreground contract is satisfied immediately while DataStore is queried.
      val fallbackNotification =
        FocusTimerNotificationHelper.buildOngoingNotification(
          context = applicationContext,
          taskTitle = extraTaskTitle ?: "Phiên tập trung",
          timerMode = FocusTimerMode.COUNTDOWN,
          plannedMinutes = 25,
          elapsedMillis = 0L,
          isPaused = true,
        )
      promoteForeground(fallbackNotification)
    }

    ensureObservingSnapshots()
    return START_NOT_STICKY
  }

  private fun ensureObservingSnapshots() {
    if (snapshotObserverJob?.isActive == true) return
    val prefsRepo = UserPreferencesRepository(applicationContext)
    snapshotObserverJob =
      serviceScope.launch {
        prefsRepo.activeFocusSnapshotFlow.collect { snapshot ->
          if (snapshot == null || snapshot.showOutcomePicker) {
            stopServiceCleanly()
            return@collect
          }
          val taskTitle = resolveTaskTitle(snapshot.taskId)
          if (taskTitle == null) {
            stopServiceCleanly()
            return@collect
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

          if (!snapshot.isPaused &&
            snapshot.timerMode == FocusTimerMode.COUNTDOWN.name &&
            elapsedMillis >= plannedMillis
          ) {
            handleCountdownReachedZero(snapshot, taskTitle, elapsedMillis)
            return@collect
          }

          val notification = buildNotificationForSnapshot(snapshot, taskTitle)
          if (!isInForeground) {
            promoteForeground(notification)
          } else {
            FocusTimerNotificationHelper.updateLiveNotificationIfPermitted(
              context = applicationContext,
              notification = notification,
            )
          }
          PulseFocusTileSync.requestTileUpdate(applicationContext)

          scheduleCountdownAndProgress(snapshot, taskTitle)
        }
      }
  }

  private suspend fun resolveTaskTitle(taskId: String): String? {
    cachedTaskTitles[taskId]?.let { return it }
    val title =
      withContext(Dispatchers.IO) {
        val entity = PulseFlowDatabase.getInstance(applicationContext).taskDao().getTaskById(taskId)
        if (entity == null || entity.status == TaskStatus.COMPLETED) null else entity.title
      }
    if (title != null) {
      cachedTaskTitles[taskId] = title
    }
    return title
  }

  private fun buildNotificationForSnapshot(
    snapshot: PersistedFocusSessionSnapshot,
    taskTitle: String?,
  ): Notification {
    val nowWall = System.currentTimeMillis()
    val nowRealtime = SystemClock.elapsedRealtime()
    val elapsedMillis =
      FocusSessionSnapshotSerializer.computeElapsedMillis(
        snapshot = snapshot,
        nowWallMillis = nowWall,
        nowElapsedRealtimeMillis = nowRealtime,
      )
    val mode = FocusTimerMode.valueOf(snapshot.timerMode)
    return FocusTimerNotificationHelper.buildOngoingNotification(
      context = applicationContext,
      taskTitle = taskTitle ?: cachedTaskTitles[snapshot.taskId] ?: "Phiên tập trung",
      timerMode = mode,
      plannedMinutes = snapshot.plannedMinutes,
      elapsedMillis = elapsedMillis,
      isPaused = snapshot.isPaused,
      nowWallMillis = nowWall,
    )
  }

  private fun scheduleCountdownAndProgress(
    snapshot: PersistedFocusSessionSnapshot,
    taskTitle: String,
  ) {
    countdownCompletionJob?.cancel()
    progressRefreshJob?.cancel()

    if (snapshot.isPaused || snapshot.timerMode != FocusTimerMode.COUNTDOWN.name) {
      return
    }

    val plannedMillis = snapshot.plannedMinutes * 60_000L
    val currentElapsed =
      FocusSessionSnapshotSerializer.computeElapsedMillis(
        snapshot = snapshot,
        nowWallMillis = System.currentTimeMillis(),
        nowElapsedRealtimeMillis = SystemClock.elapsedRealtime(),
      )
    val remainingMillis = (plannedMillis - currentElapsed).coerceAtLeast(0L)

    countdownCompletionJob =
      serviceScope.launch {
        if (remainingMillis > 0L) {
          delay(remainingMillis)
        }
        val finalElapsed =
          FocusSessionSnapshotSerializer.computeElapsedMillis(
            snapshot = snapshot,
            nowWallMillis = System.currentTimeMillis(),
            nowElapsedRealtimeMillis = SystemClock.elapsedRealtime(),
          )
        handleCountdownReachedZero(snapshot, taskTitle, finalElapsed.coerceAtLeast(plannedMillis))
      }

    // Update notification progress bar smoothly at low frequency (~10s) without touching chronometer jitter.
    progressRefreshJob =
      serviceScope.launch {
        while (true) {
          delay(10_000L)
          val refreshed = buildNotificationForSnapshot(snapshot, taskTitle)
          FocusTimerNotificationHelper.updateLiveNotificationIfPermitted(
            context = applicationContext,
            notification = refreshed,
          )
        }
      }
  }

  private suspend fun handleCountdownReachedZero(
    snapshot: PersistedFocusSessionSnapshot,
    taskTitle: String,
    finalElapsedMillis: Long,
  ) {
    countdownCompletionJob?.cancel()
    progressRefreshJob?.cancel()
    snapshotObserverJob?.cancel()

    val prefsRepo = UserPreferencesRepository(applicationContext)
    val currentSnapshot = withContext(Dispatchers.IO) { prefsRepo.activeFocusSnapshotFlow.first() }
    if (currentSnapshot != null &&
      currentSnapshot.taskId == snapshot.taskId &&
      !currentSnapshot.showOutcomePicker
    ) {
      withContext(Dispatchers.IO) {
        prefsRepo.saveActiveFocusSnapshot(
          currentSnapshot.copy(
            isPaused = true,
            accumulatedElapsedMillis = finalElapsedMillis,
            activeSegmentStartedAtMillis = null,
            activeSegmentElapsedRealtimeMillis = null,
            showOutcomePicker = true,
            completionNotified = true,
            syncRevision = currentSnapshot.syncRevision + 1L,
          )
        )
      }
    }

    WorkManagerFocusCompletionController(applicationContext).cancelCountdownCompletion()
    withContext(Dispatchers.IO) {
      FocusDndController.restoreDndIfNeeded(applicationContext, prefsRepo)
    }
    PulseFocusTileSync.requestTileUpdate(applicationContext)

    val alertsEnabled = withContext(Dispatchers.IO) { prefsRepo.focusCompletionAlertsEnabledFlow.first() }
    if (alertsEnabled && !snapshot.completionNotified) {
      TaskNotificationHelper.notifyFocusSessionCompleted(
        context = applicationContext,
        taskTitle = taskTitle,
        plannedMinutes = snapshot.plannedMinutes,
      )
    }

    stopServiceCleanly()
  }

  private fun promoteForeground(notification: Notification) {
    val foregroundType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
      } else {
        0
      }
    ServiceCompat.startForeground(
      this,
      FocusTimerNotificationHelper.FOCUS_LIVE_NOTIFICATION_ID,
      notification,
      foregroundType,
    )
    isInForeground = true
  }

  private fun stopServiceCleanly() {
    countdownCompletionJob?.cancel()
    progressRefreshJob?.cancel()
    snapshotObserverJob?.cancel()
    isInForeground = false
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    FocusTimerNotificationHelper.cancelLiveNotification(applicationContext)
    PulseFocusTileSync.requestTileUpdate(applicationContext)
    stopSelf()
  }

  override fun onDestroy() {
    countdownCompletionJob?.cancel()
    progressRefreshJob?.cancel()
    snapshotObserverJob?.cancel()
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val ACTION_START_OR_SYNC = "com.example.pulseflow.action.FOCUS_SERVICE_SYNC"
    private const val ACTION_STOP_SERVICE = "com.example.pulseflow.action.FOCUS_SERVICE_STOP"
    private const val EXTRA_SNAPSHOT_JSON = "extra_focus_snapshot_json"
    private const val EXTRA_TASK_TITLE = "extra_focus_task_title"

    fun startOrSync(
      context: Context,
      snapshot: PersistedFocusSessionSnapshot,
      taskTitle: String,
    ) {
      if (snapshot.showOutcomePicker) {
        stop(context)
        return
      }
      val appContext = context.applicationContext
      val intent =
        Intent(appContext, FocusTimerForegroundService::class.java).apply {
          action = ACTION_START_OR_SYNC
          putExtra(EXTRA_SNAPSHOT_JSON, FocusSessionSnapshotSerializer.encode(snapshot))
          putExtra(EXTRA_TASK_TITLE, taskTitle)
        }
      runCatching {
        ContextCompat.startForegroundService(appContext, intent)
      }
    }

    fun stop(context: Context) {
      val appContext = context.applicationContext
      FocusTimerNotificationHelper.cancelLiveNotification(appContext)
      val intent = Intent(appContext, FocusTimerForegroundService::class.java)
      runCatching {
        appContext.stopService(intent)
      }
    }
  }
}
