package com.pulseflow.core.time

import com.pulseflow.core.energy.DefaultEnergyEngine
import com.pulseflow.core.insights.DefaultRhythmInsightsEngine
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.RecoveryOptionType
import com.pulseflow.core.model.ReminderOffsetType
import com.pulseflow.core.model.TaskItem
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.UserPreferences
import com.pulseflow.core.tasks.PlanRecoveryEngine
import com.pulseflow.core.tasks.TaskBoardManager
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemTimeAndTimezoneTest {

  @Test
  fun `DefaultJvmTimeProvider computes slot index and observation days using provided timezone`() {
    val hcmZone = ZoneId.of("Asia/Ho_Chi_Minh")
    val laZone = ZoneId.of("America/Los_Angeles")

    // 2026-12-06 09:30 in Asia/Ho_Chi_Minh (+07:00)
    val fixedMillis =
      ZonedDateTime.of(2026, 12, 6, 9, 30, 0, 0, hcmZone).toInstant().toEpochMilli()

    val hcmProvider = DefaultJvmTimeProvider(clockMillis = { fixedMillis }, zoneProvider = { hcmZone })
    val laProvider = DefaultJvmTimeProvider(clockMillis = { fixedMillis }, zoneProvider = { laZone })

    // 09:30 = slot 19 in HCM; in LA (-08:00), that instant is 2026-12-05 18:30 = slot 37
    assertEquals(19, hcmProvider.currentTimeSnapshot().currentSlotIndex)
    assertEquals(37, laProvider.currentTimeSnapshot().currentSlotIndex)
    assertEquals(LocalDateKey(2026, 12, 6), hcmProvider.dateKeyFor(fixedMillis))
    assertEquals(LocalDateKey(2026, 12, 5), laProvider.dateKeyFor(fixedMillis))
  }

  @Test
  fun `PlanRecoveryEngine and TaskBoardManager schedule tomorrow slot in active TimeProvider timezone`() {
    val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    val nowMillis = ZonedDateTime.of(2026, 12, 6, 20, 0, 0, 0, zone).toInstant().toEpochMilli()
    val timeProvider = DefaultJvmTimeProvider(clockMillis = { nowMillis }, zoneProvider = { zone })

    val profile = DefaultEnergyEngine().buildInitialProfile(UserPreferences())
    val recovery = PlanRecoveryEngine()
    val task =
      TaskItem(
        id = "t1",
        title = "Nghiên cứu kiến trúc",
        load = CognitiveLoad.DEEP,
        durationMinutes = 90,
        priority = TaskPriority.HIGH,
        reminderEnabled = true,
        reminderOffset = ReminderOffsetType.ENERGY_WINDOW,
        createdAtMillis = nowMillis,
        updatedAtMillis = nowMillis,
      )

    val suggestions = recovery.buildSuggestions(task, profile, timeProvider)
    val reschedule = suggestions.first { it.optionType == RecoveryOptionType.RESCHEDULE_TOMORROW }
    assertNotNull(reschedule.targetDeadlineMillis)
    assertEquals(LocalDateKey(2026, 12, 7), timeProvider.dateKeyFor(reschedule.targetDeadlineMillis!!))

    val reminderTrigger = TaskBoardManager().computeReminderTriggerMillis(task, profile, timeProvider)
    assertNotNull(reminderTrigger)
    assertTrue(reminderTrigger!! > nowMillis)
  }

  @Test
  fun `countObservationDays groups timestamps according to system timezone`() {
    val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    val day1 = ZonedDateTime.of(2026, 12, 5, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
    val day2 = ZonedDateTime.of(2026, 12, 6, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
    val timeProvider = DefaultJvmTimeProvider(clockMillis = { day2 }, zoneProvider = { zone })

    val task =
      TaskItem(
        id = "t1",
        title = "Viết spec",
        load = CognitiveLoad.MEDIUM,
        durationMinutes = 45,
        createdAtMillis = day1,
        updatedAtMillis = day2,
      )

    val count =
      DefaultRhythmInsightsEngine().countObservationDays(
        tasks = listOf(task),
        sessions = emptyList(),
        energyLogs = emptyList(),
        activeCheckInTimestampMillis = null,
        timeProvider = timeProvider,
      )
    assertEquals(2, count)
  }
}
