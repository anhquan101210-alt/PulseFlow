package com.pulseflow.core.time

import com.pulseflow.core.model.EnergyProfileSlot
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class LocalDateKey(
  val year: Int,
  val month: Int,
  val dayOfMonth: Int,
)

data class SystemTimeSnapshot(
  val nowMillis: Long,
  val todayStartMillis: Long,
  val tomorrowStartMillis: Long,
  val currentSlotIndex: Int,
  val zoneId: String,
)

interface TimeProvider {
  fun nowMillis(): Long

  fun currentTimeSnapshot(): SystemTimeSnapshot

  fun dateKeyFor(timestampMillis: Long): LocalDateKey

  fun dayStartMillisFor(timestampMillis: Long): Long

  fun timestampForSlot(dayOffset: Int, slotIndex: Int): Long

  fun slotIndexFor(timestampMillis: Long): Int
}

class DefaultJvmTimeProvider(
  private val clockMillis: () -> Long = { System.currentTimeMillis() },
  private val zoneProvider: () -> ZoneId = { ZoneId.systemDefault() },
) : TimeProvider {

  override fun nowMillis(): Long = clockMillis()

  override fun currentTimeSnapshot(): SystemTimeSnapshot {
    val now = clockMillis()
    val zone = zoneProvider()
    val zoned = Instant.ofEpochMilli(now).atZone(zone)
    val today = zoned.toLocalDate()
    val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val minuteOfDay = zoned.hour * 60 + zoned.minute
    val slot =
      (minuteOfDay / EnergyProfileSlot.SLOT_DURATION_MINUTES)
        .coerceIn(0, EnergyProfileSlot.SLOTS_PER_DAY - 1)

    return SystemTimeSnapshot(
      nowMillis = now,
      todayStartMillis = todayStart,
      tomorrowStartMillis = tomorrowStart,
      currentSlotIndex = slot,
      zoneId = zone.id,
    )
  }

  override fun dateKeyFor(timestampMillis: Long): LocalDateKey {
    val zone = zoneProvider()
    val date: LocalDate = Instant.ofEpochMilli(timestampMillis).atZone(zone).toLocalDate()
    return LocalDateKey(
      year = date.year,
      month = date.monthValue,
      dayOfMonth = date.dayOfMonth,
    )
  }

  override fun dayStartMillisFor(timestampMillis: Long): Long {
    val zone = zoneProvider()
    return Instant.ofEpochMilli(timestampMillis)
      .atZone(zone)
      .toLocalDate()
      .atStartOfDay(zone)
      .toInstant()
      .toEpochMilli()
  }

  override fun timestampForSlot(dayOffset: Int, slotIndex: Int): Long {
    val zone = zoneProvider()
    val clampedSlot = slotIndex.coerceIn(0, EnergyProfileSlot.SLOTS_PER_DAY - 1)
    val totalMinutes = clampedSlot * EnergyProfileSlot.SLOT_DURATION_MINUTES
    val baseDate = Instant.ofEpochMilli(clockMillis()).atZone(zone).toLocalDate().plusDays(dayOffset.toLong())
    return baseDate
      .atTime(totalMinutes / 60, totalMinutes % 60)
      .atZone(zone)
      .toInstant()
      .toEpochMilli()
  }

  override fun slotIndexFor(timestampMillis: Long): Int {
    val zone = zoneProvider()
    val zoned = Instant.ofEpochMilli(timestampMillis).atZone(zone)
    val minuteOfDay = zoned.hour * 60 + zoned.minute
    return (minuteOfDay / EnergyProfileSlot.SLOT_DURATION_MINUTES)
      .coerceIn(0, EnergyProfileSlot.SLOTS_PER_DAY - 1)
  }
}
