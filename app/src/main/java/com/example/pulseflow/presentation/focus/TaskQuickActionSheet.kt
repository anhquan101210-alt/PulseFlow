package com.example.pulseflow.presentation.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pulseflow.presentation.design.ExpressiveShapeMedallion
import com.example.pulseflow.presentation.design.ExpressiveShapes
import com.example.pulseflow.presentation.design.SemanticLabelBadge
import com.example.pulseflow.presentation.design.cognitiveLoadStyle
import com.example.pulseflow.presentation.design.liquidGlassRim
import com.example.pulseflow.presentation.design.liquidGlassTopEdge
import com.example.pulseflow.presentation.design.pulseRecoveryAction
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSemanticColors
import com.example.ui.theme.LocalPulseFlowSurfaceTokens
import com.pulseflow.core.model.Task
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskQuickActionSheet(
  task: Task,
  onPostponeTomorrow: () -> Unit,
  onOpenRecovery: () -> Unit,
  onRequestDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val coroutineScope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val semantic = LocalPulseFlowSemanticColors.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val density = LocalPulseFlowDensityMetrics.current
  val surfaceTokens = LocalPulseFlowSurfaceTokens.current

  fun hideAndRun(action: () -> Unit) {
    if (reduceMotion) {
      onDismiss()
      action()
    } else {
      coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
        onDismiss()
        action()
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
        .padding(horizontal = if (density.isCompact) 20.dp else 24.dp)
        .padding(bottom = if (density.isCompact) 20.dp else 28.dp),
      verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
    ) {
      Text(
        text = "Xử lý nhanh nhiệm vụ",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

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
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SemanticLabelBadge(style = cognitiveLoadStyle(task.load))
            Text(
              text = "${task.durationMinutes} phút",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (!task.isCompleted) {
        QuickActionPillRow(
          title = "Hoãn sang ngày mai",
          subtitle = "Dời sang khung giờ phù hợp ngày mai (có Hoàn tác)",
          icon = Icons.Rounded.EventRepeat,
          shape = ExpressiveShapes.Gem,
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          accentColor = MaterialTheme.colorScheme.primary,
          testTag = "quick_action_postpone_tomorrow",
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            hideAndRun(onPostponeTomorrow)
          },
        )

        QuickActionPillRow(
          title = "Hạ tải / Bù đắp",
          subtitle = "Chuyển thành việc nhẹ hoặc chọn khung giờ khác",
          icon = Icons.Rounded.AutoAwesome,
          shape = ExpressiveShapes.Sunny,
          containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          contentColor = MaterialTheme.colorScheme.onSurface,
          accentColor = semantic.stable,
          testTag = "quick_action_open_recovery",
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            hideAndRun(onOpenRecovery)
          },
        )
      }

      QuickActionPillRow(
        title = "Xóa nhiệm vụ",
        subtitle = "Xóa khỏi danh sách và hủy lời nhắc",
        icon = Icons.Outlined.DeleteOutline,
        shape = ExpressiveShapes.Cookie4,
        containerColor = semantic.priorityUrgentContainer,
        contentColor = semantic.onPriorityUrgentContainer,
        accentColor = semantic.priorityUrgent,
        testTag = "quick_action_delete_task",
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          hideAndRun(onRequestDelete)
        },
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        val closeInteraction = rememberPulseInteractionSource()
        TextButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (reduceMotion) {
              onDismiss()
            } else {
              coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                if (!sheetState.isVisible) onDismiss()
              }
            }
          },
          interactionSource = closeInteraction,
          modifier = Modifier
            .pulseSubtleSecondaryAction(closeInteraction, shape = MaterialTheme.shapes.small)
            .minimumInteractiveComponentSize()
            .testTag("quick_action_close_button"),
        ) {
          Text("Đóng")
        }
      }
    }
  }
}

@Composable
private fun QuickActionPillRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  shape: Shape,
  containerColor: Color,
  contentColor: Color,
  accentColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  val interaction = rememberPulseInteractionSource()
  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = RoundedCornerShape(24.dp),
    color = containerColor,
    contentColor = contentColor,
    modifier = Modifier
      .fillMaxWidth()
      .pulseRecoveryAction(interaction)
      .minimumInteractiveComponentSize()
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ExpressiveShapeMedallion(
        shape = shape,
        containerColor = accentColor.copy(alpha = 0.18f),
        contentColor = accentColor,
        icon = icon,
        contentDescription = title,
        size = 38.dp,
        iconSize = 20.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = contentColor.copy(alpha = 0.85f),
        )
      }
    }
  }
}
