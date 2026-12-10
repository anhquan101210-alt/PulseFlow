package com.example.pulseflow.presentation.inbox

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.pulseflow.presentation.PulseFlowUiState
import com.example.pulseflow.presentation.design.ExpressiveOrganicShape
import com.example.pulseflow.presentation.design.PulseEmptyStateCard
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.TaskCardItem
import com.example.pulseflow.presentation.design.animateExpressiveToggleRotation
import com.example.pulseflow.presentation.design.expressiveInteractiveMorph
import com.example.pulseflow.presentation.design.pulsePrimaryAction
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberExpressiveMorphShape
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.PulseExpressiveShapeTokens
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskFilter
import com.pulseflow.core.model.TaskSortOrder

@Composable
fun InboxScreen(
  uiState: PulseFlowUiState,
  onSelectFilter: (TaskFilter) -> Unit,
  onSelectSortOrder: (TaskSortOrder) -> Unit,
  onToggleFitNow: () -> Unit,
  onDisableFitNow: () -> Unit,
  onShowAllTasks: () -> Unit,
  onAddTask: () -> Unit,
  onEditTask: (Task) -> Unit,
  onToggleComplete: (Task) -> Unit,
  onPostponeTomorrow: (Task) -> Unit = {},
  onSwipeComplete: (Task) -> Unit = onToggleComplete,
  onSwipeLeftAction: ((Task) -> Unit)? = null,
  onRequestDelete: (Task) -> Unit,
  onStartFocus: (Task) -> Unit,
  onRecoverMissed: (Task) -> Unit,
  isTaskEditorOpen: Boolean = false,
  modifier: Modifier = Modifier,
) {
  var sortMenuExpanded by remember { mutableStateOf(false) }
  val haptics = LocalHapticFeedback.current
  val density = LocalPulseFlowDensityMetrics.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val listSpacing = if (density.isCompact) 8.dp else 10.dp

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding =
        PaddingValues(
          start = density.screenHorizontalPadding,
          end = density.screenHorizontalPadding,
          top = density.screenVerticalPadding,
          bottom = 124.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(listSpacing),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item(key = "inbox_header_section", contentType = "inbox_header") {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .padding(bottom = if (density.isCompact) 4.dp else 6.dp),
          verticalArrangement = Arrangement.spacedBy(if (density.isCompact) 8.dp else 12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.inbox_header),
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 2,
              modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            )

            Box {
              val sortInteraction = rememberPulseInteractionSource()
              FilledTonalButton(
                onClick = { sortMenuExpanded = true },
                interactionSource = sortInteraction,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .pulseSubtleSecondaryAction(sortInteraction, shape = CircleShape)
                  .minimumInteractiveComponentSize()
                  .testTag("sort_order_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Sort,
                  contentDescription = "Sắp xếp",
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = sortLabel(uiState.taskSortOrder),
                  style = MaterialTheme.typography.labelLarge,
                  softWrap = false,
                  maxLines = 1,
                )
              }
              DropdownMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = { sortMenuExpanded = false },
              ) {
                TaskSortOrder.entries.forEach { order ->
                  DropdownMenuItem(
                    text = { Text(sortLabel(order)) },
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onSelectSortOrder(order)
                      sortMenuExpanded = false
                    },
                    modifier = Modifier.testTag("sort_option_${order.name.lowercase()}"),
                  )
                }
              }
            }
          }

          // Thanh chip lọc 1 hàng cuộn ngang ngay dưới tiêu đề (>= 48dp touch targets)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(density.chipGap),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val chipColorSpec =
              PulseMotion.smoothColor<Color>(reduceMotion = reduceMotion)
            val fitInteraction = rememberPulseInteractionSource()
            val fitContainerColor by
              animateColorAsState(
                targetValue =
                  if (uiState.fitNowOnly) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceContainerLow,
                animationSpec = chipColorSpec,
                label = "fitNowChipBg",
              )
            val fitContentColor by
              animateColorAsState(
                targetValue =
                  if (uiState.fitNowOnly) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = chipColorSpec,
                label = "fitNowChipFg",
              )

            val fitMorphShape =
              rememberExpressiveMorphShape(
                selected = uiState.fitNowOnly,
                unselectedRadius = 12.dp,
                selectedRadius = 26.dp,
                label = "fitNowMorphShape",
                reduceMotion = reduceMotion,
              )

            FilterChip(
              selected = uiState.fitNowOnly,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleFitNow()
              },
              interactionSource = fitInteraction,
              shape = fitMorphShape.shape,
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Bolt,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = {
                Text(
                  text = "Hợp lúc này",
                  maxLines = 1,
                  softWrap = false,
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = fitContainerColor,
                  labelColor = fitContentColor,
                  iconColor = fitContentColor,
                  selectedContainerColor = fitContainerColor,
                  selectedLabelColor = fitContentColor,
                  selectedLeadingIconColor = fitContentColor,
                ),
              modifier = Modifier
                .expressiveInteractiveMorph(
                  interactionSource = fitInteraction,
                  selected = uiState.fitNowOnly,
                  selectedScale = 1.035f,
                  pressedScale = 0.935f,
                )
                .minimumInteractiveComponentSize()
                .testTag("filter_chip_fit_now"),
            )

            val filters =
              remember {
                listOf(
                  TaskFilter.ACTIVE to "Chưa xong",
                  TaskFilter.ALL to "Tất cả",
                  TaskFilter.COMPLETED to "Đã xong",
                )
              }
            filters.forEach { (filter, label) ->
              val isSelected = uiState.taskFilter == filter
              val chipInteraction = rememberPulseInteractionSource()
              val chipBg by
                animateColorAsState(
                  targetValue =
                    if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                  animationSpec = chipColorSpec,
                  label = "filterChipBg_${filter.name}",
                )
              val chipFg by
                animateColorAsState(
                  targetValue =
                    if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  animationSpec = chipColorSpec,
                  label = "filterChipFg_${filter.name}",
                )
              val chipMorphShape =
                rememberExpressiveMorphShape(
                  selected = isSelected,
                  unselectedRadius = 12.dp,
                  selectedRadius = 26.dp,
                  label = "filterChipMorph_${filter.name}",
                  reduceMotion = reduceMotion,
                )
              FilterChip(
                selected = isSelected,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectFilter(filter)
                },
                interactionSource = chipInteraction,
                shape = chipMorphShape.shape,
                label = {
                  Text(
                    text = label,
                    maxLines = 1,
                    softWrap = false,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = chipBg,
                    labelColor = chipFg,
                    selectedContainerColor = chipBg,
                    selectedLabelColor = chipFg,
                  ),
                modifier = Modifier
                  .expressiveInteractiveMorph(
                    interactionSource = chipInteraction,
                    selected = isSelected,
                    selectedScale = 1.035f,
                    pressedScale = 0.935f,
                  )
                  .minimumInteractiveComponentSize()
                  .testTag("filter_chip_${filter.name.lowercase()}"),
              )
            }
          }

          AnimatedVisibility(
            visible = uiState.fitNowOnly,
            enter =
              if (reduceMotion) EnterTransition.None
              else fadeIn(PulseMotion.settleSpatialSpring()) + expandVertically(PulseMotion.settleSpatialSpring()),
            exit =
              if (reduceMotion) ExitTransition.None
              else fadeOut(PulseMotion.crispEffectSpring()) + shrinkVertically(PulseMotion.crispEffectSpring()),
          ) {
            val fitDescription =
              when (uiState.currentEnergyBand) {
                EnergyBand.PEAK ->
                  "Đang lọc theo nhịp Sung sức — ưu tiên việc Tư duy sâu."
                EnergyBand.STABLE ->
                  "Đang lọc theo nhịp Ổn định — ưu tiên việc Xử lý vừa."
                EnergyBand.LOW ->
                  "Đang lọc theo nhịp Nhẹ — ưu tiên việc nhẹ hoặc ngắn (<= 25 phút)."
              }
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = fitDescription,
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                )
                val clearFitInteraction = rememberPulseInteractionSource()
                TextButton(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDisableFitNow()
                  },
                  interactionSource = clearFitInteraction,
                  modifier = Modifier
                    .pulseSubtleSecondaryAction(clearFitInteraction, shape = MaterialTheme.shapes.small)
                    .minimumInteractiveComponentSize()
                    .testTag("fit_now_banner_clear_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tắt lọc Hợp lúc này",
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Tắt", style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }
      }

      if (uiState.visibleTaskItems.isEmpty()) {
        item(key = "inbox_empty_state", contentType = "empty_state") {
          val isFilteredEmpty by
            remember(uiState.allTasks, uiState.fitNowOnly, uiState.taskFilter) {
              derivedStateOf {
                uiState.allTasks.isNotEmpty() && (uiState.fitNowOnly || uiState.taskFilter != TaskFilter.ALL)
              }
            }
          PulseEmptyStateCard(
            icon = Icons.Rounded.Inbox,
            title =
              when {
                uiState.allTasks.isEmpty() -> stringResource(R.string.inbox_empty_title)
                uiState.fitNowOnly -> "Chưa có việc hợp nhịp lúc này"
                uiState.taskFilter == TaskFilter.ACTIVE -> "Đã xong hết việc hiện có"
                else -> "Chưa có việc nào hoàn thành"
              },
            body =
              if (isFilteredEmpty) {
                "Mở toàn bộ danh sách hoặc chọn gợi ý nhẹ bên dưới."
              } else {
                "Chạm nút + ở góc dưới bên phải để tạo nhiệm vụ mới."
              },
            shape = ExpressiveOrganicShape.SoftScallopShape,
            modifier = Modifier
              .widthIn(max = 640.dp)
              .testTag("inbox_empty_state"),
            action =
              if (isFilteredEmpty) {
                {
                  val showAllInteraction = rememberPulseInteractionSource()
                  OutlinedButton(
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onShowAllTasks()
                    },
                    shape = CircleShape,
                    interactionSource = showAllInteraction,
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .pulseSubtleSecondaryAction(showAllInteraction, shape = CircleShape)
                      .minimumInteractiveComponentSize()
                      .testTag("inbox_show_all_button"),
                  ) {
                    Text(
                      text = "Xem tất cả",
                      style = MaterialTheme.typography.labelLarge,
                    )
                  }
                }
              } else {
                null
              },
          )
        }
        if (uiState.fitNowOnly && uiState.fitNowFallbackItems.isNotEmpty()) {
          item(key = "fit_now_fallback_header", contentType = "section_header") {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(top = 4.dp)
                .testTag("inbox_fit_now_fallback_header"),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = "Gợi ý nhẹ/ngắn có thể làm ngay",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "Việc gọn nhẹ giúp giữ đà khi chưa có việc khớp hoàn toàn với nhịp hiện tại.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          items(
            items = uiState.fitNowFallbackItems,
            key = { "fallback_${it.task.id}" },
            contentType = { "task_card" },
          ) { item ->
            val task = item.task
            Box(
              modifier =
                if (reduceMotion) {
                  Modifier.fillMaxWidth()
                } else {
                  Modifier
                    .fillMaxWidth()
                    .animateItem(
                      fadeInSpec = PulseMotion.settleSpatialSpring(),
                      placementSpec = PulseMotion.settleSpatialSpring(),
                      fadeOutSpec = PulseMotion.crispEffectSpring(),
                    )
                },
              contentAlignment = Alignment.Center,
            ) {
              TaskCardItem(
                task = task,
                urgency = item.urgency,
                onToggleComplete = { onToggleComplete(task) },
                onEdit = { onEditTask(task) },
                onPostponeTomorrow = { onPostponeTomorrow(task) },
                onRequestDelete = { onRequestDelete(task) },
                onSwipeComplete = { onSwipeComplete(task) },
                onSwipeLeftAction = { (onSwipeLeftAction ?: onPostponeTomorrow)(task) },
                onStartFocus = { onStartFocus(task) },
                onRecoverMissed = { onRecoverMissed(task) },
                isFitNow = item.isFitNow,
                modifier = Modifier.widthIn(max = 640.dp),
              )
            }
          }
        }
      } else {
        items(
          items = uiState.visibleTaskItems,
          key = { it.task.id },
          contentType = { "task_card" },
        ) { item ->
          val task = item.task
          Box(
            modifier =
              if (reduceMotion) {
                Modifier.fillMaxWidth()
              } else {
                Modifier
                  .fillMaxWidth()
                  .animateItem(
                    fadeInSpec = PulseMotion.settleSpatialSpring(),
                    placementSpec = PulseMotion.settleSpatialSpring(),
                    fadeOutSpec = PulseMotion.crispEffectSpring(),
                  )
              },
            contentAlignment = Alignment.Center,
          ) {
            TaskCardItem(
              task = task,
              urgency = item.urgency,
              onToggleComplete = { onToggleComplete(task) },
              onEdit = { onEditTask(task) },
              onPostponeTomorrow = { onPostponeTomorrow(task) },
              onRequestDelete = { onRequestDelete(task) },
              onSwipeComplete = { onSwipeComplete(task) },
              onSwipeLeftAction = { (onSwipeLeftAction ?: onPostponeTomorrow)(task) },
              onStartFocus = { onStartFocus(task) },
              onRecoverMissed = { onRecoverMissed(task) },
              isFitNow = item.isFitNow,
              modifier = Modifier.widthIn(max = 640.dp),
            )
          }
        }
      }
    }

    val fabInteraction = rememberPulseInteractionSource()
    val fabMorphShape =
      rememberExpressiveMorphShape(
        selected = isTaskEditorOpen,
        unselectedRadius = 26.dp,
        selectedRadius = 42.dp,
        label = "inboxFabMorph",
        reduceMotion = reduceMotion,
      )
    val fabIconRotation =
      animateExpressiveToggleRotation(
        expanded = isTaskEditorOpen,
        expandedDegrees = 45f,
        label = "inboxFabRotation",
        reduceMotion = reduceMotion,
      )
    LargeFloatingActionButton(
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onAddTask()
      },
      interactionSource = fabInteraction,
      shape = fabMorphShape.shape,
      containerColor = MaterialTheme.colorScheme.primaryContainer,
      contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 20.dp, bottom = 20.dp)
        .minimumInteractiveComponentSize()
        .pulsePrimaryAction(fabInteraction)
        .testTag("inbox_add_fab"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Add,
        contentDescription = stringResource(R.string.inbox_add_fab),
        modifier = Modifier
          .size(32.dp)
          .graphicsLayer {
            rotationZ = fabIconRotation.value
          },
      )
    }
  }
}

private fun sortLabel(order: TaskSortOrder): String =
  when (order) {
    TaskSortOrder.SMART_PRIORITY -> "Thông minh"
    TaskSortOrder.DEADLINE -> "Hạn chót"
    TaskSortOrder.IMPORTANCE -> "Quan trọng"
    TaskSortOrder.COGNITIVE_LOAD -> "Tập trung"
  }
