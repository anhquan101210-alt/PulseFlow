package com.example.pulseflow.presentation.design

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Hệ thống chuyển động vật lý Material 3 Expressive cho PulseFlow:
 * - [bouncyTap]: lò xo đàn hồi vừa phải (`dampingRatio = 0.68f`) cho chạm, check-in, chọn chip.
 * - [smoothSpatial]: lò xo không nảy dứt khoát cho chuyển tab, mở/đóng thẻ, đổi chế độ đếm giờ.
 * - Tự động chuyển về [snap] khi bật Reduce Motion ("Giảm chuyển động").
 */
object PulseMotion {
  val ExpressiveEasing: Easing = FastOutSlowInEasing

  fun <T> shapeMorphSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = reduceMotion)

  fun <T> bouncyTap(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = 0.68f,
      stiffness = Spring.StiffnessMediumLow,
    )

  fun <T> smoothSpatial(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMediumLow,
    )

  fun <T> crispSpatial(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMedium,
    )

  fun <T> smoothColor(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMediumLow,
    )

  fun <T> expressiveSpatialSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    crispSpatial(reduceMotion = reduceMotion)

  fun <T> settleSpatialSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    smoothSpatial(reduceMotion = reduceMotion)

  fun <T> crispEffectSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    crispSpatial(reduceMotion = reduceMotion)

  fun <T> bouncyEffectSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    bouncyTap(reduceMotion = reduceMotion)

  fun tabSwitchSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<Float> =
    if (reduceMotion) snap()
    else spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = 560f,
    )

  fun <T> smoothColorTween(
    durationMillis: Int = 280,
    reduceMotion: Boolean = false,
  ): FiniteAnimationSpec<T> =
    if (reduceMotion) snap()
    else tween(durationMillis = durationMillis, easing = ExpressiveEasing)
}
