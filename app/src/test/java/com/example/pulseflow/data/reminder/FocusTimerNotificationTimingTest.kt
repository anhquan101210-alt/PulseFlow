package com.example.pulseflow.data.reminder

import com.pulseflow.core.model.FocusTimerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerNotificationTimingTest {

  @Test
  fun computeTiming_countdownRunningSetsFutureWhenAndProgress() {
    val nowWall = 1_765_000_000_000L
    val timing =
      FocusTimerNotificationHelper.computeTiming(
        timerMode = FocusTimerMode.COUNTDOWN,
        plannedMinutes = 25,
        elapsedMillis = 5 * 60_000L,
        isPaused = false,
        nowWallMillis = nowWall,
      )

    assertTrue(timing.usesChronometer)
    assertTrue(timing.isCountdown)
    assertEquals(nowWall + 20 * 60_000L, timing.whenMillis)
    assertEquals(25 * 60, timing.progressMax)
    assertEquals(5 * 60, timing.progressCurrent)
    assertEquals("20:00", timing.formattedClock)
  }

  @Test
  fun computeTiming_countdownPausedDisablesChronometerAndFormatsRemaining() {
    val nowWall = 1_765_000_000_000L
    val timing =
      FocusTimerNotificationHelper.computeTiming(
        timerMode = FocusTimerMode.COUNTDOWN,
        plannedMinutes = 25,
        elapsedMillis = 615_000L, // 10m15s elapsed -> 14m45s remaining
        isPaused = true,
        nowWallMillis = nowWall,
      )

    assertFalse(timing.usesChronometer)
    assertEquals(nowWall, timing.whenMillis)
    assertEquals(25 * 60, timing.progressMax)
    assertEquals(615, timing.progressCurrent)
    assertEquals("14:45", timing.formattedClock)
  }

  @Test
  fun computeTiming_stopwatchRunningSetsPastWhenAndDisablesCountdown() {
    val nowWall = 1_765_000_000_000L
    val timing =
      FocusTimerNotificationHelper.computeTiming(
        timerMode = FocusTimerMode.STOPWATCH,
        plannedMinutes = 25,
        elapsedMillis = 125_000L,
        isPaused = false,
        nowWallMillis = nowWall,
      )

    assertTrue(timing.usesChronometer)
    assertFalse(timing.isCountdown)
    assertEquals(nowWall - 125_000L, timing.whenMillis)
    assertEquals(0, timing.progressMax)
    assertEquals(0, timing.progressCurrent)
    assertEquals("02:05", timing.formattedClock)
  }
}
