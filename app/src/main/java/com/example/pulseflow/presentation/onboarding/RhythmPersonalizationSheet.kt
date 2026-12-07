package com.example.pulseflow.presentation.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.formatMinutesTime
import com.example.pulseflow.presentation.design.liquidGlassRim
import com.example.pulseflow.presentation.design.liquidGlassTopEdge
import com.example.pulseflow.presentation.design.pulsePrimaryAction
import com.example.pulseflow.presentation.design.pulseSelectionButton
import com.example.pulseflow.presentation.design.pulseSubtleSecondaryAction
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.LocalPulseFlowSurfaceTokens
import com.pulseflow.core.model.BiologicalSex
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.UserPreferences
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RhythmPersonalizationSheet(
  initialPreferences: UserPreferences,
  canDismiss: Boolean,
  onSaveProfile: (
    wakeMinutes: Int,
    sleepMinutes: Int,
    includePostLunchLow: Boolean,
    lowStartMinutes: Int,
    lowDurationMinutes: Int,
    chronotype: Chronotype,
    ageYears: Int?,
    biologicalSex: BiologicalSex,
  ) -> Unit,
  onSkipDefaults: () -> Unit,
  onResetLearned: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val haptics = LocalHapticFeedback.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val density = LocalPulseFlowDensityMetrics.current
  val surfaceTokens = LocalPulseFlowSurfaceTokens.current
  val coroutineScope = rememberCoroutineScope()
  val outerDensity = LocalDensity.current
  val outerImeBottom = WindowInsets.ime.getBottom(outerDensity)
  var sheetImeBottom by remember { mutableIntStateOf(0) }
  val isImeVisible = sheetImeBottom > 0 || outerImeBottom > 0

  fun smoothDismiss() {
    if (reduceMotion) {
      onDismiss()
    } else {
      coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
        if (!sheetState.isVisible) onDismiss()
      }
    }
  }

  var wakeMinutes by remember {
    mutableIntStateOf(initialPreferences.wakeMinutesFromMidnight)
  }
  var sleepMinutes by remember {
    mutableIntStateOf(initialPreferences.sleepMinutesFromMidnight)
  }
  var includeLowWindow by remember {
    mutableStateOf(initialPreferences.lowEnergyStartMinutes != null)
  }
  var lowStartMinutes by remember {
    mutableIntStateOf(
      initialPreferences.lowEnergyStartMinutes ?: UserPreferences.DEFAULT_LOW_START_MINUTES
    )
  }
  var lowDurationMinutes by remember {
    mutableIntStateOf(
      initialPreferences.lowEnergyDurationMinutes.takeIf { it > 0 }
        ?: UserPreferences.DEFAULT_LOW_DURATION_MINUTES
    )
  }
  var chronotype by remember {
    mutableStateOf(initialPreferences.chronotype)
  }
  var ageInput by remember {
    mutableStateOf(initialPreferences.ageYears?.toString() ?: "")
  }
  var biologicalSex by remember {
    mutableStateOf(initialPreferences.biologicalSex)
  }

  val parsedAge = ageInput.trim().toIntOrNull()
  val isAgeValid =
    ageInput.isBlank() ||
      (parsedAge != null && parsedAge in UserPreferences.MIN_AGE_YEARS..UserPreferences.MAX_AGE_YEARS)
  val awakeSpanMinutes =
    (sleepMinutes - wakeMinutes + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
  val isScheduleValid = awakeSpanMinutes >= 4 * 60

  ModalBottomSheet(
    onDismissRequest = {
      if (canDismiss) onDismiss()
    },
    sheetState = sheetState,
    properties = ModalBottomSheetProperties(shouldDismissOnBackPress = canDismiss && !isImeVisible),
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    containerColor = surfaceTokens.sheetContainerColor,
  ) {
    val sheetDensity = LocalDensity.current
    val sheetFocusManager = LocalFocusManager.current
    val sheetKeyboardController = LocalSoftwareKeyboardController.current
    val currentImeBottom = WindowInsets.ime.getBottom(sheetDensity)
    LaunchedEffect(currentImeBottom) {
      sheetImeBottom = currentImeBottom
    }
    val isSheetImeVisible = currentImeBottom > 0 || outerImeBottom > 0

    BackHandler(enabled = isSheetImeVisible) {
      sheetFocusManager.clearFocus(force = true)
      sheetKeyboardController?.hide()
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .liquidGlassTopEdge(
          surfaceTokens = surfaceTokens,
          reduceMotion = reduceMotion,
          rimColor = surfaceTokens.sheetRimTopColor,
        )
        .imePadding()
        .verticalScroll(rememberScrollState())
        .animateContentSize(PulseMotion.settleSpatialSpring(reduceMotion = reduceMotion))
        .padding(horizontal = if (density.isCompact) 20.dp else 24.dp)
        .padding(bottom = if (density.isCompact) 20.dp else 28.dp)
        .testTag("rhythm_personalization_sheet"),
      verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
    ) {
      Text(
        text = "Nhịp sinh học của bạn",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Mọi thông tin đều tùy chọn, lưu 100% cục bộ trên thiết bị và sẽ tự tinh chỉnh dần theo check-in & Focus Session thực tế của bạn.",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }

      // 1. Nhịp thức / ngủ (hỗ trợ ngủ qua nửa đêm)
      Text(
        text = "Nhịp thức & ngủ",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      TimeStepperRow(
        label = "Giờ thức dậy thường lệ",
        subtitle = null,
        icon = Icons.Rounded.WbSunny,
        minutes = wakeMinutes,
        minusTag = "wake_minus_button",
        plusTag = "wake_plus_button",
        onDecrease = {
          wakeMinutes = (wakeMinutes - 30).coerceAtLeast(4 * 60)
        },
        onIncrease = {
          wakeMinutes = (wakeMinutes + 30).coerceAtMost(14 * 60)
        },
      )

      val sleepsOvernight = sleepMinutes < wakeMinutes
      val sleepSubtitle =
        when {
          !isScheduleValid -> "Giờ ngủ cần cách giờ thức dậy tối thiểu 4 giờ"
          sleepsOvernight -> "Ngủ qua nửa đêm (hôm sau)"
          else -> null
        }
      TimeStepperRow(
        label = "Giờ đi ngủ thường lệ",
        subtitle = sleepSubtitle,
        isWarningSubtitle = !isScheduleValid,
        icon = Icons.Rounded.Bedtime,
        minutes = sleepMinutes,
        minusTag = "sleep_minus_button",
        plusTag = "sleep_plus_button",
        onDecrease = {
          sleepMinutes = shiftCircularHalfHour(sleepMinutes, deltaMinutes = -30)
        },
        onIncrease = {
          sleepMinutes = shiftCircularHalfHour(sleepMinutes, deltaMinutes = 30)
        },
      )

      // 2. Khung buồn ngủ sau bữa trưa
      Surface(
        shape = MaterialTheme.shapes.large,
        color =
          if (surfaceTokens.isLiquidGlass) surfaceTokens.elevatedCardColor
          else MaterialTheme.colorScheme.surfaceContainer,
        modifier =
          Modifier.liquidGlassRim(
            shape = MaterialTheme.shapes.large,
            surfaceTokens = surfaceTokens,
            reduceMotion = reduceMotion,
          ),
      ) {
        Column(
          modifier = Modifier.padding(density.cardPadding),
          verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f).padding(end = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Coffee,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Trũng năng lượng sau bữa trưa",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Đánh dấu khung giờ ưu tiên nghỉ ngơi hoặc việc nhẹ",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = includeLowWindow,
              onCheckedChange = { includeLowWindow = it },
              modifier = Modifier.testTag("post_lunch_low_switch"),
            )
          }

          AnimatedVisibility(
            visible = includeLowWindow,
            enter =
              if (reduceMotion) EnterTransition.None
              else fadeIn(PulseMotion.smoothColorTween(160)) + expandVertically(PulseMotion.settleSpatialSpring()),
            exit =
              if (reduceMotion) ExitTransition.None
              else fadeOut(PulseMotion.smoothColorTween(140)) + shrinkVertically(PulseMotion.crispEffectSpring()),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              TimeStepperRow(
                label = "Bắt đầu khoảng lúc",
                subtitle = "Kết thúc dự kiến ${formatMinutesTime((lowStartMinutes + lowDurationMinutes) % UserPreferences.MINUTES_PER_DAY)}",
                icon = Icons.Rounded.Coffee,
                minutes = lowStartMinutes,
                minusTag = "low_start_minus_button",
                plusTag = "low_start_plus_button",
                onDecrease = {
                  lowStartMinutes = (lowStartMinutes - 30).coerceAtLeast(11 * 60)
                },
                onIncrease = {
                  lowStartMinutes = (lowStartMinutes + 30).coerceAtMost(16 * 60)
                },
              )
              Text(
                text = "Độ dài ước tính",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(60, 90, 120).forEach { mins ->
                  val selected = lowDurationMinutes == mins
                  val chipInteraction = rememberPulseInteractionSource()
                  val lowDurSpec =
                    PulseMotion.smoothColorTween<androidx.compose.ui.graphics.Color>(
                      160,
                      reduceMotion = reduceMotion,
                    )
                  val bgColor by
                    animateColorAsState(
                      targetValue =
                        if (selected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                      animationSpec = lowDurSpec,
                      label = "lowDurBg_$mins",
                    )
                  val fgColor by
                    animateColorAsState(
                      targetValue =
                        if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      animationSpec = lowDurSpec,
                      label = "lowDurFg_$mins",
                    )
                  FilterChip(
                    selected = selected,
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      lowDurationMinutes = mins
                    },
                    shape = CircleShape,
                    interactionSource = chipInteraction,
                    label = { Text("$mins phút") },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        containerColor = bgColor,
                        labelColor = fgColor,
                        selectedContainerColor = bgColor,
                        selectedLabelColor = fgColor,
                      ),
                    modifier = Modifier
                      .pulseSelectionButton(chipInteraction, selected = selected)
                      .minimumInteractiveComponentSize()
                      .testTag("low_duration_${mins}_chip"),
                  )
                }
              }
            }
          }
        }
      }

      // 3. Kiểu nhịp sinh học (Chronotype)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Kiểu nhịp sinh học",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        val chronotypeOptions =
          listOf(
            Chronotype.EARLY_BIRD to "Dậy sớm",
            Chronotype.BALANCED to "Cân bằng",
            Chronotype.NIGHT_OWL to "Thức khuya",
          )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          chronotypeOptions.forEachIndexed { index, (option, label) ->
            val selected = chronotype == option
            val segInteraction = rememberPulseInteractionSource()
            val segColorSpec =
              PulseMotion.smoothColorTween<androidx.compose.ui.graphics.Color>(
                160,
                reduceMotion = reduceMotion,
              )
            val activeBg by
              animateColorAsState(
                targetValue = MaterialTheme.colorScheme.secondaryContainer,
                animationSpec = segColorSpec,
                label = "chronoBg_${option.name}",
              )
            val activeFg by
              animateColorAsState(
                targetValue = MaterialTheme.colorScheme.onSecondaryContainer,
                animationSpec = segColorSpec,
                label = "chronoFg_${option.name}",
              )
            SegmentedButton(
              selected = selected,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                chronotype = option
              },
              interactionSource = segInteraction,
              shape = SegmentedButtonDefaults.itemShape(index = index, count = chronotypeOptions.size),
              colors =
                SegmentedButtonDefaults.colors(
                  activeContainerColor = activeBg,
                  activeContentColor = activeFg,
                ),
              modifier = Modifier
                .pulseSelectionButton(segInteraction, selected = selected)
                .minimumInteractiveComponentSize()
                .testTag("chronotype_${option.name.lowercase()}_button"),
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        Text(
          text =
            when (chronotype) {
              Chronotype.EARLY_BIRD -> "Đỉnh tập trung lên sớm hơn vào đầu buổi sáng."
              Chronotype.BALANCED -> "Nhịp ổn định với đỉnh sáng và nhịp phụ buổi chiều."
              Chronotype.NIGHT_OWL -> "Đỉnh tập trung dịch muộn hơn và giữ sức tốt buổi chiều tối."
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // 4. Hồ sơ sinh học (Tùy chọn)
      Surface(
        shape = MaterialTheme.shapes.large,
        color =
          if (surfaceTokens.isLiquidGlass) surfaceTokens.elevatedCardColor
          else MaterialTheme.colorScheme.surfaceContainer,
        modifier =
          Modifier.liquidGlassRim(
            shape = MaterialTheme.shapes.large,
            surfaceTokens = surfaceTokens,
            reduceMotion = reduceMotion,
          ),
      ) {
        Column(
          modifier = Modifier.padding(density.cardPadding),
          verticalArrangement = Arrangement.spacedBy(density.cardInnerSpacing),
        ) {
          Text(
            text = "Hồ sơ sinh học (Không bắt buộc)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )

          OutlinedTextField(
            value = ageInput,
            onValueChange = { raw ->
              val digits = raw.filter { it.isDigit() }.take(3)
              ageInput = digits
            },
            label = { Text("Độ tuổi (tùy chọn)") },
            placeholder = { Text("Bỏ trống nếu không muốn nhập") },
            singleLine = true,
            isError = !isAgeValid,
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
              ),
            keyboardActions =
              KeyboardActions(
                onDone = {
                  sheetFocusManager.clearFocus(force = true)
                  sheetKeyboardController?.hide()
                }
              ),
            trailingIcon = {
              if (ageInput.isNotEmpty()) {
                IconButton(
                  onClick = { ageInput = "" },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Rounded.Clear, contentDescription = "Xóa độ tuổi")
                }
              }
            },
            supportingText = {
              Text(
                text =
                  if (!isAgeValid) {
                    "Nếu nhập, vui lòng chọn độ tuổi từ ${UserPreferences.MIN_AGE_YEARS} đến ${UserPreferences.MAX_AGE_YEARS}."
                  } else {
                    "Chỉ giúp tinh chỉnh nhẹ độ sớm/muộn pha nhịp ngày; bỏ trống vẫn dùng mặc định trung tính."
                  },
              )
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("rhythm_age_input"),
          )

          Text(
            text = "Giới tính (tùy chọn)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val sexOptions =
              listOf(
                BiologicalSex.UNSPECIFIED to "Không chọn",
                BiologicalSex.FEMALE to "Nữ",
                BiologicalSex.MALE to "Nam",
                BiologicalSex.OTHER to "Khác",
              )
            sexOptions.forEach { (option, label) ->
              val selected = biologicalSex == option
              val chipInteraction = rememberPulseInteractionSource()
              val sexColorSpec =
                PulseMotion.smoothColorTween<androidx.compose.ui.graphics.Color>(
                  160,
                  reduceMotion = reduceMotion,
                )
              val bgColor by
                animateColorAsState(
                  targetValue =
                    if (selected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                  animationSpec = sexColorSpec,
                  label = "sexBg_${option.name}",
                )
              val fgColor by
                animateColorAsState(
                  targetValue =
                    if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  animationSpec = sexColorSpec,
                  label = "sexFg_${option.name}",
                )
              FilterChip(
                selected = selected,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  biologicalSex = option
                },
                shape = CircleShape,
                interactionSource = chipInteraction,
                label = { Text(label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = bgColor,
                    labelColor = fgColor,
                    selectedContainerColor = bgColor,
                    selectedLabelColor = fgColor,
                  ),
                modifier = Modifier
                  .pulseSelectionButton(chipInteraction, selected = selected)
                  .minimumInteractiveComponentSize()
                  .testTag("gender_${option.name.lowercase()}_chip"),
              )
            }
          }
          Text(
            text = "Chỉ dùng làm hệ số khởi tạo rất nhẹ nếu bạn chọn, hoàn toàn không áp đặt khuôn mẫu cứng nhắc.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (initialPreferences.totalObservedSamples > 0) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f).padding(end = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Đã học ${initialPreferences.totalObservedSamples} quan sát thực tế",
                style = MaterialTheme.typography.bodySmall,
              )
            }
            val resetInteraction = rememberPulseInteractionSource()
            TextButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onResetLearned()
              },
              interactionSource = resetInteraction,
              modifier = Modifier
                .pulseSubtleSecondaryAction(resetInteraction, shape = MaterialTheme.shapes.small)
                .minimumInteractiveComponentSize()
                .testTag("reset_learned_rhythm_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Đặt lại")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val cancelInteraction = rememberPulseInteractionSource()
        TextButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            sheetFocusManager.clearFocus(force = true)
            sheetKeyboardController?.hide()
            if (canDismiss) smoothDismiss() else onSkipDefaults()
          },
          interactionSource = cancelInteraction,
          modifier = Modifier
            .pulseSubtleSecondaryAction(cancelInteraction, shape = MaterialTheme.shapes.small)
            .minimumInteractiveComponentSize()
            .testTag(if (canDismiss) "rhythm_cancel_button" else "onboarding_skip_button"),
        ) {
          Text(if (canDismiss) "Đóng" else "Dùng mặc định")
        }
        val confirmInteraction = rememberPulseInteractionSource()
        val canSave = isAgeValid && isScheduleValid
        Button(
          enabled = canSave,
          shape = CircleShape,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            sheetFocusManager.clearFocus(force = true)
            sheetKeyboardController?.hide()
            onSaveProfile(
              wakeMinutes,
              sleepMinutes,
              includeLowWindow,
              lowStartMinutes,
              lowDurationMinutes,
              chronotype,
              if (ageInput.isBlank()) null else parsedAge,
              biologicalSex,
            )
          },
          interactionSource = confirmInteraction,
          modifier = Modifier
            .pulsePrimaryAction(confirmInteraction, enabled = canSave)
            .minimumInteractiveComponentSize()
            .testTag("onboarding_confirm_button"),
        ) {
          Text(if (canDismiss) "Lưu nhịp cá nhân" else "Bắt đầu với PulseFlow")
        }
      }
    }
  }
}

@Composable
private fun TimeStepperRow(
  label: String,
  subtitle: String?,
  isWarningSubtitle: Boolean = false,
  icon: ImageVector,
  minutes: Int,
  minusTag: String,
  plusTag: String,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
) {
  val surfaceTokens = LocalPulseFlowSurfaceTokens.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  Surface(
    shape = MaterialTheme.shapes.medium,
    color =
      if (surfaceTokens.isLiquidGlass) surfaceTokens.elevatedCardColor
      else MaterialTheme.colorScheme.surfaceContainer,
    modifier =
      Modifier.liquidGlassRim(
        shape = MaterialTheme.shapes.medium,
        surfaceTokens = surfaceTokens,
        reduceMotion = reduceMotion,
      ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = formatMinutesTime(minutes),
          style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (subtitle != null) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color =
              if (isWarningSubtitle) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.primary,
          )
        }
      }
      val minusInteraction = rememberPulseInteractionSource()
      FilledTonalIconButton(
        onClick = onDecrease,
        interactionSource = minusInteraction,
        modifier = Modifier
          .pulseSubtleSecondaryAction(minusInteraction)
          .minimumInteractiveComponentSize()
          .testTag(minusTag),
      ) {
        Icon(Icons.Rounded.Remove, contentDescription = "Giảm 30 phút")
      }
      Spacer(modifier = Modifier.width(4.dp))
      val plusInteraction = rememberPulseInteractionSource()
      FilledTonalIconButton(
        onClick = onIncrease,
        interactionSource = plusInteraction,
        modifier = Modifier
          .pulseSubtleSecondaryAction(plusInteraction)
          .minimumInteractiveComponentSize()
          .testTag(plusTag),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Tăng 30 phút")
      }
    }
  }
}

private fun shiftCircularHalfHour(currentMinutes: Int, deltaMinutes: Int): Int {
  val day = UserPreferences.MINUTES_PER_DAY
  val next = (currentMinutes + deltaMinutes + day) % day
  return next - (next % 30)
}
