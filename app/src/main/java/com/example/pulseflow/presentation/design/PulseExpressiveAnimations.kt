package com.example.pulseflow.presentation.design

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.ui.theme.LocalPulseFlowReduceMotion

/**
 * Động cơ chuyển động Material 3 Expressive tối ưu GPU 120fps cho PulseFlow:
 * - Biến hình khối động (Shape Morphing) với lò xo đàn hồi (`dampingRatio = 0.62f`).
 * - Nhịp thở dịu nhẹ (Ambient Pulse) cho điểm mốc "Bây giờ" và vòng Focus Timer.
 * - Mọi biến đổi scale / rotationZ / translationY / alpha đều nằm trong `graphicsLayer`.
 * - Tôn trọng tuyệt đối `LocalPulseFlowReduceMotion` (tắt `infiniteTransition`, ép `snap()`).
 */
object PulseExpressiveAnimations {

  const val MORPH_DAMPING_RATIO = 0.62f

  fun <T> shapeMorphSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = MORPH_DAMPING_RATIO,
      stiffness = Spring.StiffnessMediumLow,
    )

  fun <T> quickPressSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessHigh,
    )
}

@Stable
data class AmbientPulseState(
  val innerScale: State<Float>,
  val innerAlpha: State<Float>,
  val outerScale: State<Float>,
  val outerAlpha: State<Float>,
)

@Immutable
data class ExpressiveMorphShapeSpec(
  val cornerRadius: Dp,
  val shape: Shape,
  val progress: Float,
)

/**
 * Trạng thái biến hình bo góc & độ phồng khối động bằng `animateFloatAsState` (`dampingRatio = 0.62f`).
 */
@Composable
fun animateExpressiveMorphProgress(
  selected: Boolean,
  label: String,
  reduceMotion: Boolean = LocalPulseFlowReduceMotion.current,
): State<Float> =
  animateFloatAsState(
    targetValue = if (selected) 1f else 0f,
    animationSpec = PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = reduceMotion),
    label = label,
  )

@Composable
fun rememberExpressiveMorphShape(
  selected: Boolean,
  unselectedRadius: Dp,
  selectedRadius: Dp,
  label: String = "expressiveMorphShape",
  reduceMotion: Boolean = LocalPulseFlowReduceMotion.current,
): ExpressiveMorphShapeSpec {
  val progressState =
    animateExpressiveMorphProgress(
      selected = selected,
      label = label,
      reduceMotion = reduceMotion,
    )
  val progress = progressState.value
  val cornerDp = lerp(unselectedRadius, selectedRadius, progress.coerceIn(0f, 1.15f))
  val shape = remember(cornerDp) { RoundedCornerShape(cornerDp.coerceAtLeast(0.dp)) }
  return ExpressiveMorphShapeSpec(
    cornerRadius = cornerDp,
    shape = shape,
    progress = progress,
  )
}

@Composable
fun animateExpressiveToggleRotation(
  expanded: Boolean,
  expandedDegrees: Float = 45f,
  label: String = "expressiveToggleRotation",
  reduceMotion: Boolean = LocalPulseFlowReduceMotion.current,
): State<Float> =
  animateFloatAsState(
    targetValue = if (expanded && !reduceMotion) expandedDegrees else 0f,
    animationSpec = PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = reduceMotion),
    label = label,
  )

/**
 * Tạo hiệu ứng nhịp thở (Ambient Pulse) tối ưu:
 * - Tắt hoàn toàn `rememberInfiniteTransition` khi `reduceMotion = true` hoặc `!active`.
 * - State được đọc trực tiếp trong pha `Canvas` / `drawBehind` để không gây recomposition.
 */
@Composable
fun rememberAmbientPulseState(
  active: Boolean,
  durationMillis: Int = 2600,
  innerMinScale: Float = 1f,
  innerMaxScale: Float = 1.42f,
  innerMinAlpha: Float = 0.08f,
  innerMaxAlpha: Float = 0.30f,
  outerMinScale: Float = 1.08f,
  outerMaxScale: Float = 1.88f,
  outerMinAlpha: Float = 0.01f,
  outerMaxAlpha: Float = 0.16f,
  staticScale: Float = 1.10f,
  staticAlpha: Float = 0.16f,
  reduceMotion: Boolean = LocalPulseFlowReduceMotion.current,
  label: String = "ambientPulse",
): AmbientPulseState {
  if (reduceMotion || !active) {
    return remember(staticScale, staticAlpha) {
      AmbientPulseState(
        innerScale = mutableFloatStateOf(staticScale),
        innerAlpha = mutableFloatStateOf(staticAlpha),
        outerScale = mutableFloatStateOf(staticScale),
        outerAlpha = mutableFloatStateOf(0f),
      )
    }
  }
  val transition = rememberInfiniteTransition(label = label)
  val innerScale =
    transition.animateFloat(
      initialValue = innerMinScale,
      targetValue = innerMaxScale,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "${label}_innerScale",
    )
  val innerAlpha =
    transition.animateFloat(
      initialValue = innerMaxAlpha,
      targetValue = innerMinAlpha,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "${label}_innerAlpha",
    )
  val outerScale =
    transition.animateFloat(
      initialValue = outerMinScale,
      targetValue = outerMaxScale,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "${label}_outerScale",
    )
  val outerAlpha =
    transition.animateFloat(
      initialValue = outerMaxAlpha,
      targetValue = outerMinAlpha,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "${label}_outerAlpha",
    )
  return AmbientPulseState(
    innerScale = innerScale,
    innerAlpha = innerAlpha,
    outerScale = outerScale,
    outerAlpha = outerAlpha,
  )
}

/**
 * Áp dụng scale, rotationZ, translationY và alpha hoàn toàn trên GPU layer (`graphicsLayer`)
 * để đạt 120fps không kích hoạt relayout hay recomposition.
 */
fun Modifier.expressiveGraphicsTransform(
  scale: () -> Float = { 1f },
  rotationZ: () -> Float = { 0f },
  translationY: () -> Float = { 0f },
  alpha: () -> Float = { 1f },
): Modifier =
  this.graphicsLayer {
    val s = scale()
    scaleX = s
    scaleY = s
    this.rotationZ = rotationZ()
    this.translationY = translationY()
    this.alpha = alpha()
  }

/**
 * Modifier tương tác chạm đàn hồi 120fps trên GPU (`dampingRatio = 0.62f`) cho chip, nút chọn và thẻ tương tác.
 */
@Composable
fun Modifier.expressiveInteractiveMorph(
  interactionSource: InteractionSource,
  selected: Boolean = false,
  enabled: Boolean = true,
  selectedScale: Float = 1.035f,
  pressedScale: Float = 0.935f,
  selectedTiltDegrees: Float = 0f,
  selectedLiftDp: Dp = 0.dp,
): Modifier {
  val reduceMotion = LocalPulseFlowReduceMotion.current
  if (reduceMotion) return this
  val isPressed by interactionSource.collectIsPressedAsState()
  val targetScale =
    when {
      isPressed && enabled -> pressedScale
      selected -> selectedScale
      else -> 1f
    }
  val scaleState =
    animateFloatAsState(
      targetValue = targetScale,
      animationSpec =
        if (isPressed) PulseExpressiveAnimations.quickPressSpring(reduceMotion = false)
        else PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = false),
      label = "expressiveMorphScale",
    )
  val rotationState =
    animateFloatAsState(
      targetValue = if (selected && !isPressed) selectedTiltDegrees else 0f,
      animationSpec = PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = false),
      label = "expressiveMorphRotation",
    )
  val liftState =
    animateFloatAsState(
      targetValue = if (selected && !isPressed) -selectedLiftDp.value else 0f,
      animationSpec = PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = false),
      label = "expressiveMorphLift",
    )
  return this.graphicsLayer {
    val s = scaleState.value
    scaleX = s
    scaleY = s
    rotationZ = rotationState.value
    translationY = liftState.value.dp.toPx()
  }
}
