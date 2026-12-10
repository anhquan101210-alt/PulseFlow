package com.example.pulseflow.presentation.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
import com.example.pulseflow.presentation.design.ExpressiveOrganicShape
import com.example.pulseflow.presentation.design.ExpressiveShapeMedallion
import com.example.pulseflow.presentation.design.ExpressiveShapes
import com.example.pulseflow.presentation.design.PulseEmptyStateCard
import com.example.pulseflow.presentation.design.PulseExpressiveAnimations
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.TaskCardItem
import com.example.pulseflow.presentation.design.expressiveInteractiveMorph
import com.example.pulseflow.presentation.design.pulsePrimaryAction
import com.example.pulseflow.presentation.design.pulseRecoveryAction
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberExpressiveMorphShape
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSemanticColors
import com.example.ui.theme.PulseExpressiveShapeTokens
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
  val hasActiveTasks by
    remember(uiState.allTasks) {
      derivedStateOf { uiState.allTasks.any { !it.isCompleted } }
    }
  val recommendedItems by
    remember(uiState.recommendedTodayItems) {
      derivedStateOf { uiState.recommendedTodayItems.take(3) }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = density.screenHorizontalPadding, vertical = density.screenVerticalPadding),
    verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item(key = "today_header_section", contentType = "today_header") {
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val appearanceBtnInteraction = rememberPulseInteractionSource()
            FilledTonalIconButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenAppearanceSettings()
              },
              shape = CircleShape,
              interactionSource = appearanceBtnInteraction,
              colors =
                IconButtonDefaults.filledTonalIconButtonColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                  contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              modifier = Modifier
                .size(48.dp)
                .pulseSubtleSecondaryAction(appearanceBtnInteraction, shape = CircleShape)
                .minimumInteractiveComponentSize()
                .testTag("open_appearance_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = "Cài đặt giao diện",
              )
            }
            val setupBtnInteraction = rememberPulseInteractionSource()
            FilledTonalIconButton(
              onClick = onOpenSetup,
              shape = CircleShape,
              interactionSource = setupBtnInteraction,
              colors =
                IconButtonDefaults.filledTonalIconButtonColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                  contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              modifier = Modifier
                .size(48.dp)
                .pulseSubtleSecondaryAction(setupBtnInteraction, shape = CircleShape)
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

        AnimatedVisibility(
          visible = uiState.isPreSleepWindDown,
          enter =
            if (reduceMotion) EnterTransition.None
            else fadeIn(PulseMotion.settleSpatialSpring()) + expandVertically(PulseMotion.settleSpatialSpring()),
          exit =
            if (reduceMotion) ExitTransition.None
            else fadeOut(PulseMotion.crispEffectSpring()) + shrinkVertically(PulseMotion.crispEffectSpring()),
        ) {
          Surface(
            shape = MaterialTheme.shapes.large,
            color = semantic.lowContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, semantic.low.copy(alpha = 0.3f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("pre_sleep_wind_down_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                shape = CircleShape,
                color = semantic.low.copy(alpha = 0.18f),
                modifier = Modifier.size(40.dp),
              ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.NightsStay,
                    contentDescription = null,
                    tint = semantic.low,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.wind_down_banner_title),
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.wind_down_banner_desc),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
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
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AnimatedContent(
                  targetState = currentBand,
                  transitionSpec = {
                    if (reduceMotion) {
                      fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                      fadeIn(PulseMotion.crispSpatial()) togetherWith
                        fadeOut(PulseMotion.crispSpatial())
                    }
                  },
                  label = "today_energy_pill",
                ) { animatedBand ->
                  EnergyBandPill(
                    band = animatedBand,
                    showDescription = false,
                  )
                }

                if (uiState.isPostFocusRecovery) {
                  Surface(
                    shape = CircleShape,
                    color = semantic.lowContainer.copy(alpha = 0.85f),
                    contentColor = semantic.onLowContainer,
                    border = BorderStroke(1.dp, semantic.low.copy(alpha = 0.35f)),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = semantic.low,
                      )
                      Text(
                        text = "Phục hồi nhẹ",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      )
                    }
                  }
                }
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
                Text(
                  text = "Chỉnh nhịp",
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          },
        )

        // BLOCK 2: Quick Energy Check-in with gentle 300ms surface tint morphing
        val baseCheckInSurface = MaterialTheme.colorScheme.surfaceContainerLow
        val checkInCardColor by
          animateColorAsState(
            targetValue =
              when (uiState.lastCheckIn) {
                CheckInFeeling.ENERGIZED -> lerp(baseCheckInSurface, semantic.peakContainer, 0.26f)
                CheckInFeeling.NORMAL -> lerp(baseCheckInSurface, semantic.stableContainer, 0.26f)
                CheckInFeeling.TIRED -> lerp(baseCheckInSurface, semantic.lowContainer, 0.26f)
                null -> baseCheckInSurface
              },
            animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
            label = "checkInCardSurfaceTint",
          )
        val checkInCardBorderColor by
          animateColorAsState(
            targetValue =
              when (uiState.lastCheckIn) {
                CheckInFeeling.ENERGIZED -> semantic.peak.copy(alpha = 0.28f)
                CheckInFeeling.NORMAL -> semantic.stable.copy(alpha = 0.28f)
                CheckInFeeling.TIRED -> semantic.low.copy(alpha = 0.28f)
                null -> Color.Transparent
              },
            animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
            label = "checkInCardBorderTint",
          )
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = PulseExpressiveShapeTokens.CardHero,
          color = checkInCardColor,
          border =
            if (checkInCardBorderColor.alpha > 0.01f) BorderStroke(1.dp, checkInCardBorderColor)
            else null,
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
            val selectedIndex =
              when (uiState.lastCheckIn) {
                CheckInFeeling.TIRED -> 0
                CheckInFeeling.NORMAL -> 1
                CheckInFeeling.ENERGIZED -> 2
                null -> -1
              }

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(4.dp),
            ) {
              if (selectedIndex >= 0) {
                val activeColor =
                  when (selectedIndex) {
                    0 -> semantic.lowContainer
                    1 -> semantic.stableContainer
                    else -> semantic.peakContainer
                  }
                val activeBorderColor =
                  when (selectedIndex) {
                    0 -> semantic.low
                    1 -> semantic.stable
                    else -> semantic.peak
                  }
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                  val itemWidth = maxWidth / 3f
                  val animatedOffset by
                    animateDpAsState(
                      targetValue = itemWidth * selectedIndex,
                      animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                      label = "slidingPillOffset",
                    )
                  Surface(
                    modifier = Modifier
                      .offset(x = animatedOffset)
                      .width(itemWidth)
                      .fillMaxHeight(),
                    shape = RoundedCornerShape(32.dp),
                    color = activeColor,
                    border = BorderStroke(1.5.dp, activeBorderColor.copy(alpha = 0.55f)),
                  ) {}
                }
              }

              Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                options.forEachIndexed { idx, (feeling, label) ->
                  val isSelected = selectedIndex == idx
                  val itemInteraction = rememberPulseInteractionSource()
                  val (feelingShape, feelingIcon, accentColor) =
                    when (feeling) {
                      CheckInFeeling.TIRED ->
                        Triple(ExpressiveOrganicShape.SoftScallopShape, Icons.Rounded.NightsStay, semantic.low)
                      CheckInFeeling.NORMAL ->
                        Triple(ExpressiveOrganicShape.RoundedCloverShape, Icons.Rounded.WaterDrop, semantic.stable)
                      CheckInFeeling.ENERGIZED ->
                        Triple(ExpressiveOrganicShape.BurstScallopShape, Icons.Rounded.Bolt, semantic.peak)
                    }
                  val contentFg =
                    if (isSelected) {
                      when (feeling) {
                        CheckInFeeling.TIRED -> semantic.onLowContainer
                        CheckInFeeling.NORMAL -> semantic.onStableContainer
                        CheckInFeeling.ENERGIZED -> semantic.onPeakContainer
                      }
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    }

                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight()
                      .clickable(
                        interactionSource = itemInteraction,
                        indication = ripple(bounded = true),
                        onClick = {
                          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                          onSelectCheckIn(feeling)
                        },
                      )
                      .minimumInteractiveComponentSize()
                      .semantics {
                        selected = isSelected
                        role = Role.RadioButton
                      }
                      .testTag("checkin_${feeling.name.lowercase()}_pill"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                      ExpressiveShapeMedallion(
                        shape = feelingShape,
                        containerColor =
                          if (isSelected) accentColor.copy(alpha = 0.28f)
                          else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (isSelected) contentFg else accentColor,
                        icon = feelingIcon,
                        contentDescription = label,
                        size = 32.dp,
                        iconSize = 16.dp,
                      )
                      Text(
                        text = label,
                        style =
                          MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                          ),
                        color = contentFg,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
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
                  .heightIn(min = 48.dp)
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
                .heightIn(min = 48.dp)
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

    if (recommendedItems.isEmpty()) {
      item(key = "today_empty_state", contentType = "empty_state") {
        PulseEmptyStateCard(
          icon = Icons.Rounded.CalendarToday,
          title = stringResource(R.string.today_empty_title),
          body = stringResource(R.string.today_empty_body),
          shape = ExpressiveOrganicShape.SoftScallopShape,
          modifier = Modifier
            .widthIn(max = 640.dp)
            .testTag("today_empty_state"),
        )
      }
    } else {
      items(
        items = recommendedItems,
        key = { it.task.id },
        contentType = { "task_card" },
      ) { item ->
        val task = item.task
        TaskCardItem(
          task = task,
          urgency = item.urgency,
          onToggleComplete = { onToggleComplete(task) },
          onEdit = { onEditTask(task) },
          onPostponeTomorrow = { onPostponeTomorrow(task) },
          onRequestDelete = onRequestDelete?.let { callback -> { callback(task) } },
          onSwipeComplete = { onSwipeComplete(task) },
          onSwipeLeftAction = { (onSwipeLeftAction ?: onRecoverMissed)(task) },
          onStartFocus = { onStartFocus(task) },
          onRecoverMissed = { onRecoverMissed(task) },
          isFitNow = item.isFitNow,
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
