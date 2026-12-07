package com.example.pulseflow.data.time

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.pulseflow.core.time.DefaultJvmTimeProvider
import com.pulseflow.core.time.LocalDateKey
import com.pulseflow.core.time.SystemTimeSnapshot
import com.pulseflow.core.time.TimeProvider
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AndroidTimeProvider : TimeProvider {
  private val delegate =
    DefaultJvmTimeProvider(
      clockMillis = { System.currentTimeMillis() },
      zoneProvider = { ZoneId.systemDefault() },
    )

  override fun nowMillis(): Long = delegate.nowMillis()

  override fun currentTimeSnapshot(): SystemTimeSnapshot = delegate.currentTimeSnapshot()

  override fun dateKeyFor(timestampMillis: Long): LocalDateKey =
    delegate.dateKeyFor(timestampMillis)

  override fun dayStartMillisFor(timestampMillis: Long): Long =
    delegate.dayStartMillisFor(timestampMillis)

  override fun timestampForSlot(dayOffset: Int, slotIndex: Int): Long =
    delegate.timestampForSlot(dayOffset, slotIndex)

  override fun slotIndexFor(timestampMillis: Long): Int =
    delegate.slotIndexFor(timestampMillis)
}

fun observeSystemTimeChanges(
  context: Context,
  timeProvider: TimeProvider,
): Flow<SystemTimeSnapshot> = callbackFlow {
  val appContext = context.applicationContext
  trySend(timeProvider.currentTimeSnapshot())

  val receiver =
    object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        trySend(timeProvider.currentTimeSnapshot())
      }
    }

  val filter =
    IntentFilter().apply {
      addAction(Intent.ACTION_TIME_TICK)
      addAction(Intent.ACTION_TIME_CHANGED)
      addAction(Intent.ACTION_TIMEZONE_CHANGED)
      addAction(Intent.ACTION_DATE_CHANGED)
    }

  ContextCompat.registerReceiver(
    appContext,
    receiver,
    filter,
    ContextCompat.RECEIVER_NOT_EXPORTED,
  )

  awaitClose {
    runCatching { appContext.unregisterReceiver(receiver) }
  }
}

object SystemDateTimeFormatter {
  private val viLocale = Locale.forLanguageTag("vi-VN")
  private val todayDateFormatter = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", viLocale)
  private val clockTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", viLocale)
  private val shortDeadlineFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm", viLocale)
  private val fullDeadlineFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy • HH:mm", viLocale)

  fun formatTodayVietnamese(millis: Long? = null): String {
    val zone = ZoneId.systemDefault()
    val today =
      if (millis != null && millis > 0L) {
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
      } else {
        LocalDate.now(zone)
      }
    val raw = today.format(todayDateFormatter)
    return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(viLocale) else it.toString() }
  }

  fun formatClockTime(millis: Long): String {
    val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    return zoned.format(clockTimeFormatter)
  }

  fun minuteOfDayFor(millis: Long): Int {
    val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    return zoned.hour * 60 + zoned.minute
  }

  fun formatDeadlineShort(millis: Long): String {
    val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    return zoned.format(shortDeadlineFormatter)
  }

  fun formatDeadlineFull(millis: Long): String {
    val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    return zoned.format(fullDeadlineFormatter)
  }
}
