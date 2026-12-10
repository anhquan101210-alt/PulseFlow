package com.example.pulseflow.presentation.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.example.pulseflow.data.DisplayDensityPreference
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowDisplayDensity
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSemanticColors
import com.example.ui.theme.PulseExpressiveShapeTokens
import com.example.ui.theme.PulseTabularTypography
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.DeadlineUrgency
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.tasks.TaskDistributionStats

data class SemanticBadgeStyle(
  val containerColor: Color,
  val contentColor: Color,
  val accentColor: Color,
  val icon: ImageVector,
  val label: String,
  val shape: androidx.compose.ui.graphics.Shape = CircleShape,
)

@Composable
fun cognitiveLoadStyle(load: CognitiveLoad): SemanticBadgeStyle {
  val semantic = LocalPulseFlowSemanticColors.current
  return when (load) {
    CognitiveLoad.DEEP ->
      SemanticBadgeStyle(
        containerColor = semantic.peakContainer,
        contentColor = semantic.onPeakContainer,
        accentColor = semantic.peak,
        icon = Icons.Rounded.Bolt,
        label = "Tư duy sâu",
        shape = ExpressiveShapes.Sunny,
      )
    CognitiveLoad.MEDIUM ->
      SemanticBadgeStyle(
        containerColor = semantic.stableContainer,
        contentColor = semantic.onStableContainer,
        accentColor = semantic.stable,
        icon = Icons.Rounded.WaterDrop,
        label = "Xử lý vừa",
        shape = ExpressiveShapes.Gem,
      )
    CognitiveLoad.LIGHT ->
      SemanticBadgeStyle(
        containerColor = semantic.lowContainer,
        contentColor = semantic.onLowContainer,
        accentColor = semantic.low,
        icon = Icons.Rounded.NightsStay,
        label = "Công việc nhẹ",
        shape = ExpressiveShapes.Cookie4,
      )
  }
}

@Composable
fun taskPriorityStyle(priority: TaskPriority): SemanticBadgeStyle {
  val semantic = LocalPulseFlowSemanticColors.current
  return when (priority) {
    TaskPriority.LOW ->
      SemanticBadgeStyle(
        containerColor = semantic.priorityLowContainer,
        contentColor = semantic.onPriorityLowContainer,
        accentColor = semantic.priorityLow,
        icon = Icons.Rounded.ArrowDownward,
        label = "Thấp",
      )
    TaskPriority.MEDIUM ->
      SemanticBadgeStyle(
        containerColor = semantic.priorityMediumContainer,
        contentColor = semantic.onPriorityMediumContainer,
        accentColor = semantic.priorityMedium,
        icon = Icons.Rounded.DragHandle,
        label = "Vừa",
      )
    TaskPriority.HIGH ->
      SemanticBadgeStyle(
        containerColor = semantic.priorityHighContainer,
        contentColor = semantic.onPriorityHighContainer,
        accentColor = semantic.priorityHigh,
        icon = Icons.Rounded.Flag,
        label = "Cao",
      )
    TaskPriority.URGENT ->
      SemanticBadgeStyle(
        containerColor = semantic.priorityUrgentContainer,
        contentColor = semantic.onPriorityUrgentContainer,
        accentColor = semantic.priorityUrgent,
        icon = Icons.Rounded.PriorityHigh,
        label = "Khẩn cấp",
      )
  }
}

@Composable
fun SemanticLabelBadge(
  style: SemanticBadgeStyle,
  modifier: Modifier = Modifier,
) {
  val isCompact = LocalPulseFlowDisplayDensity.current == DisplayDensityPreference.COMPACT
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = style.containerColor,
    contentColor = style.contentColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = if (isCompact) 8.dp else 10.dp, vertical = if (isCompact) 3.dp else 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = style.icon,
        contentDescription = style.label,
        modifier = Modifier.size(if (isCompact) 13.dp else 14.dp),
      )
      Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 5.dp))
      Text(
        text = style.label,
        style = MaterialTheme.typography.labelMedium,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskDistributionChartCard(
  stats: TaskDistributionStats,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  val semantic = LocalPulseFlowSemanticColors.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val densityMetrics = LocalPulseFlowDensityMetrics.current
  val deepStyle = cognitiveLoadStyle(CognitiveLoad.DEEP)
  val mediumStyle = cognitiveLoadStyle(CognitiveLoad.MEDIUM)
  val lightStyle = cognitiveLoadStyle(CognitiveLoad.LIGHT)

  val deepShare by
    animateFloatAsState(
      targetValue = stats.durationShare(CognitiveLoad.DEEP),
      animationSpec = PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion),
      label = "deepShare",
    )
  val mediumShare by
    animateFloatAsState(
      targetValue = stats.durationShare(CognitiveLoad.MEDIUM),
      animationSpec = PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion),
      label = "mediumShare",
    )
  val lightShare by
    animateFloatAsState(
      targetValue = stats.durationShare(CognitiveLoad.LIGHT),
      animationSpec = PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion),
      label = "lightShare",
    )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier.padding(densityMetrics.cardPadding),
      verticalArrangement = Arrangement.spacedBy(densityMetrics.cardInnerSpacing),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Phân bổ tải nhận thức",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${stats.totalActiveCount} việc đang mở • ${stats.totalActiveMinutes} phút • ${stats.totalCompletedCount} đã xong",
            style = PulseTabularTypography.metricCaption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Stacked horizontal load distribution bar
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(14.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceContainerHigh)
      ) {
        if (stats.totalActiveMinutes > 0) {
          Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            if (deepShare > 0.01f) {
              Box(
                modifier = Modifier
                  .weight(deepShare)
                  .fillMaxHeight()
                  .background(deepStyle.accentColor)
              )
            }
            if (mediumShare > 0.01f) {
              Box(
                modifier = Modifier
                  .weight(mediumShare)
                  .fillMaxHeight()
                  .background(mediumStyle.accentColor)
              )
            }
            if (lightShare > 0.01f) {
              Box(
                modifier = Modifier
                  .weight(lightShare)
                  .fillMaxHeight()
                  .background(lightStyle.accentColor)
              )
            }
          }
        }
      }

      // 3-column summary by CognitiveLoad
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
          CognitiveLoad.DEEP to deepStyle,
          CognitiveLoad.MEDIUM to mediumStyle,
          CognitiveLoad.LIGHT to lightStyle,
        ).forEach { (load, style) ->
          val count = stats.countByLoad[load] ?: 0
          val mins = stats.minutesByLoad[load] ?: 0
          Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium,
            color = style.containerColor.copy(alpha = 0.65f),
            contentColor = style.contentColor,
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                ExpressiveShapeMedallion(
                  shape = style.shape,
                  containerColor = style.accentColor.copy(alpha = 0.2f),
                  contentColor = style.contentColor,
                  icon = style.icon,
                  contentDescription = style.label,
                  size = 24.dp,
                  iconSize = 14.dp,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = style.label,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = "$count việc • ${mins}p",
                style = PulseTabularTypography.compactStat,
              )
            }
          }
        }
      }

      if (!compact) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TaskPriority.entries.reversed().forEach { priority ->
            val count = stats.countByPriority[priority] ?: 0
            if (count > 0) {
              val pStyle = taskPriorityStyle(priority)
              Surface(
                shape = CircleShape,
                color = pStyle.containerColor,
                contentColor = pStyle.contentColor,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = pStyle.icon,
                    contentDescription = pStyle.label,
                    modifier = Modifier.size(13.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "${pStyle.label}: $count",
                    style = MaterialTheme.typography.labelSmall,
                  )
                }
              }
            }
          }
          if (stats.overdueCount > 0) {
            Surface(
              shape = CircleShape,
              color = semantic.priorityUrgentContainer,
              contentColor = semantic.onPriorityUrgentContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.WarningAmber,
                  contentDescription = "Quá hạn",
                  modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Quá hạn: ${stats.overdueCount}",
                  style = MaterialTheme.typography.labelSmall,
                )
              }
            }
          }
          if (stats.upcomingCount > 0) {
            Surface(
              shape = CircleShape,
              color = semantic.priorityHighContainer,
              contentColor = semantic.onPriorityHighContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = "Sắp tới hạn",
                  modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Sắp tới hạn: ${stats.upcomingCount}",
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

fun Task.matchesEnergyBand(band: EnergyBand): Boolean =
  !isCompleted &&
    when (band) {
      EnergyBand.PEAK -> load == CognitiveLoad.DEEP
      EnergyBand.STABLE -> load == CognitiveLoad.MEDIUM
      EnergyBand.LOW -> load == CognitiveLoad.LIGHT || durationMinutes <= 25
    }

@Composable
fun TaskCardItem(
  task: Task,
  urgency: DeadlineUrgency,
  onToggleComplete: () -> Unit,
  onEdit: () -> Unit,
  onPostponeTomorrow: (() -> Unit)? = null,
  onRequestDelete: (() -> Unit)? = null,
  onSwipeComplete: (() -> Unit)? = null,
  onSwipeLeftAction: (() -> Unit)? = null,
  onStartFocus: (() -> Unit)? = null,
  onRecoverMissed: (() -> Unit)? = null,
  isFitNow: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalPulseFlowSemanticColors.current
  val isCompact = LocalPulseFlowDisplayDensity.current == DisplayDensityPreference.COMPACT
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val haptics = LocalHapticFeedback.current
  val loadStyle = cognitiveLoadStyle(task.load)
  val cardContainer by
    animateColorAsState(
      targetValue =
        if (task.isCompleted) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.62f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "taskCardBg",
    )
  val titleColor by
    animateColorAsState(
      targetValue =
        if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        else MaterialTheme.colorScheme.onSurface,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "taskTitleColor",
    )
  val subtitleColor by
    animateColorAsState(
      targetValue =
        if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        else MaterialTheme.colorScheme.onSurfaceVariant,
      animationSpec = PulseMotion.smoothColor(reduceMotion = reduceMotion),
      label = "taskSubtitleColor",
    )
  val cardScaleState =
    animateFloatAsState(
      targetValue = if (task.isCompleted && !reduceMotion) 0.99f else 1f,
      animationSpec = PulseMotion.smoothSpatial(reduceMotion = reduceMotion),
      label = "taskCardScale",
    )
  val completeBurst = remember(task.id) { Animatable(0f) }
  val cardCompletionScale = remember(task.id) { Animatable(1f) }

  LaunchedEffect(task.isCompleted) {
    if (task.isCompleted && !reduceMotion) {
      launch {
        cardCompletionScale.animateTo(
          targetValue = 1.032f,
          animationSpec = PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = false),
        )
        cardCompletionScale.animateTo(
          targetValue = 1f,
          animationSpec = PulseMotion.smoothSpatial(reduceMotion = false),
        )
      }
      launch {
        completeBurst.snapTo(1f)
        completeBurst.animateTo(
          targetValue = 0f,
          animationSpec = PulseMotion.smoothSpatial(reduceMotion = false),
        )
      }
    } else {
      cardCompletionScale.snapTo(1f)
      completeBurst.snapTo(0f)
    }
  }

  val density = LocalDensity.current
  val coroutineScope = rememberCoroutineScope()
  val maxAnchorThresholdPx = with(density) { 104.dp.toPx() }
  val blockedEdgeLimitPx = with(density) { 18.dp.toPx() }
  var cardWidthPx by remember(task.id) { mutableFloatStateOf(0f) }
  val thresholdPx =
    remember(cardWidthPx, maxAnchorThresholdPx) {
      if (cardWidthPx > 0f) minOf(cardWidthPx * 0.32f, maxAnchorThresholdPx)
      else maxAnchorThresholdPx
    }

  val latestOnSwipeComplete by rememberUpdatedState(onSwipeComplete ?: onToggleComplete)
  val latestLeftAction by rememberUpdatedState(onSwipeLeftAction ?: onPostponeTomorrow)
  val latestReduceMotion by rememberUpdatedState(reduceMotion)
  val canSwipeLeft = !task.isCompleted && (onSwipeLeftAction ?: onPostponeTomorrow) != null
  val latestCanSwipeLeft by rememberUpdatedState(canSwipeLeft)
  val latestThresholdPx by rememberUpdatedState(thresholdPx)

  val offsetXAnim = remember(task.id) { Animatable(0f) }
  var activeSwipeJob by remember(task.id) { mutableStateOf<Job?>(null) }
  // 0 = neutral, 1 = right threshold reached, -1 = left threshold reached
  var reachedDirection by remember(task.id) { mutableIntStateOf(0) }

  val isStartThresholdReached = reachedDirection == 1
  val isEndThresholdReached = reachedDirection == -1

  val startIconBoostState =
    animateFloatAsState(
      targetValue = if (!reduceMotion && isStartThresholdReached) 1.16f else 1f,
      animationSpec = PulseMotion.bouncyEffectSpring(reduceMotion = reduceMotion),
      label = "swipeStartIconBoost",
    )
  val endIconBoostState =
    animateFloatAsState(
      targetValue = if (!reduceMotion && isEndThresholdReached) 1.16f else 1f,
      animationSpec = PulseMotion.bouncyEffectSpring(reduceMotion = reduceMotion),
      label = "swipeEndIconBoost",
    )

  val neutralBgColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val targetRightContainer =
    if (task.isCompleted) MaterialTheme.colorScheme.secondaryContainer
    else semantic.peakContainer
  val targetRightContent =
    if (task.isCompleted) MaterialTheme.colorScheme.onSecondaryContainer
    else semantic.onPeakContainer
  val targetRightAccent =
    if (task.isCompleted) MaterialTheme.colorScheme.primary
    else semantic.peak
  val targetLeftContainer = MaterialTheme.colorScheme.secondaryContainer
  val targetLeftContent = MaterialTheme.colorScheme.onSecondaryContainer
  val targetLeftAccent = MaterialTheme.colorScheme.primary

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(PulseExpressiveShapeTokens.CardSection)
      .onSizeChanged { cardWidthPx = it.width.toFloat() }
      .pointerInput(task.id) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          val touchSlop = viewConfiguration.touchSlop
          val velocityTracker = VelocityTracker()
          velocityTracker.addPointerInputChange(down)

          var activePointerId = down.id
          var totalDx = 0f
          var totalDy = 0f
          var isHorizontalDrag = false
          var prevPos = down.position
          var rawAccumulatedX = 0f

          fun applyDragOffsetAndHaptic(dampedX: Float, thresh: Float) {
            coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
              offsetXAnim.snapTo(dampedX)
            }
            val nextDir =
              when {
                dampedX >= thresh -> 1
                latestCanSwipeLeft && dampedX <= -thresh -> -1
                else -> 0
              }
            if (nextDir != 0 && reachedDirection == 0) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            reachedDirection = nextDir
          }

          try {
            while (true) {
              val event = awaitPointerEvent()
              val change =
                event.changes.firstOrNull { it.id == activePointerId }
                  ?: event.changes.firstOrNull()
                  ?: break
              activePointerId = change.id

              if (!change.pressed) {
                break
              }

              val delta = change.position - prevPos
              prevPos = change.position
              totalDx += delta.x
              totalDy += delta.y

              val thresh = latestThresholdPx.coerceAtLeast(1f)
              if (!isHorizontalDrag) {
                val absDx = abs(totalDx)
                val absDy = abs(totalDy)
                if (absDy > touchSlop && absDy > absDx) {
                  break
                }
                if (absDx > touchSlop && absDx > absDy) {
                  isHorizontalDrag = true
                  change.consume()
                  velocityTracker.addPointerInputChange(change)
                  activeSwipeJob?.cancel()
                  rawAccumulatedX =
                    invertSwipeRubberBand(
                      dampedX = offsetXAnim.value,
                      thresholdPx = thresh,
                      canSwipeLeft = latestCanSwipeLeft,
                      blockedLimitPx = blockedEdgeLimitPx,
                    ) + totalDx
                  val damped =
                    applySwipeRubberBand(
                      rawX = rawAccumulatedX,
                      thresholdPx = thresh,
                      canSwipeLeft = latestCanSwipeLeft,
                      blockedLimitPx = blockedEdgeLimitPx,
                    )
                  applyDragOffsetAndHaptic(damped, thresh)
                }
              } else {
                change.consume()
                velocityTracker.addPointerInputChange(change)
                rawAccumulatedX += delta.x
                val damped =
                  applySwipeRubberBand(
                    rawX = rawAccumulatedX,
                    thresholdPx = thresh,
                    canSwipeLeft = latestCanSwipeLeft,
                    blockedLimitPx = blockedEdgeLimitPx,
                  )
                applyDragOffsetAndHaptic(damped, thresh)
              }
            }
          } finally {
            if (isHorizontalDrag) {
              val thresh = latestThresholdPx.coerceAtLeast(1f)
              val currentX = offsetXAnim.value
              val velX = velocityTracker.calculateVelocity().x.coerceIn(-4500f, 4500f)

              val commitRight =
                (currentX >= thresh && velX > -350f) ||
                  (currentX >= thresh * 0.48f && velX > 950f)
              val commitLeft =
                latestCanSwipeLeft &&
                  ((currentX <= -thresh && velX < 350f) ||
                    (currentX <= -thresh * 0.48f && velX < -950f))

              if (commitRight) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                latestOnSwipeComplete()
              } else if (commitLeft) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                latestLeftAction?.invoke()
              }

              reachedDirection = 0
              activeSwipeJob?.cancel()
              activeSwipeJob =
                coroutineScope.launch {
                  if (latestReduceMotion) {
                    offsetXAnim.snapTo(0f)
                  } else {
                    val releaseVelocity =
                      if (commitRight || commitLeft) velX * 0.25f else velX
                    offsetXAnim.animateTo(
                      targetValue = 0f,
                      initialVelocity = releaseVelocity,
                      animationSpec =
                        spring(
                          dampingRatio = 0.76f,
                          stiffness = Spring.StiffnessMedium,
                        ),
                    )
                  }
                }
            }
          }
        }
      }
      .testTag("task_card_container_${task.id}"),
  ) {
    // Background action reveal synced 1:1 with drag progress (no recomposition / re-layout per frame)
    Box(
      modifier = Modifier
        .matchParentSize()
        .clip(PulseExpressiveShapeTokens.CardSection)
        .drawBehind {
          val offsetPx = offsetXAnim.value
          if (abs(offsetPx) > 1f) {
            val frac = (abs(offsetPx) / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val targetBg =
              if (offsetPx > 0f) targetRightContainer else targetLeftContainer
            val color = lerp(neutralBgColor, targetBg, (0.24f + 0.76f * frac).coerceIn(0f, 1f))
            drawRect(color = color)
          }
        },
    ) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp)
          .graphicsLayer {
            val offsetPx = offsetXAnim.value
            val frac = (offsetPx / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
            alpha = if (offsetPx > 1f) (frac / 0.28f).coerceIn(0f, 1f) else 0f
            translationX = if (reduceMotion) 0f else -10.dp.toPx() * (1f - frac)
          }
          .testTag("task_swipe_complete_bg_${task.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
      ) {
        ExpressiveShapeMedallion(
          shape = if (task.isCompleted) ExpressiveShapes.Gem else ExpressiveShapes.Sunny,
          containerColor = targetRightAccent.copy(alpha = if (isStartThresholdReached) 0.26f else 0.14f),
          contentColor = targetRightAccent,
          icon = if (task.isCompleted) Icons.Rounded.Restore else Icons.Rounded.CheckCircle,
          contentDescription = if (task.isCompleted) "Mở lại" else "Hoàn thành",
          size = 40.dp,
          iconSize = 21.dp,
          modifier =
            Modifier.graphicsLayer {
              val offsetPx = offsetXAnim.value
              val frac = (offsetPx / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
              val dragScale = if (reduceMotion) 1f else (0.76f + 0.24f * frac)
              val s = dragScale * startIconBoostState.value
              scaleX = s
              scaleY = s
              rotationZ =
                if (reduceMotion || isStartThresholdReached) 0f
                else -12f * (1f - frac)
            },
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = if (task.isCompleted) "Mở lại việc" else "Hoàn thành",
          style =
            MaterialTheme.typography.titleSmall.copy(
              fontWeight = if (isStartThresholdReached) FontWeight.Bold else FontWeight.SemiBold,
            ),
          color = targetRightContent,
        )
      }

      if (canSwipeLeft) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .graphicsLayer {
              val offsetPx = offsetXAnim.value
              val frac = ((-offsetPx) / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
              alpha = if (offsetPx < -1f) (frac / 0.28f).coerceIn(0f, 1f) else 0f
              translationX = if (reduceMotion) 0f else 10.dp.toPx() * (1f - frac)
            }
            .testTag("task_swipe_left_bg_${task.id}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.End,
        ) {
          Text(
            text = "Dời ngày mai",
            style =
              MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (isEndThresholdReached) FontWeight.Bold else FontWeight.SemiBold,
              ),
            color = targetLeftContent,
          )
          Spacer(modifier = Modifier.width(12.dp))
          ExpressiveShapeMedallion(
            shape = ExpressiveShapes.Gem,
            containerColor = targetLeftAccent.copy(alpha = if (isEndThresholdReached) 0.26f else 0.14f),
            contentColor = targetLeftAccent,
            icon = Icons.Rounded.EventRepeat,
            contentDescription = "Dời sang ngày mai",
            size = 40.dp,
            iconSize = 20.dp,
            modifier =
              Modifier.graphicsLayer {
                val offsetPx = offsetXAnim.value
                val frac = ((-offsetPx) / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val dragScale = if (reduceMotion) 1f else (0.76f + 0.24f * frac)
                val s = dragScale * endIconBoostState.value
                scaleX = s
                scaleY = s
                rotationZ =
                  if (reduceMotion || isEndThresholdReached) 0f
                  else 12f * (1f - frac)
              },
          )
        }
      }
    }

    Surface(
      onClick = onEdit,
      modifier = Modifier
        .fillMaxWidth()
        .graphicsLayer {
          val dx = offsetXAnim.value
          translationX = dx
          val baseScale = cardScaleState.value * cardCompletionScale.value
          if (reduceMotion) {
            scaleX = baseScale
            scaleY = baseScale
          } else {
            val signedFrac = (dx / thresholdPx.coerceAtLeast(1f)).coerceIn(-1.4f, 1.4f)
            val dragLift = 1f - 0.012f * abs(signedFrac).coerceAtMost(1f)
            val s = baseScale * dragLift
            scaleX = s
            scaleY = s
            rotationZ = signedFrac * 1.15f
          }
        }
        .testTag("task_card_${task.id}"),
      shape = PulseExpressiveShapeTokens.CardSection,
      color = cardContainer,
      border =
        if (task.isCompleted) {
          BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f))
        } else {
          null
        },
    ) {
      var menuExpanded by remember(task.id) { mutableStateOf(false) }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(
            horizontal = if (isCompact) 8.dp else 10.dp,
            vertical = if (isCompact) 8.dp else 11.dp,
          ),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val completeInteraction = rememberPulseInteractionSource()
        Box(
          modifier = Modifier
            .size(48.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .drawBehind {
              if (completeBurst.value > 0.01f) {
                val burstRadius = (15.dp + 11.dp * (1f - completeBurst.value)).toPx()
                drawCircle(
                  color = semantic.peak.copy(alpha = completeBurst.value * 0.45f),
                  radius = burstRadius,
                  style = Stroke(width = (2.5.dp * completeBurst.value).toPx()),
                )
              }
            }
            .clickable(
              interactionSource = completeInteraction,
              indication = ripple(bounded = false, radius = 24.dp),
              role = Role.Checkbox,
              onClick = {
                haptics.performHapticFeedback(
                  if (task.isCompleted) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                )
                onToggleComplete()
              },
            )
            .semantics {
              toggleableState = if (task.isCompleted) ToggleableState.On else ToggleableState.Off
            }
            .testTag("task_complete_toggle_${task.id}"),
          contentAlignment = Alignment.Center,
        ) {
          AnimatedContent(
            targetState = task.isCompleted,
            transitionSpec = {
              if (reduceMotion) {
                fadeIn(snap()) togetherWith fadeOut(snap())
              } else {
                (scaleIn(
                  initialScale = 0.68f,
                  animationSpec = PulseExpressiveAnimations.shapeMorphSpring(reduceMotion = false),
                ) + fadeIn(PulseMotion.crispSpatial()))
                  .togetherWith(
                    scaleOut(targetScale = 0.72f) + fadeOut(PulseMotion.crispSpatial())
                  )
              }
            },
            label = "task_check_icon",
          ) { completed ->
            Surface(
              modifier = Modifier.size(if (isCompact) 38.dp else 42.dp),
              shape = if (completed) CircleShape else ExpressiveOrganicShape.SoftScallopShape,
              color =
                if (completed) MaterialTheme.colorScheme.surfaceContainerHighest
                else loadStyle.containerColor,
              contentColor =
                if (completed) semantic.peak.copy(alpha = 0.78f)
                else loadStyle.contentColor,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (completed) Icons.Rounded.CheckCircle else loadStyle.icon,
                  contentDescription =
                    if (completed) "Đánh dấu chưa hoàn thành"
                    else "Đánh dấu hoàn thành • ${loadStyle.label}",
                  modifier = Modifier.size(if (isCompact) 19.dp else 21.dp),
                )
              }
            }
          }
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .padding(horizontal = if (isCompact) 6.dp else 8.dp),
          verticalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 3.dp),
        ) {
          Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            color = titleColor,
            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )

          val baseMeta = "${loadStyle.label} • ${task.durationMinutes} phút"
          val fitAccentColor = MaterialTheme.colorScheme.primary
          val subtitleAnnotated =
            if (isFitNow && !task.isCompleted) {
              buildAnnotatedString {
                append(baseMeta)
                withStyle(
                  SpanStyle(
                    color = fitAccentColor,
                    fontWeight = FontWeight.SemiBold,
                  ),
                ) {
                  append(" • Hợp lúc này")
                }
              }
            } else {
              AnnotatedString(baseMeta)
            }
          Text(
            text = subtitleAnnotated,
            style = PulseTabularTypography.metricCaption,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (!task.isCompleted && onStartFocus != null) {
            val focusInteraction = rememberPulseInteractionSource()
            Box(
              modifier = Modifier
                .size(48.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .pulsePrimaryAction(focusInteraction)
                .clickable(
                  interactionSource = focusInteraction,
                  indication = ripple(bounded = false, radius = 24.dp),
                  role = Role.Button,
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onStartFocus()
                  },
                )
                .testTag("task_focus_button_${task.id}"),
              contentAlignment = Alignment.Center,
            ) {
              Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Bắt đầu phiên tập trung",
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }

          Box {
            val menuInteraction = rememberPulseInteractionSource()
            IconButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                menuExpanded = true
              },
              interactionSource = menuInteraction,
              modifier = Modifier
                .pulseSubtleSecondaryAction(menuInteraction)
                .minimumInteractiveComponentSize()
                .testTag("task_more_menu_button_${task.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Tùy chọn nhiệm vụ",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            DropdownMenu(
              expanded = menuExpanded,
              onDismissRequest = { menuExpanded = false },
            ) {
              DropdownMenuItem(
                text = { Text("Chỉnh sửa") },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                  )
                },
                onClick = {
                  menuExpanded = false
                  onEdit()
                },
                modifier = Modifier.testTag("task_menu_edit_${task.id}"),
              )
              if (!task.isCompleted && onPostponeTomorrow != null) {
                DropdownMenuItem(
                  text = { Text("Dời sang ngày mai") },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.EventRepeat,
                      contentDescription = null,
                    )
                  },
                  onClick = {
                    menuExpanded = false
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPostponeTomorrow()
                  },
                  modifier = Modifier.testTag("task_menu_postpone_${task.id}"),
                )
              }
              if (onRequestDelete != null) {
                DropdownMenuItem(
                  text = {
                    Text(
                      text = "Xóa",
                      color = MaterialTheme.colorScheme.error,
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Outlined.DeleteOutline,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                    )
                  },
                  onClick = {
                    menuExpanded = false
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRequestDelete()
                  },
                  modifier = Modifier.testTag("task_menu_delete_${task.id}"),
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun applySwipeRubberBand(
  rawX: Float,
  thresholdPx: Float,
  canSwipeLeft: Boolean,
  blockedLimitPx: Float,
): Float {
  if (rawX < 0f && !canSwipeLeft) {
    val absRaw = -rawX
    val limit = blockedLimitPx.coerceAtLeast(1f)
    return -((absRaw * limit) / (absRaw + limit))
  }
  val absRaw = abs(rawX)
  val safeThresh = thresholdPx.coerceAtLeast(1f)
  if (absRaw <= safeThresh) return rawX
  val over = absRaw - safeThresh
  val extraLimit = safeThresh * 0.65f
  val resistedOver = (over * extraLimit) / (over + extraLimit)
  val sign = if (rawX >= 0f) 1f else -1f
  return sign * (safeThresh + resistedOver)
}

private fun invertSwipeRubberBand(
  dampedX: Float,
  thresholdPx: Float,
  canSwipeLeft: Boolean,
  blockedLimitPx: Float,
): Float {
  if (dampedX == 0f) return 0f
  if (dampedX < 0f && !canSwipeLeft) {
    val absDamped = (-dampedX).coerceAtMost(blockedLimitPx * 0.92f)
    return -((absDamped * blockedLimitPx) / (blockedLimitPx - absDamped).coerceAtLeast(1f))
  }
  val absDamped = abs(dampedX)
  val safeThresh = thresholdPx.coerceAtLeast(1f)
  if (absDamped <= safeThresh) return dampedX
  val extraLimit = safeThresh * 0.65f
  val resistedOver = (absDamped - safeThresh).coerceAtMost(extraLimit * 0.92f)
  val rawOver = (resistedOver * extraLimit) / (extraLimit - resistedOver).coerceAtLeast(1f)
  val sign = if (dampedX >= 0f) 1f else -1f
  return sign * (safeThresh + rawOver)
}
