package com.example.pulseflow.presentation.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.pulseflow.data.InterruptedFocusRecovery
import com.example.pulseflow.presentation.PulseFlowUiState
import com.example.pulseflow.presentation.design.EnergyBandPill
import com.example.pulseflow.presentation.design.EnergyCurveCard
import com.example.pulseflow.presentation.design.ExpressiveShapeMedallion
import com.example.pulseflow.presentation.design.ExpressiveShapes
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.TaskCardItem
import com.example.pulseflow.presentation.design.matchesEnergyBand
import com.example.pulseflow.presentation.design.pulsePrimaryAction
import com.example.pulseflow.presentation.design.pulseRecoveryAction
import com.example.pulseflow.presentation.design.pulseSelectionButton
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSemanticColors
import com.example.ui.theme.PulseTabularTypography
import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.FocusTimerMode
import com.pulseflow.core.model.Task
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
  uiState: PulseFlowUiState,
  onSelectCheckIn: (CheckInFeeling) -> Unit,
  onOpenSetup: () -> Unit,
  onOpenAppearanceSettings: () -> Unit = {},
  onLowerLoadToday: () -> Unit,
  onAddTask: () -> Unit,
  onEditTask: (Task) -> Unit,
  onToggleComplete: (Task) -> Unit,
  onPostponeTomorrow: (Task) -> Unit = {},
  onRequestDelete: ((Task) -> Unit)? = null,
  onSwipeComplete: (Task) -> Unit = onToggleComplete,
  onSwipeLeftAction: ((Task) -> Unit)? = null,
  onStartFocus: (Task) -> Unit,
  onRecoverMissed: (Task) -> Unit,
  onResumeInterruptedFocus: () -> Unit = {},
  onCompleteInterruptedFocus: () -> Unit = {},
  onDiscardInterruptedFocus: () -> Unit = {},
  isTabActive: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalPulseFlowSemanticColors.current
  val density = LocalPulseFlowDensityMetrics.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val haptics = LocalHapticFeedback.current
  val currentSlot = uiState.energyProfile.getOrNull(uiState.currentSlotIndex)
  val currentBand = currentSlot?.band ?: EnergyBand.STABLE
  val hasActiveTasks = remember(uiState.allTasks) { uiState.allTasks.any { !it.isCompleted } }
  val recommendedTasks = remember(uiState.recommendedTodayTasks) { uiState.recommendedTodayTasks.take(3) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = density.screenHorizontalPadding, vertical = density.screenVerticalPadding),
    verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item(key = "today_header_section") {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp),
        verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.today_header),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = uiState.formattedDate,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val appearanceBtnInteraction = rememberPulseInteractionSource()
            IconButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenAppearanceSettings()
              },
              interactionSource = appearanceBtnInteraction,
              modifier = Modifier
                .pulseSubtleSecondaryAction(appearanceBtnInteraction)
                .minimumInteractiveComponentSize()
                .testTag("open_appearance_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = "Cài đặt giao diện",
              )
            }
            val setupBtnInteraction = rememberPulseInteractionSource()
            IconButton(
              onClick = onOpenSetup,
              interactionSource = setupBtnInteraction,
              modifier = Modifier
                .pulseSubtleSecondaryAction(setupBtnInteraction)
                .minimumInteractiveComponentSize()
                .testTag("open_setup_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = stringResource(R.string.cd_settings_setup),
              )
            }
          }
        }

        AnimatedVisibility(
          visible = uiState.interruptedFocusSession != null,
          enter =
            if (reduceMotion) EnterTransition.None
            else fadeIn(PulseMotion.settleSpatialSpring()) + expandVertically(PulseMotion.settleSpatialSpring()),
          exit =
            if (reduceMotion) ExitTransition.None
            else fadeOut(PulseMotion.crispEffectSpring()) + shrinkVertically(PulseMotion.crispEffectSpring()),
        ) {
          val recovery = uiState.interruptedFocusSession
          if (recovery != null) {
            InterruptedFocusRecoveryCard(
              recovery = recovery,
              onResume = onResumeInterruptedFocus,
              onComplete = onCompleteInterruptedFocus,
              onDiscard = onDiscardInterruptedFocus,
            )
          }
        }

        // BLOCK 1: Minimalist Rhythm & 48-slot Energy Curve
        EnergyCurveCard(
          profile = uiState.energyProfile,
          currentSlotIndex = uiState.currentSlotIndex,
          nowMillis = uiState.nowMillis,
          isAnimationActive = isTabActive,
          topSummary = {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AnimatedContent(
                targetState = currentBand,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                  if (reduceMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                  } else {
                    fadeIn(PulseMotion.smoothColorTween(160)) togetherWith
                      fadeOut(PulseMotion.smoothColorTween(140))
                  }
                },
                label = "today_energy_pill",
              ) { animatedBand ->
                EnergyBandPill(
                  band = animatedBand,
                  showDescription = false,
                )
              }
              val customizeInteraction = rememberPulseInteractionSource()
              TextButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onOpenSetup()
                },
                shape = CircleShape,
                interactionSource = customizeInteraction,
                modifier = Modifier
                  .pulseSubtleSecondaryAction(customizeInteraction, shape = CircleShape)
                  .minimumInteractiveComponentSize()
                  .testTag("today_rhythm_customize_button"),
              ) {
                Text("Chỉnh nhịp")
              }
            }
          },
        )

        // BLOCK 2: Quick Energy Check-in
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.extraLarge,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          Column(
            modifier = Modifier.padding(density.cardPadding),
            verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
          ) {
            Text(
              text = stringResource(R.string.checkin_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            val tiredLabel = stringResource(R.string.checkin_tired)
            val normalLabel = stringResource(R.string.checkin_normal)
            val energizedLabel = stringResource(R.string.checkin_energized)
            val options =
              remember(tiredLabel, normalLabel, energizedLabel) {
                listOf(
                  CheckInFeeling.TIRED to tiredLabel,
                  CheckInFeeling.NORMAL to normalLabel,
                  CheckInFeeling.ENERGIZED to energizedLabel,
                )
              }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(density.chipGap),
            ) {
              options.forEach { (feeling, label) ->
                val isSelected = uiState.lastCheckIn == feeling
                val itemInteraction = rememberPulseInteractionSource()
                val (targetBg, targetFg, targetAccent) =
                  when (feeling) {
                    CheckInFeeling.TIRED ->
                      Triple(semantic.lowContainer, semantic.onLowContainer, semantic.low)
                    CheckInFeeling.NORMAL ->
                      Triple(semantic.stableContainer, semantic.onStableContainer, semantic.stable)
                    CheckInFeeling.ENERGIZED ->
                      Triple(semantic.peakContainer, semantic.onPeakContainer, semantic.peak)
                  }
                val (feelingShape, feelingIcon) =
                  when (feeling) {
                    CheckInFeeling.TIRED -> ExpressiveShapes.Cookie4 to Icons.Rounded.NightsStay
                    CheckInFeeling.NORMAL -> ExpressiveShapes.Gem to Icons.Rounded.WaterDrop
                    CheckInFeeling.ENERGIZED -> ExpressiveShapes.Sunny to Icons.Rounded.Bolt
                  }
                val colorSpec = PulseMotion.smoothColorTween<androidx.compose.ui.graphics.Color>(160, reduceMotion = reduceMotion)
                val containerBg by
                  animateColorAsState(
                    targetValue =
                      if (isSelected) targetBg else MaterialTheme.colorScheme.surfaceContainer,
                    animationSpec = colorSpec,
                    label = "checkInBg_${feeling.name}",
                  )
                val containerFg by
                  animateColorAsState(
                    targetValue =
                      if (isSelected) targetFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = colorSpec,
                    label = "checkInFg_${feeling.name}",
                  )
                val medallionBg by
                  animateColorAsState(
                    targetValue =
                      if (isSelected) targetAccent.copy(alpha = 0.22f)
                      else MaterialTheme.colorScheme.surfaceContainerHigh,
                    animationSpec = colorSpec,
                    label = "checkInMedBg_${feeling.name}",
                  )
                val medallionIconColor by
                  animateColorAsState(
                    targetValue =
                      if (isSelected) targetFg else targetAccent,
                    animationSpec = colorSpec,
                    label = "checkInMedFg_${feeling.name}",
                  )
                Surface(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectCheckIn(feeling)
                  },
                  interactionSource = itemInteraction,
                  shape = if (isSelected) CircleShape else RoundedCornerShape(22.dp),
                  color = containerBg,
                  contentColor = containerFg,
                  modifier = Modifier
                    .weight(1f)
                    .pulseSelectionButton(itemInteraction, selected = isSelected)
                    .minimumInteractiveComponentSize()
                    .semantics {
                      selected = isSelected
                      role = Role.RadioButton
                    }
                    .testTag("checkin_${feeling.name.lowercase()}_button"),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 6.dp, vertical = if (density.isCompact) 10.dp else 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    ExpressiveShapeMedallion(
                      shape = feelingShape,
                      containerColor = medallionBg,
                      contentColor = medallionIconColor,
                      icon = feelingIcon,
                      contentDescription = label,
                      size = if (density.isCompact) 32.dp else 34.dp,
                      iconSize = 18.dp,
                    )
                    Text(
                      text = label,
                      style =
                        MaterialTheme.typography.labelMedium.copy(
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }

        // BLOCK 3: Recommended Tasks for Current Rhythm
        Column(verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing)) {
          Text(
            text = "Việc gợi ý cho nhịp hiện tại",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(density.chipGap),
            verticalArrangement = Arrangement.spacedBy(density.chipGap),
          ) {
            if (hasActiveTasks) {
              val lowerLoadInteraction = rememberPulseInteractionSource()
              OutlinedButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onLowerLoadToday()
                },
                interactionSource = lowerLoadInteraction,
                shape = CircleShape,
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                  ),
                modifier = Modifier
                  .pulseRecoveryAction(lowerLoadInteraction)
                  .minimumInteractiveComponentSize()
                  .testTag("today_lower_load_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.EventRepeat,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Hạ tải hôm nay")
              }
            }
            val addTaskInteraction = rememberPulseInteractionSource()
            Button(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAddTask()
              },
              interactionSource = addTaskInteraction,
              shape = CircleShape,
              modifier = Modifier
                .pulsePrimaryAction(addTaskInteraction)
                .minimumInteractiveComponentSize()
                .testTag("today_add_task_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Thêm việc")
            }
          }
        }
      }
    }

    if (recommendedTasks.isEmpty()) {
      item(key = "today_empty_state") {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
          shape = MaterialTheme.shapes.extraLarge,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          Column(
            modifier = Modifier.padding(density.cardPadding),
            verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarToday,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = stringResource(R.string.today_empty_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.today_empty_body),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(
        items = recommendedTasks,
        key = { it.id },
      ) { task ->
        TaskCardItem(
          task = task,
          urgency = uiState.urgencyFor(task),
          onToggleComplete = { onToggleComplete(task) },
          onEdit = { onEditTask(task) },
          onPostponeTomorrow = { onPostponeTomorrow(task) },
          onRequestDelete = onRequestDelete?.let { callback -> { callback(task) } },
          onSwipeComplete = { onSwipeComplete(task) },
          onSwipeLeftAction = { (onSwipeLeftAction ?: onRecoverMissed)(task) },
          onStartFocus = { onStartFocus(task) },
          onRecoverMissed = { onRecoverMissed(task) },
          isFitNow = task.matchesEnergyBand(currentBand),
          modifier =
            if (reduceMotion) {
              Modifier.widthIn(max = 640.dp)
            } else {
              Modifier
                .widthIn(max = 640.dp)
                .animateItem(
                  fadeInSpec = PulseMotion.settleSpatialSpring(),
                  placementSpec = PulseMotion.settleSpatialSpring(),
                  fadeOutSpec = PulseMotion.crispEffectSpring(),
                )
            },
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InterruptedFocusRecoveryCard(
  recovery: InterruptedFocusRecovery,
  onResume: () -> Unit,
  onComplete: () -> Unit,
  onDiscard: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val density = LocalPulseFlowDensityMetrics.current
  val statusText =
    when {
      recovery.expiredWhileAway ->
        "Đã hết giờ đếm ngược (${recovery.plannedMinutes}p) khi bạn rời ứng dụng"
      recovery.timerMode == FocusTimerMode.STOPWATCH ->
        "Đang đếm xuôi • đã chạy ${formatRecoveryDuration(recovery.elapsedSeconds)}"
      else ->
        "Còn ${formatRecoveryDuration(recovery.remainingSeconds)} / ${recovery.plannedMinutes}p"
    }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("interrupted_focus_card"),
    shape = MaterialTheme.shapes.extraLarge,
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
  ) {
    Column(
      modifier = Modifier.padding(density.cardPadding),
      verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        ExpressiveShapeMedallion(
          shape = ExpressiveShapes.Gem,
          containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
          contentColor = MaterialTheme.colorScheme.primary,
          icon = Icons.Rounded.Restore,
          contentDescription = "Khôi phục phiên tập trung",
          size = 36.dp,
          iconSize = 19.dp,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Phiên tập trung bị gián đoạn",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = recovery.task.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Text(
        text = statusText,
        style = PulseTabularTypography.metricBody,
        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (!recovery.expiredWhileAway) {
          val resumeInteraction = rememberPulseInteractionSource()
          Button(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onResume()
            },
            shape = CircleShape,
            interactionSource = resumeInteraction,
            modifier = Modifier
              .pulsePrimaryAction(resumeInteraction)
              .minimumInteractiveComponentSize()
              .testTag("interrupted_focus_resume_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tiếp tục")
          }
        }
        val completeInteraction = rememberPulseInteractionSource()
        OutlinedButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onComplete()
          },
          shape = CircleShape,
          interactionSource = completeInteraction,
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.82f),
              contentColor = MaterialTheme.colorScheme.onSurface,
            ),
          modifier = Modifier
            .pulseSubtleSecondaryAction(completeInteraction, shape = CircleShape)
            .minimumInteractiveComponentSize()
            .testTag("interrupted_focus_complete_button"),
        ) {
          Text("Ghi nhận kết quả")
        }
        val discardInteraction = rememberPulseInteractionSource()
        TextButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onDiscard()
          },
          shape = CircleShape,
          interactionSource = discardInteraction,
          modifier = Modifier
            .pulseSubtleSecondaryAction(discardInteraction, shape = CircleShape)
            .minimumInteractiveComponentSize()
            .testTag("interrupted_focus_discard_button"),
        ) {
          Text("Bỏ phiên")
        }
      }
    }
  }
}

private fun formatRecoveryDuration(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val hours = safe / 3600
  val mins = (safe % 3600) / 60
  val secs = safe % 60
  return if (hours > 0) {
    String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
  } else {
    String.format(Locale.US, "%02d:%02d", mins, secs)
  }
}
