package com.example.pulseflow.data.reminder

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.example.pulseflow.data.UserPreferencesRepository
import kotlinx.coroutines.flow.first

object FocusDndController {

  fun hasDndPolicyAccess(context: Context): Boolean {
    val manager =
      context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
    return runCatching { manager.isNotificationPolicyAccessGranted }.getOrDefault(false)
  }

  fun openDndPolicySettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(intent) }
  }

  suspend fun activateDndIfEnabled(
    context: Context,
    prefsRepo: UserPreferencesRepository = UserPreferencesRepository(context.applicationContext),
  ): Boolean {
    val appContext = context.applicationContext
    val enabled = prefsRepo.autoDndDuringFocusFlow.first()
    if (!enabled || !hasDndPolicyAccess(appContext)) return false
    val manager =
      appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false

    val alreadySaved = prefsRepo.savedPreviousDndFilterFlow.first()
    if (alreadySaved == null) {
      val currentFilter = runCatching { manager.currentInterruptionFilter }.getOrNull() ?: return false
      prefsRepo.setSavedPreviousDndFilter(currentFilter)
    }
    return runCatching {
      manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
      true
    }.getOrDefault(false)
  }

  suspend fun restoreDndIfNeeded(
    context: Context,
    prefsRepo: UserPreferencesRepository = UserPreferencesRepository(context.applicationContext),
  ) {
    val appContext = context.applicationContext
    val savedFilter = prefsRepo.savedPreviousDndFilterFlow.first() ?: return
    prefsRepo.setSavedPreviousDndFilter(null)
    if (!hasDndPolicyAccess(appContext)) return
    val manager =
      appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    runCatching {
      manager.setInterruptionFilter(savedFilter)
    }
  }
}
