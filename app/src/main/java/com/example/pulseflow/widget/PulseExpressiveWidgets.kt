package com.example.pulseflow.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.R
import com.example.pulseflow.data.AppearancePreferences
import com.example.pulseflow.data.UserPreferencesRepository
import com.example.pulseflow.data.local.PulseFlowDatabase
import com.example.pulseflow.data.local.toDomain
import com.example.pulseflow.data.time.AndroidTimeProvider
import com.example.pulseflow.data.time.SystemDateTimeFormatter
import com.pulseflow.core.energy.AdaptiveRhythmLearner
import com.pulseflow.core.energy.PulseEnergyEngine
import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskFilter
import com.pulseflow.core.model.TaskSortOrder
import com.pulseflow.core.tasks.FitNowFilter
import com.pulseflow.core.tasks.TaskBoardManager
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

private val SIZE_1X1 = DpSize(56.dp, 56.dp)
private val SIZE_2X1 = DpSize(110.dp, 52.dp)
private val SIZE_4X1 = DpSize(220.dp, 52.dp)
private val SIZE_2X2 = DpSize(120.dp, 120.dp)
private val SIZE_4X2 = DpSize(220.dp, 120.dp)

internal data class ExpressiveWidgetSnapshot(
  val appearance: AppearancePreferences,
  val currentBand: EnergyBand,
  val energyPercent: Int,
  val clockLabel: String,
  val matchingTask: Task?,
  val todayCheckInFeeling: CheckInFeeling?,
  val profile: List<EnergyProfileSlot>,
  val currentSlotIndex: Int,
  val colorScheme: ColorScheme,
  val semanticVisuals: WidgetSemanticVisuals,
)

private suspend fun loadExpressiveWidgetSnapshot(context: Context): ExpressiveWidgetSnapshot {
  val snapshot = AndroidTimeProvider().currentTimeSnapshot()
  val zoneId = runCatching { ZoneId.of(snapshot.zoneId) }.getOrElse { ZoneId.systemDefault() }
  val prefsRepo = UserPreferencesRepository(context)
  val prefs = prefsRepo.preferencesFlow.first()
  val appearance = prefsRepo.appearancePreferencesFlow.first()
  val todayCheckIn =
    prefsRepo.lastCheckInFlow.first()
      ?.takeIf { (_, ts) -> ts >= snapshot.todayStartMillis }
      ?.first

  val profile =
    PulseEnergyEngine(AdaptiveRhythmLearner())
      .buildProfile(prefs, nowMillis = snapshot.nowMillis, zoneId = zoneId)
  val currentSlot = profile.getOrNull(snapshot.currentSlotIndex)
  val currentBand = currentSlot?.band ?: EnergyBand.STABLE
  val energyPercent =
    ((currentSlot?.predictedEnergy ?: 0.5f) * 100f).roundToInt().coerceIn(0, 100)
  val clockLabel = SystemDateTimeFormatter.formatClockTime(snapshot.nowMillis)

  val allTasks =
    PulseFlowDatabase.getInstance(context)
      .taskDao()
      .observeAllTasks()
      .first()
      .map { it.toDomain() }
  val activeSorted =
    TaskBoardManager().filterAndSort(
      tasks = allTasks,
      filter = TaskFilter.ACTIVE,
      sortOrder = TaskSortOrder.SMART_PRIORITY,
      nowMillis = snapshot.nowMillis,
    )
  val fitResult = FitNowFilter().filterWithFallback(activeSorted, currentBand, fallbackLimit = 1)
  val matchingTask =
    fitResult.exactMatches.firstOrNull()
      ?: fitResult.fallbackSuggestions.firstOrNull()
      ?: activeSorted.firstOrNull()

  val semanticVisuals = resolveWidgetSemanticVisuals(context, appearance, currentBand)
  val colorScheme = resolveWidgetSchemeForBitmap(context, appearance)

  return ExpressiveWidgetSnapshot(
    appearance = appearance,
    currentBand = currentBand,
    energyPercent = energyPercent,
    clockLabel = clockLabel,
    matchingTask = matchingTask,
    todayCheckInFeeling = todayCheckIn,
    profile = profile,
    currentSlotIndex = snapshot.currentSlotIndex,
    colorScheme = colorScheme,
    semanticVisuals = semanticVisuals,
  )
}

/** 1. Vỏ sò 12 cánh & Vòng cung tiến trình (1x1 & 2x2). */
class ScallopGaugeWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SIZE_1X1, SIZE_2X2))

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val data = loadExpressiveWidgetSnapshot(context)
    val scallopBitmap =
      PulseExpressiveShapesRenderer.renderScallopGaugeBitmap(
        energyPercent = data.energyPercent,
        currentBand = data.currentBand,
        colorScheme = data.colorScheme,
        semanticColors = data.semanticVisuals.semanticColors,
      )
    provideContent {
      PulseFlowGlanceTheme(context = context, appearance = data.appearance) {
        val size = LocalSize.current
        val isCompact1x1 = size.width < 110.dp || size.height < 110.dp
        val bandLabel = energyBandLabel(data.currentBand, short = isCompact1x1)
        Box(
          modifier =
            GlanceModifier
              .fillMaxSize()
              .appWidgetBackground()
              .clickable(PulseWidgetActions.quickCheckInAction(data.todayCheckInFeeling))
              .padding(4.dp),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            provider = ImageProvider(scallopBitmap),
            contentDescription = "Năng lượng $bandLabel ${data.energyPercent}%",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.fillMaxSize(),
          )
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${data.energyPercent}%",
              style =
                TextStyle(
                  color = GlanceTheme.colors.onPrimaryContainer,
                  fontSize = if (isCompact1x1) 18.sp else 28.sp,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                ),
              maxLines = 1,
            )
            if (!isCompact1x1) {
              Text(
                text = bandLabel,
                style =
                  TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                  ),
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}

/** 2. Cỏ 4 lá bo tròn (1x1 & 2x2) + nút Check-in 1 chạm >= 48dp. */
class CloverBadgeWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SIZE_1X1, SIZE_2X2))

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val data = loadExpressiveWidgetSnapshot(context)
    val cloverBitmap =
      PulseExpressiveShapesRenderer.renderCloverBadgeBitmap(
        currentBand = data.currentBand,
        colorScheme = data.colorScheme,
        semanticColors = data.semanticVisuals.semanticColors,
      )
    provideContent {
      PulseFlowGlanceTheme(context = context, appearance = data.appearance) {
        val size = LocalSize.current
        val isCompact1x1 = size.width < 110.dp || size.height < 110.dp
        val checkInAction = PulseWidgetActions.quickCheckInAction(data.todayCheckInFeeling)
        val bandLabel = energyBandLabel(data.currentBand, short = true)

        Box(
          modifier =
            GlanceModifier
              .fillMaxSize()
              .appWidgetBackground()
              .clickable(checkInAction)
              .padding(4.dp),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            provider = ImageProvider(cloverBitmap),
            contentDescription = "Cỏ 4 lá nhịp $bandLabel ${data.energyPercent}%",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.fillMaxSize(),
          )
          if (isCompact1x1) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${data.energyPercent}%",
                style =
                  TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                  ),
                maxLines = 1,
              )
              Text(
                text = bandLabel,
                style =
                  TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                  ),
                maxLines = 1,
              )
            }
          } else {
            Column(
              modifier = GlanceModifier.padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${data.energyPercent}% • $bandLabel",
                style =
                  TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                  ),
                maxLines = 1,
              )
              Spacer(modifier = GlanceModifier.height(6.dp))
              Box(
                modifier =
                  GlanceModifier
                    .height(48.dp)
                    .cornerRadius(28.dp)
                    .background(GlanceTheme.colors.primary)
                    .clickable(checkInAction)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Check-in",
                  style =
                    TextStyle(
                      color = GlanceTheme.colors.onPrimary,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}

/** 3. Thanh viên thuốc hành động dài (4x1 — cornerRadius >= 50dp). */
class ActionPillWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Single

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val data = loadExpressiveWidgetSnapshot(context)
    provideContent {
      PulseFlowGlanceTheme(context = context, appearance = data.appearance) {
        val ctx = LocalContext.current
        val task = data.matchingTask
        val bandLabel = energyBandLabel(data.currentBand, short = false)
        val openCheckIn = PulseWidgetActions.openCheckInAction(ctx)
        val quickCheckIn = PulseWidgetActions.quickCheckInAction(data.todayCheckInFeeling)
        val startFocus = PulseWidgetActions.startFocusAction(ctx, task?.id)

        Row(
          modifier =
            GlanceModifier
              .fillMaxSize()
              .appWidgetBackground()
              .cornerRadius(50.dp)
              .background(GlanceTheme.colors.surface)
              .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              GlanceModifier
                .size(48.dp)
                .cornerRadius(24.dp)
                .background(data.semanticVisuals.bandContainerProvider)
                .clickable(openCheckIn),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${data.energyPercent}%",
              style =
                TextStyle(
                  color = data.semanticVisuals.onBandContainerProvider,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                ),
              maxLines = 1,
            )
          }

          Spacer(modifier = GlanceModifier.width(10.dp))

          Column(
            modifier =
              GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
                .clickable(startFocus)
                .padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (task != null) "Hợp lúc này • ${task.durationMinutes}p"
                else "$bandLabel • ${data.clockLabel}",
              style =
                TextStyle(
                  color = GlanceTheme.colors.primary,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Medium,
                ),
              maxLines = 1,
            )
            Text(
              text = task?.title ?: ctx.getString(R.string.widget_empty_title),
              style =
                TextStyle(
                  color = GlanceTheme.colors.onSurface,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                ),
              maxLines = 1,
            )
          }

          CircleActionIconButton(
            iconRes = R.drawable.ic_widget_checkin,
            contentDescription = "Check-in nhanh",
            containerColor = GlanceTheme.colors.secondaryContainer,
            iconTint = GlanceTheme.colors.onSecondaryContainer,
            onClick = quickCheckIn,
          )
          Spacer(modifier = GlanceModifier.width(6.dp))
          CircleActionIconButton(
            iconRes = R.drawable.ic_widget_play,
            contentDescription = "Bắt đầu phiên tập trung",
            containerColor = GlanceTheme.colors.primary,
            iconTint = GlanceTheme.colors.onPrimary,
            onClick = startFocus,
          )
        }
      }
    }
  }
}

/** 4. Cụm tròn đồng tâm & Con nhộng chéo (2x2). */
class OrbitalCircleWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Single

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val data = loadExpressiveWidgetSnapshot(context)
    val bandLabel = energyBandLabel(data.currentBand, short = false)
    val orbitalBitmap =
      PulseExpressiveShapesRenderer.renderOrbitalCircleBitmap(
        energyPercent = data.energyPercent,
        clockLabel = data.clockLabel,
        bandLabel = bandLabel,
        currentBand = data.currentBand,
        colorScheme = data.colorScheme,
        semanticColors = data.semanticVisuals.semanticColors,
      )
    provideContent {
      PulseFlowGlanceTheme(context = context, appearance = data.appearance) {
        Box(
          modifier =
            GlanceModifier
              .fillMaxSize()
              .appWidgetBackground()
              .clickable(PulseWidgetActions.quickCheckInAction(data.todayCheckInFeeling))
              .padding(4.dp),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            provider = ImageProvider(orbitalBitmap),
            contentDescription = "${data.clockLabel}, năng lượng ${data.energyPercent}%, $bandLabel",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

/** 5. Thẻ Squircle bo siêu sâu chia mảng đối lập (2x2 & 4x2 — cornerRadius 26dp–34dp). */
class SquircleBentoWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SIZE_2X2, SIZE_4X2))

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val data = loadExpressiveWidgetSnapshot(context)
    val rhythmBitmap =
      PulseExpressiveShapesRenderer.renderSegmentedRhythmBitmap(
        profile = data.profile,
        currentSlotIndex = data.currentSlotIndex,
        colorScheme = data.colorScheme,
        semanticColors = data.semanticVisuals.semanticColors,
      )
    provideContent {
      PulseFlowGlanceTheme(context = context, appearance = data.appearance) {
        val ctx = LocalContext.current
        val size = LocalSize.current
        val bandLabel = energyBandLabel(data.currentBand, short = false)
        val checkInAction = PulseWidgetActions.quickCheckInAction(data.todayCheckInFeeling)
        val focusAction = PulseWidgetActions.startFocusAction(ctx, data.matchingTask?.id)

        if (size.width < 210.dp) {
          Bento2x2SquircleLayout(
            data = data,
            bandLabel = bandLabel,
            onQuickCheckIn = checkInAction,
            onStartFocus = focusAction,
          )
        } else {
          Bento4x2SquircleLayout(
            data = data,
            bandLabel = bandLabel,
            rhythmBitmap = rhythmBitmap,
            onQuickCheckIn = checkInAction,
            onStartFocus = focusAction,
          )
        }
      }
    }
  }
}

/** 6. Thanh năng lượng chia khúc viên thuốc (2x1 & 4x1). */
class SegmentedPillMeterWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SIZE_2X1, SIZE_4X1))

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val data = loadExpressiveWidgetSnapshot(context)
    val bandLabel = energyBandLabel(data.currentBand, short = true)
    val meter2x1 =
      PulseExpressiveShapesRenderer.renderSegmentedPillMeterBitmap(
        widthPx = 320,
        heightPx = 136,
        energyPercent = data.energyPercent,
        bandLabel = bandLabel,
        showBandInside = false,
        colorScheme = data.colorScheme,
      )
    val meter4x1 =
      PulseExpressiveShapesRenderer.renderSegmentedPillMeterBitmap(
        widthPx = 640,
        heightPx = 136,
        energyPercent = data.energyPercent,
        bandLabel = energyBandLabel(data.currentBand, short = false),
        showBandInside = true,
        colorScheme = data.colorScheme,
      )
    provideContent {
      PulseFlowGlanceTheme(context = context, appearance = data.appearance) {
        val size = LocalSize.current
        val isWide4x1 = size.width >= 210.dp
        val bitmap = if (isWide4x1) meter4x1 else meter2x1
        Box(
          modifier =
            GlanceModifier
              .fillMaxSize()
              .appWidgetBackground()
              .cornerRadius(48.dp)
              .clickable(PulseWidgetActions.quickCheckInAction(data.todayCheckInFeeling))
              .padding(4.dp),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            provider = ImageProvider(bitmap),
            contentDescription = "Thanh năng lượng ${data.energyPercent}%, chạm để check-in nhanh",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

@Composable
private fun Bento2x2SquircleLayout(
  data: ExpressiveWidgetSnapshot,
  bandLabel: String,
  onQuickCheckIn: Action,
  onStartFocus: Action,
) {
  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .cornerRadius(32.dp)
        .background(GlanceTheme.colors.widgetBackground)
        .padding(8.dp),
  ) {
    Column(
      modifier =
        GlanceModifier
          .fillMaxWidth()
          .defaultWeight()
          .cornerRadius(26.dp)
          .background(GlanceTheme.colors.primaryContainer)
          .clickable(onQuickCheckIn)
          .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = data.clockLabel,
          style =
            TextStyle(
              color = GlanceTheme.colors.onPrimaryContainer,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
            ),
          maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        Box(
          modifier =
            GlanceModifier
              .cornerRadius(24.dp)
              .background(data.semanticVisuals.bandContainerProvider)
              .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
          Text(
            text = bandLabel,
            style =
              TextStyle(
                color = data.semanticVisuals.onBandContainerProvider,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
          )
        }
      }
      Text(
        text = "${data.energyPercent}%",
        style =
          TextStyle(
            color = GlanceTheme.colors.onPrimaryContainer,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
          ),
        maxLines = 1,
      )
    }

    Spacer(modifier = GlanceModifier.height(6.dp))

    Row(
      modifier =
        GlanceModifier
          .fillMaxWidth()
          .height(48.dp)
          .cornerRadius(28.dp)
          .background(GlanceTheme.colors.primary)
          .clickable(onStartFocus)
          .padding(horizontal = 12.dp),
      horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Image(
        provider = ImageProvider(R.drawable.ic_widget_play),
        contentDescription = null,
        colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
        modifier = GlanceModifier.size(16.dp),
      )
      Spacer(modifier = GlanceModifier.width(6.dp))
      Text(
        text = if (data.matchingTask != null) "Tập trung" else "Check-in",
        style =
          TextStyle(
            color = GlanceTheme.colors.onPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
          ),
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun Bento4x2SquircleLayout(
  data: ExpressiveWidgetSnapshot,
  bandLabel: String,
  rhythmBitmap: Bitmap,
  onQuickCheckIn: Action,
  onStartFocus: Action,
) {
  val context = LocalContext.current
  val task = data.matchingTask
  Row(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .cornerRadius(34.dp)
        .background(GlanceTheme.colors.widgetBackground)
        .padding(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      modifier =
        GlanceModifier
          .width(112.dp)
          .fillMaxHeight()
          .cornerRadius(26.dp)
          .background(GlanceTheme.colors.primaryContainer)
          .clickable(onQuickCheckIn)
          .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.Vertical.CenterVertically,
      horizontalAlignment = Alignment.Horizontal.Start,
    ) {
      Text(
        text = data.clockLabel,
        style =
          TextStyle(
            color = GlanceTheme.colors.onPrimaryContainer,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          ),
        maxLines = 1,
      )
      Spacer(modifier = GlanceModifier.defaultWeight())
      Text(
        text = "${data.energyPercent}%",
        style =
          TextStyle(
            color = GlanceTheme.colors.onPrimaryContainer,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
          ),
        maxLines = 1,
      )
      Spacer(modifier = GlanceModifier.height(4.dp))
      Box(
        modifier =
          GlanceModifier
            .cornerRadius(24.dp)
            .background(data.semanticVisuals.bandContainerProvider)
            .padding(horizontal = 10.dp, vertical = 3.dp),
      ) {
        Text(
          text = bandLabel,
          style =
            TextStyle(
              color = data.semanticVisuals.onBandContainerProvider,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
            ),
          maxLines = 1,
        )
      }
    }

    Spacer(modifier = GlanceModifier.width(8.dp))

    Column(
      modifier =
        GlanceModifier
          .defaultWeight()
          .fillMaxHeight()
          .cornerRadius(26.dp)
          .background(GlanceTheme.colors.surfaceVariant)
          .padding(10.dp),
      verticalAlignment = Alignment.Vertical.Top,
    ) {
      Image(
        provider = ImageProvider(rhythmBitmap),
        contentDescription = "Thanh chỉ báo nhịp năng lượng hôm nay",
        modifier = GlanceModifier.fillMaxWidth().height(12.dp),
      )
      Spacer(modifier = GlanceModifier.height(6.dp))
      Column(
        modifier =
          GlanceModifier
            .fillMaxWidth()
            .defaultWeight()
            .clickable(onStartFocus),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = task?.title ?: context.getString(R.string.widget_empty_title),
          style =
            TextStyle(
              color = GlanceTheme.colors.onSurface,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
            ),
          maxLines = 2,
        )
        Text(
          text =
            if (task != null) "${cognitiveLoadLabel(task.load)} • ${task.durationMinutes}p"
            else context.getString(R.string.widget_empty_meta),
          style =
            TextStyle(
              color = GlanceTheme.colors.onSurfaceVariant,
              fontSize = 11.sp,
            ),
          maxLines = 1,
        )
      }
      Spacer(modifier = GlanceModifier.height(6.dp))
      Row(
        modifier =
          GlanceModifier
            .fillMaxWidth()
            .height(48.dp)
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.primary)
            .clickable(onStartFocus)
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          provider = ImageProvider(R.drawable.ic_widget_play),
          contentDescription = null,
          colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
          modifier = GlanceModifier.size(16.dp),
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
          text = if (task != null) "Tập trung ngay" else "Check-in ngay",
          style =
            TextStyle(
              color = GlanceTheme.colors.onPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            ),
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun CircleActionIconButton(
  iconRes: Int,
  contentDescription: String,
  containerColor: ColorProvider,
  iconTint: ColorProvider,
  onClick: Action,
) {
  Box(
    modifier =
      GlanceModifier
        .size(48.dp)
        .cornerRadius(24.dp)
        .background(containerColor)
        .clickable(onClick),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      provider = ImageProvider(iconRes),
      contentDescription = contentDescription,
      colorFilter = ColorFilter.tint(iconTint),
      modifier = GlanceModifier.size(20.dp),
    )
  }
}

private fun energyBandLabel(band: EnergyBand, short: Boolean): String =
  when (band) {
    EnergyBand.PEAK -> "Sung sức"
    EnergyBand.STABLE -> "Ổn định"
    EnergyBand.LOW -> if (short) "Nhẹ" else "Thư giãn"
  }

private fun cognitiveLoadLabel(load: CognitiveLoad): String =
  when (load) {
    CognitiveLoad.DEEP -> "Tư duy sâu"
    CognitiveLoad.MEDIUM -> "Xử lý vừa"
    CognitiveLoad.LIGHT -> "Công việc nhẹ"
  }
