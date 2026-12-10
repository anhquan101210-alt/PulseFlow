package com.example.pulseflow.data.reminder

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.pulseflow.core.model.FocusTimerMode
import java.util.Locale

data class FocusNotificationTiming(
  val whenMillis: Long,
  val usesChronometer: Boolean,
  val isCountdown: Boolean,
  val progressMax: Int,
  val progressCurrent: Int,
  val formattedClock: String,
)

object FocusTimerNotificationHelper {
  const val FOCUS_LIVE_CHANNEL_ID = "pulseflow_focus_live_timer"
  const val FOCUS_LIVE_NOTIFICATION_ID = 90_402
  const val EXTRA_OPEN_ACTIVE_FOCUS = "extra_open_active_focus"

  const val ACTION_TOGGLE_PAUSE = "com.example.pulseflow.action.FOCUS_TOGGLE_PAUSE"
  const val ACTION_COMPLETE_SESSION = "com.example.pulseflow.action.FOCUS_COMPLETE_SESSION"

  private const val REQ_CONTENT_OPEN = 90_402
  private const val REQ_TOGGLE_PAUSE = 90_403
  private const val REQ_COMPLETE_SESSION = 90_404

  fun ensureLiveChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(FOCUS_LIVE_CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            FOCUS_LIVE_CHANNEL_ID,
            context.getString(R.string.focus_live_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
          ).apply {
            description = context.getString(R.string.focus_live_channel_desc)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun canPostPromotedNotifications(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 36) return false
    val manager =
      context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
    return runCatching { manager.canPostPromotedNotifications() }.getOrDefault(false)
  }

  fun computeTiming(
    timerMode: FocusTimerMode,
    plannedMinutes: Int,
    elapsedMillis: Long,
    isPaused: Boolean,
    nowWallMillis: Long,
  ): FocusNotificationTiming {
    val safeElapsedMillis = elapsedMillis.coerceAtLeast(0L)
    val safePlannedMinutes = plannedMinutes.coerceIn(1, 180)
    val plannedSeconds = safePlannedMinutes * 60
    val plannedTotalMillis = plannedSeconds * 1_000L
    val elapsedSeconds = (safeElapsedMillis / 1_000L).toInt()

    return if (timerMode == FocusTimerMode.STOPWATCH) {
      FocusNotificationTiming(
        whenMillis = if (isPaused) nowWallMillis else (nowWallMillis - safeElapsedMillis),
        usesChronometer = !isPaused,
        isCountdown = false,
        progressMax = 0,
        progressCurrent = 0,
        formattedClock = formatClock(elapsedSeconds),
      )
    } else {
      val remainingMillis = (plannedTotalMillis - safeElapsedMillis).coerceAtLeast(0L)
      val remainingSeconds = (plannedSeconds - elapsedSeconds).coerceAtLeast(0)
      FocusNotificationTiming(
        whenMillis = if (isPaused) nowWallMillis else (nowWallMillis + remainingMillis),
        usesChronometer = !isPaused,
        isCountdown = true,
        progressMax = plannedSeconds,
        progressCurrent = elapsedSeconds.coerceIn(0, plannedSeconds),
        formattedClock = formatClock(remainingSeconds),
      )
    }
  }

  fun buildOngoingNotification(
    context: Context,
    taskTitle: String,
    timerMode: FocusTimerMode,
    plannedMinutes: Int,
    elapsedMillis: Long,
    isPaused: Boolean,
    nowWallMillis: Long = System.currentTimeMillis(),
  ): Notification {
    ensureLiveChannel(context)
    val timing =
      computeTiming(
        timerMode = timerMode,
        plannedMinutes = plannedMinutes,
        elapsedMillis = elapsedMillis,
        isPaused = isPaused,
        nowWallMillis = nowWallMillis,
      )

    val safeTitle = taskTitle.trim().ifBlank { "Phiên tập trung" }
    val subText =
      when {
        isPaused -> "Tạm dừng"
        timerMode == FocusTimerMode.STOPWATCH -> "Đếm xuôi"
        else -> "Tập trung • ${plannedMinutes}p"
      }
    val contentText =
      when {
        isPaused && timerMode == FocusTimerMode.COUNTDOWN ->
          "Đã tạm dừng • Còn ${timing.formattedClock}"
        isPaused && timerMode == FocusTimerMode.STOPWATCH ->
          "Đã tạm dừng • Đã chạy ${timing.formattedClock}"
        timerMode == FocusTimerMode.STOPWATCH ->
          "Đang tập trung nhẹ nhàng"
        else ->
          "Đang đếm ngược • Mục tiêu $plannedMinutes phút"
      }

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_ACTIVE_FOCUS, true)
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        REQ_CONTENT_OPEN,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val togglePauseIntent =
      Intent(context, FocusTimerActionReceiver::class.java).apply {
        action = ACTION_TOGGLE_PAUSE
      }
    val togglePausePendingIntent =
      PendingIntent.getBroadcast(
        context,
        REQ_TOGGLE_PAUSE,
        togglePauseIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val completeIntent =
      Intent(context, FocusTimerActionReceiver::class.java).apply {
        action = ACTION_COMPLETE_SESSION
      }
    val completePendingIntent =
      PendingIntent.getBroadcast(
        context,
        REQ_COMPLETE_SESSION,
        completeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val builder =
      NotificationCompat.Builder(context, FOCUS_LIVE_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_pulse)
        .setContentTitle(safeTitle)
        .setContentText(contentText)
        .setSubText(subText)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setAutoCancel(false)
        .setColorized(false)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setCategory(
          if (timerMode == FocusTimerMode.COUNTDOWN) {
            NotificationCompat.CATEGORY_PROGRESS
          } else {
            NotificationCompat.CATEGORY_STOPWATCH
          }
        )
        .setContentIntent(contentPendingIntent)
        .setShowWhen(timing.usesChronometer)
        .setWhen(timing.whenMillis)
        .setUsesChronometer(timing.usesChronometer)
        .setChronometerCountDown(timing.isCountdown && timing.usesChronometer)
        .addAction(
          if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
          if (isPaused) "Tiếp tục" else "Tạm dừng",
          togglePausePendingIntent,
        )
        .addAction(
          android.R.drawable.checkbox_on_background,
          "Hoàn thành",
          completePendingIntent,
        )

    if (timerMode == FocusTimerMode.COUNTDOWN) {
      builder.setProgress(timing.progressMax, timing.progressCurrent, false)
    } else {
      builder.setProgress(0, 0, false)
    }

    if (Build.VERSION.SDK_INT >= 36) {
      builder.setRequestPromotedOngoing(true)
      if (isPaused && timing.formattedClock.length <= 6) {
        builder.setShortCriticalText(timing.formattedClock)
      }
    }

    return builder.build()
  }

  @SuppressLint("MissingPermission")
  fun updateLiveNotificationIfPermitted(
    context: Context,
    notification: Notification,
  ) {
    if (!TaskNotificationHelper.hasPostPermission(context)) return
    NotificationManagerCompat.from(context).notify(FOCUS_LIVE_NOTIFICATION_ID, notification)
  }

  fun cancelLiveNotification(context: Context) {
    NotificationManagerCompat.from(context).cancel(FOCUS_LIVE_NOTIFICATION_ID)
  }

  fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
      String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
      String.format(Locale.US, "%02d:%02d", mins, secs)
    }
  }
}
