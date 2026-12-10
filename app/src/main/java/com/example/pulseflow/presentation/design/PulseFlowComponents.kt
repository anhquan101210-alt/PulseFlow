package com.example.pulseflow.presentation.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import kotlin.math.abs
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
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
import com.example.ui.theme.PulseExpressiveShapeTokens
import com.example.ui.theme.PulseTabularTypography
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import java.util.Locale
import kotlin.math.roundToInt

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
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "energyPillContainer",
    )
  val animatedContent by
    animateColorAsState(
      targetValue = contentColor,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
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
        size = if (densityMetrics.isCompact) 26.dp else 28.dp,
        iconSize = if (densityMetrics.isCompact) 14.dp else 16.dp,
      )
      Spacer(modifier = Modifier.width(if (densityMetrics.isCompact) 7.dp else 8.dp))
      Text(
        text = if (showDescription) "$label • $desc" else label,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        softWrap = false,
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

  val coroutineScope = rememberCoroutineScope()
  var selectedSlotIndex by remember { mutableStateOf<Int?>(null) }
  var isDraggingChart by remember { mutableStateOf(false) }
  var isReturningToNow by remember { mutableStateOf(false) }
  var activeChartJob by remember { mutableStateOf<Job?>(null) }
  val cursorSlotAnim = remember { Animatable(clampedCurrentSlot.toFloat()) }
  val latestReduceMotion by rememberUpdatedState(reduceMotion)
  val latestClampedCurrentSlot by rememberUpdatedState(clampedCurrentSlot)

  LaunchedEffect(clampedCurrentSlot, selectedSlotIndex, isDraggingChart, isReturningToNow, reduceMotion) {
    if (!isDraggingChart && selectedSlotIndex == null && !isReturningToNow) {
      val target = clampedCurrentSlot.toFloat()
      if (reduceMotion) {
        cursorSlotAnim.snapTo(target)
      } else {
        cursorSlotAnim.animateTo(
          targetValue = target,
          animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        )
      }
    }
  }

  val curveReveal = remember { Animatable(1f) }
  val curveRevealState = curveReveal.asState()
  LaunchedEffect(Unit) {
    if (!reduceMotion) {
      curveReveal.snapTo(0f)
      curveReveal.animateTo(
        targetValue = 1f,
        animationSpec = PulseMotion.smoothSpatial(reduceMotion = false),
      )
    }
  }

  val curvePointCount = (profile.size + 1).coerceAtLeast(2)
  val fromEnergies = remember(profile.size) { FloatArray(curvePointCount) }
  val toEnergies = remember(profile.size) { FloatArray(curvePointCount) }
  val hasInitializedCurve = remember(profile.size) { booleanArrayOf(false) }
  val curveMorphAnim = remember(profile.size) { Animatable(1f) }
  LaunchedEffect(profile, reduceMotion) {
    if (profile.isNotEmpty()) {
      val currentProgress = curveMorphAnim.value.coerceIn(0f, 1f)
      if (!hasInitializedCurve[0] || reduceMotion) {
        for (i in profile.indices) {
          val e = profile[i].predictedEnergy.coerceIn(0f, 1f)
          fromEnergies[i] = e
          toEnergies[i] = e
        }
        val wrapE = profile.first().predictedEnergy.coerceIn(0f, 1f)
        fromEnergies[profile.size] = wrapE
        toEnergies[profile.size] = wrapE
        hasInitializedCurve[0] = true
        curveMorphAnim.snapTo(1f)
      } else {
        var changed = false
        for (i in profile.indices) {
          val prev = fromEnergies[i] + (toEnergies[i] - fromEnergies[i]) * currentProgress
          val next = profile[i].predictedEnergy.coerceIn(0f, 1f)
          if (abs(next - toEnergies[i]) > 0.0005f) changed = true
          fromEnergies[i] = prev
          toEnergies[i] = next
        }
        val wrapPrev =
          fromEnergies[profile.size] + (toEnergies[profile.size] - fromEnergies[profile.size]) * currentProgress
        val wrapNext = profile.first().predictedEnergy.coerceIn(0f, 1f)
        fromEnergies[profile.size] = wrapPrev
        toEnergies[profile.size] = wrapNext
        if (changed) {
          curveMorphAnim.snapTo(0f)
          curveMorphAnim.animateTo(
            targetValue = 1f,
            animationSpec = PulseMotion.smoothSpatial(reduceMotion = false),
          )
        }
      }
    }
  }

  val haloPulse =
    rememberAmbientPulseState(
      active = isAnimationActive,
      durationMillis = 2600,
      innerMinScale = 1f,
      innerMaxScale = 1.48f,
      innerMinAlpha = 0.07f,
      innerMaxAlpha = if (isDarkTheme) 0.32f else 0.26f,
      outerMinScale = 1.1f,
      outerMaxScale = 1.95f,
      outerMinAlpha = 0.01f,
      outerMaxAlpha = if (isDarkTheme) 0.18f else 0.14f,
      staticScale = 1.12f,
      staticAlpha = if (isDarkTheme) 0.20f else 0.16f,
      reduceMotion = reduceMotion,
      label = "nowMarkerPulse",
    )

  val selectedBand =
    selectedSlotIndex?.let { idx -> profile.getOrNull(idx)?.band } ?: currentBand
  val animatedSelectedBandColorState =
    animateColorAsState(
      targetValue = bandColorsFor(selectedBand, semantic).first,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "selectedBandColor",
    )
  val animatedCurrentBandColorState =
    animateColorAsState(
      targetValue = currentBandColor,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "currentBandColor",
    )
  val animatedCurrentBandContainerState =
    animateColorAsState(
      targetValue = currentBandContainer,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "currentBandContainer",
    )
  val animatedCurrentOnBandContainerState =
    animateColorAsState(
      targetValue = currentOnBandContainer,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "currentOnBandContainer",
    )

  val activeSelectionIdx = selectedSlotIndex?.takeIf { it in profile.indices }
  val displaySlot = activeSelectionIdx?.let { profile.getOrNull(it) } ?: currentSlot
  val displayBand = displaySlot?.band ?: currentBand
  val displayEnergyPercent =
    ((displaySlot?.predictedEnergy ?: 0.5f) * 100f).roundToInt().coerceIn(0, 100)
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
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "displayBandColor",
    )
  val animatedDisplayBandContainer by
    animateColorAsState(
      targetValue = displayBandContainer,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "displayBandContainer",
    )
  val animatedDisplayOnBandContainer by
    animateColorAsState(
      targetValue = displayOnBandContainer,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "displayOnBandContainer",
    )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("energy_curve_card"),
    shape = PulseExpressiveShapeTokens.CardHero,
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
              text = "$displayTimeText • $displayEnergyPercent%",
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
              if (profile.isEmpty()) return@pointerInput
              val maxSlotIndex = (profile.size - 1).coerceAtLeast(0)
              val maxSlotFloat = maxSlotIndex.toFloat()
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val touchSlop = viewConfiguration.touchSlop
                val scrubSlop = touchSlop * 0.45f
                val plotWidth = (size.width.toFloat() - horizPadPx * 2f).coerceAtLeast(1f)
                val slotWidthPx = (plotWidth / profile.size.toFloat()).coerceAtLeast(1f)
                val velocityTracker = VelocityTracker()
                velocityTracker.addPointerInputChange(down)

                var activePointerId = down.id
                var totalDx = 0f
                var totalDy = 0f
                var isHorizontalScrub = false
                var verticalScrollAborted = false
                var releasedCleanly = false
                var prevPos = down.position
                var lastTapX = down.position.x

                try {
                  while (true) {
                    val event = awaitPointerEvent()
                    val change =
                      event.changes.firstOrNull { it.id == activePointerId }
                        ?: event.changes.firstOrNull()
                        ?: break
                    activePointerId = change.id

                    if (!change.pressed) {
                      releasedCleanly = true
                      lastTapX = change.position.x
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
                        verticalScrollAborted = true
                        break
                      }
                      if (absDx > scrubSlop && absDx >= absDy) {
                        isHorizontalScrub = true
                        isDraggingChart = true
                        isReturningToNow = false
                        activeChartJob?.cancel()
                        change.consume()
                        velocityTracker.addPointerInputChange(change)

                        val rawSlot =
                          rawSlotFromTouchX(
                            touchX = change.position.x,
                            totalWidth = size.width.toFloat(),
                            horizPad = horizPadPx,
                            slotCount = profile.size,
                          )
                        val dampedSlot = rubberBandSlot(rawSlot, maxSlotFloat, overscrollLimit = 1.0f)
                        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                          cursorSlotAnim.snapTo(dampedSlot)
                        }
                        val nextSlot = rawSlot.roundToInt().coerceIn(0, maxSlotIndex)
                        if (selectedSlotIndex != nextSlot) {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          selectedSlotIndex = nextSlot
                        }
                      }
                    } else {
                      change.consume()
                      velocityTracker.addPointerInputChange(change)
                      val rawSlot =
                        rawSlotFromTouchX(
                          touchX = change.position.x,
                          totalWidth = size.width.toFloat(),
                          horizPad = horizPadPx,
                          slotCount = profile.size,
                        )
                      val dampedSlot = rubberBandSlot(rawSlot, maxSlotFloat, overscrollLimit = 1.0f)
                      coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        cursorSlotAnim.snapTo(dampedSlot)
                      }
                      val nextSlot = rawSlot.roundToInt().coerceIn(0, maxSlotIndex)
                      if (selectedSlotIndex != nextSlot) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedSlotIndex = nextSlot
                      }
                    }
                  }
                } finally {
                  if (isHorizontalScrub) {
                    val velocityPxPerSec = velocityTracker.calculateVelocity().x
                    val velocitySlotsPerSec = (velocityPxPerSec / slotWidthPx).coerceIn(-55f, 55f)
                    val currentPos = cursorSlotAnim.value
                    val projectedSlot =
                      if (latestReduceMotion) {
                        currentPos.roundToInt().coerceIn(0, maxSlotIndex)
                      } else {
                        (currentPos + velocitySlotsPerSec * 0.085f)
                          .roundToInt()
                          .coerceIn(0, maxSlotIndex)
                      }
                    selectedSlotIndex = projectedSlot
                    isDraggingChart = false
                    activeChartJob?.cancel()
                    activeChartJob =
                      coroutineScope.launch {
                        if (latestReduceMotion) {
                          cursorSlotAnim.snapTo(projectedSlot.toFloat())
                        } else {
                          cursorSlotAnim.animateTo(
                            targetValue = projectedSlot.toFloat(),
                            initialVelocity = velocitySlotsPerSec,
                            animationSpec =
                              spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessMediumLow,
                              ),
                          )
                        }
                      }
                  } else if (releasedCleanly && !verticalScrollAborted && abs(totalDy) <= touchSlop && abs(totalDx) <= scrubSlop) {
                    val rawSlot =
                      rawSlotFromTouchX(
                        touchX = lastTapX,
                        totalWidth = size.width.toFloat(),
                        horizPad = horizPadPx,
                        slotCount = profile.size,
                      )
                    val tappedSlot = rawSlot.roundToInt().coerceIn(0, maxSlotIndex)
                    if (selectedSlotIndex != tappedSlot) {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    selectedSlotIndex = tappedSlot
                    isReturningToNow = false
                    activeChartJob?.cancel()
                    activeChartJob =
                      coroutineScope.launch {
                        if (latestReduceMotion) {
                          cursorSlotAnim.snapTo(tappedSlot.toFloat())
                        } else {
                          cursorSlotAnim.animateTo(
                            targetValue = tappedSlot.toFloat(),
                            animationSpec =
                              spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessMedium,
                              ),
                          )
                        }
                      }
                  } else {
                    isDraggingChart = false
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
                val horizPad = 10.dp.toPx()
                val topPad = 26.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val plotWidth = (size.width - horizPad * 2f).coerceAtLeast(1f)
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val plotTop = topPad
                val plotBottom = topPad + plotHeight

                val peakThresholdY = plotTop + plotHeight * (1f - 0.72f)
                val stableThresholdY = plotTop + plotHeight * (1f - 0.45f)
                val bandAlpha = if (isDarkTheme) 0.13f else 0.08f
                val dividerAlpha = if (isDarkTheme) 0.30f else 0.20f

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

                val stepX = plotWidth / profile.size.toFloat().coerceAtLeast(1f)
                val points = MutableList(curvePointCount) { Offset.Zero }
                val segments =
                  MutableList((curvePointCount - 1).coerceAtLeast(0)) {
                    CubicSegment(Offset.Zero, Offset.Zero, Offset.Zero, Offset.Zero)
                  }
                val fillPath = Path()
                val strokePath = Path()
                var lastMorphProgress = Float.NaN

                fun rebuildCurvePaths(morphT: Float) {
                  for (idx in 0 until curvePointCount) {
                    val energy =
                      (fromEnergies[idx] + (toEnergies[idx] - fromEnergies[idx]) * morphT)
                        .coerceIn(0f, 1f)
                    val x = horizPad + idx * stepX
                    val y = plotTop + plotHeight * (1f - energy)
                    points[idx] = Offset(x, y)
                  }
                  updateSmoothCubicSegments(
                    points = points,
                    outSegments = segments,
                    minY = plotTop + 2f,
                    maxY = plotBottom - 2f,
                  )
                  fillPath.reset()
                  strokePath.reset()
                  if (points.isNotEmpty()) {
                    val first = points.first()
                    val last = points.last()
                    fillPath.moveTo(first.x, plotBottom)
                    fillPath.lineTo(first.x, first.y)
                    strokePath.moveTo(first.x, first.y)
                    for (i in 0 until segments.size) {
                      val seg = segments[i]
                      fillPath.cubicTo(
                        seg.cp1.x,
                        seg.cp1.y,
                        seg.cp2.x,
                        seg.cp2.y,
                        seg.p1.x,
                        seg.p1.y,
                      )
                      strokePath.cubicTo(
                        seg.cp1.x,
                        seg.cp1.y,
                        seg.cp2.x,
                        seg.cp2.y,
                        seg.p1.x,
                        seg.p1.y,
                      )
                    }
                    fillPath.lineTo(last.x, plotBottom)
                    fillPath.close()
                  }
                }

                val peakFraction = ((peakThresholdY - plotTop) / plotHeight).coerceIn(0.05f, 0.9f)
                val stableFraction =
                  ((stableThresholdY - plotTop) / plotHeight).coerceIn(peakFraction + 0.05f, 0.95f)

                val fillBrush =
                  Brush.verticalGradient(
                    colorStops =
                      arrayOf(
                        0f to semantic.peak.copy(alpha = if (isDarkTheme) 0.34f else 0.25f),
                        peakFraction to semantic.stable.copy(alpha = if (isDarkTheme) 0.22f else 0.16f),
                        stableFraction to semantic.low.copy(alpha = if (isDarkTheme) 0.11f else 0.07f),
                        0.96f to Color.Transparent,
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

                val curveGlowStyle =
                  Stroke(
                    width = 9.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                  )
                val curveStrokeStyle =
                  Stroke(
                    width = 3.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                  )
                val thresholdStrokeWidth = 1.dp.toPx()
                val selLineStrokeWidth = 1.4.dp.toPx()
                val nowLineStrokeWidth = 1.8.dp.toPx()
                val nowTopExtension = 5.dp.toPx()
                val tickDropPx = 4.dp.toPx()
                val tickColor = colorScheme.outlineVariant.copy(alpha = 0.72f)
                val badgePadH = 8.dp.toPx()
                val badgePadV = 2.5.dp.toPx()
                val badgeW = nowLabelLayout.size.width + badgePadH * 2f
                val badgeH = nowLabelLayout.size.height + badgePadV * 2f
                val badgeTop = (plotTop - badgeH - 5.dp.toPx()).coerceAtLeast(0f)
                val badgeCornerRadius = CornerRadius(badgeH / 2f, badgeH / 2f)
                val badgeBorderStroke = Stroke(width = thresholdStrokeWidth)
                val surfaceColor = colorScheme.surface

                onDrawBehind {
                  val morphT = curveMorphAnim.value.coerceIn(0f, 1f)
                  if (lastMorphProgress.isNaN() || abs(morphT - lastMorphProgress) > 0.0005f) {
                    rebuildCurvePaths(morphT)
                    lastMorphProgress = morphT
                  }
                  val revealProgress = curveRevealState.value.coerceIn(0f, 1f)
                  val revealWidth = horizPad + plotWidth * revealProgress
                  val activeCurrentColor = animatedCurrentBandColorState.value
                  val activeCurrentContainer = animatedCurrentBandContainerState.value
                  val activeCurrentOnContainer = animatedCurrentOnBandContainerState.value

                  // 3 translucent horizontal bands + soft gradient fill under the curve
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
                      alpha = if (isDarkTheme) 0.18f else 0.12f,
                      style = curveGlowStyle,
                    )
                    drawPath(
                      path = strokePath,
                      brush = strokeBrush,
                      style = curveStrokeStyle,
                    )
                  }

                  // Subtle X-axis tick notches anchored below the plot without obscuring the curve
                  for (i in 0..4) {
                    val tx = horizPad + plotWidth * (i / 4f)
                    drawLine(
                      color = tickColor,
                      start = Offset(tx, plotBottom + 1f),
                      end = Offset(tx, plotBottom + tickDropPx),
                      strokeWidth = thresholdStrokeWidth,
                      cap = StrokeCap.Round,
                    )
                  }

                  // Live system time "Bây giờ" vertical line + badge (cursor & halo drawn in Canvas sibling)
                  val nowFloatSlot =
                    (exactMinuteOfDay / EnergyProfileSlot.SLOT_DURATION_MINUTES.toFloat())
                      .coerceIn(0f, profile.size.toFloat())
                  val nowPoint = evaluateCubicAt(segments, nowFloatSlot)
                  val nowFraction =
                    (nowFloatSlot / profile.size.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                  val nowMarkerAlpha =
                    ((revealProgress - nowFraction * 0.65f) / 0.35f).coerceIn(0f, 1f)

                  markerCache.segments = segments
                  markerCache.horizPad = horizPad
                  markerCache.stepX = stepX
                  markerCache.plotTop = plotTop
                  markerCache.plotBottom = plotBottom
                  markerCache.selLineStrokeWidth = selLineStrokeWidth
                  markerCache.selDashEffect = selDashEffect
                  markerCache.nowPoint = nowPoint
                  markerCache.nowMarkerAlpha = nowMarkerAlpha
                  markerCache.activeColor = activeCurrentColor
                  markerCache.surfaceColor = surfaceColor

                  if (nowMarkerAlpha > 0.01f) {
                    val nowLineStartY = plotTop - nowTopExtension
                    val lineBrush =
                      markerCache.getOrUpdateNowLineBrush(
                        color = activeCurrentColor,
                        alpha = nowMarkerAlpha,
                        startY = nowLineStartY,
                        endY = plotBottom,
                      )
                    drawLine(
                      brush = lineBrush,
                      start = Offset(nowPoint.x, nowLineStartY),
                      end = Offset(nowPoint.x, plotBottom),
                      strokeWidth = nowLineStrokeWidth,
                      cap = StrokeCap.Round,
                    )

                    val badgeLeft =
                      (nowPoint.x - badgeW / 2f).coerceIn(horizPad, size.width - horizPad - badgeW)

                    drawRoundRect(
                      color = activeCurrentContainer.copy(alpha = nowMarkerAlpha),
                      topLeft = Offset(badgeLeft, badgeTop),
                      size = Size(badgeW, badgeH),
                      cornerRadius = badgeCornerRadius,
                    )
                    drawRoundRect(
                      color = activeCurrentColor.copy(alpha = 0.45f * nowMarkerAlpha),
                      topLeft = Offset(badgeLeft, badgeTop),
                      size = Size(badgeW, badgeH),
                      cornerRadius = badgeCornerRadius,
                      style = badgeBorderStroke,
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
          Canvas(modifier = Modifier.matchParentSize()) {
            // 1. Live "Bây giờ" breathing halo + dot
            val reveal = curveRevealState.value
            val alpha = markerCache.nowMarkerAlpha
            val point = markerCache.nowPoint
            if (reveal > 0f && alpha > 0.01f && point != Offset.Zero) {
              val activeColor = markerCache.activeColor
              val surfaceCol = markerCache.surfaceColor
              val outerAlpha = haloPulse.outerAlpha.value
              if (!reduceMotion && isAnimationActive && outerAlpha > 0.002f) {
                drawCircle(
                  color = activeColor.copy(alpha = outerAlpha * alpha),
                  radius = 13.dp.toPx() * haloPulse.outerScale.value,
                  center = point,
                )
              }
              drawCircle(
                color = activeColor.copy(alpha = haloPulse.innerAlpha.value * alpha),
                radius = 9.5.dp.toPx() * haloPulse.innerScale.value,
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

            // 2. Interactive 1:1 scrubbed / selected cursor with rubber-band overscroll & spring settle
            val showCursor = selectedSlotIndex != null || isDraggingChart || isReturningToNow
            val segments = markerCache.segments
            if (showCursor && segments.isNotEmpty() && reveal > 0.05f) {
              val cursorPos = cursorSlotAnim.value
              val curveEvalPos = (cursorPos + 0.5f).coerceIn(0f, profile.size.toFloat())
              val curvePoint = evaluateCubicAt(segments, curveEvalPos)
              val cursorX = markerCache.horizPad + (cursorPos + 0.5f) * markerCache.stepX
              val selPoint = Offset(cursorX, curvePoint.y)
              val selColor = animatedSelectedBandColorState.value
              val surfaceCol = markerCache.surfaceColor

              drawLine(
                color = selColor.copy(alpha = if (isDraggingChart) 0.88f else 0.72f),
                start = Offset(selPoint.x, markerCache.plotTop),
                end = Offset(selPoint.x, markerCache.plotBottom),
                strokeWidth = markerCache.selLineStrokeWidth,
                pathEffect = markerCache.selDashEffect,
              )
              drawCircle(
                color = selColor.copy(alpha = if (isDraggingChart) 0.28f else 0.20f),
                radius = (if (isDraggingChart && !reduceMotion) 11.5.dp else 9.dp).toPx(),
                center = selPoint,
              )
              drawCircle(
                color = surfaceCol,
                radius = 5.6.dp.toPx(),
                center = selPoint,
              )
              drawCircle(
                color = selColor,
                radius = 3.8.dp.toPx(),
                center = selPoint,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Clean 5-tick X axis strictly below plot with breathing room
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
          else fadeIn(PulseMotion.crispSpatial()) +
            expandVertically(PulseMotion.smoothSpatial()),
        exit =
          if (reduceMotion) ExitTransition.None
          else fadeOut(PulseMotion.crispSpatial()) +
            shrinkVertically(PulseMotion.crispSpatial()),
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
                isReturningToNow = true
                selectedSlotIndex = null
                activeChartJob?.cancel()
                activeChartJob =
                  coroutineScope.launch {
                    try {
                      val target = latestClampedCurrentSlot.toFloat()
                      if (latestReduceMotion) {
                        cursorSlotAnim.snapTo(target)
                      } else {
                        cursorSlotAnim.animateTo(
                          targetValue = target,
                          animationSpec =
                            spring(
                              dampingRatio = 0.78f,
                              stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                      }
                    } finally {
                      isReturningToNow = false
                    }
                  }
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
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "slotPillContainer",
    )
  val animatedContentColor by
    animateColorAsState(
      targetValue = contentColor,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "slotPillContent",
    )
  val animatedBandColor by
    animateColorAsState(
      targetValue = bandColor,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "slotPillAccent",
    )

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("energy_curve_selected_pill"),
    shape = PulseExpressiveShapeTokens.Tile,
    color = animatedContainerColor,
    contentColor = animatedContentColor,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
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
              animationSpec = PulseMotion.crispSpatial(),
              initialOffsetX = { dir * (it / 10) },
            ) + fadeIn(PulseMotion.crispSpatial()))
              .togetherWith(
                slideOutHorizontally(
                  animationSpec = PulseMotion.crispSpatial(),
                  targetOffsetX = { -dir * (it / 10) },
                ) + fadeOut(PulseMotion.crispSpatial())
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
                if (targetSlot.isRelaxationWindow) "Khung thư giãn" else "Thư giãn",
                "Hợp việc nhẹ hoặc nghỉ",
              )
          }
        val slotRange = "${formatSlotTime(targetSlot.slotIndex)} – ${formatSlotEndTime(targetSlot.slotIndex)}"
        val slotEnergyPercent = (targetSlot.predictedEnergy * 100f).roundToInt().coerceIn(0, 100)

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
            size = 38.dp,
            iconSize = 19.dp,
          )

          Spacer(modifier = Modifier.width(10.dp))

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "$slotRange • $bandLabel",
              style = PulseTabularTypography.slotRangeHeadline,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "$slotEnergyPercent% năng lượng • $suggestionLabel",
              style = PulseTabularTypography.metricCaption,
              color = animatedContentColor.copy(alpha = 0.88f),
              maxLines = 2,
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      val backNowInteraction = rememberPulseInteractionSource()
      val backNowMorph =
        rememberExpressiveMorphShape(
          selected = false,
          unselectedRadius = 24.dp,
          selectedRadius = 14.dp,
          label = "backNowMorph",
          reduceMotion = reduceMotion,
        )
      Surface(
        onClick = onDismiss,
        interactionSource = backNowInteraction,
        shape = backNowMorph.shape,
        color = animatedBandColor.copy(alpha = 0.14f),
        contentColor = animatedContentColor,
        modifier = Modifier
          .expressiveInteractiveMorph(backNowInteraction)
          .minimumInteractiveComponentSize()
          .testTag("energy_curve_back_to_now_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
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
fun PulseEmptyStateCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  body: String,
  modifier: Modifier = Modifier,
  shape: androidx.compose.ui.graphics.Shape = ExpressiveOrganicShape.SoftScallopShape,
  action: (@Composable () -> Unit)? = null,
) {
  val densityMetrics = LocalPulseFlowDensityMetrics.current
  val colorScheme = MaterialTheme.colorScheme
  val isDarkTheme = colorScheme.surface.luminance() < 0.5f

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = PulseExpressiveShapeTokens.CardHero,
    color = colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .drawBehind {
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      colorScheme.primaryContainer.copy(alpha = if (isDarkTheme) 0.22f else 0.38f),
                      Color.Transparent,
                    ),
                  center = Offset(size.width * 0.14f, size.height * 0.20f),
                  radius = size.minDimension * 0.90f,
                ),
            )
          }
          .padding(densityMetrics.cardPadding),
      verticalArrangement = Arrangement.spacedBy(densityMetrics.cardInnerSpacing),
    ) {
      ExpressiveShapeMedallion(
        shape = shape,
        containerColor = colorScheme.primaryContainer,
        contentColor = colorScheme.onPrimaryContainer,
        icon = icon,
        contentDescription = null,
        size = if (densityMetrics.isCompact) 44.dp else 54.dp,
        iconSize = if (densityMetrics.isCompact) 22.dp else 26.dp,
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = colorScheme.onSurface,
        )
        Text(
          text = body,
          style = MaterialTheme.typography.bodyMedium,
          color = colorScheme.onSurfaceVariant,
        )
      }
      if (action != null) {
        action()
      }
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

private fun rawSlotFromTouchX(
  touchX: Float,
  totalWidth: Float,
  horizPad: Float,
  slotCount: Int,
): Float {
  if (slotCount <= 0) return 0f
  val plotWidth = (totalWidth - horizPad * 2f).coerceAtLeast(1f)
  val slotWidth = (plotWidth / slotCount.toFloat()).coerceAtLeast(1f)
  return ((touchX - horizPad) / slotWidth) - 0.5f
}

private fun rubberBandSlot(
  rawSlot: Float,
  maxSlot: Float,
  overscrollLimit: Float = 1.0f,
): Float =
  when {
    rawSlot < 0f -> {
      val over = -rawSlot
      -((over * overscrollLimit) / (over + overscrollLimit))
    }
    rawSlot > maxSlot -> {
      val over = rawSlot - maxSlot
      maxSlot + ((over * overscrollLimit) / (over + overscrollLimit))
    }
    else -> rawSlot
  }

private class CubicSegment(
  var p0: Offset,
  var cp1: Offset,
  var cp2: Offset,
  var p1: Offset,
)

private fun updateSmoothCubicSegments(
  points: List<Offset>,
  outSegments: MutableList<CubicSegment>,
  minY: Float,
  maxY: Float,
) {
  if (points.size < 2 || outSegments.size < points.lastIndex) return
  for (i in 0 until points.lastIndex) {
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
    val seg = outSegments[i]
    seg.p0 = p0
    seg.cp1 = cp1
    seg.cp2 = cp2
    seg.p1 = p1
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
  var segments: List<CubicSegment> = emptyList()
  var horizPad: Float = 0f
  var stepX: Float = 1f
  var plotTop: Float = 0f
  var plotBottom: Float = 0f
  var selLineStrokeWidth: Float = 0f
  var selDashEffect: PathEffect? = null
  var nowPoint: Offset = Offset.Zero
  var nowMarkerAlpha: Float = 0f
  var activeColor: Color = Color.Unspecified
  var surfaceColor: Color = Color.Unspecified

  private var cachedBrushColor: Color = Color.Unspecified
  private var cachedBrushAlpha: Float = -1f
  private var cachedStartY: Float = Float.NaN
  private var cachedEndY: Float = Float.NaN
  private var cachedNowLineBrush: Brush? = null

  fun getOrUpdateNowLineBrush(
    color: Color,
    alpha: Float,
    startY: Float,
    endY: Float,
  ): Brush {
    val current = cachedNowLineBrush
    if (
      current != null &&
      cachedBrushColor == color &&
      abs(cachedBrushAlpha - alpha) < 0.002f &&
      cachedStartY == startY &&
      cachedEndY == endY
    ) {
      return current
    }
    val next =
      Brush.verticalGradient(
        colors =
          listOf(
            color.copy(alpha = 0.88f * alpha),
            color.copy(alpha = 0.24f * alpha),
          ),
        startY = startY,
        endY = endY,
      )
    cachedBrushColor = color
    cachedBrushAlpha = alpha
    cachedStartY = startY
    cachedEndY = endY
    cachedNowLineBrush = next
    return next
  }
}

private data class Tuple5<A, B, C, D, E>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
  val fifth: E,
)
