package com.example.pulseflow.presentation.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import kotlin.math.abs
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.pulseflow.data.time.SystemDateTimeFormatter
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSemanticColors
import com.example.ui.theme.PulseTabularTypography
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import java.util.Locale

private val CHART_AXIS_TICKS = listOf("00:00", "06:00", "12:00", "18:00", "24:00")

@Composable
fun EnergyBandPill(
  band: EnergyBand,
  modifier: Modifier = Modifier,
  showDescription: Boolean = false,
) {
  val semantic = LocalPulseFlowSemanticColors.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val densityMetrics = LocalPulseFlowDensityMetrics.current
  val (containerColor, contentColor, icon, label, desc) =
    when (band) {
      EnergyBand.PEAK ->
        Tuple5(
          semantic.peakContainer,
          semantic.onPeakContainer,
          Icons.Rounded.Bolt,
          stringResource(R.string.energy_peak),
          stringResource(R.string.energy_peak_desc),
        )
      EnergyBand.STABLE ->
        Tuple5(
          semantic.stableContainer,
          semantic.onStableContainer,
          Icons.Rounded.WaterDrop,
          stringResource(R.string.energy_stable),
          stringResource(R.string.energy_stable_desc),
        )
      EnergyBand.LOW ->
        Tuple5(
          semantic.lowContainer,
          semantic.onLowContainer,
          Icons.Rounded.NightsStay,
          stringResource(R.string.energy_low),
          stringResource(R.string.energy_low_desc),
        )
    }

  val animatedContainer by
    animateColorAsState(
      targetValue = containerColor,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "energyPillContainer",
    )
  val animatedContent by
    animateColorAsState(
      targetValue = contentColor,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "energyPillContent",
    )

  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = animatedContainer,
    contentColor = animatedContent,
  ) {
    Row(
      modifier =
        Modifier.padding(
          start = if (densityMetrics.isCompact) 6.dp else 7.dp,
          end = if (densityMetrics.isCompact) 11.dp else 14.dp,
          top = if (densityMetrics.isCompact) 4.dp else 6.dp,
          bottom = if (densityMetrics.isCompact) 4.dp else 6.dp,
        ),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ExpressiveShapeMedallion(
        shape = expressiveBandShape(band),
        containerColor = animatedContent.copy(alpha = 0.14f),
        contentColor = animatedContent,
        icon = icon,
        contentDescription = stringResource(R.string.cd_energy_icon),
        size = if (densityMetrics.isCompact) 24.dp else 26.dp,
        iconSize = if (densityMetrics.isCompact) 14.dp else 15.dp,
      )
      Spacer(modifier = Modifier.width(if (densityMetrics.isCompact) 6.dp else 8.dp))
      Text(
        text = if (showDescription) "$label • $desc" else label,
        style = MaterialTheme.typography.labelMedium,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnergyCurveCard(
  profile: List<EnergyProfileSlot>,
  currentSlotIndex: Int,
  nowMillis: Long = System.currentTimeMillis(),
  modifier: Modifier = Modifier,
  isAnimationActive: Boolean = true,
  topSummary: (@Composable () -> Unit)? = null,
) {
  val semantic = LocalPulseFlowSemanticColors.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val densityMetrics = LocalPulseFlowDensityMetrics.current
  val colorScheme = MaterialTheme.colorScheme
  val isDarkTheme = colorScheme.surface.luminance() < 0.5f
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val textMeasurer = rememberTextMeasurer()

  val clampedCurrentSlot =
    currentSlotIndex.coerceIn(0, (profile.size - 1).coerceAtLeast(0))
  val currentSlot = profile.getOrNull(clampedCurrentSlot)
  val currentBand = currentSlot?.band ?: EnergyBand.STABLE

  val (currentBandColor, currentBandContainer, currentOnBandContainer) =
    bandColorsFor(currentBand, semantic)

  val liveClockText =
    remember(nowMillis, currentSlotIndex) {
      if (nowMillis > 0L) {
        SystemDateTimeFormatter.formatClockTime(nowMillis)
      } else {
        formatSlotTime(clampedCurrentSlot)
      }
    }

  val exactMinuteOfDay =
    remember(nowMillis, currentSlotIndex) {
      if (nowMillis > 0L) {
        SystemDateTimeFormatter.minuteOfDayFor(nowMillis)
      } else {
        clampedCurrentSlot * EnergyProfileSlot.SLOT_DURATION_MINUTES
      }
    }

  var selectedSlotIndex by remember { mutableStateOf<Int?>(null) }
  val curveReveal = remember { Animatable(if (reduceMotion) 1f else 0f) }
  val curveRevealState = curveReveal.asState()
  LaunchedEffect(profile.isNotEmpty(), reduceMotion) {
    if (profile.isNotEmpty()) {
      if (reduceMotion) {
        curveReveal.snapTo(1f)
      } else {
        curveReveal.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        )
      }
    }
  }

  val staticHaloScale = 1.12f
  val staticHaloAlpha = if (isDarkTheme) 0.20f else 0.16f
  val haloScaleState: State<Float>?
  val haloAlphaState: State<Float>?
  if (reduceMotion || !isAnimationActive) {
    haloScaleState = null
    haloAlphaState = null
  } else {
    val pulseTransition = rememberInfiniteTransition(label = "nowMarkerPulse")
    haloScaleState =
      pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.42f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "nowHaloScale",
      )
    haloAlphaState =
      pulseTransition.animateFloat(
        initialValue = if (isDarkTheme) 0.28f else 0.22f,
        targetValue = 0.06f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "nowHaloAlpha",
      )
  }

  val targetSelectedSlotFloat = (selectedSlotIndex ?: clampedCurrentSlot).toFloat()
  val animatedSelectedSlotState =
    animateFloatAsState(
      targetValue = targetSelectedSlotFloat,
      animationSpec = PulseMotion.crispEffectSpring(reduceMotion = reduceMotion),
      label = "selectedSlotFloat",
    )
  val selectedBand =
    selectedSlotIndex?.let { idx -> profile.getOrNull(idx)?.band } ?: currentBand
  val animatedSelectedBandColorState =
    animateColorAsState(
      targetValue = bandColorsFor(selectedBand, semantic).first,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "selectedBandColor",
    )
  val animatedCurrentBandColorState =
    animateColorAsState(
      targetValue = currentBandColor,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "currentBandColor",
    )
  val animatedCurrentBandContainerState =
    animateColorAsState(
      targetValue = currentBandContainer,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "currentBandContainer",
    )
  val animatedCurrentOnBandContainerState =
    animateColorAsState(
      targetValue = currentOnBandContainer,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "currentOnBandContainer",
    )

  val activeSelectionIdx = selectedSlotIndex?.takeIf { it in profile.indices }
  val displaySlot = activeSelectionIdx?.let { profile.getOrNull(it) } ?: currentSlot
  val displayBand = displaySlot?.band ?: currentBand
  val displayTimeText =
    if (activeSelectionIdx != null) formatSlotTime(activeSelectionIdx) else liveClockText
  val displayBandShort =
    when (displayBand) {
      EnergyBand.PEAK -> "Sung sức"
      EnergyBand.STABLE -> "Ổn định"
      EnergyBand.LOW -> "Thư giãn"
    }
  val (displayBandColor, displayBandContainer, displayOnBandContainer) =
    bandColorsFor(displayBand, semantic)
  val animatedDisplayBandColor by
    animateColorAsState(
      targetValue = displayBandColor,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "displayBandColor",
    )
  val animatedDisplayBandContainer by
    animateColorAsState(
      targetValue = displayBandContainer,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "displayBandContainer",
    )
  val animatedDisplayOnBandContainer by
    animateColorAsState(
      targetValue = displayOnBandContainer,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "displayOnBandContainer",
    )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("energy_curve_card"),
    shape = MaterialTheme.shapes.extraLarge,
    color = colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier.padding(
          horizontal = densityMetrics.cardPadding,
          vertical = if (densityMetrics.isCompact) 14.dp else 18.dp,
        ),
    ) {
      // TIER 1: Header (Title + live/selected time & energy pill + optional summary + 3-color legend)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Dòng năng lượng",
          style = MaterialTheme.typography.titleLarge,
          color = colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .weight(1f)
            .padding(end = 10.dp),
        )

        Surface(
          modifier = Modifier.testTag("energy_curve_clock_pill"),
          shape = CircleShape,
          color = animatedDisplayBandContainer,
          contentColor = animatedDisplayOnBandContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = "Giờ và mức năng lượng",
              tint = animatedDisplayBandColor,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "$displayTimeText • $displayBandShort",
              style = PulseTabularTypography.clockPill,
              softWrap = false,
              maxLines = 1,
            )
          }
        }
      }

      if (topSummary != null) {
        Spacer(modifier = Modifier.height(if (densityMetrics.isCompact) 6.dp else 10.dp))
        topSummary()
      }

      Spacer(modifier = Modifier.height(if (densityMetrics.isCompact) 6.dp else 10.dp))

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(densityMetrics.chipGap),
        verticalArrangement = Arrangement.spacedBy(densityMetrics.chipGap),
      ) {
        EnergyLegendChip(
          shape = expressiveBandShape(EnergyBand.PEAK),
          dotColor = semantic.peak,
          containerColor = semantic.peakContainer,
          contentColor = semantic.onPeakContainer,
          label = "Sung sức",
        )
        EnergyLegendChip(
          shape = expressiveBandShape(EnergyBand.STABLE),
          dotColor = semantic.stable,
          containerColor = semantic.stableContainer,
          contentColor = semantic.onStableContainer,
          label = "Ổn định",
        )
        EnergyLegendChip(
          shape = expressiveBandShape(EnergyBand.LOW),
          dotColor = semantic.low,
          containerColor = semantic.lowContainer,
          contentColor = semantic.onLowContainer,
          label = "Thư giãn / Nhẹ",
        )
      }

      Spacer(modifier = Modifier.height(if (densityMetrics.isCompact) 8.dp else 12.dp))

      // TIER 2: Smooth curve, 3 horizontal zone bands, live "Bây giờ" marker, and X-axis ticks
      if (profile.isNotEmpty()) {
        val horizPadPx = with(density) { 10.dp.toPx() }
        val badgeFontFamily = BodyFontFamilyLabel()
        val nowBadgeStyle =
          remember(badgeFontFamily) {
            TextStyle(
              fontFamily = badgeFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        val nowLabelLayout =
          remember("Bây giờ", nowBadgeStyle) {
            textMeasurer.measure(text = "Bây giờ", style = nowBadgeStyle)
          }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("energy_curve_canvas")
            .pointerInput(profile.size, horizPadPx) {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val touchSlop = viewConfiguration.touchSlop
                val scrubSlop = touchSlop * 0.5f
                var activePointerId = down.id
                var totalDx = 0f
                var totalDy = 0f
                var isHorizontalScrub = false
                var prevPos = down.position

                while (true) {
                  val event = awaitPointerEvent()
                  val change =
                    event.changes.firstOrNull { it.id == activePointerId }
                      ?: event.changes.firstOrNull()
                      ?: break
                  activePointerId = change.id

                  if (!change.pressed) {
                    if (!isHorizontalScrub) {
                      val nextSlot =
                        slotFromChartOffset(
                          touchX = change.position.x,
                          totalWidth = size.width.toFloat(),
                          horizPad = horizPadPx,
                          slotCount = profile.size,
                        )
                      if (selectedSlotIndex != nextSlot) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      }
                      selectedSlotIndex = nextSlot
                    }
                    break
                  }

                  val delta = change.position - prevPos
                  prevPos = change.position
                  totalDx += delta.x
                  totalDy += delta.y

                  if (!isHorizontalScrub) {
                    val absDx = abs(totalDx)
                    val absDy = abs(totalDy)
                    if (absDy > touchSlop && absDy > absDx) {
                      break
                    }
                    if (absDx > scrubSlop && absDx >= absDy) {
                      isHorizontalScrub = true
                      change.consume()
                      val nextSlot =
                        slotFromChartOffset(
                          touchX = change.position.x,
                          totalWidth = size.width.toFloat(),
                          horizPad = horizPadPx,
                          slotCount = profile.size,
                        )
                      if (selectedSlotIndex != nextSlot) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      }
                      selectedSlotIndex = nextSlot
                    }
                  } else {
                    change.consume()
                    val nextSlot =
                      slotFromChartOffset(
                        touchX = change.position.x,
                        totalWidth = size.width.toFloat(),
                        horizPad = horizPadPx,
                        slotCount = profile.size,
                      )
                    if (selectedSlotIndex != nextSlot) {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    selectedSlotIndex = nextSlot
                  }
                }
              }
            },
        ) {
          val markerCache = remember { NowMarkerRenderCache() }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(densityMetrics.chartHeight)
              .clipToBounds()
              .drawWithCache {
                val horizPad = 8.dp.toPx()
                val topPad = 22.dp.toPx()
                val bottomPad = 8.dp.toPx()
                val plotWidth = (size.width - horizPad * 2f).coerceAtLeast(1f)
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val plotTop = topPad
                val plotBottom = topPad + plotHeight

                val peakThresholdY = plotTop + plotHeight * (1f - 0.72f)
                val stableThresholdY = plotTop + plotHeight * (1f - 0.45f)
                val bandAlpha = if (isDarkTheme) 0.14f else 0.085f
                val dividerAlpha = if (isDarkTheme) 0.34f else 0.24f

                val plotClipPath =
                  Path().apply {
                    addRoundRect(
                      RoundRect(
                        rect = Rect(horizPad, plotTop, horizPad + plotWidth, plotBottom),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                      )
                    )
                  }

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                val selDashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                val anchorEnergies =
                  profile.map { it.predictedEnergy } + profile.first().predictedEnergy
                val stepX = plotWidth / profile.size.toFloat().coerceAtLeast(1f)
                val points =
                  anchorEnergies.mapIndexed { idx, energy ->
                    val x = horizPad + idx * stepX
                    val y = plotTop + plotHeight * (1f - energy.coerceIn(0f, 1f))
                    Offset(x, y)
                  }

                val segments =
                  buildSmoothCubicSegments(
                    points = points,
                    minY = plotTop + 2f,
                    maxY = plotBottom - 2f,
                  )

                val fillPath =
                  Path().apply {
                    moveTo(points.first().x, plotBottom)
                    lineTo(points.first().x, points.first().y)
                    segments.forEach { seg ->
                      cubicTo(
                        seg.cp1.x,
                        seg.cp1.y,
                        seg.cp2.x,
                        seg.cp2.y,
                        seg.p1.x,
                        seg.p1.y,
                      )
                    }
                    lineTo(points.last().x, plotBottom)
                    close()
                  }

                val strokePath =
                  Path().apply {
                    moveTo(points.first().x, points.first().y)
                    segments.forEach { seg ->
                      cubicTo(
                        seg.cp1.x,
                        seg.cp1.y,
                        seg.cp2.x,
                        seg.cp2.y,
                        seg.p1.x,
                        seg.p1.y,
                      )
                    }
                  }

                val peakFraction = ((peakThresholdY - plotTop) / plotHeight).coerceIn(0.05f, 0.9f)
                val stableFraction =
                  ((stableThresholdY - plotTop) / plotHeight).coerceIn(peakFraction + 0.05f, 0.95f)

                val fillBrush =
                  Brush.verticalGradient(
                    colorStops =
                      arrayOf(
                        0f to semantic.peak.copy(alpha = if (isDarkTheme) 0.36f else 0.28f),
                        peakFraction to semantic.stable.copy(alpha = if (isDarkTheme) 0.24f else 0.18f),
                        stableFraction to semantic.low.copy(alpha = if (isDarkTheme) 0.12f else 0.08f),
                        1f to Color.Transparent,
                      ),
                    startY = plotTop,
                    endY = plotBottom,
                  )

                val strokeBrush =
                  Brush.verticalGradient(
                    colorStops =
                      arrayOf(
                        0f to semantic.peak,
                        peakFraction to semantic.peak,
                        (peakFraction + 0.08f).coerceAtMost(0.95f) to semantic.stable,
                        stableFraction to semantic.stable,
                        (stableFraction + 0.08f).coerceAtMost(0.99f) to semantic.low,
                        1f to semantic.low,
                      ),
                    startY = plotTop,
                    endY = plotBottom,
                  )

                val curveStrokeStyle =
                  Stroke(
                    width = 4.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                  )
                val thresholdStrokeWidth = 1.dp.toPx()
                val selLineStrokeWidth = 1.4.dp.toPx()
                val nowLineStrokeWidth = 1.6.dp.toPx()
                val nowTopExtension = 4.dp.toPx()
                val badgePadH = 8.dp.toPx()
                val badgePadV = 2.5.dp.toPx()
                val badgeW = nowLabelLayout.size.width + badgePadH * 2f
                val badgeH = nowLabelLayout.size.height + badgePadV * 2f
                val badgeTop = (plotTop - badgeH - 4.dp.toPx()).coerceAtLeast(0f)
                val surfaceColor = colorScheme.surface

                onDrawBehind {
                  val revealProgress = curveRevealState.value.coerceIn(0f, 1f)
                  val revealWidth = horizPad + plotWidth * revealProgress
                  val activeCurrentColor = animatedCurrentBandColorState.value
                  val activeCurrentContainer = animatedCurrentBandContainerState.value
                  val activeCurrentOnContainer = animatedCurrentOnBandContainerState.value

                  // 3 translucent horizontal bands for Peak / Stable / Low
                  clipPath(plotClipPath) {
                    drawRect(
                      color = semantic.peak.copy(alpha = bandAlpha),
                      topLeft = Offset(horizPad, plotTop),
                      size = Size(plotWidth, (peakThresholdY - plotTop).coerceAtLeast(0f)),
                    )
                    drawRect(
                      color = semantic.stable.copy(alpha = bandAlpha),
                      topLeft = Offset(horizPad, peakThresholdY),
                      size = Size(plotWidth, (stableThresholdY - peakThresholdY).coerceAtLeast(0f)),
                    )
                    drawRect(
                      color = semantic.low.copy(alpha = bandAlpha),
                      topLeft = Offset(horizPad, stableThresholdY),
                      size = Size(plotWidth, (plotBottom - stableThresholdY).coerceAtLeast(0f)),
                    )
                    drawLine(
                      color = semantic.peak.copy(alpha = dividerAlpha),
                      start = Offset(horizPad, peakThresholdY),
                      end = Offset(horizPad + plotWidth, peakThresholdY),
                      strokeWidth = thresholdStrokeWidth,
                      pathEffect = dashEffect,
                    )
                    drawLine(
                      color = semantic.stable.copy(alpha = dividerAlpha),
                      start = Offset(horizPad, stableThresholdY),
                      end = Offset(horizPad + plotWidth, stableThresholdY),
                      strokeWidth = thresholdStrokeWidth,
                      pathEffect = dashEffect,
                    )
                    clipRect(right = revealWidth) {
                      drawPath(path = fillPath, brush = fillBrush)
                    }
                  }

                  clipRect(right = revealWidth) {
                    drawPath(
                      path = strokePath,
                      brush = strokeBrush,
                      style = curveStrokeStyle,
                    )
                  }

                  // Selected touch/drag vertical cursor & ring (glides smoothly along the curve)
                  val activeSelection = selectedSlotIndex
                  if (activeSelection != null && activeSelection in profile.indices) {
                    val selColor = animatedSelectedBandColorState.value
                    val selPoint = evaluateCubicAt(segments, animatedSelectedSlotState.value + 0.5f)
                    drawLine(
                      color = selColor.copy(alpha = 0.72f),
                      start = Offset(selPoint.x, plotTop),
                      end = Offset(selPoint.x, plotBottom),
                      strokeWidth = selLineStrokeWidth,
                      pathEffect = selDashEffect,
                    )
                    drawCircle(
                      color = selColor.copy(alpha = 0.20f),
                      radius = 9.dp.toPx(),
                      center = selPoint,
                    )
                    drawCircle(
                      color = surfaceColor,
                      radius = 5.5.dp.toPx(),
                      center = selPoint,
                    )
                    drawCircle(
                      color = selColor,
                      radius = 3.5.dp.toPx(),
                      center = selPoint,
                    )
                  }

                  // Live system time "Bây giờ" vertical line + badge (halo rendered in lightweight sibling layer)
                  val nowFloatSlot =
                    (exactMinuteOfDay / EnergyProfileSlot.SLOT_DURATION_MINUTES.toFloat())
                      .coerceIn(0f, profile.size.toFloat())
                  val nowPoint = evaluateCubicAt(segments, nowFloatSlot)
                  val nowFraction =
                    (nowFloatSlot / profile.size.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                  val nowMarkerAlpha =
                    ((revealProgress - nowFraction * 0.65f) / 0.35f).coerceIn(0f, 1f)

                  markerCache.nowPoint = nowPoint
                  markerCache.nowMarkerAlpha = nowMarkerAlpha
                  markerCache.activeColor = activeCurrentColor
                  markerCache.surfaceColor = surfaceColor

                  if (nowMarkerAlpha > 0.01f) {
                    drawLine(
                      color = activeCurrentColor.copy(
                        alpha = (if (isDarkTheme) 0.85f else 0.75f) * nowMarkerAlpha,
                      ),
                      start = Offset(nowPoint.x, plotTop - nowTopExtension),
                      end = Offset(nowPoint.x, plotBottom),
                      strokeWidth = nowLineStrokeWidth,
                    )

                    val badgeLeft =
                      (nowPoint.x - badgeW / 2f).coerceIn(horizPad, size.width - horizPad - badgeW)

                    drawRoundRect(
                      color = activeCurrentContainer.copy(alpha = nowMarkerAlpha),
                      topLeft = Offset(badgeLeft, badgeTop),
                      size = Size(badgeW, badgeH),
                      cornerRadius = CornerRadius(badgeH / 2f, badgeH / 2f),
                    )
                    drawRoundRect(
                      color = activeCurrentColor.copy(alpha = 0.45f * nowMarkerAlpha),
                      topLeft = Offset(badgeLeft, badgeTop),
                      size = Size(badgeW, badgeH),
                      cornerRadius = CornerRadius(badgeH / 2f, badgeH / 2f),
                      style = Stroke(width = thresholdStrokeWidth),
                    )
                    drawText(
                      textLayoutResult = nowLabelLayout,
                      color = activeCurrentOnContainer.copy(alpha = nowMarkerAlpha),
                      topLeft = Offset(badgeLeft + badgePadH, badgeTop + badgePadV),
                    )
                  }
                }
              },
          )
          Spacer(
            modifier = Modifier
              .matchParentSize()
              .drawBehind {
                // Observe curve reveal so marker layer stays synced even when halo animation is paused
                val reveal = curveRevealState.value
                val alpha = markerCache.nowMarkerAlpha
                val point = markerCache.nowPoint
                if (reveal > 0f && alpha > 0.01f && point != Offset.Zero) {
                  val activeColor = markerCache.activeColor
                  val surfaceCol = markerCache.surfaceColor
                  drawCircle(
                    color = activeColor.copy(alpha = (haloAlphaState?.value ?: staticHaloAlpha) * alpha),
                    radius = 9.5.dp.toPx() * (haloScaleState?.value ?: staticHaloScale),
                    center = point,
                  )
                  drawCircle(
                    color = surfaceCol.copy(alpha = alpha),
                    radius = 6.2.dp.toPx(),
                    center = point,
                  )
                  drawCircle(
                    color = activeColor.copy(alpha = alpha),
                    radius = 4.2.dp.toPx(),
                    center = point,
                  )
                }
              },
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Clean 5-tick X axis strictly inside card padding
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          CHART_AXIS_TICKS.forEach { tick ->
            Text(
              text = tick,
              style = PulseTabularTypography.axisTick,
              color = colorScheme.onSurfaceVariant,
              softWrap = false,
              maxLines = 1,
            )
          }
        }
      }

      // TIER 3: Compact interactive slot pill — shown only when tapping/scrubbing the chart
      AnimatedVisibility(
        visible = selectedSlotIndex != null && selectedSlotIndex in profile.indices,
        enter =
          if (reduceMotion) EnterTransition.None
          else fadeIn(PulseMotion.smoothColorTween(160)) +
            expandVertically(PulseMotion.settleSpatialSpring()),
        exit =
          if (reduceMotion) ExitTransition.None
          else fadeOut(PulseMotion.smoothColorTween(140)) +
            shrinkVertically(PulseMotion.crispEffectSpring()),
      ) {
        val activeIdx = (selectedSlotIndex ?: clampedCurrentSlot).coerceIn(0, (profile.size - 1).coerceAtLeast(0))
        val slot = profile.getOrNull(activeIdx)
        if (slot != null) {
          Column {
            Spacer(modifier = Modifier.height(12.dp))
            SelectedEnergySlotPill(
              slot = slot,
              onDismiss = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedSlotIndex = null
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SelectedEnergySlotPill(
  slot: EnergyProfileSlot,
  onDismiss: () -> Unit,
) {
  val semantic = LocalPulseFlowSemanticColors.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val (bandColor, containerColor, contentColor) = bandColorsFor(slot.band, semantic)
  val animatedContainerColor by
    animateColorAsState(
      targetValue = containerColor,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "slotPillContainer",
    )
  val animatedContentColor by
    animateColorAsState(
      targetValue = contentColor,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "slotPillContent",
    )
  val animatedBandColor by
    animateColorAsState(
      targetValue = bandColor,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "slotPillAccent",
    )

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("energy_curve_selected_pill"),
    shape = MaterialTheme.shapes.medium,
    color = animatedContainerColor,
    contentColor = animatedContentColor,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AnimatedContent(
        targetState = slot,
        modifier = Modifier.weight(1f),
        transitionSpec = {
          if (reduceMotion) {
            fadeIn(snap()) togetherWith fadeOut(snap())
          } else {
            val dir = if (targetState.slotIndex >= initialState.slotIndex) 1 else -1
            (slideInHorizontally(
              animationSpec = PulseMotion.crispEffectSpring(),
              initialOffsetX = { dir * (it / 10) },
            ) + fadeIn(PulseMotion.smoothColorTween(150)))
              .togetherWith(
                slideOutHorizontally(
                  animationSpec = PulseMotion.crispEffectSpring(),
                  targetOffsetX = { -dir * (it / 10) },
                ) + fadeOut(PulseMotion.smoothColorTween(120))
              )
              .using(SizeTransform(clip = false))
          }
        },
        label = "selected_slot_pill_content",
      ) { targetSlot ->
        val (bandIcon, bandLabel, suggestionLabel) =
          when (targetSlot.band) {
            EnergyBand.PEAK ->
              Triple(
                Icons.Rounded.Bolt,
                "Sung sức",
                "Hợp việc tư duy sâu",
              )
            EnergyBand.STABLE ->
              Triple(
                Icons.Rounded.WaterDrop,
                "Ổn định",
                "Hợp việc xử lý vừa",
              )
            EnergyBand.LOW ->
              Triple(
                Icons.Rounded.NightsStay,
                if (targetSlot.isRelaxationWindow) "Khung thư giãn" else "Nhẹ nhàng",
                "Hợp việc nhẹ hoặc nghỉ",
              )
          }
        val slotRange = "${formatSlotTime(targetSlot.slotIndex)} – ${formatSlotEndTime(targetSlot.slotIndex)}"

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ExpressiveShapeMedallion(
            shape = expressiveBandShape(targetSlot.band),
            containerColor = animatedBandColor.copy(alpha = 0.18f),
            contentColor = animatedBandColor,
            icon = bandIcon,
            contentDescription = bandLabel,
            size = 34.dp,
            iconSize = 18.dp,
          )

          Spacer(modifier = Modifier.width(10.dp))

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
          ) {
            Text(
              text = "$slotRange • $bandLabel",
              style = PulseTabularTypography.slotRangeHeadline,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = suggestionLabel,
              style = MaterialTheme.typography.bodySmall,
              color = animatedContentColor.copy(alpha = 0.88f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      val backNowInteraction = rememberPulseInteractionSource()
      TextButton(
        onClick = onDismiss,
        interactionSource = backNowInteraction,
        shape = CircleShape,
        modifier = Modifier
          .pulseSubtleSecondaryAction(backNowInteraction, shape = CircleShape)
          .minimumInteractiveComponentSize()
          .testTag("energy_curve_back_to_now_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.MyLocation,
          contentDescription = null,
          tint = animatedBandColor,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Về hiện tại",
          style = MaterialTheme.typography.labelMedium,
          color = animatedContentColor,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}

@Composable
private fun EnergyLegendChip(
  shape: androidx.compose.ui.graphics.Shape,
  dotColor: Color,
  containerColor: Color,
  contentColor: Color,
  label: String,
) {
  Surface(
    shape = CircleShape,
    color = containerColor.copy(alpha = 0.78f),
    contentColor = contentColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(9.dp)
          .clip(shape)
          .background(dotColor),
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        softWrap = false,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun BodyFontFamilyLabel() = MaterialTheme.typography.labelMedium.fontFamily

private fun bandColorsFor(
  band: EnergyBand,
  semantic: com.example.ui.theme.PulseFlowSemanticColors,
): Triple<Color, Color, Color> =
  when (band) {
    EnergyBand.PEAK -> Triple(semantic.peak, semantic.peakContainer, semantic.onPeakContainer)
    EnergyBand.STABLE -> Triple(semantic.stable, semantic.stableContainer, semantic.onStableContainer)
    EnergyBand.LOW -> Triple(semantic.low, semantic.lowContainer, semantic.onLowContainer)
  }

private fun slotFromChartOffset(
  touchX: Float,
  totalWidth: Float,
  horizPad: Float,
  slotCount: Int,
): Int {
  val plotWidth = (totalWidth - horizPad * 2f).coerceAtLeast(1f)
  val fraction = ((touchX - horizPad) / plotWidth).coerceIn(0f, 0.9999f)
  return (fraction * slotCount).toInt().coerceIn(0, (slotCount - 1).coerceAtLeast(0))
}

private data class CubicSegment(
  val p0: Offset,
  val cp1: Offset,
  val cp2: Offset,
  val p1: Offset,
)

private fun buildSmoothCubicSegments(
  points: List<Offset>,
  minY: Float,
  maxY: Float,
): List<CubicSegment> {
  if (points.size < 2) return emptyList()
  return (0 until points.lastIndex).map { i ->
    val pPrev = points[(i - 1).coerceAtLeast(0)]
    val p0 = points[i]
    val p1 = points[i + 1]
    val pNext = points[(i + 2).coerceAtMost(points.lastIndex)]
    val cp1 =
      Offset(
        x = p0.x + (p1.x - pPrev.x) / 6f,
        y = (p0.y + (p1.y - pPrev.y) / 6f).coerceIn(minY, maxY),
      )
    val cp2 =
      Offset(
        x = p1.x - (pNext.x - p0.x) / 6f,
        y = (p1.y - (pNext.y - p0.y) / 6f).coerceIn(minY, maxY),
      )
    CubicSegment(p0 = p0, cp1 = cp1, cp2 = cp2, p1 = p1)
  }
}

private fun evaluateCubicAt(
  segments: List<CubicSegment>,
  slotFloat: Float,
): Offset {
  if (segments.isEmpty()) return Offset.Zero
  val clamped = slotFloat.coerceIn(0f, segments.size.toFloat())
  val segIdx =
    if (clamped >= segments.size.toFloat()) segments.lastIndex else clamped.toInt().coerceIn(0, segments.lastIndex)
  val u = (clamped - segIdx).coerceIn(0f, 1f)
  val seg = segments[segIdx]
  val inv = 1f - u
  val inv2 = inv * inv
  val u2 = u * u
  val x =
    inv2 * inv * seg.p0.x +
      3f * inv2 * u * seg.cp1.x +
      3f * inv * u2 * seg.cp2.x +
      u2 * u * seg.p1.x
  val y =
    inv2 * inv * seg.p0.y +
      3f * inv2 * u * seg.cp1.y +
      3f * inv * u2 * seg.cp2.y +
      u2 * u * seg.p1.y
  return Offset(x, y)
}

fun formatSlotTime(slotIndex: Int): String {
  val totalMinutes = (slotIndex.coerceIn(0, 47)) * EnergyProfileSlot.SLOT_DURATION_MINUTES
  val hours = totalMinutes / 60
  val minutes = totalMinutes % 60
  return String.format(Locale.US, "%02d:%02d", hours, minutes)
}

fun formatSlotEndTime(slotIndex: Int): String {
  val totalMinutes = (slotIndex.coerceIn(0, 47) + 1) * EnergyProfileSlot.SLOT_DURATION_MINUTES
  val hours = totalMinutes / 60
  val minutes = totalMinutes % 60
  return String.format(Locale.US, "%02d:%02d", hours, minutes)
}

fun formatMinutesTime(minutesFromMidnight: Int): String {
  val clamped = minutesFromMidnight.coerceIn(0, 23 * 60 + 59)
  return String.format(Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
}

private class NowMarkerRenderCache {
  var nowPoint: Offset = Offset.Zero
  var nowMarkerAlpha: Float = 0f
  var activeColor: Color = Color.Unspecified
  var surfaceColor: Color = Color.Unspecified
}

private data class Tuple5<A, B, C, D, E>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
  val fifth: E,
)
