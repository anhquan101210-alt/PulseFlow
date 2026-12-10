package com.example.pulseflow.presentation.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.pulseflow.core.model.EnergyBand
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Material 3 Expressive variable shapes (Cookie, Sunny, Gem, Tilted Pill)
 * implemented purely in Compose geometry for smooth scaling and clipping.
 */
class ScallopedRadialShape(
  private val lobes: Int,
  private val amplitudeFraction: Float,
  private val phaseOffsetRad: Float = (-PI / 2.0).toFloat(),
) : Shape {
  override fun createOutline(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density,
  ): Outline {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxR = min(size.width, size.height) / 2f
    val baseR = maxR / (1f + amplitudeFraction)
    val steps = (lobes * 20).coerceIn(80, 180)
    val path = Path()

    for (i in 0 until steps) {
      val angle = (2.0 * PI * i / steps).toFloat()
      val r = baseR * (1f + amplitudeFraction * cos(lobes * angle + phaseOffsetRad))
      val x = cx + r * cos(angle)
      val y = cy + r * sin(angle)
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return Outline.Generic(path)
  }
}

class RoundedPolygonFacetShape(
  private val sides: Int = 6,
  private val cornerRounding: Float = 0.28f,
  private val rotationDeg: Float = -90f,
) : Shape {
  override fun createOutline(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density,
  ): Outline {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = min(size.width, size.height) / 2f
    val vertices =
      List(sides) { idx ->
        val angleRad = Math.toRadians((rotationDeg + idx * (360.0 / sides)))
        Offset(
          x = cx + (radius * cos(angleRad)).toFloat(),
          y = cy + (radius * sin(angleRad)).toFloat(),
        )
      }

    val t = cornerRounding.coerceIn(0.05f, 0.45f)
    val path = Path()
    for (i in vertices.indices) {
      val prev = vertices[(i - 1 + sides) % sides]
      val curr = vertices[i]
      val next = vertices[(i + 1) % sides]

      val start = Offset(curr.x + (prev.x - curr.x) * t, curr.y + (prev.y - curr.y) * t)
      val end = Offset(curr.x + (next.x - curr.x) * t, curr.y + (next.y - curr.y) * t)
      if (i == 0) {
        path.moveTo(start.x, start.y)
      } else {
        path.lineTo(start.x, start.y)
      }
      path.quadraticTo(curr.x, curr.y, end.x, end.y)
    }
    path.close()
    return Outline.Generic(path)
  }
}

object ExpressiveOrganicShape {
  val SoftScallopShape: Shape =
    ScallopedRadialShape(lobes = 8, amplitudeFraction = 0.12f)
  val RoundedCloverShape: Shape =
    ScallopedRadialShape(lobes = 4, amplitudeFraction = 0.16f, phaseOffsetRad = (PI / 4.0).toFloat())
  val BurstScallopShape: Shape =
    ScallopedRadialShape(lobes = 12, amplitudeFraction = 0.13f)
  val SoftDiamondShape: Shape =
    RoundedPolygonFacetShape(sides = 4, cornerRounding = 0.34f, rotationDeg = -90f)
}

object ExpressiveShapes {
  val Cookie4: Shape = ExpressiveOrganicShape.RoundedCloverShape
  val Cookie7: Shape = ScallopedRadialShape(lobes = 7, amplitudeFraction = 0.085f)
  val Cookie9: Shape = ScallopedRadialShape(lobes = 9, amplitudeFraction = 0.075f)
  val Burst12: Shape = ExpressiveOrganicShape.BurstScallopShape
  val Sunny: Shape = ExpressiveOrganicShape.BurstScallopShape
  val Gem: Shape = ExpressiveOrganicShape.SoftDiamondShape
}

fun expressiveBandShape(band: EnergyBand): Shape =
  when (band) {
    EnergyBand.PEAK -> ExpressiveOrganicShape.BurstScallopShape
    EnergyBand.STABLE -> ExpressiveOrganicShape.SoftDiamondShape
    EnergyBand.LOW -> ExpressiveOrganicShape.RoundedCloverShape
  }

@Composable
fun ExpressiveShapeMedallion(
  shape: Shape,
  containerColor: Color,
  contentColor: Color,
  icon: ImageVector,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  size: Dp = 36.dp,
  iconSize: Dp = 18.dp,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(containerColor),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = contentColor,
      modifier = Modifier.size(iconSize),
    )
  }
}

/**
 * Material 3 Expressive crisp circular progress indicator with optional smooth sinusoidal arc.
 * Phase reads and Path reuse are kept strictly inside Canvas draw scope to avoid recomposition.
 */
@Composable
fun WavyCircularProgressIndicator(
  progress: () -> Float,
  color: Color,
  trackColor: Color,
  modifier: Modifier = Modifier,
  strokeWidth: Dp = 8.dp,
  waveAmplitude: Dp = 3.dp,
  wavesCount: Int = 11,
  animateWave: Boolean = false,
) {
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val density = LocalDensity.current
  val effectiveAnimateWave = animateWave && !reduceMotion
  val effectiveWaveAmplitude = if (reduceMotion) 0.dp else waveAmplitude
  val phaseShiftState: State<Float>? =
    if (effectiveAnimateWave) {
      val transition = rememberInfiniteTransition(label = "wavyProgressPhase")
      transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
          ),
        label = "wavyPhaseRad",
      )
    } else {
      null
    }

  val wavePath = remember { Path() }
  val strokePx = with(density) { strokeWidth.toPx() }
  val ampPx = with(density) { effectiveWaveAmplitude.toPx() }
  val marginPx = with(density) { 1.dp.toPx() }
  val innerGuideOffsetPx = with(density) { 12.dp.toPx() }
  val innerGuideStroke = remember(density) { Stroke(width = with(density) { 1.dp.toPx() }) }
  val trackStroke = remember(strokePx) { Stroke(width = strokePx, cap = StrokeCap.Round) }
  val activeStroke =
    remember(strokePx) {
      Stroke(
        width = strokePx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      )
    }

  Canvas(modifier = modifier) {
    val maxInset = strokePx / 2f + ampPx + marginPx
    val baseRadius = (min(size.width, size.height) / 2f - maxInset).coerceAtLeast(8f)
    val cx = size.width / 2f
    val cy = size.height / 2f

    // Crisp inner concentric hairline guide for sharp clock dial contrast
    if (baseRadius > innerGuideOffsetPx + 8f) {
      drawCircle(
        color = trackColor.copy(alpha = 0.45f),
        radius = baseRadius - innerGuideOffsetPx,
        center = Offset(cx, cy),
        style = innerGuideStroke,
      )
    }

    val clamped = progress().coerceIn(0f, 1f)
    val sweepDeg = clamped * 360f
    val gapDeg = 12f

    // Background track arc (flat rounded circular arc separated by clean expressive gap)
    if (sweepDeg <= 1f) {
      drawCircle(
        color = trackColor,
        radius = baseRadius,
        center = Offset(cx, cy),
        style = trackStroke,
      )
    } else if (sweepDeg < 360f - gapDeg * 2f) {
      val trackStart = -90f + sweepDeg + gapDeg
      val trackSweep = (360f - sweepDeg - gapDeg * 2f).coerceAtLeast(0f)
      drawArc(
        color = trackColor,
        startAngle = trackStart,
        sweepAngle = trackSweep,
        useCenter = false,
        topLeft = Offset(cx - baseRadius, cy - baseRadius),
        size = Size(baseRadius * 2f, baseRadius * 2f),
        style = trackStroke,
      )
    }

    // Active crisp ring (smooth arc when wave is off, gentle sinusoidal wave when active)
    if (sweepDeg > 1f) {
      if (ampPx <= 0.1f) {
        drawArc(
          color = color,
          startAngle = -90f,
          sweepAngle = sweepDeg,
          useCenter = false,
          topLeft = Offset(cx - baseRadius, cy - baseRadius),
          size = Size(baseRadius * 2f, baseRadius * 2f),
          style = activeStroke,
        )
      } else {
        val phaseShiftRad = phaseShiftState?.value ?: 0f
        val startAngleRad = (-PI / 2.0).toFloat()
        val totalAngleRad = (sweepDeg * (PI / 180.0)).toFloat()
        val sampleCount = ((sweepDeg / 360f) * 140).toInt().coerceIn(16, 160)
        val effectiveAmp =
          if (sweepDeg >= 359f) ampPx
          else ampPx * (sweepDeg / 35f).coerceIn(0.35f, 1f)

        wavePath.reset()
        for (i in 0..sampleCount) {
          val fraction = i.toFloat() / sampleCount.toFloat()
          val angle = startAngleRad + totalAngleRad * fraction
          val wave = sin(wavesCount * angle - phaseShiftRad)
          val edgeTaper =
            if (sweepDeg >= 359f) 1f
            else {
              val edgeDist = min(fraction, 1f - fraction)
              (edgeDist / 0.12f).coerceIn(0f, 1f)
            }
          val r = baseRadius + effectiveAmp * edgeTaper * wave
          val x = cx + r * cos(angle)
          val y = cy + r * sin(angle)
          if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }

        drawPath(
          path = wavePath,
          color = color,
          style = activeStroke,
        )
      }
    }
  }
}
