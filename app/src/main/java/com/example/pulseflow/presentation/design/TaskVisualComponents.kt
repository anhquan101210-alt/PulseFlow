package com.example.pulseflow.presentation.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlinx.coroutines.launch
import com.example.pulseflow.data.DisplayDensityPreference
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowDisplayDensity
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSemanticColors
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
        if (task.isCompleted) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.52f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "taskCardBg",
    )
  val titleColor by
    animateColorAsState(
      targetValue =
        if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
        else MaterialTheme.colorScheme.onSurface,
      animationSpec = PulseMotion.smoothColorTween(160, reduceMotion = reduceMotion),
      label = "taskTitleColor",
    )
  val cardScaleState =
    animateFloatAsState(
      targetValue = if (task.isCompleted && !reduceMotion) 0.99f else 1f,
      animationSpec = PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion),
      label = "taskCardScale",
    )

  val density = LocalDensity.current
  val coroutineScope = rememberCoroutineScope()
  val offsetX = remember(task.id) { Animatable(0f) }
  val swipeThreshold = with(density) { 96.dp.toPx() }
  val maxSwipeDistance = swipeThreshold * 1.45f

  val latestOnSwipeComplete by rememberUpdatedState(onSwipeComplete ?: onToggleComplete)
  val latestLeftAction by rememberUpdatedState(onSwipeLeftAction ?: onRequestDelete)
  val latestReduceMotion by rememberUpdatedState(reduceMotion)
  val canSwipeLeft = (onSwipeLeftAction ?: onRequestDelete) != null

  val currentOffsetX = offsetX.value
  val dragProgress = (abs(currentOffsetX) / swipeThreshold).coerceIn(0f, 1f)
  val thresholdReached = abs(currentOffsetX) >= swipeThreshold

  val medallionScale by
    animateFloatAsState(
      targetValue =
        if (reduceMotion) 1f
        else if (thresholdReached) 1.14f
        else 0.78f + 0.22f * dragProgress,
      animationSpec = PulseMotion.expressiveSpatialSpring(reduceMotion = reduceMotion),
      label = "swipeMedallionScale",
    )
  val medallionRotation by
    animateFloatAsState(
      targetValue =
        if (reduceMotion) 0f
        else if (thresholdReached) 0f
        else if (currentOffsetX >= 0f) -14f
        else 14f,
      animationSpec = PulseMotion.expressiveSpatialSpring(reduceMotion = reduceMotion),
      label = "swipeMedallionRotation",
    )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.large)
      .testTag("task_card_container_${task.id}"),
  ) {
    if (currentOffsetX > 2f) {
      val targetRightContainer =
        if (task.isCompleted) MaterialTheme.colorScheme.secondaryContainer
        else semantic.peakContainer
      val targetRightContent =
        if (task.isCompleted) MaterialTheme.colorScheme.onSecondaryContainer
        else semantic.onPeakContainer
      val targetRightAccent =
        if (task.isCompleted) MaterialTheme.colorScheme.primary
        else semantic.peak
      val bgColor =
        lerp(
          MaterialTheme.colorScheme.surfaceContainerHigh,
          targetRightContainer,
          (0.32f + 0.68f * dragProgress).coerceIn(0f, 1f),
        )

      Surface(
        modifier = Modifier
          .matchParentSize()
          .testTag("task_swipe_complete_bg_${task.id}"),
        shape = MaterialTheme.shapes.large,
        color = bgColor,
        contentColor = targetRightContent,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Start,
        ) {
          ExpressiveShapeMedallion(
            shape = if (task.isCompleted) ExpressiveShapes.Gem else ExpressiveShapes.Sunny,
            containerColor = targetRightAccent.copy(alpha = if (thresholdReached) 0.24f else 0.14f),
            contentColor = targetRightAccent,
            icon = if (task.isCompleted) Icons.Rounded.Restore else Icons.Rounded.CheckCircle,
            contentDescription = if (task.isCompleted) "Mở lại" else "Hoàn thành",
            size = 40.dp,
            iconSize = 21.dp,
            modifier =
              Modifier.graphicsLayer {
                scaleX = medallionScale
                scaleY = medallionScale
                rotationZ = medallionRotation
              },
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = if (task.isCompleted) "Mở lại việc" else "Hoàn thành",
            style =
              MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (thresholdReached) FontWeight.Bold else FontWeight.SemiBold,
              ),
            color = targetRightContent,
          )
        }
      }
    } else if (currentOffsetX < -2f && canSwipeLeft) {
      val bgColor =
        lerp(
          MaterialTheme.colorScheme.surfaceContainerHigh,
          semantic.priorityUrgentContainer,
          (0.32f + 0.68f * dragProgress).coerceIn(0f, 1f),
        )

      Surface(
        modifier = Modifier
          .matchParentSize()
          .testTag("task_swipe_left_bg_${task.id}"),
        shape = MaterialTheme.shapes.large,
        color = bgColor,
        contentColor = semantic.onPriorityUrgentContainer,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.End,
        ) {
          Text(
            text = "Hoãn / Xóa",
            style =
              MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (thresholdReached) FontWeight.Bold else FontWeight.SemiBold,
              ),
            color = semantic.onPriorityUrgentContainer,
          )
          Spacer(modifier = Modifier.width(12.dp))
          ExpressiveShapeMedallion(
            shape = ExpressiveShapes.Cookie4,
            containerColor = semantic.priorityUrgent.copy(alpha = if (thresholdReached) 0.24f else 0.14f),
            contentColor = semantic.priorityUrgent,
            icon = Icons.Outlined.DeleteOutline,
            contentDescription = "Hoãn hoặc xóa việc",
            size = 40.dp,
            iconSize = 20.dp,
            modifier =
              Modifier.graphicsLayer {
                scaleX = medallionScale
                scaleY = medallionScale
                rotationZ = medallionRotation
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
          translationX = offsetX.value
          val s = cardScaleState.value
          scaleX = s
          scaleY = s
        }
        .pointerInput(task.id, canSwipeLeft) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val touchSlop = viewConfiguration.touchSlop
            val swipeSlop = touchSlop * 0.6f
            var activePointerId = down.id
            var totalDx = 0f
            var totalDy = 0f
            var isHorizontalSwipe = false
            var hasCrossedThreshold = false
            var prevPos = down.position

            while (true) {
              val event = awaitPointerEvent()
              val change =
                event.changes.firstOrNull { it.id == activePointerId }
                  ?: event.changes.firstOrNull()
                  ?: break
              activePointerId = change.id

              if (!change.pressed) {
                if (isHorizontalSwipe) {
                  change.consume()
                  val finalOffset = offsetX.value
                  val settleSpec =
                    if (latestReduceMotion) snap<Float>()
                    else PulseMotion.settleSpatialSpring<Float>(reduceMotion = false)
                  when {
                    finalOffset >= swipeThreshold -> {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      latestOnSwipeComplete()
                    }
                    finalOffset <= -swipeThreshold && canSwipeLeft -> {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      latestLeftAction?.invoke()
                    }
                  }
                  coroutineScope.launch {
                    offsetX.animateTo(0f, animationSpec = settleSpec)
                  }
                }
                break
              }

              val delta = change.position - prevPos
              prevPos = change.position
              totalDx += delta.x
              totalDy += delta.y

              if (!isHorizontalSwipe) {
                val absDx = abs(totalDx)
                val absDy = abs(totalDy)
                if (absDy > touchSlop && absDy > absDx) {
                  break
                }
                if (absDx > swipeSlop && absDx >= absDy) {
                  if (totalDx < 0f && !canSwipeLeft) {
                    break
                  }
                  isHorizontalSwipe = true
                  change.consume()
                  val clampedMin = if (canSwipeLeft) -maxSwipeDistance else 0f
                  val initialTarget = totalDx.coerceIn(clampedMin, maxSwipeDistance)
                  coroutineScope.launch { offsetX.snapTo(initialTarget) }
                }
              } else {
                change.consume()
                val clampedMin = if (canSwipeLeft) -maxSwipeDistance else 0f
                val resistanceFactor =
                  if (abs(offsetX.value) > swipeThreshold) 0.45f else 1f
                val nextTarget =
                  (offsetX.value + delta.x * resistanceFactor).coerceIn(clampedMin, maxSwipeDistance)
                val nowCrossed = abs(nextTarget) >= swipeThreshold
                if (nowCrossed && !hasCrossedThreshold) {
                  hasCrossedThreshold = true
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (!nowCrossed && hasCrossedThreshold) {
                  hasCrossedThreshold = false
                }
                coroutineScope.launch { offsetX.snapTo(nextTarget) }
              }
            }

            if (isHorizontalSwipe && offsetX.value != 0f && !offsetX.isRunning) {
              val settleSpec =
                if (latestReduceMotion) snap<Float>()
                else PulseMotion.settleSpatialSpring<Float>(reduceMotion = false)
              coroutineScope.launch {
                offsetX.animateTo(0f, animationSpec = settleSpec)
              }
            }
          }
        }
        .testTag("task_card_${task.id}"),
      shape = MaterialTheme.shapes.large,
      color = cardContainer,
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
            .clickable(
              interactionSource = completeInteraction,
              indication = ripple(bounded = false, radius = 24.dp),
              role = Role.Checkbox,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                  initialScale = 0.84f,
                  animationSpec = PulseMotion.crispEffectSpring(),
                ) + fadeIn(PulseMotion.smoothColorTween(140)))
                  .togetherWith(
                    scaleOut(targetScale = 0.84f) + fadeOut(PulseMotion.smoothColorTween(120))
                  )
              }
            },
            label = "task_check_icon",
          ) { completed ->
            Surface(
              modifier = Modifier.size(if (isCompact) 36.dp else 40.dp),
              shape = if (completed) CircleShape else RoundedCornerShape(13.dp),
              color = if (completed) semantic.peakContainer else loadStyle.containerColor,
              contentColor = if (completed) semantic.peak else loadStyle.contentColor,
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
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
