package com.example.pulseflow.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class BasePulseGlanceReceiver : GlanceAppWidgetReceiver() {

  override fun onEnabled(context: Context) {
    super.onEnabled(context)
    PulseFlowWidgetUpdater.schedulePeriodicSlotSync(context, resetPhase = true)
  }

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    super.onUpdate(context, appWidgetManager, appWidgetIds)
    PulseFlowWidgetUpdater.schedulePeriodicSlotSync(context, resetPhase = false)
  }

  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    PulseFlowWidgetUpdater.cancelPeriodicSlotSyncIfNoneActive(context)
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    when (intent.action) {
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_DATE_CHANGED,
      -> {
        PulseFlowWidgetUpdater.enqueueImmediateSync(context)
        PulseFlowWidgetUpdater.schedulePeriodicSlotSync(context, resetPhase = true)
      }
    }
  }
}

class PulseWidgetReceiver : BasePulseGlanceReceiver() {
  override val glanceAppWidget: GlanceAppWidget = SquircleBentoWidget()
}

class ScallopGaugeWidgetReceiver : BasePulseGlanceReceiver() {
  override val glanceAppWidget: GlanceAppWidget = ScallopGaugeWidget()
}

class CloverBadgeWidgetReceiver : BasePulseGlanceReceiver() {
  override val glanceAppWidget: GlanceAppWidget = CloverBadgeWidget()
}

class ActionPillWidgetReceiver : BasePulseGlanceReceiver() {
  override val glanceAppWidget: GlanceAppWidget = ActionPillWidget()
}

class OrbitalCircleWidgetReceiver : BasePulseGlanceReceiver() {
  override val glanceAppWidget: GlanceAppWidget = OrbitalCircleWidget()
}

class SegmentedPillMeterWidgetReceiver : BasePulseGlanceReceiver() {
  override val glanceAppWidget: GlanceAppWidget = SegmentedPillMeterWidget()
}

class PulseWidgetSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    PulseFlowWidgetUpdater.updateAllWidgetsNow(applicationContext)
    return Result.success()
  }
}

object PulseFlowWidgetUpdater {
  const val EXTRA_WIDGET_FOCUS_TASK_ID = "extra_widget_focus_task_id"
  const val EXTRA_WIDGET_OPEN_CHECKIN = "extra_widget_open_checkin"
  private const val UNIQUE_IMMEDIATE_SYNC_WORK = "pulseflow_glance_widget_sync"
  private const val UNIQUE_PERIODIC_SLOT_WORK = "pulseflow_glance_widget_slot_periodic"
  private const val THIRTY_MINUTES_MILLIS = 30L * 60L * 1000L

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private fun allWidgets(): List<GlanceAppWidget> =
    listOf(
      SquircleBentoWidget(),
      ScallopGaugeWidget(),
      CloverBadgeWidget(),
      ActionPillWidget(),
      OrbitalCircleWidget(),
      SegmentedPillMeterWidget(),
    )

  fun requestUpdate(context: Context) {
    val appContext = context.applicationContext
    scope.launch {
      updateAllWidgetsNow(appContext)
    }
  }

  fun enqueueImmediateSync(context: Context) {
    val appContext = context.applicationContext
    val request = OneTimeWorkRequestBuilder<PulseWidgetSyncWorker>().build()
    WorkManager.getInstance(appContext).enqueueUniqueWork(
      UNIQUE_IMMEDIATE_SYNC_WORK,
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }

  fun schedulePeriodicSlotSync(
    context: Context,
    resetPhase: Boolean = false,
  ) {
    val appContext = context.applicationContext
    val nowMillis = System.currentTimeMillis()
    val remainder = nowMillis % THIRTY_MINUTES_MILLIS
    val initialDelayMillis =
      (THIRTY_MINUTES_MILLIS - remainder).coerceIn(1_000L, THIRTY_MINUTES_MILLIS)
    val request =
      PeriodicWorkRequestBuilder<PulseWidgetSyncWorker>(30, TimeUnit.MINUTES)
        .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
        .build()
    WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
      UNIQUE_PERIODIC_SLOT_WORK,
      if (resetPhase) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
      request,
    )
  }

  fun cancelPeriodicSlotSyncIfNoneActive(context: Context) {
    val appContext = context.applicationContext
    val manager = AppWidgetManager.getInstance(appContext)
    val receiverClasses =
      listOf(
        PulseWidgetReceiver::class.java,
        ScallopGaugeWidgetReceiver::class.java,
        CloverBadgeWidgetReceiver::class.java,
        ActionPillWidgetReceiver::class.java,
        OrbitalCircleWidgetReceiver::class.java,
        SegmentedPillMeterWidgetReceiver::class.java,
      )
    val anyActive =
      receiverClasses.any { cls ->
        manager.getAppWidgetIds(android.content.ComponentName(appContext, cls)).isNotEmpty()
      }
    if (!anyActive) {
      WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_PERIODIC_SLOT_WORK)
    }
  }

  suspend fun updateAllWidgetsNow(context: Context) {
    val appContext = context.applicationContext
    allWidgets().forEach { widget ->
      runCatching { widget.updateAll(appContext) }
    }
  }
}
