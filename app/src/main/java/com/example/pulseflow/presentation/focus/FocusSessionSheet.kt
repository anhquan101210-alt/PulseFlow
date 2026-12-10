package com.example.pulseflow.presentation.focus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pulseflow.presentation.ActiveFocusSessionState
import com.example.pulseflow.presentation.FocusTimerClockState
import com.example.pulseflow.presentation.design.EnergyBandPill
import com.example.pulseflow.presentation.design.ExpressiveShapeMedallion
import com.example.pulseflow.presentation.design.ExpressiveShapes
import com.example.pulseflow.presentation.design.PulseExpressiveAnimations
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.SemanticLabelBadge
import com.example.pulseflow.presentation.design.WavyCircularProgressIndicator
import com.example.pulseflow.presentation.design.cognitiveLoadStyle
import com.example.pulseflow.presentation.design.expressiveInteractiveMorph
import com.example.pulseflow.presentation.design.pulsePrimaryAction
import com.example.pulseflow.presentation.design.pulseSelectionButton
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberAmbientPulseState
import com.example.pulseflow.presentation.design.rememberExpressiveMorphShape
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSemanticColors
import com.example.ui.theme.PulseExpressiveShapeTokens
import com.example.ui.theme.PulseTabularTypography
import com.pulseflow.core.model.DurationPreset
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.FocusTimerMode
import com.pulseflow.core.model.SessionOutcome
import java.util.Locale
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusSessionSheet(
  sessionState: ActiveFocusSessionState,
  timerClockFlow: StateFlow<FocusTimerClockState>,
  onSelectTimerMode: (FocusTimerMode) -> Unit,
  onSelectDuration: (Int) -> Unit,
  onTogglePause: () -> Unit,
  onFinishEarly: () -> Unit,
  onSubmitOutcome: (SessionOutcome) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val haptics = LocalHapticFeedback.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val densityMetrics = LocalPulseFlowDensityMetrics.current
  val isStopwatch = sessionState.timerMode == FocusTimerMode.STOPWATCH
  val semantic = LocalPulseFlowSemanticColors.current
  val energyColor =
    when (sessionState.energyBandAtStart) {
      EnergyBand.PEAK -> semantic.peak
      EnergyBand.STABLE -> semantic.stable
      EnergyBand.LOW -> semantic.low
    }
  val ringColor by
    animateColorAsState(
      targetValue =
        when {
          sessionState.isPaused -> MaterialTheme.colorScheme.secondary
          isStopwatch -> MaterialTheme.colorScheme.tertiary
          else -> energyColor
        },
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "focusRingColor",
    )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = PulseExpressiveShapeTokens.BottomSheetTop,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .animateContentSize(PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion))
        .padding(horizontal = if (densityMetrics.isCompact) 18.dp else 24.dp)
        .padding(bottom = if (densityMetrics.isCompact) 22.dp else 28.dp),
      verticalArrangement = Arrangement.spacedBy(if (densityMetrics.isCompact) 14.dp else 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Phiên tập trung",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = sessionState.task.title,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SemanticLabelBadge(style = cognitiveLoadStyle(sessionState.task.load))
          EnergyBandPill(band = sessionState.energyBandAtStart)
        }
      }

      AnimatedContent(
        targetState = sessionState.showOutcomePicker,
        transitionSpec = {
          if (reduceMotion) {
            fadeIn(snap()) togetherWith fadeOut(snap())
          } else {
            (fadeIn(PulseMotion.settleSpatialSpring()) +
              scaleIn(
                initialScale = 0.96f,
                animationSpec = PulseMotion.expressiveSpatialSpring(),
              ) +
              expandVertically(PulseMotion.settleSpatialSpring()))
              .togetherWith(
                fadeOut(PulseMotion.crispEffectSpring()) +
                  shrinkVertically(PulseMotion.crispEffectSpring())
              )
              .using(SizeTransform(clip = false))
          }
        },
        label = "focus_timer_or_outcome",
      ) { showOutcome ->
        if (!showOutcome) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            // Mode switch: Countdown vs gentle Stopwatch
            val modeOptions =
              listOf(
                FocusTimerMode.COUNTDOWN to "Đếm ngược",
                FocusTimerMode.STOPWATCH to "Đếm xuôi",
              )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              modeOptions.forEachIndexed { index, (mode, label) ->
                val selected = sessionState.timerMode == mode
                val segInteraction = rememberPulseInteractionSource()
                val activeBg by
                  animateColorAsState(
                    targetValue = MaterialTheme.colorScheme.secondaryContainer,
                    animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
                    label = "focusModeBg_${mode.name}",
                  )
                val activeFg by
                  animateColorAsState(
                    targetValue = MaterialTheme.colorScheme.onSecondaryContainer,
                    animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
                    label = "focusModeFg_${mode.name}",
                  )
                SegmentedButton(
                  selected = selected,
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTimerMode(mode)
                  },
                  interactionSource = segInteraction,
                  shape = SegmentedButtonDefaults.itemShape(index = index, count = modeOptions.size),
                  colors =
                    SegmentedButtonDefaults.colors(
                      activeContainerColor = activeBg,
                      activeContentColor = activeFg,
                    ),
                  modifier = Modifier
                    .pulseSelectionButton(segInteraction, selected = selected)
                    .minimumInteractiveComponentSize()
                    .testTag("focus_mode_${mode.name.lowercase()}"),
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            AnimatedContent(
              targetState = sessionState.timerMode,
              transitionSpec = {
                if (reduceMotion) {
                  fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                  (fadeIn(PulseMotion.crispSpatial()) +
                    scaleIn(
                      initialScale = 0.94f,
                      animationSpec = PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = false),
                    ) +
                    expandVertically(PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = false)))
                    .togetherWith(
                      fadeOut(PulseMotion.crispSpatial()) +
                        shrinkVertically(PulseMotion.crispSpatial())
                    )
                    .using(SizeTransform(clip = false))
                }
              },
              label = "focus_mode_options",
            ) { currentMode ->
              if (currentMode == FocusTimerMode.COUNTDOWN) {
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  DurationPreset.entries.forEach { preset ->
                    val isSuggested = preset.minutes == sessionState.suggestedMinutes
                    val isSelected = sessionState.plannedMinutes == preset.minutes
                    val chipInteraction = rememberPulseInteractionSource()
                    val chipBg by
                      animateColorAsState(
                        targetValue =
                          if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                          else MaterialTheme.colorScheme.surfaceContainer,
                        animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
                        label = "focusChipBg_${preset.minutes}",
                      )
                    val chipFg by
                      animateColorAsState(
                        targetValue =
                          if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
                        label = "focusChipFg_${preset.minutes}",
                      )
                    val label =
                      if (isSuggested) "${preset.minutes}p (Gợi ý)" else "${preset.minutes}p"
                    val chipMorph =
                      rememberExpressiveMorphShape(
                        selected = isSelected,
                        unselectedRadius = 12.dp,
                        selectedRadius = 24.dp,
                        label = "focusChipMorph_${preset.minutes}",
                        reduceMotion = reduceMotion,
                      )
                    FilterChip(
                      selected = isSelected,
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDuration(preset.minutes)
                      },
                      interactionSource = chipInteraction,
                      shape = chipMorph.shape,
                      label = {
                        Text(
                          text = label,
                          style = PulseTabularTypography.metricChip,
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
                          selectedScale = 1.04f,
                          pressedScale = 0.93f,
                        )
                        .minimumInteractiveComponentSize()
                        .testTag("focus_duration_${preset.minutes}"),
                    )
                  }
                }
              } else {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = MaterialTheme.shapes.large,
                  color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.SelfImprovement,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.tertiary,
                      modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                      text = "Chế độ nhẹ nhàng không áp lực đếm ngược — kết thúc bất cứ lúc nào.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            // Expressive wavy timer ring isolated into its own scope so 1s clock ticks never recompose buttons/chips
            val dialSize = if (densityMetrics.isCompact) 200.dp else 216.dp
            FocusTimerDialSection(
              sessionState = sessionState,
              timerClockFlow = timerClockFlow,
              ringColor = ringColor,
              dialSize = dialSize,
              reduceMotion = reduceMotion,
            )

            // Pill controls >= 48dp
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              val pauseInteraction = rememberPulseInteractionSource()
              FilledTonalButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onTogglePause()
                },
                shape = CircleShape,
                interactionSource = pauseInteraction,
                modifier = Modifier
                  .weight(1f)
                  .pulsePrimaryAction(pauseInteraction)
                  .minimumInteractiveComponentSize()
                  .testTag("focus_pause_resume_button"),
              ) {
                AnimatedContent(
                  targetState = sessionState.isPaused,
                  transitionSpec = {
                    if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                    else fadeIn(PulseMotion.crispSpatial()) togetherWith fadeOut(PulseMotion.crispSpatial())
                  },
                  label = "focus_pause_btn_content",
                ) { paused ->
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                      contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (paused) "Tiếp tục" else "Tạm dừng")
                  }
                }
              }
              val finishEarlyInteraction = rememberPulseInteractionSource()
              OutlinedButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onFinishEarly()
                },
                shape = CircleShape,
                interactionSource = finishEarlyInteraction,
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Transparent,
                  ),
                modifier = Modifier
                  .weight(1f)
                  .pulseSubtleSecondaryAction(finishEarlyInteraction, shape = CircleShape)
                  .minimumInteractiveComponentSize()
                  .testTag("focus_finish_early_button"),
              ) {
                Icon(Icons.Rounded.Stop, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isStopwatch) "Kết thúc phiên" else "Kết thúc sớm")
              }
            }
          }
        } else {
          val semantic = LocalPulseFlowSemanticColors.current
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "Phiên vừa rồi thế nào?",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Chọn nhanh 1 chạm để PulseFlow lưu lịch sử thực tế và điều chỉnh nhịp phù hợp.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            OutcomeChoiceCard(
              title = "Đã xong",
              subtitle = "Đánh dấu hoàn thành nhiệm vụ và ghi nhận phiên tập trung.",
              icon = Icons.Rounded.CheckCircle,
              shape = ExpressiveShapes.Sunny,
              containerColor = semantic.peakContainer,
              contentColor = semantic.onPeakContainer,
              tag = "focus_outcome_completed",
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSubmitOutcome(SessionOutcome.COMPLETED)
              },
            )

            OutcomeChoiceCard(
              title = "Làm được một phần",
              subtitle = "Giữ nhiệm vụ trong danh sách để tiếp tục ở khung giờ sau.",
              icon = Icons.Rounded.Timelapse,
              shape = ExpressiveShapes.Gem,
              containerColor = semantic.stableContainer,
              contentColor = semantic.onStableContainer,
              tag = "focus_outcome_partial",
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSubmitOutcome(SessionOutcome.PARTIAL)
              },
            )

            OutcomeChoiceCard(
              title = "Quá sức",
              subtitle = "Mở ngay gợi ý dời sang ngày mai hoặc chuyển thành việc nhẹ.",
              icon = Icons.Rounded.BatteryAlert,
              shape = ExpressiveShapes.Cookie4,
              containerColor = semantic.lowContainer,
              contentColor = semantic.onLowContainer,
              tag = "focus_outcome_overloaded",
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSubmitOutcome(SessionOutcome.OVERLOADED)
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FocusTimerDialSection(
  sessionState: ActiveFocusSessionState,
  timerClockFlow: StateFlow<FocusTimerClockState>,
  ringColor: Color,
  dialSize: Dp,
  reduceMotion: Boolean,
) {
  val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
  val isStopwatch = sessionState.timerMode == FocusTimerMode.STOPWATCH
  val isRunning = !sessionState.isPaused && !isStopwatch
  val auraPulse =
    rememberAmbientPulseState(
      active = isRunning,
      durationMillis = 2800,
      innerMinScale = 1f,
      innerMaxScale = 1.09f,
      innerMinAlpha = if (isDarkTheme) 0.12f else 0.08f,
      innerMaxAlpha = if (isDarkTheme) 0.30f else 0.22f,
      staticScale = 1f,
      staticAlpha = 0f,
      reduceMotion = reduceMotion,
      label = "focusTimerGlow",
    )

  val ringScaleState =
    animateFloatAsState(
      targetValue = if (sessionState.isPaused && !reduceMotion) 0.97f else 1f,
      animationSpec = PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion),
      label = "focusRingScale",
    )
  val ringRenderColor =
    if (isStopwatch) {
      ringColor.copy(alpha = if (sessionState.isPaused) 0.35f else 0.65f)
    } else {
      ringColor
    }
  val timerTextColor by
    animateColorAsState(
      targetValue =
        if (sessionState.isPaused) MaterialTheme.colorScheme.onSurfaceVariant
        else MaterialTheme.colorScheme.onSurface,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "focusTimerTextColor",
    )

  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .padding(vertical = 8.dp)
      .size(dialSize + 32.dp)
      .drawBehind {
        val glowAlpha = auraPulse.innerAlpha.value
        val glowScale = auraPulse.innerScale.value
        if (!reduceMotion && isRunning && glowAlpha > 0.001f) {
          val auraRadius = (dialSize.toPx() / 2f + 14.dp.toPx()) * glowScale
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    ringRenderColor.copy(alpha = glowAlpha),
                    ringRenderColor.copy(alpha = glowAlpha * 0.4f),
                    Color.Transparent,
                  ),
                center = center,
                radius = auraRadius,
              ),
            center = center,
            radius = auraRadius,
          )
        }
      }
      .graphicsLayer {
        val s = ringScaleState.value
        scaleX = s
        scaleY = s
      },
  ) {
    val timerClockState = timerClockFlow.collectAsStateWithLifecycle()
    val totalSeconds = (sessionState.plannedMinutes * 60).coerceAtLeast(1)
    val targetProgress =
      if (isStopwatch) 1f
      else (timerClockState.value.remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val progressState =
      animateFloatAsState(
        targetValue = targetProgress,
        animationSpec =
          when {
            reduceMotion -> snap()
            sessionState.isPaused || isStopwatch -> PulseMotion.settleSpatialSpring(reduceMotion = false)
            else -> tween(durationMillis = 980, easing = LinearEasing)
          },
        label = "focusProgress",
      )

    WavyCircularProgressIndicator(
      progress = { progressState.value },
      color = ringRenderColor,
      trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
      modifier = Modifier.size(dialSize),
      strokeWidth = 9.dp,
      waveAmplitude = if (reduceMotion) 0.dp else 3.dp,
      wavesCount = 11,
      animateWave = !reduceMotion && !sessionState.isPaused && !isStopwatch,
    )
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text =
          formatDurationClock(
            if (isStopwatch) timerClockState.value.elapsedSeconds
            else timerClockState.value.remainingSeconds
          ),
        style = PulseTabularTypography.timerDisplay,
        color = timerTextColor,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.testTag("focus_countdown_text"),
      )
      AnimatedContent(
        targetState = sessionState.isPaused to isStopwatch,
        transitionSpec = {
          if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
          else (fadeIn(PulseMotion.crispSpatial()) + scaleIn(initialScale = 0.96f, animationSpec = PulseMotion.smoothSpatial()))
            .togetherWith(fadeOut(PulseMotion.crispSpatial()))
        },
        label = "focus_status_text",
      ) { (paused, stopwatch) ->
        Text(
          text =
            when {
              paused -> "Đang tạm dừng • ${sessionState.plannedMinutes}p"
              stopwatch -> "Đếm xuôi nhẹ nhàng"
              else -> "Tập trung • ${sessionState.plannedMinutes}p"
            },
          style = PulseTabularTypography.compactStat,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun OutcomeChoiceCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  shape: Shape,
  containerColor: androidx.compose.ui.graphics.Color,
  contentColor: androidx.compose.ui.graphics.Color,
  tag: String,
  onClick: () -> Unit,
) {
  val interactionSource = rememberPulseInteractionSource()
  Surface(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier = Modifier
      .fillMaxWidth()
      .pulsePrimaryAction(interactionSource)
      .minimumInteractiveComponentSize()
      .testTag(tag),
    shape = MaterialTheme.shapes.large,
    color = containerColor,
    contentColor = contentColor,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ExpressiveShapeMedallion(
        shape = shape,
        containerColor = contentColor.copy(alpha = 0.14f),
        contentColor = contentColor,
        icon = icon,
        contentDescription = title,
        size = 42.dp,
        iconSize = 22.dp,
      )
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = contentColor.copy(alpha = 0.85f),
        )
      }
    }
  }
}

private fun formatDurationClock(totalSeconds: Int): String {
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
