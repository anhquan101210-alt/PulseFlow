package com.pulseflow.core.tasks

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskTitleTimeParserTest {

  private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
  private val morningNowMillis =
    LocalDateTime.of(2026, 12, 6, 10, 15).atZone(zone).toInstant().toEpochMilli()
  private val eveningNowMillis =
    LocalDateTime.of(2026, 12, 6, 18, 15).atZone(zone).toInstant().toEpochMilli()

  @Test
  fun `parses today with h-notation accurately`() {
    val parsed = TaskTitleTimeParser.parse("Họp với team hôm nay 17h", morningNowMillis, zone)
    assertNotNull(parsed)
    val result = parsed!!
    assertTrue(result.isToday)
    assertEquals(17, result.hour)
    assertEquals(0, result.minute)
    val zoned = Instant.ofEpochMilli(result.deadlineMillis).atZone(zone)
    assertEquals(2026, zoned.year)
    assertEquals(12, zoned.monthValue)
    assertEquals(6, zoned.dayOfMonth)
    assertEquals(17, zoned.hour)
    assertEquals(0, zoned.minute)
  }

  @Test
  fun `parses tomorrow with colon notation accurately`() {
    val parsed = TaskTitleTimeParser.parse("Nộp báo cáo mai 19:30", morningNowMillis, zone)
    assertNotNull(parsed)
    val result = parsed!!
    assertTrue(result.isTomorrow)
    assertEquals(19, result.hour)
    assertEquals(30, result.minute)
    val zoned = Instant.ofEpochMilli(result.deadlineMillis).atZone(zone)
    assertEquals(7, zoned.dayOfMonth)
    assertEquals(19, zoned.hour)
    assertEquals(30, zoned.minute)
  }

  @Test
  fun `adjusts 12-hour evening and afternoon hints`() {
    val evening = TaskTitleTimeParser.parse("Hẹn cafe 8h tối nay", morningNowMillis, zone)
    assertNotNull(evening)
    assertTrue(evening!!.isToday)
    assertEquals(20, evening.hour)

    val afternoon = TaskTitleTimeParser.parse("Gặp khách 2h30 chiều mai", morningNowMillis, zone)
    assertNotNull(afternoon)
    assertTrue(afternoon!!.isTomorrow)
    assertEquals(14, afternoon.hour)
    assertEquals(30, afternoon.minute)
  }

  @Test
  fun `rolls time-only expression to tomorrow if already passed today`() {
    val futureToday = TaskTitleTimeParser.parse("Gọi khách 14:30", morningNowMillis, zone)
    assertNotNull(futureToday)
    assertTrue(futureToday!!.isToday)

    val passedToday = TaskTitleTimeParser.parse("Gọi khách 14:30", eveningNowMillis, zone)
    assertNotNull(passedToday)
    assertTrue(passedToday!!.isTomorrow)
  }

  @Test
  fun `avoids false positives inside words like email or 5G`() {
    assertNull(TaskTitleTimeParser.parse("Gửi email cho đối tác", morningNowMillis, zone))
    assertNull(TaskTitleTimeParser.parse("Kiểm tra mạng 5G", morningNowMillis, zone))
    assertNull(TaskTitleTimeParser.parse("Mua 200g cà phê", morningNowMillis, zone))
  }

  @Test
  fun `suggests 23-59 instead of past 23-55 when today typed late at night`() {
    val lateNightMillis = LocalDateTime.of(2026, 12, 6, 23, 57).atZone(zone).toInstant().toEpochMilli()
    val parsed = TaskTitleTimeParser.parse("Gửi tổng kết hôm nay", lateNightMillis, zone)
    assertNotNull(parsed)
    val result = parsed!!
    assertTrue(result.isToday)
    assertEquals(23, result.hour)
    assertEquals(59, result.minute)
    assertTrue(result.deadlineMillis > lateNightMillis)
  }
}
