package com.example.pulseflow.presentation.insights

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.pulseflow.data.AccentPalettePreference
import com.example.pulseflow.data.AppearancePreferences
import com.example.pulseflow.data.DisplayDensityPreference
import com.example.pulseflow.data.ThemeModePreference
import com.example.pulseflow.data.reminder.FocusDndController
import com.example.pulseflow.presentation.design.ExpressiveOrganicShape
import com.example.pulseflow.presentation.design.ExpressiveShapeMedallion
import com.example.pulseflow.presentation.design.ExpressiveShapes
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.pulsePrimaryAction
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSemanticColors
import com.example.ui.theme.PulseExpressiveShapeTokens
import com.example.ui.theme.PulseTabularTypography
import com.pulseflow.core.energy.DailyRhythmSummary
import com.pulseflow.core.insights.InsightsSummary
import com.pulseflow.core.model.ConfidenceStage
import com.pulseflow.core.model.RhythmLearningState
import com.pulseflow.core.model.UserPreferences
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
  summary: InsightsSummary?,
  preferences: UserPreferences = UserPreferences(),
  appearance: AppearancePreferences = AppearancePreferences(),
  rhythmSummary: DailyRhythmSummary? = null,
  focusCompletionAlertsEnabled: Boolean = true,
  autoDndDuringFocus: Boolean = false,
  onOpenRhythmSetup: () -> Unit = {},
  onOpenAppearanceSettings: () -> Unit = {},
  onToggleFocusCompletionAlerts: (Boolean) -> Unit = {},
  onToggleAutoDndDuringFocus: (Boolean) -> Unit = {},
  onExportBackup: () -> Unit = {},
  onImportBackup: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val observationDays = summary?.observationDays ?: 0
  val stage = summary?.confidenceStage ?: ConfidenceStage.LEARNING
  val semantic = LocalPulseFlowSemanticColors.current
  val density = LocalPulseFlowDensityMetrics.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val haptics = LocalHapticFeedback.current
  val context = LocalContext.current
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { }

  val stageTitle =
    when (stage) {
      ConfidenceStage.LEARNING -> stringResource(R.string.insights_stage_learning)
      ConfidenceStage.PRELIMINARY -> stringResource(R.string.insights_stage_preliminary)
      ConfidenceStage.PERSONALIZED -> stringResource(R.string.insights_stage_personalized)
    }
  val (stageDetail, stageIcon, stageShape) =
    remember(stage, observationDays) {
      when (stage) {
        ConfidenceStage.LEARNING ->
          Triple(
            "Cần tối thiểu 5 ngày quan sát (hiện có $observationDays/5 ngày)",
            Icons.Rounded.Psychology,
            ExpressiveOrganicShape.SoftScallopShape,
          )
        ConfidenceStage.PRELIMINARY ->
          Triple(
            "Đã có $observationDays ngày quan sát • Tiếp tục tới 14 ngày để cá nhân hóa sâu",
            Icons.Rounded.AutoGraph,
            ExpressiveOrganicShape.SoftDiamondShape,
          )
        ConfidenceStage.PERSONALIZED ->
          Triple(
            "Đủ dữ liệu tin cậy với $observationDays ngày quan sát thực tế",
            Icons.Rounded.Verified,
            ExpressiveOrganicShape.SoftScallopShape,
          )
      }
    }

  val appearanceSummaryText =
    remember(appearance) {
      val modeText =
        when (appearance.themeMode) {
          ThemeModePreference.SYSTEM -> "Theo hệ thống"
          ThemeModePreference.LIGHT -> "Sáng"
          ThemeModePreference.DARK -> "Tối"
        }
      val paletteText =
        when (appearance.accentPalette) {
          AccentPalettePreference.EXPRESSIVE_PURPLE -> "Tím gốc Expressive"
          AccentPalettePreference.DYNAMIC -> "Màu động"
          AccentPalettePreference.CALM_TEAL -> "Xanh dịu"
          AccentPalettePreference.WARM_AMBER -> "Hổ phách"
        }
      val densityText =
        when (appearance.displayDensity) {
          DisplayDensityPreference.COMFORTABLE -> "Thoáng"
          DisplayDensityPreference.COMPACT -> "Gọn"
        }
      buildList {
        add(modeText)
        add(paletteText)
        add(densityText)
        if (appearance.reduceMotion) add("Giảm chuyển động")
      }.joinToString(separator = " • ")
    }

  val animatedStageProgress by
    animateFloatAsState(
      targetValue = (observationDays.toFloat() / 14f).coerceIn(0f, 1f),
      animationSpec = PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion),
      label = "insightsStageProgress",
    )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = density.screenHorizontalPadding, vertical = density.screenVerticalPadding),
    verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item(key = "insights_header", contentType = "insights_header") {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = stringResource(R.string.insights_header),
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.insights_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item(key = "insights_stage", contentType = "insights_stage") {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp),
        shape = PulseExpressiveShapeTokens.CardHero,
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Column(
          modifier = Modifier.padding(density.cardPadding),
          verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            ExpressiveShapeMedallion(
              shape = stageShape,
              containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
              contentColor = MaterialTheme.colorScheme.primary,
              icon = stageIcon,
              contentDescription = stageTitle,
              size = if (density.isCompact) 44.dp else 50.dp,
              iconSize = 24.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stageTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = stageDetail,
                style = PulseTabularTypography.metricCaption,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.86f),
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
              Text(
                text = "$observationDays/14",
                style = PulseTabularTypography.metricPill,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
          LinearProgressIndicator(
            progress = { animatedStageProgress },
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
              .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
          )
          Text(
            text = "Dưới 5 ngày: học nhịp • 5–13 ngày: xu hướng bước đầu • Từ 14 ngày: đề xuất cá nhân hóa.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.84f),
          )
        }
      }
    }

    item(key = "insights_rhythm", contentType = "insights_card") {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp),
        shape = PulseExpressiveShapeTokens.CardSection,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Column(
          modifier = Modifier.padding(density.cardPadding),
          verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
        ) {
          Text(
            text = "Nhịp sinh học & Học thích ứng",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          val learningLabel =
            when (rhythmSummary?.learningState ?: RhythmLearningState.INITIAL_ESTIMATE) {
              RhythmLearningState.INITIAL_ESTIMATE ->
                "Đang dùng ước tính ban đầu từ khung giờ thức/ngủ"
              RhythmLearningState.ADAPTING ->
                "Đang tinh chỉnh đường cong (${preferences.checkInSampleCount} check-in, ${preferences.focusSampleCount} phiên tập trung)"
              RhythmLearningState.PERSONALIZED ->
                "Đã cá nhân hóa trên ${rhythmSummary?.adaptedSlotCount ?: 0} khung giờ từ ${preferences.totalObservedSamples} quan sát"
            }
          Text(
            text = learningLabel,
            style = PulseTabularTypography.metricCaption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          val rhythmBtnInteraction = rememberPulseInteractionSource()
          FilledTonalButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onOpenRhythmSetup()
            },
            shape = CircleShape,
            interactionSource = rhythmBtnInteraction,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .pulsePrimaryAction(rhythmBtnInteraction)
              .minimumInteractiveComponentSize()
              .testTag("insights_open_rhythm_setup"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Chỉnh nhịp sinh học của bạn")
          }
        }
      }
    }

    if (summary != null && summary.totalFocusSessions > 0) {
      item(key = "insights_focus_stats", contentType = "insights_card") {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
          shape = PulseExpressiveShapeTokens.CardSection,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          Column(
            modifier = Modifier.padding(density.cardPadding),
            verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Lịch sử phiên tập trung đã lưu",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = "${summary.totalFocusSessions} phiên • ${summary.totalFocusMinutes} phút tập trung thực tế",
              style = PulseTabularTypography.metricBody,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(density.chipGap),
              verticalArrangement = Arrangement.spacedBy(density.chipGap),
            ) {
              InsightsOutcomePill(
                label = "Đã xong: ${summary.completedSessionCount}",
                shape = ExpressiveShapes.Sunny,
                dotColor = semantic.peak,
                containerColor = semantic.peakContainer,
                contentColor = semantic.onPeakContainer,
              )
              InsightsOutcomePill(
                label = "Một phần: ${summary.partialSessionCount}",
                shape = ExpressiveShapes.Gem,
                dotColor = semantic.stable,
                containerColor = semantic.stableContainer,
                contentColor = semantic.onStableContainer,
              )
              InsightsOutcomePill(
                label = "Quá sức: ${summary.overloadedSessionCount}",
                shape = ExpressiveShapes.Cookie4,
                dotColor = semantic.low,
                containerColor = semantic.lowContainer,
                contentColor = semantic.onLowContainer,
              )
            }
          }
        }
      }
    }

    val deepRate = summary?.deepCompletionRate
    if (stage != ConfidenceStage.LEARNING && deepRate != null) {
      item(key = "insights_observed_metrics", contentType = "insights_card") {
        val percent = (deepRate * 100f).roundToInt()
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
          shape = PulseExpressiveShapeTokens.CardSection,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          Column(
            modifier = Modifier.padding(density.cardPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Dữ liệu đã quan sát",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Tỷ lệ hoàn thành việc Tư duy sâu: $percent%",
              style = PulseTabularTypography.metricHeadline,
              color = MaterialTheme.colorScheme.onSurface,
            )
            val fitRate = summary.energyFitRate
            if (fitRate != null) {
              val fitPercent = (fitRate * 100f).roundToInt()
              Text(
                text = "Độ khớp năng lượng khi bắt đầu phiên: $fitPercent%",
                style = PulseTabularTypography.metricBody,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = "Tính trực tiếp từ lịch sử hoàn thành và phiên tập trung lưu trên thiết bị trong $observationDays ngày.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item(key = "insights_appearance", contentType = "insights_card") {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp),
        shape = PulseExpressiveShapeTokens.CardSection,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Column(
          modifier = Modifier.padding(density.cardPadding),
          verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
        ) {
          Text(
            text = "Giao diện & Hiển thị",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = appearanceSummaryText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          val appearanceBtnInteraction = rememberPulseInteractionSource()
          FilledTonalButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onOpenAppearanceSettings()
            },
            shape = CircleShape,
            interactionSource = appearanceBtnInteraction,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .pulsePrimaryAction(appearanceBtnInteraction)
              .minimumInteractiveComponentSize()
              .testTag("insights_open_appearance_settings"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Palette,
              contentDescription = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Cài đặt giao diện")
          }
        }
      }
    }

    item(key = "insights_focus_alerts", contentType = "insights_switch_card") {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp),
        shape = PulseExpressiveShapeTokens.CardSection,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(density.cardPadding),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "Thông báo & rung hết giờ",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Báo cục bộ và rung nhẹ khi đếm ngược về 0 (tự tắt rung khi máy im lặng).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = focusCompletionAlertsEnabled,
            onCheckedChange = { enabled ->
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onToggleFocusCompletionAlerts(enabled)
              if (enabled &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
              ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            thumbContent = {
              Icon(
                imageVector = if (focusCompletionAlertsEnabled) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize),
              )
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("focus_completion_alerts_switch"),
          )
        }
      }
    }

    item(key = "insights_focus_dnd", contentType = "insights_switch_card") {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp),
        shape = PulseExpressiveShapeTokens.CardSection,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(density.cardPadding),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Timer,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = stringResource(R.string.dnd_focus_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.dnd_focus_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = autoDndDuringFocus,
              onCheckedChange = { enabled ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (enabled && !FocusDndController.hasDndPolicyAccess(context)) {
                  FocusDndController.openDndPolicySettings(context)
                }
                onToggleAutoDndDuringFocus(enabled)
              },
              thumbContent = {
                Icon(
                  imageVector = if (autoDndDuringFocus) Icons.Rounded.Check else Icons.Rounded.Close,
                  contentDescription = null,
                  modifier = Modifier.size(SwitchDefaults.IconSize),
                )
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("auto_dnd_during_focus_switch"),
            )
          }

          if (autoDndDuringFocus && !FocusDndController.hasDndPolicyAccess(context)) {
            val dndPermInteraction = rememberPulseInteractionSource()
            OutlinedButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                FocusDndController.openDndPolicySettings(context)
              },
              shape = CircleShape,
              interactionSource = dndPermInteraction,
              modifier = Modifier
                .fillMaxWidth()
                .pulseSubtleSecondaryAction(dndPermInteraction, shape = CircleShape)
                .minimumInteractiveComponentSize()
                .testTag("request_dnd_policy_permission_button"),
            ) {
              Text(stringResource(R.string.dnd_permission_action))
            }
          }
        }
      }
    }

    item(key = "insights_backup", contentType = "insights_card") {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp),
        shape = PulseExpressiveShapeTokens.CardSection,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Column(
          modifier = Modifier.padding(density.cardPadding),
          verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
        ) {
          Text(
            text = "Sao lưu & Khôi phục dữ liệu",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Xuất hoặc nhập dữ liệu công việc, phiên tập trung và nhịp cá nhân dưới dạng tệp JSON.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(density.chipGap),
            verticalArrangement = Arrangement.spacedBy(density.chipGap),
          ) {
            val exportInteraction = rememberPulseInteractionSource()
            FilledTonalButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onExportBackup()
              },
              shape = CircleShape,
              interactionSource = exportInteraction,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .pulsePrimaryAction(exportInteraction)
                .minimumInteractiveComponentSize()
                .testTag("insights_export_backup_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.FileUpload,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Xuất JSON")
            }
            val importInteraction = rememberPulseInteractionSource()
            OutlinedButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onImportBackup()
              },
              shape = CircleShape,
              interactionSource = importInteraction,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .pulseSubtleSecondaryAction(importInteraction, shape = CircleShape)
                .minimumInteractiveComponentSize()
                .testTag("insights_import_backup_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.FileDownload,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Nhập JSON")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InsightsOutcomePill(
  label: String,
  shape: Shape,
  dotColor: Color,
  containerColor: Color,
  contentColor: Color,
) {
  Surface(
    shape = CircleShape,
    color = containerColor,
    contentColor = contentColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(shape)
          .background(dotColor),
      )
      Text(
        text = label,
        style = PulseTabularTypography.metricChip,
      )
    }
  }
}
