package com.example.pulseflow.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.PulseFlowSemanticColors
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders high-resolution, anti-aliased organic Material 3 Expressive geometry
 * that GlanceModifier cannot express natively (12-petal scallop, 4-leaf clover,
 * concentric orbital capsule, two-part segmented battery pill, and rhythm bars).
 */
object PulseExpressiveShapesRenderer {

  fun renderScallopGaugeBitmap(
    energyPercent: Int,
    currentBand: EnergyBand,
    colorScheme: ColorScheme,
    semanticColors: PulseFlowSemanticColors,
  ): Bitmap {
    val size = 360
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f
    val outerR = size / 2f - 6f

    val lobes = 12
    val amplitude = 0.068f
    val baseR = outerR / (1f + amplitude)
    val scallopPath = buildHarmonicPath(cx, cy, baseR, lobes, amplitude, phaseRad = (-PI / 2.0).toFloat())

    val containerArgb = colorScheme.primaryContainer.toArgb()
    val onContainerArgb = colorScheme.onPrimaryContainer.toArgb()
    val primaryArgb = colorScheme.primary.toArgb()

    canvas.drawPath(
      scallopPath,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = containerArgb
      },
    )
    canvas.drawPath(
      scallopPath,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = applyAlpha(primaryArgb, 0.16f)
      },
    )

    val valleyR = baseR * (1f - amplitude)
    val arcRadius = (valleyR - 26f).coerceAtLeast(52f)
    val arcBounds = RectF(cx - arcRadius, cy - arcRadius, cx + arcRadius, cy + arcRadius)
    val strokeW = 22f

    canvas.drawArc(
      arcBounds,
      135f,
      270f,
      false,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokeW
        strokeCap = Paint.Cap.ROUND
        color = applyAlpha(onContainerArgb, 0.14f)
      },
    )

    val activeColor = bandAccentArgb(currentBand, semanticColors)
    val sweepDeg = (energyPercent / 100f * 270f).coerceIn(8f, 270f)
    canvas.drawArc(
      arcBounds,
      135f,
      sweepDeg,
      false,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokeW
        strokeCap = Paint.Cap.ROUND
        color = activeColor
      },
    )

    return bitmap
  }

  fun renderCloverBadgeBitmap(
    currentBand: EnergyBand,
    colorScheme: ColorScheme,
    semanticColors: PulseFlowSemanticColors,
  ): Bitmap {
    val size = 360
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f
    val outerR = size / 2f - 6f

    // 4-leaf plump rounded clover oriented at 45°, 135°, 225°, 315°
    val amplitude = 0.14f
    val baseR = outerR / (1f + amplitude)
    val phase = (-PI).toFloat() // cos(4*(theta) - PI) peaks at theta = PI/4, 3PI/4, 5PI/4, 7PI/4
    val outerClover = buildHarmonicPath(cx, cy, baseR, lobes = 4, amplitude = amplitude, phaseRad = phase)
    val innerClover = buildHarmonicPath(cx, cy, baseR * 0.87f, lobes = 4, amplitude = amplitude * 0.9f, phaseRad = phase)

    val containerArgb = colorScheme.secondaryContainer.toArgb()
    val secondaryArgb = colorScheme.secondary.toArgb()
    val activeAccent = bandAccentArgb(currentBand, semanticColors)

    canvas.drawPath(
      outerClover,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = containerArgb
      },
    )
    canvas.drawPath(
      innerClover,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = applyAlpha(activeAccent, 0.26f)
      },
    )
    canvas.drawPath(
      outerClover,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = applyAlpha(secondaryArgb, 0.18f)
      },
    )

    return bitmap
  }

  fun renderOrbitalCircleBitmap(
    energyPercent: Int,
    clockLabel: String,
    bandLabel: String,
    currentBand: EnergyBand,
    colorScheme: ColorScheme,
    semanticColors: PulseFlowSemanticColors,
  ): Bitmap {
    val size = 360
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f
    val outerR = size / 2f - 6f

    val circlePath = Path().apply { addCircle(cx, cy, outerR, Path.Direction.CW) }
    val primaryContainer = colorScheme.primaryContainer.toArgb()
    val tertiaryContainer = colorScheme.tertiaryContainer.toArgb()
    val onPrimaryContainer = colorScheme.onPrimaryContainer.toArgb()
    val primary = colorScheme.primary.toArgb()
    val onPrimary = colorScheme.onPrimary.toArgb()
    val bandColor = bandAccentArgb(currentBand, semanticColors)

    // Base outer circle
    canvas.drawCircle(
      cx,
      cy,
      outerR,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = primaryContainer
      },
    )

    // Asymmetric curved tonal crescent clipped inside outer circle
    canvas.save()
    canvas.clipPath(circlePath)
    canvas.drawCircle(
      cx + outerR * 0.14f,
      cy + outerR * 0.56f,
      outerR * 0.92f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = applyAlpha(tertiaryContainer, 0.88f)
      },
    )
    canvas.restore()

    // Inner concentric orbital ring + energy satellite dot
    val orbitR = outerR * 0.75f
    canvas.drawCircle(
      cx,
      cy,
      orbitR,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = applyAlpha(onPrimaryContainer, 0.16f)
      },
    )
    val angleRad = ((-135f + (energyPercent / 100f) * 270f) * PI / 180.0).toFloat()
    val dotX = cx + orbitR * cos(angleRad)
    val dotY = cy + orbitR * sin(angleRad)
    canvas.drawCircle(
      dotX,
      dotY,
      11f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = bandColor
      },
    )

    // Tilted floating central capsule ("14:00 • 80%")
    val pillW = size * 0.72f
    val pillH = 68f
    val pillRect = RectF(cx - pillW / 2f, cy - pillH / 2f - 8f, cx + pillW / 2f, cy + pillH / 2f - 8f)
    val pillRadius = pillH / 2f

    canvas.save()
    canvas.rotate(-11f, cx, cy - 8f)
    // Soft ambient shadow pill
    canvas.drawRoundRect(
      RectF(pillRect.left, pillRect.top + 6f, pillRect.right, pillRect.bottom + 6f),
      pillRadius,
      pillRadius,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = applyAlpha(AndroidColor.BLACK, 0.14f)
      },
    )
    canvas.drawRoundRect(
      pillRect,
      pillRadius,
      pillRadius,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = primary
      },
    )
    val pillTextPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = onPrimary
        textSize = 27f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "tnum"
      }
    val pillText = "$clockLabel • $energyPercent%"
    val pillBaseline = pillRect.centerY() - (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f
    canvas.drawText(pillText, pillRect.centerX(), pillBaseline, pillTextPaint)
    canvas.restore()

    // Bottom status caption
    val labelPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorScheme.onTertiaryContainer.toArgb()
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    canvas.drawText(bandLabel, cx, cy + outerR * 0.62f, labelPaint)

    // Soft outer rim
    canvas.drawCircle(
      cx,
      cy,
      outerR,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = applyAlpha(primary, 0.18f)
      },
    )

    return bitmap
  }

  fun renderSegmentedPillMeterBitmap(
    widthPx: Int,
    heightPx: Int,
    energyPercent: Int,
    bandLabel: String,
    showBandInside: Boolean,
    colorScheme: ColorScheme,
  ): Bitmap {
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val pad = 6f
    val gap = 14f
    val pillH = heightPx - 2f * pad
    val radius = pillH / 2f
    val totalTrackW = widthPx - 2f * pad - gap

    // Keep left & right capsules cleanly pill-shaped even at extreme percentages
    val leftFraction = (energyPercent / 100f).coerceIn(0.34f, 0.80f)
    val leftW = (totalTrackW * leftFraction).coerceAtLeast(pillH)
    val leftRect = RectF(pad, pad, pad + leftW, heightPx - pad)
    val rightRect = RectF(leftRect.right + gap, pad, widthPx - pad, heightPx - pad)

    val primary = colorScheme.primary.toArgb()
    val onPrimary = colorScheme.onPrimary.toArgb()
    val remainderBg = colorScheme.surfaceVariant.toArgb()
    val remainderFg = colorScheme.onSurfaceVariant.toArgb()

    // Left filled energy pill
    canvas.drawRoundRect(
      leftRect,
      radius,
      radius,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = primary
      },
    )

    // Right muted remainder pill
    canvas.drawRoundRect(
      rightRect,
      radius,
      radius,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = remainderBg
      },
    )
    canvas.drawRoundRect(
      rightRect,
      radius,
      radius,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = applyAlpha(colorScheme.outline.toArgb(), 0.22f)
      },
    )

    // Bold tabular percentage inside left pill
    val pctPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = onPrimary
        textSize = (pillH * 0.34f).coerceIn(30f, 44f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "tnum"
      }
    val leftText =
      if (showBandInside && leftW >= 290f) "$energyPercent% • $bandLabel"
      else "$energyPercent%"
    val pctBaseline = leftRect.centerY() - (pctPaint.descent() + pctPaint.ascent()) / 2f
    canvas.drawText(leftText, leftRect.centerX(), pctBaseline, pctPaint)

    if (showBandInside && leftW < 290f && rightRect.width() >= 150f) {
      val bandPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = remainderFg
          textSize = (pillH * 0.24f).coerceIn(22f, 30f)
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
      val bandBaseline = rightRect.centerY() - (bandPaint.descent() + bandPaint.ascent()) / 2f
      canvas.drawText(bandLabel, rightRect.centerX(), bandBaseline, bandPaint)
    }

    return bitmap
  }

  fun renderSegmentedRhythmBitmap(
    profile: List<EnergyProfileSlot>,
    currentSlotIndex: Int,
    colorScheme: ColorScheme,
    semanticColors: PulseFlowSemanticColors,
  ): Bitmap {
    val width = 260
    val height = 20
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    if (profile.isEmpty()) return bitmap

    val canvas = Canvas(bitmap)
    val segmentCount = 8
    val gap = 6f
    val segWidth = (width - gap * (segmentCount - 1)) / segmentCount.toFloat()
    val slotsPerSegment = (profile.size / segmentCount).coerceAtLeast(1)
    val activeSegment = (currentSlotIndex / slotsPerSegment).coerceIn(0, segmentCount - 1)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val outlinePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = colorScheme.onSurface.toArgb()
      }

    for (i in 0 until segmentCount) {
      val startSlot = i * slotsPerSegment
      val endSlot = min(profile.size, startSlot + slotsPerSegment)
      var avgEnergy = 0f
      var count = 0
      for (s in startSlot until endSlot) {
        avgEnergy += profile[s].predictedEnergy
        count++
      }
      val avg = if (count > 0) avgEnergy / count else 0.5f
      val segColor =
        when {
          avg >= 0.72f -> semanticColors.peak.toArgb()
          avg >= 0.45f -> semanticColors.stable.toArgb()
          else -> semanticColors.low.toArgb()
        }
      val isActive = i == activeSegment
      paint.color = applyAlpha(segColor, if (isActive) 1f else 0.34f)
      val left = i * (segWidth + gap)
      val top = if (isActive) 2f else 5f
      val bottom = height - top
      val radius = (bottom - top) / 2f
      val rect = RectF(left, top, left + segWidth, bottom)
      canvas.drawRoundRect(rect, radius, radius, paint)
      if (isActive) {
        canvas.drawRoundRect(rect, radius, radius, outlinePaint)
      }
    }

    return bitmap
  }

  private fun buildHarmonicPath(
    cx: Float,
    cy: Float,
    baseR: Float,
    lobes: Int,
    amplitude: Float,
    phaseRad: Float,
  ): Path {
    val steps = 240
    return Path().apply {
      for (i in 0 until steps) {
        val angle = (2.0 * PI * i / steps).toFloat()
        val r = baseR * (1f + amplitude * cos(lobes * angle + phaseRad))
        val x = cx + r * cos(angle)
        val y = cy + r * sin(angle)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
      }
      close()
    }
  }

  private fun bandAccentArgb(
    band: EnergyBand,
    semanticColors: PulseFlowSemanticColors,
  ): Int =
    when (band) {
      EnergyBand.PEAK -> semanticColors.peak.toArgb()
      EnergyBand.STABLE -> semanticColors.stable.toArgb()
      EnergyBand.LOW -> semanticColors.low.toArgb()
    }

  private fun applyAlpha(colorInt: Int, alphaFraction: Float): Int {
    val a = (255 * alphaFraction.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 255)
    return (colorInt and 0x00FFFFFF) or (a shl 24)
  }
}
