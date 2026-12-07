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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pulseflow.presentation.ActiveFocusSessionState
import com.example.pulseflow.presentation.design.EnergyBandPill
import com.example.pulseflow.presentation.design.ExpressiveShapeMedallion
import com.example.pulseflow.presentation.design.ExpressiveShapes
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.SemanticLabelBadge
import com.example.pulseflow.presentation.design.WavyCircularProgressIndicator
import com.example.pulseflow.presentation.design.cognitiveLoadStyle
import com.example.pulseflow.presentation.design.liquidGlassRim
import com.example.pulseflow.presentation.design.liquidGlassTopEdge
import com.example.pulseflow.presentation.design.pulsePrimaryAction
import com.example.pulseflow.presentation.design.pulseSelectionButton
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSemanticColors
import com.example.ui.theme.LocalPulseFlowSurfaceTokens
import com.example.ui.theme.PulseTabularTypography
import com.pulseflow.core.model.DurationPreset
import com.pulseflow.core.model.FocusTimerMode
import com.pulseflow.core.model.SessionOutcome
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusSessionSheet(
  sessionState: ActiveFocusSessionState,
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
  val surfaceTokens = LocalPulseFlowSurfaceTokens.current
  val isStopwatch = sessionState.timerMode == FocusTimerMode.STOPWATCH
  val totalSeconds = (sessionState.plannedMinutes * 60).coerceAtLeast(1)
  val targetProgress =
    if (isStopwatch) 1f
    else (sessionState.remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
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
  val ringScaleState =
    animateFloatAsState(
      targetValue = if (sessionState.isPaused && !reduceMotion) 0.97f else 1f,
      animationSpec = PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion),
      label = "focusRingScale",
    )
  val ringColor by
    animateColorAsState(
      targetValue =
        when {
          sessionState.isPaused -> MaterialTheme.colorScheme.secondary
          isStopwatch -> MaterialTheme.colorScheme.tertiary
          else -> MaterialTheme.colorScheme.primary
        },
      animationSpec = PulseMotion.smoothColorTween(180, reduceMotion = reduceMotion),
      label = "focusRingColor",
    )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    containerColor = surfaceTokens.sheetContainerColor,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .liquidGlassTopEdge(
          surfaceTokens = surfaceTokens,
          reduceMotion = reduceMotion,
          rimColor = surfaceTokens.sheetRimTopColor,
        )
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
                    animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
                    label = "focusModeBg_${mode.name}",
                  )
                val activeFg by
                  animateColorAsState(
                    targetValue = MaterialTheme.colorScheme.onSecondaryContainer,
                    animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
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
                  (fadeIn(PulseMotion.smoothColorTween(160)) +
                    expandVertically(PulseMotion.settleSpatialSpring()))
                    .togetherWith(
                      fadeOut(PulseMotion.smoothColorTween(130)) +
                        shrinkVertically(PulseMotion.crispEffectSpring())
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
                        animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
                        label = "focusChipBg_${preset.minutes}",
                      )
                    val chipFg by
                      animateColorAsState(
                        targetValue =
                          if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
                        label = "focusChipFg_${preset.minutes}",
                      )
                    val label =
                      if (isSuggested) "${preset.minutes}p (Gợi ý)" else "${preset.minutes}p"
                    FilterChip(
                      selected = isSelected,
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDuration(preset.minutes)
                      },
                      interactionSource = chipInteraction,
                      shape = CircleShape,
                      label = { Text(label) },
                      colors =
                        FilterChipDefaults.filterChipColors(
                          containerColor = chipBg,
                          labelColor = chipFg,
                          selectedContainerColor = chipBg,
                          selectedLabelColor = chipFg,
                        ),
                      modifier = Modifier
                        .pulseSelectionButton(chipInteraction, selected = isSelected)
                        .minimumInteractiveComponentSize()
                        .testTag("focus_duration_${preset.minutes}"),
                    )
                  }
                }
              } else {
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassRim(
                      shape = MaterialTheme.shapes.large,
                      surfaceTokens = surfaceTokens,
                      reduceMotion = reduceMotion,
                    ),
                  shape = MaterialTheme.shapes.large,
                  color =
                    if (surfaceTokens.isLiquidGlass) surfaceTokens.elevatedCardColor
                    else MaterialTheme.colorScheme.surfaceContainer,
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

            // Expressive wavy timer ring (with frosted glass disc halo when Liquid Glass is active)
            val dialSize = if (densityMetrics.isCompact) 200.dp else 216.dp
            val dialBackdropSize = if (surfaceTokens.isLiquidGlass) dialSize + 24.dp else dialSize
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .padding(vertical = 8.dp)
                .size(dialBackdropSize)
                .graphicsLayer {
                  val s = ringScaleState.value
                  scaleX = s
                  scaleY = s
                }
                .then(
                  if (surfaceTokens.isLiquidGlass) {
                    Modifier
                      .clip(CircleShape)
                      .background(surfaceTokens.elevatedCardColor, CircleShape)
                      .liquidGlassRim(
                        shape = CircleShape,
                        surfaceTokens = surfaceTokens,
                        reduceMotion = reduceMotion,
                      )
                  } else {
                    Modifier
                  }
                ),
            ) {
              val ringRenderColor =
                if (isStopwatch) {
                  ringColor.copy(alpha = if (sessionState.isPaused) 0.35f else 0.65f)
                } else {
                  ringColor
                }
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
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text =
                    formatDurationClock(
                      if (isStopwatch) sessionState.elapsedSeconds else sessionState.remainingSeconds
                    ),
                  style = PulseTabularTypography.timerDisplay,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.testTag("focus_countdown_text"),
                )
                AnimatedContent(
                  targetState = sessionState.isPaused to isStopwatch,
                  transitionSpec = {
                    if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                    else fadeIn(PulseMotion.smoothColorTween(180)) togetherWith fadeOut(PulseMotion.smoothColorTween(140))
                  },
                  label = "focus_status_text",
                ) { (paused, stopwatch) ->
                  Text(
                    text =
                      when {
                        paused -> "Đang tạm dừng"
                        stopwatch -> "Đếm xuôi nhẹ nhàng"
                        else -> "Đang tập trung"
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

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
                  .liquidGlassRim(
                    shape = CircleShape,
                    surfaceTokens = surfaceTokens,
                    reduceMotion = reduceMotion,
                  )
                  .pulsePrimaryAction(pauseInteraction)
                  .minimumInteractiveComponentSize()
                  .testTag("focus_pause_resume_button"),
              ) {
                AnimatedContent(
                  targetState = sessionState.isPaused,
                  transitionSpec = {
                    if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                    else fadeIn(PulseMotion.smoothColorTween(160)) togetherWith fadeOut(PulseMotion.smoothColorTween(130))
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
                    containerColor =
                      if (surfaceTokens.isLiquidGlass) surfaceTokens.elevatedCardColor.copy(alpha = 0.72f)
                      else Color.Transparent,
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
              modifier = Modifier
                .fillMaxWidth()
                .liquidGlassRim(
                  shape = MaterialTheme.shapes.large,
                  surfaceTokens = surfaceTokens,
                  reduceMotion = reduceMotion,
                ),
              shape = MaterialTheme.shapes.large,
              color =
                if (surfaceTokens.isLiquidGlass) surfaceTokens.elevatedCardColor
                else MaterialTheme.colorScheme.surfaceContainer,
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
