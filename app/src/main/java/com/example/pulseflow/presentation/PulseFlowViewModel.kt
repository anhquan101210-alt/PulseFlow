package com.example.pulseflow.presentation

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pulseflow.data.AccentPalettePreference
import com.example.pulseflow.data.AppearancePreferences
import com.example.pulseflow.data.DisplayDensityPreference
import com.example.pulseflow.data.FocusSessionSnapshotSerializer
import com.example.pulseflow.data.InterruptedFocusRecovery
import com.example.pulseflow.data.PersistedFocusSessionSnapshot
import com.example.pulseflow.data.SurfaceStylePreference
import com.example.pulseflow.data.TaskRepository
import com.example.pulseflow.data.ThemeModePreference
import com.example.pulseflow.data.UserPreferencesRepository
import com.example.pulseflow.data.backup.BackupImportValidationResult
import com.example.pulseflow.data.backup.PulseFlowBackupSerializer
import com.example.pulseflow.data.backup.ValidatedBackupBundle
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.example.pulseflow.data.time.SystemDateTimeFormatter
import com.example.pulseflow.data.time.observeSystemTimeChanges
import com.pulseflow.core.energy.AdaptiveRhythmLearner
import com.pulseflow.core.energy.DailyRhythmSummary
import com.pulseflow.core.energy.EnergyEngine
import com.pulseflow.core.energy.PulseEnergyEngine
import com.pulseflow.core.energy.RhythmSummaryHelper
import java.time.ZoneId
import com.pulseflow.core.insights.DefaultRhythmInsightsEngine
import com.pulseflow.core.insights.InsightsSummary
import com.pulseflow.core.insights.RhythmInsightsEngine
import com.pulseflow.core.model.BiologicalSex
import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.DeadlineUrgency
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.FocusSessionRecord
import com.pulseflow.core.model.FocusTimerMode
import com.pulseflow.core.model.RecoveryOptionType
import com.pulseflow.core.model.RecoverySuggestion
import com.pulseflow.core.model.ReminderOffsetType
import com.pulseflow.core.model.SessionOutcome
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskFilter
import com.pulseflow.core.model.TaskItem
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.TaskSortOrder
import com.pulseflow.core.model.TaskStatus
import com.pulseflow.core.model.UserPreferences
import com.pulseflow.core.tasks.FitNowFilter
import com.pulseflow.core.tasks.FocusSessionLogic
import com.pulseflow.core.tasks.PlanRecoveryEngine
import com.pulseflow.core.tasks.TaskBoardManager
import com.pulseflow.core.tasks.TaskDistributionStats
import com.pulseflow.core.tasks.TaskValidationError
import com.pulseflow.core.tasks.TaskValidationResult
import com.pulseflow.core.time.SystemTimeSnapshot
import com.pulseflow.core.time.TimeProvider
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class TaskEditorState(
  val existingTask: Task? = null,
  val validationError: TaskValidationError? = null,
)

@Immutable
data class ActiveFocusSessionState(
  val task: TaskItem,
  val suggestedMinutes: Int,
  val plannedMinutes: Int,
  val remainingSeconds: Int,
  val elapsedSeconds: Int = 0,
  val timerMode: FocusTimerMode = FocusTimerMode.COUNTDOWN,
  val isPaused: Boolean,
  val startedAtMillis: Long,
  val accumulatedElapsedMillis: Long = 0L,
  val activeSegmentStartedAtMillis: Long? = null,
  val energyBandAtStart: EnergyBand,
  val showOutcomePicker: Boolean = false,
)

@Immutable
data class RecoveryCandidateUi(
  val task: TaskItem,
  val suggestions: List<RecoverySuggestion>,
)

@Immutable
data class UndoRecoverySnapshot(
  val previousTask: TaskItem,
  val message: String,
)

@Immutable
data class PulseFlowUiState(
  val isLoaded: Boolean = false,
  val formattedDate: String = "",
  val currentSlotIndex: Int = 18,
  val currentEnergyBand: EnergyBand = EnergyBand.STABLE,
  val nowMillis: Long = 0L,
  val preferences: UserPreferences = UserPreferences(),
  val appearance: AppearancePreferences = AppearancePreferences(),
  val energyProfile: List<EnergyProfileSlot> = emptyList(),
  val dailyRhythmSummary: DailyRhythmSummary? = null,
  val lastCheckIn: CheckInFeeling? = null,
  val insightsSummary: InsightsSummary? = null,
  val showQuickSetupSheet: Boolean = false,
  val showAppearanceSettingsSheet: Boolean = false,
  val allTasks: List<Task> = emptyList(),
  val visibleTasks: List<Task> = emptyList(),
  val fitNowFallbackTasks: List<Task> = emptyList(),
  val recommendedTodayTasks: List<Task> = emptyList(),
  val distributionStats: TaskDistributionStats =
    TaskDistributionStats(
      totalActiveCount = 0,
      totalCompletedCount = 0,
      totalActiveMinutes = 0,
      countByLoad = emptyMap(),
      minutesByLoad = emptyMap(),
      countByPriority = emptyMap(),
      overdueCount = 0,
      upcomingCount = 0,
    ),
  val taskFilter: TaskFilter = TaskFilter.ACTIVE,
  val taskSortOrder: TaskSortOrder = TaskSortOrder.SMART_PRIORITY,
  val fitNowOnly: Boolean = false,
  val editorState: TaskEditorState? = null,
  val taskPendingDelete: Task? = null,
  val taskPendingQuickAction: Task? = null,
  val activeFocusSession: ActiveFocusSessionState? = null,
  val interruptedFocusSession: InterruptedFocusRecovery? = null,
  val recoveryCandidates: List<RecoveryCandidateUi> = emptyList(),
  val showRecoverySheet: Boolean = false,
  val undoRecoverySnapshot: UndoRecoverySnapshot? = null,
  val pendingBackupImport: ValidatedBackupBundle? = null,
  val backupErrorMessage: String? = null,
  val backupFeedbackMessage: String? = null,
) {
  fun urgencyFor(task: Task): DeadlineUrgency =
    SHARED_TASK_BOARD_MANAGER.evaluateDeadlineUrgency(task, nowMillis)

  private companion object {
    val SHARED_TASK_BOARD_MANAGER = TaskBoardManager()
  }
}

class PulseFlowViewModel(
  private val preferencesRepository: UserPreferencesRepository,
  private val taskRepository: TaskRepository,
  private val timeProvider: TimeProvider,
  systemTimeFlow: Flow<SystemTimeSnapshot>,
  private val adaptiveLearner: AdaptiveRhythmLearner = AdaptiveRhythmLearner(),
  private val energyEngine: EnergyEngine = PulseEnergyEngine(adaptiveLearner),
  private val rhythmSummaryHelper: RhythmSummaryHelper = RhythmSummaryHelper(),
  private val insightsEngine: RhythmInsightsEngine = DefaultRhythmInsightsEngine(),
  private val taskBoardManager: TaskBoardManager = TaskBoardManager(),
  private val focusSessionLogic: FocusSessionLogic = FocusSessionLogic(),
  private val planRecoveryEngine: PlanRecoveryEngine = PlanRecoveryEngine(),
  private val fitNowFilter: FitNowFilter = FitNowFilter(),
) : ViewModel() {

  private data class CheckInRecord(
    val feeling: CheckInFeeling,
    val timestampMillis: Long,
  )

  private val checkInOverride = MutableStateFlow<CheckInRecord?>(null)
  private val manualSetupSheetOpen = MutableStateFlow(false)
  private val manualTimeRefreshFlow = MutableStateFlow(timeProvider.currentTimeSnapshot())
  private val taskFilterFlow = MutableStateFlow(TaskFilter.ACTIVE)
  private val taskSortOrderFlow = MutableStateFlow(TaskSortOrder.SMART_PRIORITY)
  private val fitNowOnlyFlow = MutableStateFlow(false)
  private val editorStateFlow = MutableStateFlow<TaskEditorState?>(null)
  private val pendingDeleteFlow = MutableStateFlow<Task?>(null)
  private val quickActionTaskFlow = MutableStateFlow<Task?>(null)
  private val activeFocusFlow = MutableStateFlow<ActiveFocusSessionState?>(null)
  private val interruptedFocusFlow = MutableStateFlow<InterruptedFocusRecovery?>(null)
  private val recoveryTasksFlow = MutableStateFlow<List<TaskItem>>(emptyList())
  private val recoverySheetOpenFlow = MutableStateFlow(false)
  private val undoSnapshotFlow = MutableStateFlow<UndoRecoverySnapshot?>(null)
  private val pendingWidgetFocusTaskIdFlow = MutableStateFlow<String?>(null)
  private val pendingBackupImportFlow = MutableStateFlow<ValidatedBackupBundle?>(null)
  private val backupErrorFlow = MutableStateFlow<String?>(null)
  private val backupFeedbackFlow = MutableStateFlow<String?>(null)
  private val appearanceSheetOpenFlow = MutableStateFlow(false)
  private val latestSessionsFlow = MutableStateFlow<List<FocusSessionRecord>>(emptyList())

  private var hasCheckedInterruptedSnapshot = false
  private var timerTickerJob: Job? = null

  private val liveTimeSnapshotFlow: Flow<SystemTimeSnapshot> =
    merge(systemTimeFlow, manualTimeRefreshFlow)

  private data class FilterAndModalControls(
    val filter: TaskFilter,
    val sortOrder: TaskSortOrder,
    val fitNowOnly: Boolean,
    val editor: TaskEditorState?,
    val pendingDelete: Task?,
    val pendingQuickAction: Task?,
  )

  private data class FocusAndRecoveryControls(
    val focusSession: ActiveFocusSessionState?,
    val interruptedFocus: InterruptedFocusRecovery?,
    val recoveryTasks: List<TaskItem>,
    val showRecoverySheet: Boolean,
    val undoSnapshot: UndoRecoverySnapshot?,
  )

  private data class BackupAndAppearanceControls(
    val pendingImport: ValidatedBackupBundle?,
    val errorMessage: String?,
    val feedbackMessage: String?,
    val appearance: AppearancePreferences,
    val showAppearanceSheet: Boolean,
  )

  private data class BaseDataBundle(
    val prefs: UserPreferences,
    val tasks: List<Task>,
    val sessions: List<FocusSessionRecord>,
    val checkIn: CheckInRecord?,
    val manualOpen: Boolean,
  )

  private val modalTargetsFlow =
    combine(editorStateFlow, pendingDeleteFlow, quickActionTaskFlow) { editor, pendingDelete, pendingQuick ->
      Triple(editor, pendingDelete, pendingQuick)
    }

  private val filterModalControlsFlow =
    combine(
      taskFilterFlow,
      taskSortOrderFlow,
      fitNowOnlyFlow,
      modalTargetsFlow,
    ) { filter, sortOrder, fitNow, modals ->
      FilterAndModalControls(
        filter = filter,
        sortOrder = sortOrder,
        fitNowOnly = fitNow,
        editor = modals.first,
        pendingDelete = modals.second,
        pendingQuickAction = modals.third,
      )
    }

  private val focusRecoveryControlsFlow =
    combine(
      activeFocusFlow,
      interruptedFocusFlow,
      recoveryTasksFlow,
      recoverySheetOpenFlow,
      undoSnapshotFlow,
    ) { focus, interrupted, recoveryTasks, showRecovery, undo ->
      FocusAndRecoveryControls(focus, interrupted, recoveryTasks, showRecovery, undo)
    }

  private val backupAndAppearanceControlsFlow =
    combine(
      pendingBackupImportFlow,
      backupErrorFlow,
      backupFeedbackFlow,
      preferencesRepository.appearancePreferencesFlow,
      appearanceSheetOpenFlow,
    ) { pendingImport, errorMsg, feedbackMsg, appearance, showAppearance ->
      BackupAndAppearanceControls(pendingImport, errorMsg, feedbackMsg, appearance, showAppearance)
    }

  private val baseDataFlow =
    combine(
      preferencesRepository.preferencesFlow,
      taskRepository.tasksFlow,
      taskRepository.focusSessionsFlow,
      checkInOverride,
      manualSetupSheetOpen,
    ) { prefs, tasks, sessions, checkIn, manualOpen ->
      latestSessionsFlow.value = sessions
      BaseDataBundle(prefs, tasks, sessions, checkIn, manualOpen)
    }

  val uiState: StateFlow<PulseFlowUiState> =
    combine(
      baseDataFlow,
      liveTimeSnapshotFlow,
      filterModalControlsFlow,
      focusRecoveryControlsFlow,
      backupAndAppearanceControlsFlow,
    ) { base, timeSnapshot, controls, focusRecovery, backupAppearance ->
      val now = timeSnapshot.nowMillis
      val currentSlot = timeSnapshot.currentSlotIndex
      val zoneId = runCatching { ZoneId.of(timeSnapshot.zoneId) }.getOrElse { ZoneId.systemDefault() }
      val profile = energyEngine.buildProfile(base.prefs, nowMillis = now, zoneId = zoneId)
      val currentBand = profile.getOrNull(currentSlot)?.band ?: EnergyBand.STABLE
      val rhythmSummary =
        rhythmSummaryHelper.summarize(
          profile = profile,
          preferences = base.prefs,
          currentSlotIndex = currentSlot,
        )

      val baseFiltered =
        taskBoardManager.filterAndSort(
          tasks = base.tasks,
          filter = controls.filter,
          sortOrder = controls.sortOrder,
          nowMillis = now,
        )
      val (visibleTasks, fitNowFallbackTasks) =
        if (controls.fitNowOnly) {
          val matched = fitNowFilter.filterMatchingTasks(baseFiltered, currentBand).map { it.id }.toSet()
          val exact = baseFiltered.filter { it.id in matched }
          val fallback =
            if (exact.isEmpty() && controls.filter != TaskFilter.COMPLETED) {
              val activePool =
                if (controls.filter == TaskFilter.ACTIVE) {
                  baseFiltered
                } else {
                  taskBoardManager.filterAndSort(
                    tasks = base.tasks,
                    filter = TaskFilter.ACTIVE,
                    sortOrder = controls.sortOrder,
                    nowMillis = now,
                  )
                }
              fitNowFilter.filterWithFallback(activePool, currentBand, fallbackLimit = 2).fallbackSuggestions
            } else {
              emptyList()
            }
          exact to fallback
        } else {
          baseFiltered to emptyList()
        }

      val recommendedToday =
        taskBoardManager.recommendTasksForCurrentSlot(
          tasks = base.tasks,
          slot = profile.getOrNull(currentSlot),
          nowMillis = now,
          limit = 3,
        )
      val distribution = taskBoardManager.summarizeDistribution(base.tasks, now)
      val observationDays =
        insightsEngine.countObservationDays(
          tasks = base.tasks,
          sessions = base.sessions,
          energyLogs = emptyList(),
          activeCheckInTimestampMillis =
            base.checkIn?.timestampMillis ?: base.prefs.lastObservedTimestampMillis,
          timeProvider = timeProvider,
        )
      val summary =
        insightsEngine.summarize(
          observationDays = observationDays,
          tasks = base.tasks,
          sessions = base.sessions,
          energyLogs = emptyList(),
        )

      val recoveryCandidates =
        focusRecovery.recoveryTasks.map { target ->
          RecoveryCandidateUi(
            task = target,
            suggestions =
              planRecoveryEngine.buildSuggestions(
                task = target,
                energyProfile = profile,
                timeProvider = timeProvider,
              ),
          )
        }

      PulseFlowUiState(
        isLoaded = true,
        formattedDate = SystemDateTimeFormatter.formatTodayVietnamese(now),
        currentSlotIndex = currentSlot,
        currentEnergyBand = currentBand,
        nowMillis = now,
        preferences = base.prefs,
        appearance = backupAppearance.appearance,
        energyProfile = profile,
        dailyRhythmSummary = rhythmSummary,
        lastCheckIn = base.checkIn?.feeling,
        insightsSummary = summary,
        showQuickSetupSheet = !base.prefs.hasCompletedOnboarding || base.manualOpen,
        showAppearanceSettingsSheet = backupAppearance.showAppearanceSheet,
        allTasks = base.tasks,
        visibleTasks = visibleTasks,
        fitNowFallbackTasks = fitNowFallbackTasks,
        recommendedTodayTasks = recommendedToday,
        distributionStats = distribution,
        taskFilter = controls.filter,
        taskSortOrder = controls.sortOrder,
        fitNowOnly = controls.fitNowOnly,
        editorState = controls.editor,
        taskPendingDelete = controls.pendingDelete,
        taskPendingQuickAction = controls.pendingQuickAction,
        activeFocusSession = focusRecovery.focusSession,
        interruptedFocusSession = focusRecovery.interruptedFocus,
        recoveryCandidates = recoveryCandidates,
        showRecoverySheet = focusRecovery.showRecoverySheet,
        undoRecoverySnapshot = focusRecovery.undoSnapshot,
        pendingBackupImport = backupAppearance.pendingImport,
        backupErrorMessage = backupAppearance.errorMessage,
        backupFeedbackMessage = backupAppearance.feedbackMessage,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = PulseFlowUiState(isLoaded = false, nowMillis = timeProvider.nowMillis()),
    )

  init {
    viewModelScope.launch {
      combine(
        preferencesRepository.preferencesFlow.distinctUntilChanged(),
        liveTimeSnapshotFlow.map { it.zoneId to it.todayStartMillis }.distinctUntilChanged(),
      ) { prefs, (zoneIdStr, _) ->
        prefs to zoneIdStr
      }.collect { (prefs, zoneIdStr) ->
        val zone = runCatching { ZoneId.of(zoneIdStr) }.getOrElse { ZoneId.systemDefault() }
        val profile = energyEngine.buildProfile(prefs, nowMillis = timeProvider.nowMillis(), zoneId = zone)
        if (profile.isNotEmpty()) {
          taskRepository.resyncAllActiveReminders(profile)
        }
      }
    }
    viewModelScope.launch {
      combine(
        taskRepository.tasksFlow,
        pendingWidgetFocusTaskIdFlow,
      ) { tasks, pendingTaskId ->
        tasks to pendingTaskId
      }.collect { (tasks, pendingTaskId) ->
        if (pendingTaskId != null) {
          pendingWidgetFocusTaskIdFlow.value = null
          val target = tasks.firstOrNull { it.id == pendingTaskId && !it.isCompleted }
          if (target != null) {
            startFocusSession(target)
          }
        }
      }
    }
    viewModelScope.launch {
      combine(
        preferencesRepository.activeFocusSnapshotFlow,
        taskRepository.tasksFlow,
      ) { snapshot, tasks ->
        snapshot to tasks
      }.collect { (snapshot, tasks) ->
        val currentRecovery = interruptedFocusFlow.value
        if (currentRecovery != null) {
          val stillValid = tasks.firstOrNull { it.id == currentRecovery.task.id && !it.isCompleted }
          if (stillValid == null) {
            interruptedFocusFlow.value = null
            preferencesRepository.clearActiveFocusSnapshot()
          } else if (stillValid != currentRecovery.task) {
            interruptedFocusFlow.value = currentRecovery.copy(task = stillValid)
          }
        }
        if (!hasCheckedInterruptedSnapshot) {
          hasCheckedInterruptedSnapshot = true
          if (snapshot != null && activeFocusFlow.value == null) {
            val task = tasks.firstOrNull { it.id == snapshot.taskId && !it.isCompleted }
            if (task != null) {
              interruptedFocusFlow.value =
                FocusSessionSnapshotSerializer.reconstructRecovery(
                  snapshot = snapshot,
                  task = task,
                  nowMillis = timeProvider.nowMillis(),
                )
            } else {
              preferencesRepository.clearActiveFocusSnapshot()
            }
          }
        }
      }
    }
  }

  fun refreshSystemTime() {
    val snapshot = timeProvider.currentTimeSnapshot()
    manualTimeRefreshFlow.value = snapshot
    val active = activeFocusFlow.value
    if (active != null && !active.isPaused && !active.showOutcomePicker) {
      val synced = syncFocusStateWithClock(active, snapshot.nowMillis)
      activeFocusFlow.value = synced
      if (synced.showOutcomePicker) {
        timerTickerJob?.cancel()
      } else {
        startTickerLoop()
      }
    }
    val profile = uiState.value.energyProfile
    if (profile.isNotEmpty()) {
      viewModelScope.launch {
        taskRepository.resyncAllActiveReminders(profile)
      }
    }
  }

  fun submitQuickSetup(
    wakeMinutes: Int,
    sleepMinutes: Int,
    includePostLunchLowWindow: Boolean,
  ) {
    saveRhythmPersonalization(
      wakeMinutes = wakeMinutes,
      sleepMinutes = sleepMinutes,
      includePostLunchLowWindow = includePostLunchLowWindow,
      lowEnergyStartMinutes = UserPreferences.DEFAULT_LOW_START_MINUTES,
      lowEnergyDurationMinutes = UserPreferences.DEFAULT_LOW_DURATION_MINUTES,
      chronotype = uiState.value.preferences.chronotype,
      ageYears = uiState.value.preferences.ageYears,
      biologicalSex = uiState.value.preferences.biologicalSex,
    )
  }

  fun saveRhythmPersonalization(
    wakeMinutes: Int,
    sleepMinutes: Int,
    includePostLunchLowWindow: Boolean,
    lowEnergyStartMinutes: Int,
    lowEnergyDurationMinutes: Int,
    chronotype: Chronotype,
    ageYears: Int?,
    biologicalSex: BiologicalSex,
  ) {
    viewModelScope.launch {
      preferencesRepository.saveRhythmProfile(
        wakeMinutesFromMidnight = wakeMinutes,
        sleepMinutesFromMidnight = sleepMinutes,
        includePostLunchLowWindow = includePostLunchLowWindow,
        lowEnergyStartMinutes = lowEnergyStartMinutes,
        lowEnergyDurationMinutes = lowEnergyDurationMinutes,
        chronotype = chronotype,
        ageYears = ageYears,
        biologicalSex = biologicalSex,
      )
      manualSetupSheetOpen.value = false
    }
  }

  fun resetLearnedRhythm() {
    viewModelScope.launch {
      preferencesRepository.resetLearnedDeltas()
      checkInOverride.value = null
    }
  }

  fun skipWithDefaults() {
    viewModelScope.launch {
      preferencesRepository.saveSetup(
        wakeMinutesFromMidnight = UserPreferences.DEFAULT_WAKE_MINUTES,
        sleepMinutesFromMidnight = UserPreferences.DEFAULT_SLEEP_MINUTES,
        includePostLunchLowWindow = true,
      )
      manualSetupSheetOpen.value = false
    }
  }

  fun openQuickSetup() {
    manualSetupSheetOpen.value = true
  }

  fun dismissQuickSetup() {
    if (uiState.value.preferences.hasCompletedOnboarding) {
      manualSetupSheetOpen.value = false
    }
  }

  fun openAppearanceSettings() {
    appearanceSheetOpenFlow.value = true
  }

  fun dismissAppearanceSettings() {
    appearanceSheetOpenFlow.value = false
  }

  fun setThemeMode(themeMode: ThemeModePreference) {
    viewModelScope.launch {
      preferencesRepository.setThemeMode(themeMode)
    }
  }

  fun setAccentPalette(accentPalette: AccentPalettePreference) {
    viewModelScope.launch {
      preferencesRepository.setAccentPalette(accentPalette)
    }
  }

  fun setDisplayDensity(displayDensity: DisplayDensityPreference) {
    viewModelScope.launch {
      preferencesRepository.setDisplayDensity(displayDensity)
    }
  }

  fun setSurfaceStyle(surfaceStyle: SurfaceStylePreference) {
    viewModelScope.launch {
      preferencesRepository.setSurfaceStyle(surfaceStyle)
    }
  }

  fun setReduceMotion(reduceMotion: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setReduceMotion(reduceMotion)
    }
  }

  fun submitCheckIn(feeling: CheckInFeeling) {
    val snapshot = timeProvider.currentTimeSnapshot()
    val currentPrefs = uiState.value.preferences
    val updatedDeltas =
      adaptiveLearner.recordCheckIn(
        currentDeltas = currentPrefs.observedSlotDelta,
        slotIndex = snapshot.currentSlotIndex,
        feeling = feeling,
        lastObservedTimestampMillis = currentPrefs.lastObservedTimestampMillis,
        nowMillis = snapshot.nowMillis,
      )
    checkInOverride.value = CheckInRecord(feeling = feeling, timestampMillis = snapshot.nowMillis)
    viewModelScope.launch {
      preferencesRepository.recordCheckInLearning(
        updatedDeltas = updatedDeltas,
        timestampMillis = snapshot.nowMillis,
      )
    }
  }

  fun setTaskFilter(filter: TaskFilter) {
    taskFilterFlow.value = filter
  }

  fun setTaskSortOrder(sortOrder: TaskSortOrder) {
    taskSortOrderFlow.value = sortOrder
  }

  fun toggleFitNowFilter() {
    fitNowOnlyFlow.value = !fitNowOnlyFlow.value
  }

  fun disableFitNowFilter() {
    fitNowOnlyFlow.value = false
  }

  fun showAllTasks() {
    taskFilterFlow.value = TaskFilter.ALL
    fitNowOnlyFlow.value = false
  }

  fun openCreateTask() {
    editorStateFlow.value = TaskEditorState(existingTask = null, validationError = null)
  }

  fun openEditTask(task: Task) {
    editorStateFlow.value = TaskEditorState(existingTask = task, validationError = null)
  }

  fun closeTaskEditor() {
    editorStateFlow.value = null
  }

  fun clearEditorValidationError() {
    val current = editorStateFlow.value ?: return
    if (current.validationError != null) {
      editorStateFlow.value = current.copy(validationError = null)
    }
  }

  fun saveTaskDraft(
    title: String,
    notes: String,
    priority: TaskPriority,
    load: CognitiveLoad,
    durationMinutes: Int,
    deadlineMillis: Long?,
    reminderEnabled: Boolean,
    reminderOffset: ReminderOffsetType,
  ) {
    val validation =
      taskBoardManager.validateDraft(
        title = title,
        notes = notes,
        durationMinutes = durationMinutes,
        deadlineMillis = deadlineMillis,
        reminderEnabled = reminderEnabled,
        reminderOffset = reminderOffset,
      )

    when (validation) {
      is TaskValidationResult.Invalid -> {
        val current = editorStateFlow.value ?: TaskEditorState()
        editorStateFlow.value = current.copy(validationError = validation.error)
      }
      is TaskValidationResult.Valid -> {
        val existing = editorStateFlow.value?.existingTask
        val now = timeProvider.nowMillis()
        val task =
          if (existing != null) {
            existing.copy(
              title = validation.sanitizedTitle,
              notes = validation.sanitizedNotes,
              priority = priority,
              load = load,
              durationMinutes = validation.durationMinutes,
              deadlineMillis = deadlineMillis,
              reminderEnabled = reminderEnabled,
              reminderOffset = reminderOffset,
              updatedAtMillis = now,
            )
          } else {
            Task(
              id = UUID.randomUUID().toString(),
              title = validation.sanitizedTitle,
              notes = validation.sanitizedNotes,
              load = load,
              durationMinutes = validation.durationMinutes,
              deadlineMillis = deadlineMillis,
              priority = priority,
              status = TaskStatus.PENDING,
              reminderEnabled = reminderEnabled,
              reminderOffset = reminderOffset,
              createdAtMillis = now,
              updatedAtMillis = now,
              completedAtMillis = null,
            )
          }

        val currentProfile = uiState.value.energyProfile
        viewModelScope.launch {
          taskRepository.saveTask(
            task = task,
            energyProfile = currentProfile,
          )
          editorStateFlow.value = null
        }
      }
    }
  }

  fun toggleTaskCompletion(task: Task) {
    val currentProfile = uiState.value.energyProfile
    viewModelScope.launch {
      taskRepository.toggleCompletion(
        task = task,
        energyProfile = currentProfile,
      )
    }
  }

  fun quickToggleCompleteFromSwipe(task: Task) {
    val currentProfile = uiState.value.energyProfile
    val message =
      if (task.isCompleted) "Đã mở lại \"${task.title}\""
      else "Đã hoàn thành \"${task.title}\""
    viewModelScope.launch {
      taskRepository.toggleCompletion(
        task = task,
        energyProfile = currentProfile,
      )
      undoSnapshotFlow.value = UndoRecoverySnapshot(previousTask = task, message = message)
    }
  }

  fun openTaskQuickAction(task: Task) {
    quickActionTaskFlow.value = task
  }

  fun dismissTaskQuickAction() {
    quickActionTaskFlow.value = null
  }

  fun postponeTaskToTomorrow(task: Task) {
    val now = timeProvider.nowMillis()
    val profile = uiState.value.energyProfile
    val suggestions =
      planRecoveryEngine.buildSuggestions(
        task = task,
        energyProfile = profile,
        timeProvider = timeProvider,
      )
    val rescheduleSuggestion =
      suggestions.firstOrNull { it.optionType == RecoveryOptionType.RESCHEDULE_TOMORROW }
        ?: return
    val updated = planRecoveryEngine.applyRecovery(task, rescheduleSuggestion, now)
    quickActionTaskFlow.value = null
    viewModelScope.launch {
      taskRepository.saveTask(
        task = updated,
        energyProfile = profile,
      )
      undoSnapshotFlow.value =
        UndoRecoverySnapshot(
          previousTask = task,
          message = "Đã dời \"${task.title}\" sang ngày mai",
        )
    }
  }

  fun requestDeleteTask(task: Task) {
    quickActionTaskFlow.value = null
    pendingDeleteFlow.value = task
  }

  fun dismissDeleteTask() {
    pendingDeleteFlow.value = null
  }

  fun confirmDeleteTask() {
    val target = pendingDeleteFlow.value ?: return
    pendingDeleteFlow.value = null
    viewModelScope.launch {
      taskRepository.deleteTask(target.id)
    }
  }

  // --- Focus Session Timer (wall-clock system timestamps) ---
  fun requestFocusSessionById(taskId: String) {
    val immediate = uiState.value.allTasks.firstOrNull { it.id == taskId && !it.isCompleted }
    if (immediate != null) {
      pendingWidgetFocusTaskIdFlow.value = null
      startFocusSession(immediate)
    } else {
      pendingWidgetFocusTaskIdFlow.value = taskId
    }
  }

  fun startFocusSession(task: TaskItem) {
    val now = timeProvider.nowMillis()
    val suggested = focusSessionLogic.suggestedDurationMinutes(task)
    val band = uiState.value.currentEnergyBand
    val newState =
      ActiveFocusSessionState(
        task = task,
        suggestedMinutes = suggested,
        plannedMinutes = suggested,
        remainingSeconds = suggested * 60,
        elapsedSeconds = 0,
        timerMode = FocusTimerMode.COUNTDOWN,
        isPaused = false,
        startedAtMillis = now,
        accumulatedElapsedMillis = 0L,
        activeSegmentStartedAtMillis = now,
        energyBandAtStart = band,
        showOutcomePicker = false,
      )
    interruptedFocusFlow.value = null
    activeFocusFlow.value = newState
    persistFocusSnapshot(newState)
    startTickerLoop()
  }

  fun resumeInterruptedFocusSession() {
    val recovery = interruptedFocusFlow.value ?: return
    val now = timeProvider.nowMillis()
    interruptedFocusFlow.value = null
    val resumed =
      ActiveFocusSessionState(
        task = recovery.task,
        suggestedMinutes = recovery.suggestedMinutes,
        plannedMinutes = recovery.plannedMinutes,
        remainingSeconds = recovery.remainingSeconds,
        elapsedSeconds = recovery.elapsedSeconds,
        timerMode = recovery.timerMode,
        isPaused = recovery.expiredWhileAway,
        startedAtMillis = recovery.startedAtMillis,
        accumulatedElapsedMillis = recovery.accumulatedElapsedMillis,
        activeSegmentStartedAtMillis = if (recovery.expiredWhileAway) null else now,
        energyBandAtStart = recovery.energyBandAtStart,
        showOutcomePicker = recovery.expiredWhileAway,
      )
    activeFocusFlow.value = resumed
    persistFocusSnapshot(resumed)
    if (!resumed.isPaused && !resumed.showOutcomePicker) {
      startTickerLoop()
    }
  }

  fun completeInterruptedFocusSession() {
    val recovery = interruptedFocusFlow.value ?: return
    interruptedFocusFlow.value = null
    val completedPrompt =
      ActiveFocusSessionState(
        task = recovery.task,
        suggestedMinutes = recovery.suggestedMinutes,
        plannedMinutes = recovery.plannedMinutes,
        remainingSeconds = recovery.remainingSeconds,
        elapsedSeconds = recovery.elapsedSeconds,
        timerMode = recovery.timerMode,
        isPaused = true,
        startedAtMillis = recovery.startedAtMillis,
        accumulatedElapsedMillis = recovery.accumulatedElapsedMillis,
        activeSegmentStartedAtMillis = null,
        energyBandAtStart = recovery.energyBandAtStart,
        showOutcomePicker = true,
      )
    activeFocusFlow.value = completedPrompt
    persistFocusSnapshot(completedPrompt)
  }

  fun discardInterruptedFocusSession() {
    interruptedFocusFlow.value = null
    viewModelScope.launch {
      preferencesRepository.clearActiveFocusSnapshot()
    }
  }

  fun selectFocusTimerMode(mode: FocusTimerMode) {
    val current = activeFocusFlow.value ?: return
    if (current.showOutcomePicker || current.timerMode == mode) return
    val now = timeProvider.nowMillis()
    val synced = syncFocusStateWithClock(current, now)
    val nextState =
      when (mode) {
        FocusTimerMode.STOPWATCH ->
          synced.copy(
            timerMode = FocusTimerMode.STOPWATCH,
            showOutcomePicker = false,
            isPaused = synced.isPaused,
            activeSegmentStartedAtMillis =
              if (!synced.isPaused) synced.activeSegmentStartedAtMillis ?: now else null,
          )
        FocusTimerMode.COUNTDOWN -> {
          val remaining = (synced.plannedMinutes * 60 - synced.elapsedSeconds).coerceAtLeast(0)
          if (remaining == 0) {
            synced.copy(
              timerMode = FocusTimerMode.COUNTDOWN,
              remainingSeconds = synced.plannedMinutes * 60,
              elapsedSeconds = 0,
              accumulatedElapsedMillis = 0L,
              activeSegmentStartedAtMillis = if (synced.isPaused) null else now,
              startedAtMillis = now,
              showOutcomePicker = false,
            )
          } else {
            synced.copy(
              timerMode = FocusTimerMode.COUNTDOWN,
              remainingSeconds = remaining,
              showOutcomePicker = false,
            )
          }
        }
      }
    activeFocusFlow.value = nextState
    persistFocusSnapshot(nextState)
    if (!nextState.isPaused) {
      startTickerLoop()
    }
  }

  fun selectFocusDuration(minutes: Int) {
    val current = activeFocusFlow.value ?: return
    if (current.showOutcomePicker) return
    val now = timeProvider.nowMillis()
    val clamped = minutes.coerceIn(5, 180)
    val nextState =
      current.copy(
        timerMode = FocusTimerMode.COUNTDOWN,
        plannedMinutes = clamped,
        remainingSeconds = clamped * 60,
        elapsedSeconds = 0,
        isPaused = false,
        startedAtMillis = now,
        accumulatedElapsedMillis = 0L,
        activeSegmentStartedAtMillis = now,
      )
    activeFocusFlow.value = nextState
    persistFocusSnapshot(nextState)
    startTickerLoop()
  }

  fun togglePauseFocusSession() {
    val current = activeFocusFlow.value ?: return
    if (current.showOutcomePicker) return
    val now = timeProvider.nowMillis()
    val nextState =
      if (!current.isPaused) {
        val synced = syncFocusStateWithClock(current, now)
        val totalElapsedMillis = computeElapsedMillis(synced, now)
        timerTickerJob?.cancel()
        if (synced.showOutcomePicker) {
          synced
        } else {
          synced.copy(
            isPaused = true,
            accumulatedElapsedMillis = totalElapsedMillis,
            activeSegmentStartedAtMillis = null,
          )
        }
      } else {
        current.copy(
          isPaused = false,
          activeSegmentStartedAtMillis = now,
        )
      }
    activeFocusFlow.value = nextState
    persistFocusSnapshot(nextState)
    if (!nextState.isPaused && !nextState.showOutcomePicker) {
      startTickerLoop()
    }
  }

  fun finishFocusSessionEarly() {
    timerTickerJob?.cancel()
    val current = activeFocusFlow.value ?: return
    val now = timeProvider.nowMillis()
    val totalElapsedMillis = computeElapsedMillis(current, now)
    val elapsedSecs = (totalElapsedMillis / 1_000L).toInt()
    val remainingSecs =
      if (current.timerMode == FocusTimerMode.COUNTDOWN) {
        (current.plannedMinutes * 60 - elapsedSecs).coerceAtLeast(0)
      } else {
        current.remainingSeconds
      }
    val nextState =
      current.copy(
        accumulatedElapsedMillis = totalElapsedMillis,
        activeSegmentStartedAtMillis = null,
        elapsedSeconds = elapsedSecs,
        remainingSeconds = remainingSecs,
        isPaused = true,
        showOutcomePicker = true,
      )
    activeFocusFlow.value = nextState
    persistFocusSnapshot(nextState)
  }

  fun dismissFocusSession() {
    timerTickerJob?.cancel()
    activeFocusFlow.value = null
    viewModelScope.launch {
      preferencesRepository.clearActiveFocusSnapshot()
    }
  }

  fun submitFocusOutcome(outcome: SessionOutcome) {
    timerTickerJob?.cancel()
    val sessionState = activeFocusFlow.value ?: return
    val now = timeProvider.nowMillis()
    val totalElapsedMillis = computeElapsedMillis(sessionState, now)
    val elapsedSeconds = (totalElapsedMillis / 1_000L).toInt().coerceAtLeast(1)
    val plannedMinutes =
      if (sessionState.timerMode == FocusTimerMode.STOPWATCH) {
        ((elapsedSeconds + 59) / 60).coerceAtLeast(1)
      } else {
        sessionState.plannedMinutes
      }
    val endedAtMillis = now.coerceAtLeast(sessionState.startedAtMillis)

    val record =
      focusSessionLogic.createSessionRecord(
        sessionId = UUID.randomUUID().toString(),
        task = sessionState.task,
        plannedMinutes = plannedMinutes,
        elapsedSeconds = elapsedSeconds,
        startedAtMillis = sessionState.startedAtMillis,
        endedAtMillis = endedAtMillis,
        outcome = outcome,
        energyBandAtStart = sessionState.energyBandAtStart,
      )
    val updatedTask = focusSessionLogic.applyOutcomeToTask(sessionState.task, outcome, endedAtMillis)
    val profile = uiState.value.energyProfile
    val updatedDeltas =
      adaptiveLearner.recordFocusSession(
        currentDeltas = uiState.value.preferences.observedSlotDelta,
        session = record,
        timeProvider = timeProvider,
        lastObservedTimestampMillis = uiState.value.preferences.lastObservedTimestampMillis,
      )

    activeFocusFlow.value = null
    viewModelScope.launch {
      preferencesRepository.clearActiveFocusSnapshot()
      taskRepository.recordFocusSessionAndUpdateTask(
        session = record,
        updatedTask = updatedTask,
        energyProfile = profile,
      )
      preferencesRepository.recordFocusLearning(
        updatedDeltas = updatedDeltas,
        timestampMillis = endedAtMillis,
      )
      if (outcome == SessionOutcome.OVERLOADED) {
        recoveryTasksFlow.value = listOf(updatedTask)
        recoverySheetOpenFlow.value = true
      }
    }
  }

  private fun persistFocusSnapshot(state: ActiveFocusSessionState) {
    val snapshot =
      PersistedFocusSessionSnapshot(
        taskId = state.task.id,
        suggestedMinutes = state.suggestedMinutes,
        plannedMinutes = state.plannedMinutes,
        timerMode = state.timerMode.name,
        isPaused = state.isPaused,
        startedAtMillis = state.startedAtMillis,
        accumulatedElapsedMillis = state.accumulatedElapsedMillis,
        activeSegmentStartedAtMillis = state.activeSegmentStartedAtMillis,
        energyBandAtStart = state.energyBandAtStart.name,
        showOutcomePicker = state.showOutcomePicker,
      )
    viewModelScope.launch {
      preferencesRepository.saveActiveFocusSnapshot(snapshot)
    }
  }

  private fun computeElapsedMillis(state: ActiveFocusSessionState, nowMillis: Long): Long {
    val activeDelta =
      if (!state.isPaused && !state.showOutcomePicker && state.activeSegmentStartedAtMillis != null) {
        (nowMillis - state.activeSegmentStartedAtMillis).coerceAtLeast(0L)
      } else {
        0L
      }
    return (state.accumulatedElapsedMillis + activeDelta).coerceAtLeast(0L)
  }

  private fun syncFocusStateWithClock(
    state: ActiveFocusSessionState,
    nowMillis: Long,
  ): ActiveFocusSessionState {
    val totalElapsedMillis = computeElapsedMillis(state, nowMillis)
    val totalSeconds = (totalElapsedMillis / 1_000L).toInt()
    if (state.timerMode == FocusTimerMode.STOPWATCH) {
      return state.copy(elapsedSeconds = totalSeconds)
    }
    val plannedSeconds = state.plannedMinutes * 60
    val remaining = (plannedSeconds - totalSeconds).coerceAtLeast(0)
    return if (remaining == 0) {
      state.copy(
        elapsedSeconds = plannedSeconds.coerceAtLeast(totalSeconds),
        remainingSeconds = 0,
        accumulatedElapsedMillis = totalElapsedMillis,
        activeSegmentStartedAtMillis = null,
        isPaused = true,
        showOutcomePicker = true,
      )
    } else {
      state.copy(
        elapsedSeconds = totalSeconds,
        remainingSeconds = remaining,
      )
    }
  }

  private fun startTickerLoop() {
    timerTickerJob?.cancel()
    timerTickerJob =
      viewModelScope.launch {
        while (true) {
          delay(500L)
          val current = activeFocusFlow.value ?: break
          if (current.isPaused || current.showOutcomePicker) break
          val next = syncFocusStateWithClock(current, timeProvider.nowMillis())
          activeFocusFlow.value = next
          if (next.showOutcomePicker) {
            persistFocusSnapshot(next)
            break
          }
        }
      }
  }

  // --- Plan Recovery / Lower Load Today ---
  fun openLowerLoadToday() {
    val candidates =
      planRecoveryEngine.selectCandidatesForLowerLoad(
        tasks = uiState.value.allTasks,
        nowMillis = timeProvider.nowMillis(),
      )
    recoveryTasksFlow.value = candidates
    recoverySheetOpenFlow.value = true
  }

  fun openRecoveryForTask(task: TaskItem) {
    recoveryTasksFlow.value = listOf(task)
    recoverySheetOpenFlow.value = true
  }

  fun dismissRecoverySheet() {
    recoverySheetOpenFlow.value = false
    recoveryTasksFlow.value = emptyList()
  }

  fun applyRecoverySuggestion(task: TaskItem, suggestion: RecoverySuggestion) {
    if (recoveryTasksFlow.value.none { it.id == task.id }) return
    val now = timeProvider.nowMillis()
    val updated = planRecoveryEngine.applyRecovery(task, suggestion, now)
    val profile = uiState.value.energyProfile
    val message =
      when (suggestion.optionType) {
        RecoveryOptionType.RESCHEDULE_TOMORROW ->
          "Đã dời \"${task.title}\" sang ngày mai"
        RecoveryOptionType.CONVERT_TO_LIGHT ->
          "Đã chuyển \"${task.title}\" thành việc nhẹ"
      }

    val remaining = recoveryTasksFlow.value.filterNot { it.id == task.id }
    recoveryTasksFlow.value = remaining
    if (remaining.isEmpty()) {
      recoverySheetOpenFlow.value = false
    }

    viewModelScope.launch {
      taskRepository.saveTask(
        task = updated,
        energyProfile = profile,
      )
      undoSnapshotFlow.value = UndoRecoverySnapshot(previousTask = task, message = message)
    }
  }

  fun undoLastRecovery() {
    val snapshot = undoSnapshotFlow.value ?: return
    val profile = uiState.value.energyProfile
    viewModelScope.launch {
      taskRepository.saveTask(
        task = snapshot.previousTask,
        energyProfile = profile,
      )
      undoSnapshotFlow.value = null
    }
  }

  fun clearUndoRecovery() {
    undoSnapshotFlow.value = null
  }

  // --- Local JSON Backup Export & Validated Import ---
  fun buildBackupJson(): String {
    val current = uiState.value
    return PulseFlowBackupSerializer.encode(
      preferences = current.preferences,
      tasks = current.allTasks,
      focusSessions = latestSessionsFlow.value,
      exportedAtMillis = timeProvider.nowMillis(),
    )
  }

  fun inspectBackupJson(rawJson: String) {
    when (val result = PulseFlowBackupSerializer.validateAndDecode(rawJson)) {
      is BackupImportValidationResult.Valid -> {
        backupErrorFlow.value = null
        pendingBackupImportFlow.value = result.bundle
      }
      is BackupImportValidationResult.Invalid -> {
        pendingBackupImportFlow.value = null
        backupErrorFlow.value = result.message
      }
    }
  }

  fun confirmPendingBackupImport() {
    val bundle = pendingBackupImportFlow.value ?: return
    pendingBackupImportFlow.value = null
    timerTickerJob?.cancel()
    activeFocusFlow.value = null
    interruptedFocusFlow.value = null
    checkInOverride.value = null
    val restoredProfile = energyEngine.buildInitialProfile(bundle.preferences)

    viewModelScope.launch {
      taskRepository.replaceAllData(
        tasks = bundle.tasks,
        sessions = bundle.focusSessions,
        energyProfile = restoredProfile,
      )
      preferencesRepository.restorePreferences(bundle.preferences)
      backupFeedbackFlow.value =
        "Đã khôi phục ${bundle.tasks.size} nhiệm vụ và ${bundle.focusSessions.size} phiên tập trung."
    }
  }

  fun dismissPendingBackupImport() {
    pendingBackupImportFlow.value = null
  }

  fun reportBackupIoError(message: String) {
    backupErrorFlow.value = message
  }

  fun reportBackupExportSuccess() {
    backupFeedbackFlow.value = "Đã xuất tệp sao lưu JSON thành công."
  }

  fun dismissBackupError() {
    backupErrorFlow.value = null
  }

  fun clearBackupFeedback() {
    backupFeedbackFlow.value = null
  }

  class Factory(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val taskRepository: TaskRepository,
    private val timeProvider: TimeProvider = AndroidTimeProvider(),
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return PulseFlowViewModel(
        preferencesRepository = preferencesRepository,
        taskRepository = taskRepository,
        timeProvider = timeProvider,
        systemTimeFlow = observeSystemTimeChanges(appContext, timeProvider),
      ) as T
    }
  }
}
