package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pulseflow.data.AccentPalettePreference
import com.example.pulseflow.data.DisplayDensityPreference
import com.example.pulseflow.data.TaskRepository
import com.example.pulseflow.data.ThemeModePreference
import com.example.pulseflow.data.UserPreferencesRepository
import com.example.pulseflow.data.local.PulseFlowDatabase
import com.example.pulseflow.data.reminder.FocusTimerNotificationHelper
import com.example.pulseflow.data.reminder.PulseFocusTileService
import com.example.pulseflow.data.reminder.TaskNotificationHelper
import com.example.pulseflow.data.reminder.TaskReminderScheduler
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.example.pulseflow.presentation.PulseFlowUiState
import com.example.pulseflow.presentation.PulseFlowViewModel
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.pulseflow.presentation.focus.FocusSessionSheet
import com.example.pulseflow.presentation.focus.PlanRecoverySheet
import com.example.pulseflow.presentation.focus.TaskQuickActionSheet
import com.example.pulseflow.presentation.inbox.InboxScreen
import com.example.pulseflow.presentation.inbox.TaskEditorSheet
import com.example.pulseflow.presentation.insights.InsightsScreen
import com.example.pulseflow.presentation.onboarding.RhythmPersonalizationSheet
import com.example.pulseflow.presentation.settings.AppearanceSettingsSheet
import com.example.pulseflow.presentation.today.TodayScreen
import com.example.pulseflow.widget.PulseFlowWidgetUpdater
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.PulseFlowTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pulseflow.core.model.BiologicalSex
import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.RecoverySuggestion
import com.pulseflow.core.model.ReminderOffsetType
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskFilter
import com.pulseflow.core.model.TaskItem
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.TaskSortOrder

class MainActivity : ComponentActivity() {

  private var navigateToTodayTrigger by mutableIntStateOf(0)

  private val viewModel: PulseFlowViewModel by viewModels {
    val timeProvider = AndroidTimeProvider()
    val db = PulseFlowDatabase.getInstance(applicationContext)
    val scheduler = TaskReminderScheduler(applicationContext, timeProvider = timeProvider)
    val taskRepository =
      TaskRepository(
        taskDao = db.taskDao(),
        focusSessionDao = db.focusSessionDao(),
        reminderScheduler = scheduler,
        timeProvider = timeProvider,
        appContext = applicationContext,
        database = db,
      )
    val preferencesRepository = UserPreferencesRepository(applicationContext)
    PulseFlowViewModel.Factory(
      appContext = applicationContext,
      preferencesRepository = preferencesRepository,
      taskRepository = taskRepository,
      timeProvider = timeProvider,
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    TaskNotificationHelper.ensureChannel(applicationContext)
    FocusTimerNotificationHelper.ensureLiveChannel(applicationContext)
    handleWidgetIntent(intent)
    enableEdgeToEdge()
    WindowCompat.setDecorFitsSystemWindows(window, false)
    setContent {
      LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemTime()
        PulseFlowWidgetUpdater.requestUpdate(applicationContext)
      }
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      PulseFlowTheme(appearance = uiState.appearance) {
        PulseFlowAppShell(
          uiState = uiState,
          navigateToTodayTrigger = navigateToTodayTrigger,
          onSelectCheckIn = viewModel::submitCheckIn,
          onOpenSetup = viewModel::openQuickSetup,
          onOpenAppearanceSettings = viewModel::openAppearanceSettings,
          onDismissAppearanceSettings = viewModel::dismissAppearanceSettings,
          onSelectThemeMode = viewModel::setThemeMode,
          onSelectAccentPalette = viewModel::setAccentPalette,
          onSelectDisplayDensity = viewModel::setDisplayDensity,
          onToggleReduceMotion = viewModel::setReduceMotion,
          onToggleFocusCompletionAlerts = viewModel::setFocusCompletionAlertsEnabled,
          onToggleAutoDndDuringFocus = viewModel::setAutoDndDuringFocus,
          onSaveRhythmProfile = viewModel::saveRhythmPersonalization,
          onSkipDefaults = viewModel::skipWithDefaults,
          onResetLearnedRhythm = viewModel::resetLearnedRhythm,
          onDismissSetup = viewModel::dismissQuickSetup,
          onSelectFilter = viewModel::setTaskFilter,
          onSelectSortOrder = viewModel::setTaskSortOrder,
          onToggleFitNow = viewModel::toggleFitNowFilter,
          onDisableFitNow = viewModel::disableFitNowFilter,
          onShowAllTasks = viewModel::showAllTasks,
          onOpenCreateTask = viewModel::openCreateTask,
          onOpenEditTask = viewModel::openEditTask,
          onCloseEditor = viewModel::closeTaskEditor,
          onClearEditorError = viewModel::clearEditorValidationError,
          onSaveTaskDraft = viewModel::saveTaskDraft,
          onToggleComplete = viewModel::toggleTaskCompletion,
          onSwipeComplete = viewModel::quickToggleCompleteFromSwipe,
          onOpenTaskQuickAction = viewModel::openTaskQuickAction,
          onDismissTaskQuickAction = viewModel::dismissTaskQuickAction,
          onPostponeTaskTomorrow = viewModel::postponeTaskToTomorrow,
          onRequestDelete = viewModel::requestDeleteTask,
          onDismissDelete = viewModel::dismissDeleteTask,
          onConfirmDelete = viewModel::confirmDeleteTask,
          onStartFocus = viewModel::startFocusSession,
          onMarkFocusNotificationPermissionPrompted = viewModel::markFocusNotificationPermissionPrompted,
          onResumeInterruptedFocus = viewModel::resumeInterruptedFocusSession,
          onCompleteInterruptedFocus = viewModel::completeInterruptedFocusSession,
          onDiscardInterruptedFocus = viewModel::discardInterruptedFocusSession,
          onLowerLoadToday = viewModel::openLowerLoadToday,
          onRecoverMissed = viewModel::openRecoveryForTask,
          onApplyRecovery = viewModel::applyRecoverySuggestion,
          onDismissRecovery = viewModel::dismissRecoverySheet,
          onUndoRecovery = viewModel::undoLastRecovery,
          onClearUndoRecovery = viewModel::clearUndoRecovery,
          onBuildBackupJson = viewModel::buildBackupJson,
          onInspectBackupJson = viewModel::inspectBackupJson,
          onConfirmBackupImport = viewModel::confirmPendingBackupImport,
          onDismissBackupImport = viewModel::dismissPendingBackupImport,
          onReportBackupIoError = viewModel::reportBackupIoError,
          onReportBackupExportSuccess = viewModel::reportBackupExportSuccess,
          onDismissBackupError = viewModel::dismissBackupError,
          onClearBackupFeedback = viewModel::clearBackupFeedback,
        )
        FocusSessionSheetHost(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleWidgetIntent(intent)
  }

  private fun handleWidgetIntent(intent: Intent?) {
    if (intent == null) return
    val action = intent.action
    val openActiveFocus =
      intent.getBooleanExtra(FocusTimerNotificationHelper.EXTRA_OPEN_ACTIVE_FOCUS, false)
    val focusTaskId = intent.getStringExtra(PulseFlowWidgetUpdater.EXTRA_WIDGET_FOCUS_TASK_ID)
    val openCheckIn = intent.getBooleanExtra(PulseFlowWidgetUpdater.EXTRA_WIDGET_OPEN_CHECKIN, false)

    when {
      action == PulseFocusTileService.ACTION_SHORTCUT_CHECKIN -> {
        navigateToTodayTrigger += 1
      }
      action == PulseFocusTileService.ACTION_SHORTCUT_QUICK_FOCUS -> {
        navigateToTodayTrigger += 1
        viewModel.startQuickFocusOrOpenActive()
      }
      action == PulseFocusTileService.ACTION_SHORTCUT_ADD_TASK -> {
        viewModel.openCreateTask()
      }
      openActiveFocus -> {
        intent.removeExtra(FocusTimerNotificationHelper.EXTRA_OPEN_ACTIVE_FOCUS)
        navigateToTodayTrigger += 1
        viewModel.openActiveFocusFromNotification()
      }
      !focusTaskId.isNullOrBlank() -> {
        intent.removeExtra(PulseFlowWidgetUpdater.EXTRA_WIDGET_FOCUS_TASK_ID)
        navigateToTodayTrigger += 1
        viewModel.requestFocusSessionById(focusTaskId)
      }
      openCheckIn -> {
        intent.removeExtra(PulseFlowWidgetUpdater.EXTRA_WIDGET_OPEN_CHECKIN)
        navigateToTodayTrigger += 1
      }
    }
  }
}

private data class TopLevelDestination(
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val TopLevelDestinations =
  listOf(
    TopLevelDestination(
      labelRes = R.string.nav_today,
      selectedIcon = Icons.Filled.Bolt,
      unselectedIcon = Icons.Outlined.Bolt,
      testTag = "nav_today_tab",
    ),
    TopLevelDestination(
      labelRes = R.string.nav_inbox,
      selectedIcon = Icons.Filled.Inbox,
      unselectedIcon = Icons.Outlined.Inbox,
      testTag = "nav_inbox_tab",
    ),
    TopLevelDestination(
      labelRes = R.string.nav_insights,
      selectedIcon = Icons.Filled.Insights,
      unselectedIcon = Icons.Outlined.Insights,
      testTag = "nav_insights_tab",
    ),
  )

@Composable
private fun PulseFlowAppShell(
  uiState: PulseFlowUiState,
  navigateToTodayTrigger: Int = 0,
  onSelectCheckIn: (CheckInFeeling) -> Unit,
  onOpenSetup: () -> Unit,
  onOpenAppearanceSettings: () -> Unit,
  onDismissAppearanceSettings: () -> Unit,
  onSelectThemeMode: (ThemeModePreference) -> Unit,
  onSelectAccentPalette: (AccentPalettePreference) -> Unit,
  onSelectDisplayDensity: (DisplayDensityPreference) -> Unit,
  onToggleReduceMotion: (Boolean) -> Unit,
  onToggleFocusCompletionAlerts: (Boolean) -> Unit,
  onToggleAutoDndDuringFocus: (Boolean) -> Unit = {},
  onSaveRhythmProfile: (
    Int,
    Int,
    Boolean,
    Int,
    Int,
    Chronotype,
    Int?,
    BiologicalSex,
  ) -> Unit,
  onSkipDefaults: () -> Unit,
  onResetLearnedRhythm: () -> Unit,
  onDismissSetup: () -> Unit,
  onSelectFilter: (TaskFilter) -> Unit,
  onSelectSortOrder: (TaskSortOrder) -> Unit,
  onToggleFitNow: () -> Unit,
  onDisableFitNow: () -> Unit,
  onShowAllTasks: () -> Unit,
  onOpenCreateTask: () -> Unit,
  onOpenEditTask: (Task) -> Unit,
  onCloseEditor: () -> Unit,
  onClearEditorError: () -> Unit,
  onSaveTaskDraft: (
    String,
    String,
    TaskPriority,
    CognitiveLoad,
    Int,
    Long?,
    Boolean,
    ReminderOffsetType,
  ) -> Unit,
  onToggleComplete: (Task) -> Unit,
  onSwipeComplete: (Task) -> Unit,
  onOpenTaskQuickAction: (Task) -> Unit,
  onDismissTaskQuickAction: () -> Unit,
  onPostponeTaskTomorrow: (Task) -> Unit,
  onRequestDelete: (Task) -> Unit,
  onDismissDelete: () -> Unit,
  onConfirmDelete: () -> Unit,
  onStartFocus: (TaskItem) -> Unit,
  onMarkFocusNotificationPermissionPrompted: () -> Unit,
  onResumeInterruptedFocus: () -> Unit,
  onCompleteInterruptedFocus: () -> Unit,
  onDiscardInterruptedFocus: () -> Unit,
  onLowerLoadToday: () -> Unit,
  onRecoverMissed: (TaskItem) -> Unit,
  onApplyRecovery: (TaskItem, RecoverySuggestion) -> Unit,
  onDismissRecovery: () -> Unit,
  onUndoRecovery: () -> Unit,
  onClearUndoRecovery: () -> Unit,
  onBuildBackupJson: () -> String,
  onInspectBackupJson: (String) -> Unit,
  onConfirmBackupImport: () -> Unit,
  onDismissBackupImport: () -> Unit,
  onReportBackupIoError: (String) -> Unit,
  onReportBackupExportSuccess: () -> Unit,
  onDismissBackupError: () -> Unit,
  onClearBackupFeedback: () -> Unit,
) {
  val destinations = TopLevelDestinations
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
  val coroutineScope = rememberCoroutineScope()
  val context = LocalContext.current
  val pendingNavTargetState = remember { mutableStateOf<Int?>(null) }
  val selectedIndexState =
    remember(pagerState) {
      derivedStateOf { pendingNavTargetState.value ?: pagerState.currentPage }
    }
  val isTapAnimatingState =
    remember {
      derivedStateOf { pendingNavTargetState.value != null }
    }
  val snackbarHostState = remember { SnackbarHostState() }
  val haptics = LocalHapticFeedback.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val latestNowMillis by rememberUpdatedState(uiState.nowMillis)

  var pendingFocusTaskForPermission by remember { mutableStateOf<TaskItem?>(null) }
  val focusPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
      val task = pendingFocusTaskForPermission
      pendingFocusTaskForPermission = null
      if (task != null) {
        onStartFocus(task)
      }
    }

  val startFocusWithPermissionPrompt: (TaskItem) -> Unit =
    remember(
      context,
      uiState.hasPromptedFocusNotificationPermission,
      onStartFocus,
    ) {
      { task ->
        val needsPrompt =
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !TaskNotificationHelper.hasPostPermission(context) &&
            !uiState.hasPromptedFocusNotificationPermission
        if (needsPrompt) {
          pendingFocusTaskForPermission = task
        } else {
          onStartFocus(task)
        }
      }
    }

  val exportBackupLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
      if (uri != null) {
        coroutineScope.launch {
          val writeError =
            withContext(Dispatchers.IO) {
              runCatching {
                val jsonPayload = onBuildBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                  stream.writer(Charsets.UTF_8).use { writer ->
                    writer.write(jsonPayload)
                  }
                } ?: error("Không mở được tệp để ghi")
              }.exceptionOrNull()
            }
          if (writeError == null) {
            onReportBackupExportSuccess()
          } else {
            onReportBackupIoError("Không thể xuất tệp sao lưu JSON. Vui lòng thử lại.")
          }
        }
      }
    }

  val importBackupLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) {
        coroutineScope.launch {
          val readResult =
            withContext(Dispatchers.IO) {
              runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                  stream.bufferedReader(Charsets.UTF_8).use { reader ->
                    reader.readText()
                  }
                } ?: error("Không mở được tệp sao lưu")
              }
            }
          readResult
            .onSuccess { rawJson -> onInspectBackupJson(rawJson) }
            .onFailure { onReportBackupIoError("Không thể đọc tệp đã chọn.") }
        }
      }
    }

  val onExportBackup =
    remember(exportBackupLauncher) {
      {
        val stamp =
          SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
            .format(Date(latestNowMillis.coerceAtLeast(System.currentTimeMillis())))
        exportBackupLauncher.launch("pulseflow_backup_$stamp.json")
      }
    }

  val onImportBackup =
    remember(importBackupLauncher) {
      {
        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
      }
    }

  var activeTabScrollJob by remember { mutableStateOf<Job?>(null) }

  LaunchedEffect(pagerState.interactionSource) {
    pagerState.interactionSource.interactions.collect { interaction ->
      if (interaction is DragInteraction.Start) {
        activeTabScrollJob?.cancel()
        pendingNavTargetState.value = null
      }
    }
  }

  LaunchedEffect(pagerState) {
    snapshotFlow { pendingNavTargetState.value ?: pagerState.currentPage }
      .distinctUntilChanged()
      .drop(1)
      .collect {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
  }

  val undoSnapshot = uiState.undoRecoverySnapshot
  LaunchedEffect(undoSnapshot) {
    if (undoSnapshot != null) {
      snackbarHostState.currentSnackbarData?.dismiss()
      val dismissTimerJob =
        launch {
          delay(4_000L)
          snackbarHostState.currentSnackbarData?.dismiss()
        }
      val result =
        snackbarHostState.showSnackbar(
          message = undoSnapshot.message,
          actionLabel = "Hoàn tác",
          duration = SnackbarDuration.Indefinite,
        )
      dismissTimerJob.cancel()
      if (result == SnackbarResult.ActionPerformed) {
        onUndoRecovery()
      } else {
        onClearUndoRecovery()
      }
    }
  }

  val backupFeedback = uiState.backupFeedbackMessage
  LaunchedEffect(backupFeedback) {
    if (backupFeedback != null) {
      snackbarHostState.showSnackbar(
        message = backupFeedback,
        duration = SnackbarDuration.Short,
      )
      onClearBackupFeedback()
    }
  }

  val selectTab: (Int) -> Unit =
    remember(pagerState, reduceMotion, coroutineScope) {
      { index ->
        val target = index.coerceIn(0, destinations.lastIndex)
        val currentLogical = pendingNavTargetState.value ?: pagerState.currentPage
        if (target != currentLogical || activeTabScrollJob?.isActive == true) {
          activeTabScrollJob?.cancel()
          pendingNavTargetState.value = target
          activeTabScrollJob =
            coroutineScope.launch {
              try {
                if (reduceMotion) {
                  pagerState.scrollToPage(target)
                } else {
                  val currentPage = pagerState.currentPage
                  if (abs(target - currentPage) > 1) {
                    val neighbor = if (target > currentPage) target - 1 else target + 1
                    pagerState.scrollToPage(neighbor)
                  }
                  pagerState.animateScrollToPage(
                    page = target,
                    animationSpec = PulseMotion.tabSwitchSpring(reduceMotion = false),
                  )
                }
              } finally {
                if (pendingNavTargetState.value == target) {
                  pendingNavTargetState.value = null
                }
              }
            }
        }
      }
    }

  PulseTabBackHandler(
    selectedIndexState = selectedIndexState,
    onNavigateHome = { selectTab(0) },
  )

  LaunchedEffect(navigateToTodayTrigger, reduceMotion) {
    if (navigateToTodayTrigger > 0) {
      activeTabScrollJob?.cancel()
      pendingNavTargetState.value = 0
      try {
        if (reduceMotion) {
          pagerState.scrollToPage(0)
        } else {
          if (pagerState.currentPage > 1) {
            pagerState.scrollToPage(1)
          }
          pagerState.animateScrollToPage(
            page = 0,
            animationSpec = PulseMotion.tabSwitchSpring(reduceMotion = false),
          )
        }
      } finally {
        if (pendingNavTargetState.value == 0) {
          pendingNavTargetState.value = null
        }
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useNavigationRail) {
          PulseBottomNavigationBar(
            destinations = destinations,
            selectedIndexState = selectedIndexState,
            pagerState = pagerState,
            isTapAnimatingState = isTapAnimatingState,
            onSelectDestination = selectTab,
          )
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (useNavigationRail) {
          PulseNavigationRail(
            destinations = destinations,
            selectedIndexState = selectedIndexState,
            onSelectDestination = selectTab,
          )
        }

        PulseTabPager(
          pagerState = pagerState,
          destinations = destinations,
          uiState = uiState,
          onSelectCheckIn = onSelectCheckIn,
          onOpenSetup = onOpenSetup,
          onOpenAppearanceSettings = onOpenAppearanceSettings,
          onToggleFocusCompletionAlerts = onToggleFocusCompletionAlerts,
          onToggleAutoDndDuringFocus = onToggleAutoDndDuringFocus,
          onLowerLoadToday = onLowerLoadToday,
          onAddTask = onOpenCreateTask,
          onEditTask = onOpenEditTask,
          onToggleComplete = onToggleComplete,
          onPostponeTomorrow = onPostponeTaskTomorrow,
          onSwipeComplete = onSwipeComplete,
          onOpenTaskQuickAction = onOpenTaskQuickAction,
          onStartFocus = startFocusWithPermissionPrompt,
          onRecoverMissed = onRecoverMissed,
          onResumeInterruptedFocus = onResumeInterruptedFocus,
          onCompleteInterruptedFocus = onCompleteInterruptedFocus,
          onDiscardInterruptedFocus = onDiscardInterruptedFocus,
          onSelectFilter = onSelectFilter,
          onSelectSortOrder = onSelectSortOrder,
          onToggleFitNow = onToggleFitNow,
          onDisableFitNow = onDisableFitNow,
          onShowAllTasks = onShowAllTasks,
          onRequestDelete = onRequestDelete,
          onExportBackup = onExportBackup,
          onImportBackup = onImportBackup,
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        )
      }
    }

    if (uiState.isLoaded && uiState.showQuickSetupSheet) {
      RhythmPersonalizationSheet(
        initialPreferences = uiState.preferences,
        canDismiss = uiState.preferences.hasCompletedOnboarding,
        onSaveProfile = onSaveRhythmProfile,
        onSkipDefaults = onSkipDefaults,
        onResetLearned = onResetLearnedRhythm,
        onDismiss = onDismissSetup,
      )
    }

    if (uiState.showAppearanceSettingsSheet) {
      AppearanceSettingsSheet(
        appearance = uiState.appearance,
        onSelectThemeMode = onSelectThemeMode,
        onSelectAccentPalette = onSelectAccentPalette,
        onSelectDisplayDensity = onSelectDisplayDensity,
        onToggleReduceMotion = onToggleReduceMotion,
        onDismiss = onDismissAppearanceSettings,
      )
    }

    val editorState = uiState.editorState
    if (editorState != null) {
      TaskEditorSheet(
        editorState = editorState,
        nowMillis = uiState.nowMillis,
        onDismiss = onCloseEditor,
        onClearError = onClearEditorError,
        onSave = onSaveTaskDraft,
      )
    }

    if (uiState.showRecoverySheet) {
      PlanRecoverySheet(
        candidates = uiState.recoveryCandidates,
        onApplySuggestion = onApplyRecovery,
        onDismiss = onDismissRecovery,
      )
    }

    val quickActionTask = uiState.taskPendingQuickAction
    if (quickActionTask != null) {
      TaskQuickActionSheet(
        task = quickActionTask,
        onPostponeTomorrow = { onPostponeTaskTomorrow(quickActionTask) },
        onOpenRecovery = { onRecoverMissed(quickActionTask) },
        onRequestDelete = { onRequestDelete(quickActionTask) },
        onDismiss = onDismissTaskQuickAction,
      )
    }

    val deleteTarget = uiState.taskPendingDelete
    if (deleteTarget != null) {
      AlertDialog(
        onDismissRequest = onDismissDelete,
        title = { Text(stringResource(R.string.task_delete_confirm_title)) },
        text = { Text("Nhiệm vụ \"${deleteTarget.title}\" và lời nhắc liên quan sẽ bị xóa khỏi thiết bị.") },
        confirmButton = {
          val confirmDelInteraction = rememberPulseInteractionSource()
          TextButton(
            onClick = onConfirmDelete,
            interactionSource = confirmDelInteraction,
            modifier = Modifier
              .pulseSubtleSecondaryAction(confirmDelInteraction, shape = MaterialTheme.shapes.small)
              .minimumInteractiveComponentSize()
              .testTag("confirm_delete_task_button"),
          ) {
            Text(
              text = stringResource(R.string.task_delete_confirm_action),
              color = MaterialTheme.colorScheme.error,
            )
          }
        },
        dismissButton = {
          val cancelDelInteraction = rememberPulseInteractionSource()
          TextButton(
            onClick = onDismissDelete,
            interactionSource = cancelDelInteraction,
            modifier = Modifier
              .pulseSubtleSecondaryAction(cancelDelInteraction, shape = MaterialTheme.shapes.small)
              .minimumInteractiveComponentSize()
              .testTag("cancel_delete_task_button"),
          ) {
            Text(stringResource(R.string.task_delete_cancel_action))
          }
        },
      )
    }

    val pendingBackup = uiState.pendingBackupImport
    if (pendingBackup != null) {
      AlertDialog(
        onDismissRequest = onDismissBackupImport,
        title = { Text("Khôi phục từ sao lưu?") },
        text = {
          Text(
            "Tìm thấy ${pendingBackup.tasks.size} nhiệm vụ và ${pendingBackup.focusSessions.size} phiên tập trung. Dữ liệu hiện tại trên thiết bị sẽ được thay thế."
          )
        },
        confirmButton = {
          TextButton(
            onClick = onConfirmBackupImport,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("confirm_backup_import_button"),
          ) {
            Text("Khôi phục")
          }
        },
        dismissButton = {
          TextButton(
            onClick = onDismissBackupImport,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("cancel_backup_import_button"),
          ) {
            Text("Hủy")
          }
        },
      )
    }

    val backupError = uiState.backupErrorMessage
    if (backupError != null) {
      AlertDialog(
        onDismissRequest = onDismissBackupError,
        title = { Text("Không thể nhập sao lưu") },
        text = { Text(backupError) },
        confirmButton = {
          TextButton(
            onClick = onDismissBackupError,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("dismiss_backup_error_button"),
          ) {
            Text("Đã hiểu")
          }
        },
      )
    }

    val permissionPromptTask = pendingFocusTaskForPermission
    if (permissionPromptTask != null) {
      AlertDialog(
        onDismissRequest = {
          onMarkFocusNotificationPermissionPrompted()
          pendingFocusTaskForPermission = null
          onStartFocus(permissionPromptTask)
        },
        icon = {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        },
        title = { Text(stringResource(R.string.focus_notification_permission_title)) },
        text = { Text(stringResource(R.string.focus_notification_permission_desc)) },
        confirmButton = {
          TextButton(
            onClick = {
              onMarkFocusNotificationPermissionPrompted()
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                focusPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                pendingFocusTaskForPermission = null
                onStartFocus(permissionPromptTask)
              }
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("allow_focus_notification_permission_button"),
          ) {
            Text(stringResource(R.string.focus_notification_permission_allow))
          }
        },
        dismissButton = {
          TextButton(
            onClick = {
              onMarkFocusNotificationPermissionPrompted()
              pendingFocusTaskForPermission = null
              onStartFocus(permissionPromptTask)
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("skip_focus_notification_permission_button"),
          ) {
            Text(stringResource(R.string.focus_notification_permission_later))
          }
        },
      )
    }
  }
}

@Composable
private fun FocusSessionSheetHost(viewModel: PulseFlowViewModel) {
  val activeFocus by viewModel.activeFocusSession.collectAsStateWithLifecycle()
  if (activeFocus != null) {
    FocusSessionSheet(
      sessionState = activeFocus!!,
      timerClockFlow = viewModel.focusTimerClock,
      onSelectTimerMode = viewModel::selectFocusTimerMode,
      onSelectDuration = viewModel::selectFocusDuration,
      onTogglePause = viewModel::togglePauseFocusSession,
      onFinishEarly = viewModel::finishFocusSessionEarly,
      onSubmitOutcome = viewModel::submitFocusOutcome,
      onDismiss = viewModel::dismissFocusSession,
    )
  }
}

@Composable
private fun PulseTabBackHandler(
  selectedIndexState: State<Int>,
  onNavigateHome: () -> Unit,
) {
  BackHandler(enabled = selectedIndexState.value != 0, onBack = onNavigateHome)
}

@Composable
private fun PulseNavigationRail(
  destinations: List<TopLevelDestination>,
  selectedIndexState: State<Int>,
  onSelectDestination: (Int) -> Unit,
) {
  val selectedIndex = selectedIndexState.value
  NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
    destinations.forEachIndexed { index, dest ->
      val selected = index == selectedIndex
      NavigationRailItem(
        selected = selected,
        onClick = { onSelectDestination(index) },
        icon = {
          Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = stringResource(dest.labelRes),
          )
        },
        label = {
          Text(
            text = stringResource(dest.labelRes),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        modifier = Modifier.testTag(dest.testTag),
      )
    }
  }
}

@Composable
private fun PulseTabPager(
  pagerState: PagerState,
  destinations: List<TopLevelDestination>,
  uiState: PulseFlowUiState,
  onSelectCheckIn: (CheckInFeeling) -> Unit,
  onOpenSetup: () -> Unit,
  onOpenAppearanceSettings: () -> Unit,
  onToggleFocusCompletionAlerts: (Boolean) -> Unit,
  onToggleAutoDndDuringFocus: (Boolean) -> Unit = {},
  onLowerLoadToday: () -> Unit,
  onAddTask: () -> Unit,
  onEditTask: (Task) -> Unit,
  onToggleComplete: (Task) -> Unit,
  onPostponeTomorrow: (Task) -> Unit,
  onSwipeComplete: (Task) -> Unit,
  onOpenTaskQuickAction: (Task) -> Unit,
  onStartFocus: (TaskItem) -> Unit,
  onRecoverMissed: (TaskItem) -> Unit,
  onResumeInterruptedFocus: () -> Unit,
  onCompleteInterruptedFocus: () -> Unit,
  onDiscardInterruptedFocus: () -> Unit,
  onSelectFilter: (TaskFilter) -> Unit,
  onSelectSortOrder: (TaskSortOrder) -> Unit,
  onToggleFitNow: () -> Unit,
  onDisableFitNow: () -> Unit,
  onShowAllTasks: () -> Unit,
  onRequestDelete: (Task) -> Unit,
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isTodayActive by
    remember(pagerState) {
      derivedStateOf {
        pagerState.currentPage == 0 ||
          (pagerState.isScrollInProgress &&
            (pagerState.currentPage + pagerState.currentPageOffsetFraction) < 0.99f)
      }
    }

  val reduceMotion = LocalPulseFlowReduceMotion.current

  HorizontalPager(
    state = pagerState,
    beyondViewportPageCount = 2,
    key = { page -> destinations[page].testTag },
    modifier = modifier,
  ) { page ->
    val pageModifier =
      if (reduceMotion) {
        Modifier.fillMaxSize()
      } else {
        Modifier
          .fillMaxSize()
          .graphicsLayer {
            val signedOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            val absOffset = abs(signedOffset).coerceIn(0f, 1f)
            val s = 1f - 0.02f * absOffset
            scaleX = s
            scaleY = s
            alpha = 1f - 0.14f * absOffset
            translationX = -signedOffset * 12.dp.toPx()
          }
      }
    Box(modifier = pageModifier) {
      when (page) {
        0 ->
          TodayScreen(
            uiState = uiState,
            isTabActive = isTodayActive,
            onSelectCheckIn = onSelectCheckIn,
            onOpenSetup = onOpenSetup,
            onOpenAppearanceSettings = onOpenAppearanceSettings,
            onLowerLoadToday = onLowerLoadToday,
            onAddTask = onAddTask,
            onEditTask = onEditTask,
            onToggleComplete = onToggleComplete,
            onPostponeTomorrow = onPostponeTomorrow,
            onRequestDelete = onRequestDelete,
            onSwipeComplete = onSwipeComplete,
            onSwipeLeftAction = onPostponeTomorrow,
            onStartFocus = onStartFocus,
            onRecoverMissed = onRecoverMissed,
            onResumeInterruptedFocus = onResumeInterruptedFocus,
            onCompleteInterruptedFocus = onCompleteInterruptedFocus,
            onDiscardInterruptedFocus = onDiscardInterruptedFocus,
          )
        1 ->
          InboxScreen(
            uiState = uiState,
            onSelectFilter = onSelectFilter,
            onSelectSortOrder = onSelectSortOrder,
            onToggleFitNow = onToggleFitNow,
            onDisableFitNow = onDisableFitNow,
            onShowAllTasks = onShowAllTasks,
            onAddTask = onAddTask,
            onEditTask = onEditTask,
            onToggleComplete = onToggleComplete,
            onPostponeTomorrow = onPostponeTomorrow,
            onSwipeComplete = onSwipeComplete,
            onSwipeLeftAction = onPostponeTomorrow,
            onRequestDelete = onRequestDelete,
            onStartFocus = onStartFocus,
            onRecoverMissed = onRecoverMissed,
            isTaskEditorOpen = uiState.editorState != null,
          )
        else ->
          InsightsScreen(
            summary = uiState.insightsSummary,
            preferences = uiState.preferences,
            appearance = uiState.appearance,
            rhythmSummary = uiState.dailyRhythmSummary,
            focusCompletionAlertsEnabled = uiState.focusCompletionAlertsEnabled,
            autoDndDuringFocus = uiState.autoDndDuringFocus,
            onOpenRhythmSetup = onOpenSetup,
            onOpenAppearanceSettings = onOpenAppearanceSettings,
            onToggleFocusCompletionAlerts = onToggleFocusCompletionAlerts,
            onToggleAutoDndDuringFocus = onToggleAutoDndDuringFocus,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
          )
      }
    }
  }
}

@Composable
private fun PulseBottomNavigationBar(
  destinations: List<TopLevelDestination>,
  selectedIndexState: State<Int>,
  pagerState: PagerState,
  isTapAnimatingState: State<Boolean>,
  onSelectDestination: (Int) -> Unit,
) {
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val selectedIndex = selectedIndexState.value
  val pillColor = MaterialTheme.colorScheme.secondaryContainer
  val animatedTapPillPos =
    animateFloatAsState(
      targetValue = selectedIndex.toFloat(),
      animationSpec = PulseMotion.tabSwitchSpring(reduceMotion = reduceMotion),
      label = "bottomNavPillPos",
    )
  var pillTopPx by remember { mutableFloatStateOf(Float.NaN) }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(NavigationBarDefaults.windowInsets)
        .height(72.dp)
        .drawBehind {
          val count = destinations.size.coerceAtLeast(1)
          val pillWidth = 64.dp.toPx()
          val pillHeight = 32.dp.toPx()
          val pos =
            when {
              reduceMotion -> selectedIndexState.value.toFloat()
              isTapAnimatingState.value -> animatedTapPillPos.value
              else ->
                (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                  .coerceIn(0f, (count - 1).toFloat())
            }
          val slotWidth = size.width / count.toFloat()
          val centerX = slotWidth * (pos + 0.5f)
          val left =
            (centerX - pillWidth / 2f).coerceIn(0f, (size.width - pillWidth).coerceAtLeast(0f))
          val top =
            if (pillTopPx.isNaN()) (size.height - pillHeight) * 0.25f else pillTopPx
          drawRoundRect(
            color = pillColor,
            topLeft = Offset(left, top),
            size = Size(pillWidth, pillHeight),
            cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f),
          )
        },
    ) {
      destinations.forEachIndexed { index, dest ->
        val isSelected = index == selectedIndex
        val tabInteraction = rememberPulseInteractionSource()
        val contentColor =
          if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
          else MaterialTheme.colorScheme.onSurfaceVariant
        val labelColor =
          if (isSelected) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurfaceVariant

        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .minimumInteractiveComponentSize()
            .semantics { selected = isSelected }
            .clickable(
              interactionSource = tabInteraction,
              indication = ripple(bounded = false, radius = 36.dp),
              role = Role.Tab,
              onClick = { onSelectDestination(index) },
            )
            .testTag(dest.testTag),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier =
              Modifier
                .width(64.dp)
                .height(32.dp)
                .then(
                  if (index == 0) {
                    Modifier.onPlaced { coords ->
                      pillTopPx = coords.positionInParent().y
                    }
                  } else {
                    Modifier
                  }
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
              contentDescription = stringResource(dest.labelRes),
              tint = contentColor,
            )
          }
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = stringResource(dest.labelRes),
            style =
              MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              ),
            color = labelColor,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}
