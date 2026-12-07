package com.example.pulseflow.presentation.focus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.pulseflow.presentation.RecoveryCandidateUi
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.SemanticLabelBadge
import com.example.pulseflow.presentation.design.cognitiveLoadStyle
import com.example.pulseflow.presentation.design.formatSlotTime
import com.example.pulseflow.presentation.design.liquidGlassRim
import com.example.pulseflow.presentation.design.liquidGlassTopEdge
import com.example.pulseflow.presentation.design.pulseRecoveryAction
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSurfaceTokens
import com.pulseflow.core.model.RecoveryOptionType
import com.pulseflow.core.model.RecoverySuggestion
import com.pulseflow.core.model.TaskItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanRecoverySheet(
  candidates: List<RecoveryCandidateUi>,
  onApplySuggestion: (TaskItem, RecoverySuggestion) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val haptics = LocalHapticFeedback.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val density = LocalPulseFlowDensityMetrics.current
  val surfaceTokens = LocalPulseFlowSurfaceTokens.current
  val coroutineScope = rememberCoroutineScope()

  fun smoothDismiss() {
    if (reduceMotion) {
      onDismiss()
    } else {
      coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
        if (!sheetState.isVisible) onDismiss()
      }
    }
  }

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
        .padding(horizontal = if (density.isCompact) 20.dp else 24.dp)
        .padding(bottom = if (density.isCompact) 20.dp else 28.dp),
      verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Bù đắp khi vỡ kế hoạch",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Text(
        text = "Chọn cách điều chỉnh bình tĩnh theo mức sức hiện tại. Mọi nhiệm vụ của bạn vẫn được giữ nguyên vẹn.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      AnimatedContent(
        targetState = candidates.isEmpty(),
        transitionSpec = {
          if (reduceMotion) {
            fadeIn(snap()) togetherWith fadeOut(snap())
          } else {
            (fadeIn(PulseMotion.settleSpatialSpring()) +
              expandVertically(PulseMotion.settleSpatialSpring()))
              .togetherWith(
                fadeOut(PulseMotion.crispEffectSpring()) +
                  shrinkVertically(PulseMotion.crispEffectSpring())
              )
              .using(SizeTransform(clip = false))
          }
        },
        label = "recovery_candidates_state",
      ) { isEmpty ->
        if (isEmpty) {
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
              modifier = Modifier.padding(density.cardPadding),
              verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
            ) {
              Text(
                text = "Không có việc nào cần hạ tải",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Danh sách hiện tại đang nhẹ nhàng hoặc chưa có nhiệm vụ nào bị lỡ khung giờ.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
          ) {
            candidates.forEach { candidate ->
              key(candidate.task.id) {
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
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(density.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
                  ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text(
                        text = candidate.task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        SemanticLabelBadge(style = cognitiveLoadStyle(candidate.task.load))
                        Text(
                          text = "${candidate.task.durationMinutes} phút",
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }

                    candidate.suggestions.forEach { suggestion ->
                      val isReschedule = suggestion.optionType == RecoveryOptionType.RESCHEDULE_TOMORROW
                      val buttonTitle =
                        if (isReschedule) "Dời sang khung năng lượng tương ứng ngày mai"
                        else "Chuyển thành việc nhẹ"
                      val detailText =
                        if (isReschedule && suggestion.targetSlotIndex != null) {
                          "Ngày mai • ${formatSlotTime(suggestion.targetSlotIndex!!)} — ${suggestion.reasonSummary}"
                        } else {
                          suggestion.reasonSummary
                        }

                      val suggestionInteraction = rememberPulseInteractionSource()
                      if (isReschedule) {
                        FilledTonalButton(
                          onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onApplySuggestion(candidate.task, suggestion)
                          },
                          shape = MaterialTheme.shapes.large,
                          interactionSource = suggestionInteraction,
                          colors =
                            ButtonDefaults.filledTonalButtonColors(
                              containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                          modifier = Modifier
                            .fillMaxWidth()
                            .pulseRecoveryAction(suggestionInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("recovery_reschedule_${candidate.task.id}"),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.EventRepeat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                          )
                          Spacer(modifier = Modifier.width(8.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(text = buttonTitle, style = MaterialTheme.typography.labelLarge)
                            Text(
                              text = detailText,
                              style = MaterialTheme.typography.labelSmall,
                            )
                          }
                        }
                      } else {
                        OutlinedButton(
                          onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onApplySuggestion(candidate.task, suggestion)
                          },
                          shape = MaterialTheme.shapes.large,
                          interactionSource = suggestionInteraction,
                          colors =
                            ButtonDefaults.outlinedButtonColors(
                              containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                              contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                          modifier = Modifier
                            .fillMaxWidth()
                            .pulseRecoveryAction(suggestionInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("recovery_lighten_${candidate.task.id}"),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Spa,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                          )
                          Spacer(modifier = Modifier.width(8.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(text = buttonTitle, style = MaterialTheme.typography.labelLarge)
                            Text(
                              text = detailText,
                              style = MaterialTheme.typography.labelSmall,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        val closeInteraction = rememberPulseInteractionSource()
        TextButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            smoothDismiss()
          },
          interactionSource = closeInteraction,
          modifier = Modifier
            .pulseSubtleSecondaryAction(closeInteraction, shape = MaterialTheme.shapes.small)
            .minimumInteractiveComponentSize()
            .testTag("recovery_sheet_close_button"),
        ) {
          Text("Đóng")
        }
      }
    }
  }
}
