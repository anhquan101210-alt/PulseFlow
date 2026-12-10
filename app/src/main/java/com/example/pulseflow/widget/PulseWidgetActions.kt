package com.example.pulseflow.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import com.example.MainActivity
import com.example.pulseflow.data.UserPreferencesRepository
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.pulseflow.core.energy.AdaptiveRhythmLearner
import com.pulseflow.core.model.CheckInFeeling
import kotlinx.coroutines.flow.first

object PulseWidgetActions {
  private const val ACTION_WIDGET_START_FOCUS = "com.example.pulseflow.widget.ACTION_START_FOCUS"
  private const val ACTION_WIDGET_OPEN_CHECKIN = "com.example.pulseflow.widget.ACTION_OPEN_CHECKIN"

  fun openCheckInAction(context: Context): Action =
    actionStartActivity(
      Intent(context, MainActivity::class.java).apply {
        action = ACTION_WIDGET_OPEN_CHECKIN
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(PulseFlowWidgetUpdater.EXTRA_WIDGET_OPEN_CHECKIN, true)
      }
    )

  fun startFocusAction(context: Context, taskId: String?): Action {
    if (taskId.isNullOrBlank()) return openCheckInAction(context)
    return actionStartActivity(
      Intent(context, MainActivity::class.java).apply {
        action = ACTION_WIDGET_START_FOCUS
        flags =
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(PulseFlowWidgetUpdater.EXTRA_WIDGET_FOCUS_TASK_ID, taskId)
      }
    )
  }

  fun quickCheckInAction(currentFeeling: CheckInFeeling?): Action {
    val nextFeeling =
      when (currentFeeling) {
        null -> CheckInFeeling.NORMAL
        CheckInFeeling.TIRED -> CheckInFeeling.NORMAL
        CheckInFeeling.NORMAL -> CheckInFeeling.ENERGIZED
        CheckInFeeling.ENERGIZED -> CheckInFeeling.TIRED
      }
    return actionRunCallback<QuickCheckInWidgetAction>(
      actionParametersOf(QuickCheckInWidgetAction.KEY_FEELING to nextFeeling.name)
    )
  }
}

class QuickCheckInWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val feelingName = parameters[KEY_FEELING]
    val feeling =
      CheckInFeeling.entries.firstOrNull { it.name == feelingName } ?: CheckInFeeling.NORMAL
    val appContext = context.applicationContext
    val snapshot = AndroidTimeProvider().currentTimeSnapshot()
    val prefsRepo = UserPreferencesRepository(appContext)
    val currentPrefs = prefsRepo.preferencesFlow.first()
    val updatedDeltas =
      AdaptiveRhythmLearner().recordCheckIn(
        currentDeltas = currentPrefs.observedSlotDelta,
        slotIndex = snapshot.currentSlotIndex,
        feeling = feeling,
        lastObservedTimestampMillis = currentPrefs.lastObservedTimestampMillis,
        nowMillis = snapshot.nowMillis,
      )
    prefsRepo.saveLastCheckInFeeling(feeling = feeling, timestampMillis = snapshot.nowMillis)
    prefsRepo.recordCheckInLearning(
      updatedDeltas = updatedDeltas,
      timestampMillis = snapshot.nowMillis,
    )
    PulseFlowWidgetUpdater.updateAllWidgetsNow(appContext)
  }

  companion object {
    val KEY_FEELING = ActionParameters.Key<String>("quick_checkin_feeling")
  }
}
