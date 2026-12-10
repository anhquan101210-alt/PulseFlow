package com.example.pulseflow.presentation.inbox

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.pulseflow.data.reminder.TaskNotificationHelper
import com.example.pulseflow.presentation.TaskEditorState
import com.example.pulseflow.data.time.SystemDateTimeFormatter
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.cognitiveLoadStyle
import com.example.pulseflow.presentation.design.pulsePrimaryAction
import com.example.pulseflow.presentation.design.pulseSelectionButton
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.pulseflow.presentation.design.taskPriorityStyle
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.PulseExpressiveShapeTokens
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.DurationPreset
import com.pulseflow.core.model.ReminderOffsetType
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.tasks.ParsedDeadlineSuggestion
import com.pulseflow.core.tasks.TaskTitleTimeParser
import com.pulseflow.core.tasks.TaskValidationError
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
  editorState: TaskEditorState,
  nowMillis: Long,
  onDismiss: () -> Unit,
  onClearError: () -> Unit,
  onSave: (
    title: String,
    notes: String,
    priority: TaskPriority,
    load: CognitiveLoad,
    durationMinutes: Int,
    deadlineMillis: Long?,
    reminderEnabled: Boolean,
    reminderOffset: ReminderOffsetType,
  ) -> Unit,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val density = LocalPulseFlowDensityMetrics.current
  val coroutineScope = rememberCoroutineScope()
  val existing = editorState.existingTask
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  fun smoothDismiss() {
    if (reduceMotion) {
      onDismiss()
    } else {
      coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
        if (!sheetState.isVisible) onDismiss()
      }
    }
  }

  var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
  var notes by remember(existing?.id) { mutableStateOf(existing?.notes ?: "") }
  var priority by remember(existing?.id) { mutableStateOf(existing?.priority ?: TaskPriority.MEDIUM) }
  var load by remember(existing?.id) { mutableStateOf(existing?.load ?: CognitiveLoad.MEDIUM) }
  var durationMinutes by remember(existing?.id) { mutableIntStateOf(existing?.durationMinutes ?: 45) }
  var hasDeadline by remember(existing?.id) { mutableStateOf(existing?.deadlineMillis != null) }
  var deadlineMillis by remember(existing?.id) {
    mutableStateOf(
      existing?.deadlineMillis ?: defaultDeadlineMillis(nowMillis)
    )
  }
  var reminderEnabled by remember(existing?.id) {
    mutableStateOf(existing?.reminderEnabled ?: false)
  }
  var reminderOffset by remember(existing?.id) {
    mutableStateOf(existing?.reminderOffset ?: ReminderOffsetType.BEFORE_15_MIN)
  }
  var dismissedSuggestionKey by remember(existing?.id) { mutableStateOf<String?>(null) }
  var showMoreOptions by remember(existing?.id) {
    mutableStateOf(
      existing != null &&
        (existing.notes.isNotBlank() ||
          existing.priority != TaskPriority.MEDIUM ||
          existing.deadlineMillis != null ||
          existing.reminderEnabled)
    )
  }

  LaunchedEffect(editorState.validationError) {
    if (editorState.validationError == TaskValidationError.DEADLINE_REQUIRED_FOR_REMINDER) {
      showMoreOptions = true
    }
  }

  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }
  var hasNotifPermission by remember {
    mutableStateOf(TaskNotificationHelper.hasPostPermission(context))
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    hasNotifPermission = TaskNotificationHelper.hasPostPermission(context)
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      hasNotifPermission = TaskNotificationHelper.hasPostPermission(context)
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    shape = PulseExpressiveShapeTokens.BottomSheetTop,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    val sheetDensity = LocalDensity.current
    val sheetFocusManager = LocalFocusManager.current
    val sheetKeyboardController = LocalSoftwareKeyboardController.current
    val isKeyboardOpen by rememberUpdatedState(WindowInsets.ime.getBottom(sheetDensity) > 0)

    BackHandler(enabled = true) {
      if (isKeyboardOpen) {
        sheetFocusManager.clearFocus(force = true)
        sheetKeyboardController?.hide()
      } else {
        smoothDismiss()
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .animateContentSize(PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion))
        .padding(horizontal = if (density.isCompact) 20.dp else 24.dp)
        .padding(bottom = if (density.isCompact) 20.dp else 28.dp),
      verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
    ) {
      Text(
        text =
          if (existing == null) stringResource(R.string.task_editor_create_title)
          else stringResource(R.string.task_editor_edit_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          onClearError()
        },
        label = { Text("Tên nhiệm vụ *") },
        placeholder = { Text("Ví dụ: Hoàn thiện báo cáo tuần") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions =
          KeyboardActions(
            onDone = {
              sheetFocusManager.clearFocus(force = true)
              sheetKeyboardController?.hide()
            }
          ),
        isError =
          editorState.validationError == TaskValidationError.EMPTY_TITLE ||
            editorState.validationError == TaskValidationError.TITLE_TOO_LONG,
        supportingText = {
          when (editorState.validationError) {
            TaskValidationError.EMPTY_TITLE -> Text("Vui lòng nhập tên nhiệm vụ.")
            TaskValidationError.TITLE_TOO_LONG -> Text("Tên nhiệm vụ tối đa 120 ký tự.")
            else -> Unit
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("task_title_input"),
      )

      val titleSuggestion =
        remember(title, nowMillis) {
          TaskTitleTimeParser.parse(
            title = title,
            nowMillis = nowMillis,
            zoneId = ZoneId.systemDefault(),
          )
        }
      val suggestionKey =
        titleSuggestion?.let { "${it.matchedPhrase}_${it.deadlineMillis}" }
      val showTimeSuggestion =
        titleSuggestion != null &&
          suggestionKey != dismissedSuggestionKey &&
          !(hasDeadline && deadlineMillis == titleSuggestion.deadlineMillis && reminderEnabled)

      AnimatedVisibility(
        visible = showTimeSuggestion,
        enter =
          if (reduceMotion) EnterTransition.None
          else fadeIn(PulseMotion.settleSpatialSpring()) + expandVertically(PulseMotion.settleSpatialSpring()),
        exit =
          if (reduceMotion) ExitTransition.None
          else fadeOut(PulseMotion.crispEffectSpring()) + shrinkVertically(PulseMotion.crispEffectSpring()),
      ) {
        if (titleSuggestion != null) {
          val applyInteraction = rememberPulseInteractionSource()
          val dismissInteraction = rememberPulseInteractionSource()
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .pulseSelectionButton(applyInteraction, selected = true)
                  .clickable(
                    interactionSource = applyInteraction,
                    indication = null,
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      hasDeadline = true
                      deadlineMillis = titleSuggestion.deadlineMillis
                      reminderEnabled = true
                      reminderOffset = ReminderOffsetType.BEFORE_15_MIN
                      onClearError()
                    },
                  )
                  .padding(vertical = 8.dp)
                  .testTag("task_time_suggestion_apply"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.AutoAwesome,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "Đặt hạn ${formatSuggestedDeadlineLabel(titleSuggestion)} & nhắc 15p",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
              IconButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  dismissedSuggestionKey = suggestionKey
                },
                interactionSource = dismissInteraction,
                modifier = Modifier
                  .pulseSubtleSecondaryAction(dismissInteraction)
                  .minimumInteractiveComponentSize()
                  .testTag("task_time_suggestion_dismiss"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Bỏ qua gợi ý thời gian",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }

      // Cognitive Load
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Mức độ tập trung (Tải nhận thức)",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CognitiveLoad.entries.forEach { option ->
            val style = cognitiveLoadStyle(option)
            val selected = load == option
            val chipInteraction = rememberPulseInteractionSource()
            val chipColorSpec =
              PulseMotion.smoothColorTween<androidx.compose.ui.graphics.Color>(
                160,
                reduceMotion = reduceMotion,
              )
            val bgColor by
              animateColorAsState(
                targetValue = if (selected) style.containerColor else MaterialTheme.colorScheme.surfaceContainer,
                animationSpec = chipColorSpec,
                label = "loadBg_${option.name}",
              )
            val fgColor by
              animateColorAsState(
                targetValue = if (selected) style.contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = chipColorSpec,
                label = "loadFg_${option.name}",
              )
            FilterChip(
              selected = selected,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                load = option
              },
              shape = CircleShape,
              interactionSource = chipInteraction,
              label = { Text(style.label) },
              leadingIcon = {
                Icon(
                  imageVector = style.icon,
                  contentDescription = style.label,
                  modifier = Modifier.size(16.dp),
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = bgColor,
                  labelColor = fgColor,
                  iconColor = fgColor,
                  selectedContainerColor = bgColor,
                  selectedLabelColor = fgColor,
                  selectedLeadingIconColor = fgColor,
                ),
              modifier = Modifier
                .pulseSelectionButton(chipInteraction, selected = selected)
                .minimumInteractiveComponentSize()
                .testTag("load_chip_${option.name.lowercase()}"),
            )
          }
        }
      }

      // Duration presets + custom stepper
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Khối thời lượng ước tính: $durationMinutes phút",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DurationPreset.entries.forEach { preset ->
            val selected = durationMinutes == preset.minutes
            val chipInteraction = rememberPulseInteractionSource()
            val durColorSpec =
              PulseMotion.smoothColorTween<androidx.compose.ui.graphics.Color>(
                160,
                reduceMotion = reduceMotion,
              )
            val bgColor by
              animateColorAsState(
                targetValue =
                  if (selected) MaterialTheme.colorScheme.secondaryContainer
                  else MaterialTheme.colorScheme.surfaceContainer,
                animationSpec = durColorSpec,
                label = "durBg_${preset.minutes}",
              )
            val fgColor by
              animateColorAsState(
                targetValue =
                  if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = durColorSpec,
                label = "durFg_${preset.minutes}",
              )
            FilterChip(
              selected = selected,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                durationMinutes = preset.minutes
              },
              shape = CircleShape,
              interactionSource = chipInteraction,
              label = { Text("${preset.minutes}p") },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = bgColor,
                  labelColor = fgColor,
                  selectedContainerColor = bgColor,
                  selectedLabelColor = fgColor,
                ),
              modifier = Modifier
                .pulseSelectionButton(chipInteraction, selected = selected)
                .minimumInteractiveComponentSize()
                .testTag("duration_chip_${preset.minutes}"),
            )
          }
          Spacer(modifier = Modifier.weight(1f))
          val minusInteraction = rememberPulseInteractionSource()
          FilledTonalIconButton(
            onClick = { durationMinutes = (durationMinutes - 5).coerceAtLeast(5) },
            interactionSource = minusInteraction,
            modifier = Modifier
              .pulseSubtleSecondaryAction(minusInteraction)
              .minimumInteractiveComponentSize()
              .testTag("duration_minus_button"),
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Giảm 5 phút")
          }
          val plusInteraction = rememberPulseInteractionSource()
          FilledTonalIconButton(
            onClick = { durationMinutes = (durationMinutes + 5).coerceAtMost(480) },
            interactionSource = plusInteraction,
            modifier = Modifier
              .pulseSubtleSecondaryAction(plusInteraction)
              .minimumInteractiveComponentSize()
              .testTag("duration_plus_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Tăng 5 phút")
          }
        }
      }

      // Collapsible "Tùy chọn thêm" section (Priority, Deadline, Reminder, Notes)
      val moreToggleInteraction = rememberPulseInteractionSource()
      val chevronRotation by
        animateFloatAsState(
          targetValue = if (showMoreOptions) 180f else 0f,
          animationSpec = PulseMotion.crispEffectSpring(reduceMotion = reduceMotion),
          label = "moreOptionsChevron",
        )
      val summaryParts =
        buildList {
          add(taskPriorityStyle(priority).label)
          if (hasDeadline) add("Hạn ${SystemDateTimeFormatter.formatDeadlineShort(deadlineMillis)}")
          if (reminderEnabled) add("Có nhắc nhở")
          if (notes.isNotBlank()) add("Có ghi chú")
        }

      Surface(
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          showMoreOptions = !showMoreOptions
        },
        interactionSource = moreToggleInteraction,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
          .fillMaxWidth()
          .pulseSubtleSecondaryAction(moreToggleInteraction, shape = MaterialTheme.shapes.large)
          .minimumInteractiveComponentSize()
          .testTag("task_editor_more_options_toggle"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Tùy chọn thêm",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = summaryParts.joinToString(separator = " • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = if (showMoreOptions) "Thu gọn tùy chọn thêm" else "Mở tùy chọn thêm",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(chevronRotation),
          )
        }
      }

      AnimatedVisibility(
        visible = showMoreOptions,
        enter =
          if (reduceMotion) EnterTransition.None
          else fadeIn(PulseMotion.settleSpatialSpring()) + expandVertically(PulseMotion.settleSpatialSpring()),
        exit =
          if (reduceMotion) ExitTransition.None
          else fadeOut(PulseMotion.crispEffectSpring()) + shrinkVertically(PulseMotion.crispEffectSpring()),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
        ) {
          // 4-level Importance
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Mức độ quan trọng",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              TaskPriority.entries.forEach { option ->
                val style = taskPriorityStyle(option)
                val selected = priority == option
                val chipInteraction = rememberPulseInteractionSource()
                val prioColorSpec =
                  PulseMotion.smoothColorTween<androidx.compose.ui.graphics.Color>(
                    160,
                    reduceMotion = reduceMotion,
                  )
                val bgColor by
                  animateColorAsState(
                    targetValue = if (selected) style.containerColor else MaterialTheme.colorScheme.surfaceContainer,
                    animationSpec = prioColorSpec,
                    label = "priorityBg_${option.name}",
                  )
                val fgColor by
                  animateColorAsState(
                    targetValue = if (selected) style.contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = prioColorSpec,
                    label = "priorityFg_${option.name}",
                  )
                FilterChip(
                  selected = selected,
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    priority = option
                  },
                  shape = CircleShape,
                  interactionSource = chipInteraction,
                  label = { Text(style.label) },
                  leadingIcon = {
                    Icon(
                      imageVector = style.icon,
                      contentDescription = style.label,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      containerColor = bgColor,
                      labelColor = fgColor,
                      iconColor = fgColor,
                      selectedContainerColor = bgColor,
                      selectedLabelColor = fgColor,
                      selectedLeadingIconColor = fgColor,
                    ),
                  modifier = Modifier
                    .pulseSelectionButton(chipInteraction, selected = selected)
                    .minimumInteractiveComponentSize()
                    .testTag("priority_chip_${option.name.lowercase()}"),
                )
              }
            }
          }

          // Deadline selector
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Đặt hạn chót",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  AnimatedVisibility(visible = hasDeadline) {
                    Text(
                      text = SystemDateTimeFormatter.formatDeadlineFull(deadlineMillis),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                Switch(
                  checked = hasDeadline,
                  onCheckedChange = {
                    hasDeadline = it
                    onClearError()
                  },
                  thumbContent = {
                    Icon(
                      imageVector = if (hasDeadline) Icons.Rounded.Check else Icons.Rounded.Close,
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("deadline_toggle_switch"),
                )
              }

              AnimatedVisibility(
                visible = hasDeadline,
                enter =
                  if (reduceMotion) EnterTransition.None
                  else fadeIn(PulseMotion.settleSpatialSpring()) + expandVertically(PulseMotion.settleSpatialSpring()),
                exit =
                  if (reduceMotion) ExitTransition.None
                  else fadeOut(PulseMotion.crispEffectSpring()) + shrinkVertically(PulseMotion.crispEffectSpring()),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  val dateBtnInteraction = rememberPulseInteractionSource()
                  OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = CircleShape,
                    interactionSource = dateBtnInteraction,
                    modifier = Modifier
                      .weight(1f)
                      .pulseSubtleSecondaryAction(dateBtnInteraction, shape = CircleShape)
                      .minimumInteractiveComponentSize()
                      .testTag("pick_deadline_date_button"),
                  ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Chọn ngày")
                  }
                  val timeBtnInteraction = rememberPulseInteractionSource()
                  OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = CircleShape,
                    interactionSource = timeBtnInteraction,
                    modifier = Modifier
                      .weight(1f)
                      .pulseSubtleSecondaryAction(timeBtnInteraction, shape = CircleShape)
                      .minimumInteractiveComponentSize()
                      .testTag("pick_deadline_time_button"),
                  ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Chọn giờ")
                  }
                }
              }
            }
          }

          // Local Offline Reminder configuration
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(
                      text = "Nhắc nhở cục bộ",
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Thông báo đúng giờ ngay trên máy, không cần mạng",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Switch(
                  checked = reminderEnabled,
                  onCheckedChange = { enabled ->
                    reminderEnabled = enabled
                    onClearError()
                  },
                  thumbContent = {
                    Icon(
                      imageVector = if (reminderEnabled) Icons.Rounded.Check else Icons.Rounded.Close,
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("reminder_toggle_switch"),
                )
              }

              AnimatedVisibility(
                visible = reminderEnabled,
                enter =
                  if (reduceMotion) EnterTransition.None
                  else fadeIn(PulseMotion.settleSpatialSpring()) + expandVertically(PulseMotion.settleSpatialSpring()),
                exit =
                  if (reduceMotion) ExitTransition.None
                  else fadeOut(PulseMotion.crispEffectSpring()) + shrinkVertically(PulseMotion.crispEffectSpring()),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  if (!hasNotifPermission) {
                    Surface(
                      shape = MaterialTheme.shapes.small,
                      color = MaterialTheme.colorScheme.secondaryContainer,
                      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Text(
                          text = stringResource(R.string.notification_permission_title),
                          style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                          text = stringResource(R.string.notification_permission_desc),
                          style = MaterialTheme.typography.bodySmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val grantInteraction = rememberPulseInteractionSource()
                            FilledTonalButton(
                              onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                              },
                              shape = CircleShape,
                              interactionSource = grantInteraction,
                              modifier = Modifier
                                .pulseSubtleSecondaryAction(grantInteraction, shape = CircleShape)
                                .minimumInteractiveComponentSize()
                                .testTag("grant_notification_permission_button"),
                            ) {
                              Text(stringResource(R.string.notification_permission_grant))
                            }
                          }
                          val settingsInteraction = rememberPulseInteractionSource()
                          OutlinedButton(
                            onClick = {
                              val intent =
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                  Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                  }
                                } else {
                                  Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                  }
                                }
                              context.startActivity(intent)
                            },
                            shape = CircleShape,
                            interactionSource = settingsInteraction,
                            modifier = Modifier
                              .pulseSubtleSecondaryAction(settingsInteraction, shape = CircleShape)
                              .minimumInteractiveComponentSize()
                              .testTag("open_notification_settings_button"),
                          ) {
                            Text(stringResource(R.string.notification_permission_settings))
                          }
                        }
                      }
                    }
                  }

                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    val offsetItems =
                      listOf(
                        ReminderOffsetType.AT_DEADLINE to "Đúng giờ hạn chót",
                        ReminderOffsetType.BEFORE_15_MIN to "Trước 15 phút",
                        ReminderOffsetType.BEFORE_1_HOUR to "Trước 1 giờ",
                        ReminderOffsetType.ENERGY_WINDOW to "Khung năng lượng phù hợp",
                      )
                    offsetItems.forEach { (offset, label) ->
                      val selected = reminderOffset == offset
                      val chipInteraction = rememberPulseInteractionSource()
                      val offsetColorSpec =
                        PulseMotion.smoothColorTween<androidx.compose.ui.graphics.Color>(
                          160,
                          reduceMotion = reduceMotion,
                        )
                      val bgColor by
                        animateColorAsState(
                          targetValue =
                            if (selected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                          animationSpec = offsetColorSpec,
                          label = "offsetBg_${offset.name}",
                        )
                      val fgColor by
                        animateColorAsState(
                          targetValue =
                            if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                          animationSpec = offsetColorSpec,
                          label = "offsetFg_${offset.name}",
                        )
                      FilterChip(
                        selected = selected,
                        onClick = {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          reminderOffset = offset
                          onClearError()
                        },
                        shape = CircleShape,
                        interactionSource = chipInteraction,
                        label = { Text(label) },
                        colors =
                          FilterChipDefaults.filterChipColors(
                            containerColor = bgColor,
                            labelColor = fgColor,
                            selectedContainerColor = bgColor,
                            selectedLabelColor = fgColor,
                          ),
                        modifier = Modifier
                          .pulseSelectionButton(chipInteraction, selected = selected)
                          .minimumInteractiveComponentSize()
                          .testTag("reminder_offset_${offset.name.lowercase()}"),
                      )
                    }
                  }

                  if (editorState.validationError == TaskValidationError.DEADLINE_REQUIRED_FOR_REMINDER) {
                    Text(
                      text = "Mốc nhắc này cần có hạn chót. Hãy bật hạn chót hoặc chọn \"Khung năng lượng phù hợp\".",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }

          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Ghi chú ngắn (tùy chọn)") },
            placeholder = { Text("Ngữ cảnh, tài liệu cần mở hoặc bước đầu tiên...") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("task_notes_input"),
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val cancelInteraction = rememberPulseInteractionSource()
        TextButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            sheetFocusManager.clearFocus(force = true)
            sheetKeyboardController?.hide()
            smoothDismiss()
          },
          interactionSource = cancelInteraction,
          modifier = Modifier
            .pulseSubtleSecondaryAction(cancelInteraction, shape = MaterialTheme.shapes.small)
            .minimumInteractiveComponentSize()
            .testTag("task_editor_cancel_button"),
        ) {
          Text("Hủy")
        }
        Spacer(modifier = Modifier.width(8.dp))
        val saveInteraction = rememberPulseInteractionSource()
        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            sheetFocusManager.clearFocus(force = true)
            sheetKeyboardController?.hide()
            onSave(
              title,
              notes,
              priority,
              load,
              durationMinutes,
              if (hasDeadline) deadlineMillis else null,
              reminderEnabled,
              reminderOffset,
            )
          },
          shape = CircleShape,
          interactionSource = saveInteraction,
          modifier = Modifier
            .pulsePrimaryAction(saveInteraction)
            .minimumInteractiveComponentSize()
            .testTag("task_editor_save_button"),
        ) {
          Text(if (existing == null) "Lưu nhiệm vụ" else "Cập nhật")
        }
      }
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = toUtcDateMillis(deadlineMillis))
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      properties = DialogProperties(dismissOnBackPress = false, usePlatformDefaultWidth = false),
      confirmButton = {
        TextButton(
          onClick = {
            val pickedUtc = datePickerState.selectedDateMillis
            if (pickedUtc != null) {
              deadlineMillis = mergeUtcDateWithLocalTime(pickedUtc, deadlineMillis)
            }
            showDatePicker = false
          }
        ) {
          Text("Chọn")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Đóng") }
      },
    ) {
      val dialogDensity = LocalDensity.current
      val dialogFocusManager = LocalFocusManager.current
      val dialogKeyboardController = LocalSoftwareKeyboardController.current
      val isDialogKeyboardOpen by rememberUpdatedState(WindowInsets.ime.getBottom(dialogDensity) > 0)

      BackHandler(enabled = true) {
        if (isDialogKeyboardOpen) {
          dialogFocusManager.clearFocus(force = true)
          dialogKeyboardController?.hide()
        } else {
          showDatePicker = false
        }
      }
      DatePicker(state = datePickerState)
    }
  }

  if (showTimePicker) {
    val zone = java.time.ZoneId.systemDefault()
    val zoned = java.time.Instant.ofEpochMilli(deadlineMillis).atZone(zone)
    val timePickerState =
      rememberTimePickerState(
        initialHour = zoned.hour,
        initialMinute = zoned.minute,
        is24Hour = true,
      )
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      title = { Text("Chọn giờ hạn chót") },
      text = {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          contentAlignment = Alignment.Center,
        ) {
          TimePicker(state = timePickerState)
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            deadlineMillis =
              java.time.Instant.ofEpochMilli(deadlineMillis)
                .atZone(zone)
                .withHour(timePickerState.hour)
                .withMinute(timePickerState.minute)
                .withSecond(0)
                .withNano(0)
                .toInstant()
                .toEpochMilli()
            showTimePicker = false
          }
        ) {
          Text("Xong")
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) { Text("Đóng") }
      },
    )
  }
}

private fun formatSuggestedDeadlineLabel(suggestion: ParsedDeadlineSuggestion): String {
  val dayLabel =
    when {
      suggestion.isToday -> "Hôm nay"
      suggestion.isTomorrow -> "Ngày mai"
      else -> SystemDateTimeFormatter.formatDeadlineShort(suggestion.deadlineMillis)
    }
  val timeText = String.format(Locale.US, "%02d:%02d", suggestion.hour, suggestion.minute)
  return if (suggestion.isToday || suggestion.isTomorrow) "$dayLabel $timeText" else dayLabel
}

private fun defaultDeadlineMillis(nowMillis: Long): Long {
  val baseInstant =
    if (nowMillis > 0L) java.time.Instant.ofEpochMilli(nowMillis)
    else java.time.Instant.now()
  return baseInstant
    .atZone(java.time.ZoneId.systemDefault())
    .plusHours(3)
    .withMinute(0)
    .withSecond(0)
    .withNano(0)
    .toInstant()
    .toEpochMilli()
}

private fun toUtcDateMillis(localMillis: Long): Long {
  val localDate =
    java.time.Instant.ofEpochMilli(localMillis)
      .atZone(java.time.ZoneId.systemDefault())
      .toLocalDate()
  return localDate.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
}

private fun mergeUtcDateWithLocalTime(utcDateMillis: Long, existingLocalMillis: Long): Long {
  val zone = java.time.ZoneId.systemDefault()
  val pickedDate =
    java.time.Instant.ofEpochMilli(utcDateMillis)
      .atZone(java.time.ZoneOffset.UTC)
      .toLocalDate()
  val existingTime =
    java.time.Instant.ofEpochMilli(existingLocalMillis)
      .atZone(zone)
      .toLocalTime()
  return pickedDate.atTime(existingTime).atZone(zone).toInstant().toEpochMilli()
}
