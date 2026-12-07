package com.example.pulseflow.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.pulseflow.data.UserPreferencesRepository
import com.example.pulseflow.data.local.PulseFlowDatabase
import com.example.pulseflow.data.local.toDomain
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.example.pulseflow.data.time.SystemDateTimeFormatter
import com.pulseflow.core.energy.AdaptiveRhythmLearner
import com.pulseflow.core.energy.PulseEnergyEngine
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.TaskFilter
import com.pulseflow.core.model.TaskSortOrder
import com.pulseflow.core.tasks.FitNowFilter
import com.pulseflow.core.tasks.TaskBoardManager
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PulseFlowWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    if (appWidgetIds.isEmpty()) return
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    widgetScope.launch {
      try {
        PulseFlowWidgetUpdater.updateWidgetsNow(appContext, appWidgetManager, appWidgetIds)
      } finally {
        pendingResult.finish()
      }
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    when (intent.action) {
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_DATE_CHANGED,
      -> {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        widgetScope.launch {
          try {
            PulseFlowWidgetUpdater.updateAllWidgetsNow(appContext)
          } finally {
            pendingResult.finish()
          }
        }
      }
    }
  }

  private companion object {
    val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  }
}

object PulseFlowWidgetUpdater {
  const val EXTRA_WIDGET_FOCUS_TASK_ID = "extra_widget_focus_task_id"
  const val EXTRA_WIDGET_OPEN_CHECKIN = "extra_widget_open_checkin"

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val energyEngine = PulseEnergyEngine(AdaptiveRhythmLearner())
  private val taskBoardManager = TaskBoardManager()
  private val fitNowFilter = FitNowFilter()

  fun requestUpdate(context: Context) {
    val appContext = context.applicationContext
    scope.launch {
      updateAllWidgetsNow(appContext)
    }
  }

  suspend fun updateAllWidgetsNow(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    val component = ComponentName(context, PulseFlowWidgetProvider::class.java)
    val ids = manager.getAppWidgetIds(component)
    if (ids.isEmpty()) return
    updateWidgetsNow(context, manager, ids)
  }

  suspend fun updateWidgetsNow(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val timeProvider = AndroidTimeProvider()
    val snapshot = timeProvider.currentTimeSnapshot()
    val zoneId = runCatching { ZoneId.of(snapshot.zoneId) }.getOrElse { ZoneId.systemDefault() }
    val prefs = UserPreferencesRepository(context).preferencesFlow.first()
    val profile = energyEngine.buildProfile(prefs, nowMillis = snapshot.nowMillis, zoneId = zoneId)
    val currentBand = profile.getOrNull(snapshot.currentSlotIndex)?.band ?: EnergyBand.STABLE

    val allTasks =
      PulseFlowDatabase.getInstance(context)
        .taskDao()
        .observeAllTasks()
        .first()
        .map { it.toDomain() }

    val activeSorted =
      taskBoardManager.filterAndSort(
        tasks = allTasks,
        filter = TaskFilter.ACTIVE,
        sortOrder = TaskSortOrder.SMART_PRIORITY,
        nowMillis = snapshot.nowMillis,
      )
    val fitResult = fitNowFilter.filterWithFallback(activeSorted, currentBand, fallbackLimit = 1)
    val matchingTask =
      fitResult.exactMatches.firstOrNull()
        ?: fitResult.fallbackSuggestions.firstOrNull()
        ?: activeSorted.firstOrNull()
    val clockLabel = SystemDateTimeFormatter.formatClockTime(snapshot.nowMillis)

    val (bandText, pillBgRes, pillFgRes) =
      when (currentBand) {
        EnergyBand.PEAK -> Triple(context.getString(R.string.energy_peak), R.drawable.widget_pill_peak, R.color.widget_peak_fg)
        EnergyBand.STABLE -> Triple(context.getString(R.string.energy_stable), R.drawable.widget_pill_stable, R.color.widget_stable_fg)
        EnergyBand.LOW -> Triple(context.getString(R.string.energy_low), R.drawable.widget_pill_low, R.color.widget_low_fg)
      }
    val pillFgColor = ContextCompat.getColor(context, pillFgRes)

    appWidgetIds.forEach { appWidgetId ->
      val views = RemoteViews(context.packageName, R.layout.widget_pulse_flow)
      views.setTextViewText(R.id.widget_energy_badge, bandText)
      views.setInt(R.id.widget_energy_badge, "setBackgroundResource", pillBgRes)
      views.setTextColor(R.id.widget_energy_badge, pillFgColor)
      views.setTextViewText(R.id.widget_time_text, clockLabel)

      val rootIntent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
          putExtra(EXTRA_WIDGET_OPEN_CHECKIN, true)
        }
      val rootPendingIntent =
        PendingIntent.getActivity(
          context,
          appWidgetId * 10 + 1,
          rootIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      views.setOnClickPendingIntent(R.id.widget_root, rootPendingIntent)

      if (matchingTask != null) {
        val loadLabel =
          when (matchingTask.load) {
            CognitiveLoad.DEEP -> "Tư duy sâu"
            CognitiveLoad.MEDIUM -> "Xử lý vừa"
            CognitiveLoad.LIGHT -> "Công việc nhẹ"
          }
        views.setTextViewText(R.id.widget_task_title, matchingTask.title)
        views.setTextViewText(
          R.id.widget_task_meta,
          "$loadLabel • ${matchingTask.durationMinutes}p",
        )
        views.setTextViewText(R.id.widget_action_button, context.getString(R.string.widget_action_open_session))

        val actionIntent =
          Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_FOCUS_TASK_ID, matchingTask.id)
          }
        val actionPendingIntent =
          PendingIntent.getActivity(
            context,
            appWidgetId * 10 + 2,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        views.setOnClickPendingIntent(R.id.widget_action_button, actionPendingIntent)
      } else {
        views.setTextViewText(R.id.widget_task_title, context.getString(R.string.widget_empty_title))
        views.setTextViewText(R.id.widget_task_meta, context.getString(R.string.widget_empty_meta))
        views.setTextViewText(R.id.widget_action_button, context.getString(R.string.widget_action_checkin))
        views.setOnClickPendingIntent(R.id.widget_action_button, rootPendingIntent)
      }

      appWidgetManager.updateAppWidget(appWidgetId, views)
    }
  }
}
