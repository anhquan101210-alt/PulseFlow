package com.pulseflow.core.tasks

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

data class ParsedDeadlineSuggestion(
  val deadlineMillis: Long,
  val matchedPhrase: String,
  val hour: Int,
  val minute: Int,
  val dayOffset: Int,
) {
  val isToday: Boolean
    get() = dayOffset == 0

  val isTomorrow: Boolean
    get() = dayOffset == 1
}

object TaskTitleTimeParser {
  private val dayTodayRegex =
    Regex("(?<![\\p{L}\\p{N}])(hôm nay|hom nay|tối nay|toi nay|chiều nay|chieu nay|trưa nay|trua nay|sáng nay|sang nay)(?![\\p{L}\\p{N}])")
  private val dayTomorrowRegex =
    Regex("(?<![\\p{L}\\p{N}])(ngày mai|ngay mai|tối mai|toi mai|chiều mai|chieu mai|trưa mai|trua mai|sáng mai|sang mai|mai)(?![\\p{L}\\p{N}])")

  private val periodMorningRegex = Regex("(?<![\\p{L}\\p{N}])(sáng|sang)(?![\\p{L}\\p{N}])")
  private val periodNoonRegex = Regex("(?<![\\p{L}\\p{N}])(trưa|trua)(?![\\p{L}\\p{N}])")
  private val periodAfternoonRegex = Regex("(?<![\\p{L}\\p{N}])(chiều|chieu)(?![\\p{L}\\p{N}])")
  private val periodEveningRegex = Regex("(?<![\\p{L}\\p{N}])(tối|toi|đêm|dem)(?![\\p{L}\\p{N}])")

  private val colonTimeRegex =
    Regex("(?<![\\p{L}\\p{N}])(\\d{1,2}):(\\d{2})(?![\\p{L}\\p{N}])")
  private val hTimeRegex =
    Regex("(?<![\\p{L}\\p{N}])(\\d{1,2})(?:h(\\d{2})?|g(\\d{2}))(?![\\p{L}\\p{N}])")

  fun parse(
    title: String,
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): ParsedDeadlineSuggestion? {
    val trimmed = title.trim()
    if (trimmed.length < 2) return null
    val lower = trimmed.lowercase(Locale.forLanguageTag("vi-VN"))

    val todayMatch = dayTodayRegex.find(lower)
    val tomorrowMatch = dayTomorrowRegex.find(lower)
    val hasExplicitToday = todayMatch != null
    val hasExplicitTomorrow = tomorrowMatch != null

    val colonMatch = colonTimeRegex.find(lower)
    val hMatch = if (colonMatch == null) hTimeRegex.find(lower) else null

    val rawTime = extractHourMinute(colonMatch, hMatch)
    if (!hasExplicitToday && !hasExplicitTomorrow && rawTime == null) {
      return null
    }

    val hasAfternoonHint = periodAfternoonRegex.containsMatchIn(lower)
    val hasEveningHint = periodEveningRegex.containsMatchIn(lower)
    val hasNoonHint = periodNoonRegex.containsMatchIn(lower)
    val hasMorningHint = periodMorningRegex.containsMatchIn(lower)

    val zonedNow = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
    val todayDate = zonedNow.toLocalDate()

    val resolvedTime: LocalTime =
      if (rawTime != null) {
        val (rawHour, rawMinute) = rawTime
        val adjustedHour =
          when {
            (hasAfternoonHint || hasEveningHint) && rawHour in 1..11 -> rawHour + 12
            hasNoonHint && rawHour in 1..10 -> rawHour + 12
            else -> rawHour
          }
        LocalTime.of(adjustedHour, rawMinute)
      } else {
        when {
          hasEveningHint -> LocalTime.of(20, 0)
          hasAfternoonHint -> LocalTime.of(16, 0)
          hasNoonHint -> LocalTime.of(12, 0)
          hasMorningHint -> LocalTime.of(9, 0)
          hasExplicitTomorrow -> LocalTime.of(9, 0)
          else -> defaultTodayTime(zonedNow.toLocalTime())
        }
      }

    val dayOffset =
      when {
        hasExplicitTomorrow -> 1
        hasExplicitToday -> 0
        else -> {
          val candidateTodayMillis =
            todayDate.atTime(resolvedTime).atZone(zoneId).toInstant().toEpochMilli()
          if (candidateTodayMillis > nowMillis + 60_000L) 0 else 1
        }
      }

    val targetDate = todayDate.plusDays(dayOffset.toLong())
    val deadlineMillis =
      targetDate
        .atTime(resolvedTime)
        .atZone(zoneId)
        .toInstant()
        .toEpochMilli()

    val matchedFragments =
      listOfNotNull(
        todayMatch?.value ?: tomorrowMatch?.value,
        colonMatch?.value ?: hMatch?.value,
      ).joinToString(" ")

    return ParsedDeadlineSuggestion(
      deadlineMillis = deadlineMillis,
      matchedPhrase = matchedFragments.ifBlank { lower },
      hour = resolvedTime.hour,
      minute = resolvedTime.minute,
      dayOffset = dayOffset,
    )
  }

  private fun extractHourMinute(
    colonMatch: MatchResult?,
    hMatch: MatchResult?,
  ): Pair<Int, Int>? {
    if (colonMatch != null) {
      val hour = colonMatch.groupValues[1].toIntOrNull() ?: return null
      val minute = colonMatch.groupValues[2].toIntOrNull() ?: return null
      if (hour !in 0..23 || minute !in 0..59) return null
      return hour to minute
    }
    if (hMatch != null) {
      val hour = hMatch.groupValues[1].toIntOrNull() ?: return null
      val minGroup =
        hMatch.groupValues.getOrNull(2).orEmpty().ifEmpty {
          hMatch.groupValues.getOrNull(3).orEmpty()
        }
      val minute =
        if (minGroup.isEmpty()) 0
        else minGroup.toIntOrNull() ?: return null
      if (hour !in 0..23 || minute !in 0..59) return null
      return hour to minute
    }
    return null
  }

  private fun defaultTodayTime(nowLocalTime: LocalTime): LocalTime {
    val nowHour = nowLocalTime.hour
    val nowMinute = nowLocalTime.minute
    return when {
      nowHour < 16 || (nowHour == 16 && nowMinute < 30) -> LocalTime.of(17, 0)
      nowHour < 22 -> LocalTime.of(nowHour + 1, 0)
      nowHour == 22 -> LocalTime.of(23, 0)
      nowMinute < 55 -> LocalTime.of(23, 55)
      else -> LocalTime.of(23, 59)
    }
  }
}
