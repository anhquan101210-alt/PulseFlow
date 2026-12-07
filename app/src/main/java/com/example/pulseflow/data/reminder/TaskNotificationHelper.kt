package com.example.pulseflow.data.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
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
}
