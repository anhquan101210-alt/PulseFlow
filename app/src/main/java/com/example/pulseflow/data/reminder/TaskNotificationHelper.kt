package com.example.pulseflow.data.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskPriority

object TaskNotificationHelper {
  const val CHANNEL_ID = "pulseflow_task_reminders"
  const val FOCUS_CHANNEL_ID = "pulseflow_focus_completion"
  private const val FOCUS_NOTIFICATION_ID = 90_401

  fun hasPostPermission(context: Context): Boolean {
    val runtimeGranted =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = context.getString(R.string.notification_channel_desc)
          }
        manager.createNotificationChannel(channel)
      }
      if (manager.getNotificationChannel(FOCUS_CHANNEL_ID) == null) {
        val focusChannel =
          NotificationChannel(
            FOCUS_CHANNEL_ID,
            context.getString(R.string.focus_notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = context.getString(R.string.focus_notification_channel_desc)
            enableVibration(false) // Gentle vibration is triggered manually honoring ringer mode
          }
        manager.createNotificationChannel(focusChannel)
      }
    }
  }

  @SuppressLint("MissingPermission")
  fun showTaskReminder(context: Context, task: Task) {
    if (!hasPostPermission(context)) return
    ensureChannel(context)

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        task.id.hashCode(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val loadLabel =
      when (task.load) {
        CognitiveLoad.DEEP -> "Tư duy sâu"
        CognitiveLoad.MEDIUM -> "Xử lý vừa"
        CognitiveLoad.LIGHT -> "Công việc nhẹ"
      }
    val priorityLabel =
      when (task.priority) {
        TaskPriority.LOW -> "Ưu tiên Thấp"
        TaskPriority.MEDIUM -> "Ưu tiên Vừa"
        TaskPriority.HIGH -> "Ưu tiên Cao"
        TaskPriority.URGENT -> "Khẩn cấp"
      }

    val summaryBody =
      buildString {
        append("$loadLabel • ${task.durationMinutes} phút • $priorityLabel")
        if (task.notes.isNotBlank()) {
          append("\n")
          append(task.notes)
        }
      }

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_pulse)
        .setContentTitle(task.title)
        .setContentText("$loadLabel • ${task.durationMinutes} phút")
        .setStyle(NotificationCompat.BigTextStyle().bigText(summaryBody))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(task.id.hashCode(), notification)
  }

  @SuppressLint("MissingPermission")
  fun notifyFocusSessionCompleted(
    context: Context,
    taskTitle: String,
    plannedMinutes: Int,
  ) {
    triggerGentleFocusCompletionVibration(context)

    if (!hasPostPermission(context)) return
    ensureChannel(context)

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        FOCUS_NOTIFICATION_ID,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val contentBody = "Đã hết $plannedMinutes phút cho \"$taskTitle\". Chạm để ghi nhận kết quả."
    val notification =
      NotificationCompat.Builder(context, FOCUS_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_pulse)
        .setContentTitle("Hoàn thành phiên tập trung")
        .setContentText(contentBody)
        .setStyle(NotificationCompat.BigTextStyle().bigText(contentBody))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(FOCUS_NOTIFICATION_ID, notification)
  }

  @SuppressLint("MissingPermission")
  fun triggerGentleFocusCompletionVibration(context: Context) {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    if (audioManager != null && audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT) {
      return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val filter = notificationManager?.currentInterruptionFilter
      if (filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
        filter == NotificationManager.INTERRUPTION_FILTER_ALARMS
      ) {
        return
      }
    }

    val vibrator: Vibrator? =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager =
          context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }

    if (vibrator == null || !vibrator.hasVibrator()) return

    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val timings = longArrayOf(0L, 110L, 85L, 140L)
        val effect =
          if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, intArrayOf(0, 115, 0, 155), -1)
          } else {
            VibrationEffect.createWaveform(timings, -1)
          }
        vibrator.vibrate(effect)
      } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(longArrayOf(0L, 110L, 85L, 140L), -1)
      }
    }
  }
}
