package com.example.pulseflow.presentation.settings

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DensityMedium
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pulseflow.data.AccentPalettePreference
import com.example.pulseflow.data.AppearancePreferences
import com.example.pulseflow.data.DisplayDensityPreference
import com.example.pulseflow.data.ThemeModePreference
import com.example.pulseflow.presentation.design.PulseMotion
import com.example.pulseflow.presentation.design.pulsePrimaryAction
import com.example.pulseflow.presentation.design.pulseSelectionButton
import com.example.pulseflow.presentation.design.rememberPulseInteractionSource
import com.example.ui.theme.CalmTealPrimaryLight
import com.example.ui.theme.LocalPulseFlowDensityMetrics
import com.example.ui.theme.LocalPulseFlowReduceMotion
import com.example.ui.theme.PulseExpressiveShapeTokens
import com.example.ui.theme.PulsePurple
import com.example.ui.theme.WarmAmberPrimaryLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsSheet(
  appearance: AppearancePreferences,
  onSelectThemeMode: (ThemeModePreference) -> Unit,
  onSelectAccentPalette: (AccentPalettePreference) -> Unit,
  onSelectDisplayDensity: (DisplayDensityPreference) -> Unit,
  onToggleReduceMotion: (Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val haptics = LocalHapticFeedback.current
  val reduceMotion = LocalPulseFlowReduceMotion.current
  val density = LocalPulseFlowDensityMetrics.current
  val coroutineScope = rememberCoroutineScope()
  val isDynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

  fun smoothDismiss() {
    if (reduceMotion) {
      onDismiss()
    } else {
      coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
        if (!sheetState.isVisible) onDismiss()
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = PulseExpressiveShapeTokens.BottomSheetTop,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = if (density.isCompact) 20.dp else 24.dp)
        .padding(bottom = if (density.isCompact) 20.dp else 28.dp)
        .testTag("appearance_settings_sheet"),
      verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Palette,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column {
          Text(
            text = "Cài đặt giao diện",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Lưu cục bộ và áp dụng tức thì cho toàn ứng dụng",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // 1. Chế độ nền: Theo hệ thống / Sáng / Tối
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Chế độ nền",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        val themeOptions =
          listOf(
            Triple(ThemeModePreference.SYSTEM, "Hệ thống", Icons.Rounded.Contrast),
            Triple(ThemeModePreference.LIGHT, "Sáng", Icons.Rounded.LightMode),
            Triple(ThemeModePreference.DARK, "Tối", Icons.Rounded.DarkMode),
          )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          themeOptions.forEachIndexed { index, (option, label, icon) ->
            val selected = appearance.themeMode == option
            val segInteraction = rememberPulseInteractionSource()
            val activeBg by
              animateColorAsState(
                targetValue = MaterialTheme.colorScheme.secondaryContainer,
                animationSpec = PulseMotion.smoothColorTween(180, reduceMotion = reduceMotion),
                label = "themeModeBg_${option.name}",
              )
            val activeFg by
              animateColorAsState(
                targetValue = MaterialTheme.colorScheme.onSecondaryContainer,
                animationSpec = PulseMotion.smoothColorTween(180, reduceMotion = reduceMotion),
                label = "themeModeFg_${option.name}",
              )
            SegmentedButton(
              selected = selected,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectThemeMode(option)
              },
              interactionSource = segInteraction,
              shape = SegmentedButtonDefaults.itemShape(index = index, count = themeOptions.size),
              colors =
                SegmentedButtonDefaults.colors(
                  activeContainerColor = activeBg,
                  activeContentColor = activeFg,
                ),
              icon = {
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              modifier = Modifier
                .pulseSelectionButton(segInteraction, selected = selected)
                .minimumInteractiveComponentSize()
                .testTag("theme_mode_${option.name.lowercase()}"),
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
      }

      // 2. Bảng màu nhấn: Tím gốc Expressive / Màu động theo máy (Android 12+) / Xanh dịu / Hổ phách
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Bảng màu nhấn",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        val paletteItems =
          listOf(
            PaletteOptionUi(
              preference = AccentPalettePreference.EXPRESSIVE_PURPLE,
              title = "Tím gốc Expressive",
              swatchColor = PulsePurple,
              icon = Icons.Rounded.AutoAwesome,
              enabled = true,
            ),
            PaletteOptionUi(
              preference = AccentPalettePreference.DYNAMIC,
              title = if (isDynamicSupported) "Màu động theo máy" else "Màu động (Android 12+)",
              swatchColor = MaterialTheme.colorScheme.primary,
              icon = Icons.Rounded.Wallpaper,
              enabled = isDynamicSupported,
            ),
            PaletteOptionUi(
              preference = AccentPalettePreference.CALM_TEAL,
              title = "Xanh dịu",
              swatchColor = CalmTealPrimaryLight,
              icon = Icons.Rounded.Palette,
              enabled = true,
            ),
            PaletteOptionUi(
              preference = AccentPalettePreference.WARM_AMBER,
              title = "Hổ phách",
              swatchColor = WarmAmberPrimaryLight,
              icon = Icons.Rounded.Palette,
              enabled = true,
            ),
          )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          paletteItems.chunked(2).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              rowItems.forEach { item ->
                val isSelected = appearance.accentPalette == item.preference
                PaletteOptionCard(
                  item = item,
                  selected = isSelected,
                  reduceMotion = reduceMotion,
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectAccentPalette(item.preference)
                  },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
        if (!isDynamicSupported) {
          Text(
            text = "Màu động theo hình nền chỉ khả dụng từ Android 12 trở lên.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // 3. Mật độ hiển thị: Thoáng (mặc định) / Gọn
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.DensityMedium,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Mật độ hiển thị",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        val densityOptions =
          listOf(
            DisplayDensityPreference.COMFORTABLE to "Thoáng (Mặc định)",
            DisplayDensityPreference.COMPACT to "Gọn",
          )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          densityOptions.forEachIndexed { index, (option, label) ->
            val selected = appearance.displayDensity == option
            val segInteraction = rememberPulseInteractionSource()
            val activeBg by
              animateColorAsState(
                targetValue = MaterialTheme.colorScheme.secondaryContainer,
                animationSpec = PulseMotion.smoothColorTween(180, reduceMotion = reduceMotion),
                label = "densityBg_${option.name}",
              )
            val activeFg by
              animateColorAsState(
                targetValue = MaterialTheme.colorScheme.onSecondaryContainer,
                animationSpec = PulseMotion.smoothColorTween(180, reduceMotion = reduceMotion),
                label = "densityFg_${option.name}",
              )
            SegmentedButton(
              selected = selected,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectDisplayDensity(option)
              },
              interactionSource = segInteraction,
              shape = SegmentedButtonDefaults.itemShape(index = index, count = densityOptions.size),
              colors =
                SegmentedButtonDefaults.colors(
                  activeContainerColor = activeBg,
                  activeContentColor = activeFg,
                ),
              modifier = Modifier
                .pulseSelectionButton(segInteraction, selected = selected)
                .minimumInteractiveComponentSize()
                .testTag("display_density_${option.name.lowercase()}"),
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        Text(
          text =
            if (appearance.displayDensity == DisplayDensityPreference.COMPACT) {
              "Đang thu gọn khoảng đệm thẻ nhiệm vụ để hiển thị nhiều việc hơn."
            } else {
              "Giữ khoảng thở rộng rãi và dễ đọc cho thẻ nhiệm vụ."
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // 4. Giảm chuyển động
      Surface(
        shape = PulseExpressiveShapeTokens.CardSection,
        color = MaterialTheme.colorScheme.surfaceContainer,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.MotionPhotosOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "Giảm chuyển động",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Tắt hiệu ứng sóng ở Focus Session Timer và animation chuyển tiếp.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = appearance.reduceMotion,
            onCheckedChange = { checked ->
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onToggleReduceMotion(checked)
            },
            thumbContent = {
              Icon(
                imageVector = if (appearance.reduceMotion) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize),
              )
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("reduce_motion_switch"),
          )
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      val doneInteraction = rememberPulseInteractionSource()
      Button(
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          smoothDismiss()
        },
        shape = CircleShape,
        interactionSource = doneInteraction,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .pulsePrimaryAction(doneInteraction)
          .minimumInteractiveComponentSize()
          .testTag("appearance_settings_done_button"),
      ) {
        Text("Xong")
      }
    }
  }
}

private data class PaletteOptionUi(
  val preference: AccentPalettePreference,
  val title: String,
  val swatchColor: Color,
  val icon: ImageVector,
  val enabled: Boolean,
)

@Composable
private fun PaletteOptionCard(
  item: PaletteOptionUi,
  selected: Boolean,
  reduceMotion: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = rememberPulseInteractionSource()
  val baseCardColor = MaterialTheme.colorScheme.surfaceContainer
  val selectedCardColor = MaterialTheme.colorScheme.secondaryContainer
  val bgColor by
    animateColorAsState(
      targetValue =
        when {
          !item.enabled -> baseCardColor.copy(alpha = 0.5f)
          selected -> selectedCardColor
          else -> baseCardColor
        },
      animationSpec = PulseMotion.smoothColorTween(180, reduceMotion = reduceMotion),
      label = "paletteCardBg_${item.preference.name}",
    )
  val fgColor by
    animateColorAsState(
      targetValue =
        when {
          !item.enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
          selected -> MaterialTheme.colorScheme.onSecondaryContainer
          else -> MaterialTheme.colorScheme.onSurface
        },
      animationSpec = PulseMotion.smoothColorTween(180, reduceMotion = reduceMotion),
      label = "paletteCardFg_${item.preference.name}",
    )

  val cardShape = RoundedCornerShape(18.dp)
  Surface(
    onClick = onClick,
    enabled = item.enabled,
    interactionSource = interactionSource,
    shape = cardShape,
    color = bgColor,
    contentColor = fgColor,
    border =
      if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
      else null,
    modifier = modifier
      .pulseSelectionButton(interactionSource, selected = selected)
      .minimumInteractiveComponentSize()
      .semantics {
        this.selected = selected
        role = Role.RadioButton
      }
      .testTag("accent_palette_${item.preference.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (item.preference == AccentPalettePreference.DYNAMIC) {
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(13.dp),
          )
        }
      } else {
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(item.swatchColor),
          contentAlignment = Alignment.Center,
        ) {
          if (selected) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }

      Text(
        text = item.title,
        style =
          MaterialTheme.typography.labelLarge.copy(
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          ),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
    }
  }
}
