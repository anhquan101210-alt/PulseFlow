package com.example.pulseflow.presentation.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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

/**
 * Shared Material 3 Expressive motion specs tuned for smooth, decisive transitions
 * without excessive overshoot, honoring the local Reduce Motion setting everywhere.
 */
object PulseMotion {
  val ExpressiveEasing: Easing = FastOutSlowInEasing

  fun <T> expressiveSpatialSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMedium,
    )

  fun <T> settleSpatialSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMediumLow,
    )

  fun <T> crispEffectSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMedium,
    )

  fun tabSwitchSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<Float> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = 480f,
    )

  fun <T> smoothColorTween(
    durationMillis: Int = 160,
    reduceMotion: Boolean = false,
  ): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else tween(durationMillis = durationMillis, easing = ExpressiveEasing)
}

@Composable
fun rememberPulseInteractionSource(): MutableInteractionSource =
  remember { MutableInteractionSource() }

/**
 * 1. Nút hành động chính: lún nhẹ, bật lại êm và dứt khoát (không nảy quá đà).
 * Tắt hiệu ứng co giãn khi bật "Giảm chuyển động".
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
      targetValue = if (isPressed && enabled) 0.96f else 1f,
      animationSpec = PulseMotion.crispEffectSpring(reduceMotion = false),
      label = "primaryActionScale",
    )
  return this.graphicsLayer {
    val s = scaleState.value
    scaleX = s
    scaleY = s
  }
}

/**
 * 2. Nút chọn trạng thái & chip lọc: phản hồi chạm êm ái, bỏ qua khi bật "Giảm chuyển động".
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
      isPressed -> 0.97f
      selected -> 1.01f
      else -> 1f
    }
  val scaleState =
    animateFloatAsState(
      targetValue = targetScale,
      animationSpec = PulseMotion.expressiveSpatialSpring(reduceMotion = false),
      label = "selectionBtnScale",
    )
  return this.graphicsLayer {
    val s = scaleState.value
    scaleX = s
    scaleY = s
  }
}

/**
 * 3. Nút hạ tải / bù đắp kế hoạch: hạ nhấn êm, tự động tắt co giãn khi bật "Giảm chuyển động".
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
      animationSpec = PulseMotion.settleSpatialSpring(reduceMotion = false),
      label = "recoveryActionScale",
    )
  val alphaState =
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.88f else 1f,
      animationSpec = PulseMotion.smoothColorTween(150, reduceMotion = false),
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
      animationSpec = PulseMotion.smoothColorTween(140, reduceMotion = reduceMotion),
      label = "secondaryActionAlpha",
    )
  val tintState =
    animateColorAsState(
      targetValue =
        if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        else Color.Transparent,
      animationSpec = PulseMotion.smoothColorTween(140, reduceMotion = reduceMotion),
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
