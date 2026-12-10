package com.example.pulseflow.presentation.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.LocalPulseFlowReduceMotion

@Composable
fun rememberPulseInteractionSource(): MutableInteractionSource =
  remember { MutableInteractionSource() }

/**
 * 1. Nút hành động chính: lún nhẹ khi chạm, bật nảy đàn hồi (`bouncyTap` 0.68f) khi nhả tay.
 * Tắt hoàn toàn hiệu ứng co giãn khi bật "Giảm chuyển động".
 */
@Composable
fun Modifier.pulsePrimaryAction(
  interactionSource: InteractionSource,
  enabled: Boolean = true,
): Modifier {
  val reduceMotion = LocalPulseFlowReduceMotion.current
  if (reduceMotion) return this
  val isPressed by interactionSource.collectIsPressedAsState()
  val scaleState =
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.94f else 1f,
      animationSpec =
        if (isPressed) {
          spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        } else {
          PulseMotion.bouncyTap(reduceMotion = false)
        },
      label = "primaryActionScale",
    )
  return this.graphicsLayer {
    val s = scaleState.value
    scaleX = s
    scaleY = s
  }
}

/**
 * 2. Nút chọn trạng thái & chip lọc: phản hồi chạm đàn hồi (`bouncyTap` 0.68f), nổi nhẹ khi được chọn, tắt khi "Giảm chuyển động".
 */
@Composable
fun Modifier.pulseSelectionButton(
  interactionSource: InteractionSource,
  selected: Boolean,
): Modifier {
  val reduceMotion = LocalPulseFlowReduceMotion.current
  if (reduceMotion) return this
  val isPressed by interactionSource.collectIsPressedAsState()
  val targetScale =
    when {
      isPressed -> 0.94f
      selected -> 1.025f
      else -> 1f
    }
  val scaleState =
    animateFloatAsState(
      targetValue = targetScale,
      animationSpec =
        if (isPressed) {
          spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        } else {
          PulseMotion.bouncyTap(reduceMotion = false)
        },
      label = "selectionBtnScale",
    )
  return this.graphicsLayer {
    val s = scaleState.value
    scaleX = s
    scaleY = s
  }
}

/**
 * 3. Nút hạ tải / bù đắp kế hoạch: hạ nhấn êm bằng lò xo smoothSpatial, tắt khi "Giảm chuyển động".
 */
@Composable
fun Modifier.pulseRecoveryAction(
  interactionSource: InteractionSource,
  enabled: Boolean = true,
): Modifier {
  val reduceMotion = LocalPulseFlowReduceMotion.current
  if (reduceMotion) return this
  val isPressed by interactionSource.collectIsPressedAsState()
  val scaleState =
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.975f else 1f,
      animationSpec = PulseMotion.smoothSpatial(reduceMotion = false),
      label = "recoveryActionScale",
    )
  val alphaState =
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.88f else 1f,
      animationSpec = PulseMotion.crispSpatial(reduceMotion = false),
      label = "recoveryActionAlpha",
    )
  return this.graphicsLayer {
    val s = scaleState.value
    scaleX = s
    scaleY = s
    alpha = alphaState.value
  }
}

/**
 * 4. Nút phụ / Hủy / Đóng / Xóa: vẽ sắc độ nền trong drawBehind và alpha trong graphicsLayer
 * để hoàn toàn không gây recomposition hoặc relayout khi nhấn giữ.
 */
@Composable
fun Modifier.pulseSubtleSecondaryAction(
  interactionSource: InteractionSource,
  shape: Shape = CircleShape,
): Modifier {
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val isPressed by interactionSource.collectIsPressedAsState()
  val alphaState =
    animateFloatAsState(
      targetValue = if (isPressed) 0.78f else 1f,
      animationSpec = PulseMotion.crispSpatial(reduceMotion = reduceMotion),
      label = "secondaryActionAlpha",
    )
  val tintState =
    animateColorAsState(
      targetValue =
        if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        else Color.Transparent,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "secondaryActionTint",
    )
  return this
    .drawBehind {
      val c = tintState.value
      if (c.alpha > 0.001f) {
        val outline = shape.createOutline(size, layoutDirection, this)
        drawOutline(outline = outline, color = c)
      }
    }
    .graphicsLayer {
      alpha = alphaState.value
    }
}
