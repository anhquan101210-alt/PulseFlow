package com.example.pulseflow.data

import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.FocusTimerMode
import com.pulseflow.core.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusSessionPersistenceTest {

  private fun sampleTask() =
    Task(
      id = "task-focus-1",
      title = "Phân tích dữ liệu quý",
      load = CognitiveLoad.DEEP,
      durationMinutes = 45,
      createdAtMillis = 1_765_000_000_000L,
      updatedAtMillis = 1_765_000_000_000L,
    )

  @Test
  fun encodeDecode_roundTripAndInvalidInputs() {
    val snapshot =
      PersistedFocusSessionSnapshot(
        taskId = "task-focus-1",
        suggestedMinutes = 45,
        plannedMinutes = 45,
        timerMode = FocusTimerMode.COUNTDOWN.name,
        isPaused = false,
        startedAtMillis = 1_765_000_000_000L,
        accumulatedElapsedMillis = 120_000L,
        activeSegmentStartedAtMillis = 1_765_000_120_000L,
        energyBandAtStart = EnergyBand.PEAK.name,
        showOutcomePicker = false,
      )
    val encoded = FocusSessionSnapshotSerializer.encode(snapshot)
    val decoded = FocusSessionSnapshotSerializer.decodeOrNull(encoded)
    assertEquals(snapshot, decoded)

    assertNull(FocusSessionSnapshotSerializer.decodeOrNull(null))
    assertNull(FocusSessionSnapshotSerializer.decodeOrNull("   "))
    assertNull(FocusSessionSnapshotSerializer.decodeOrNull("{corrupt"))
    assertNull(FocusSessionSnapshotSerializer.decodeOrNull(encoded.replace("COUNTDOWN", "UNKNOWN_MODE")))
    assertNull(FocusSessionSnapshotSerializer.decodeOrNull(encoded.replace("\"plannedMinutes\":45", "\"plannedMinutes\":500")))
  }

  @Test
  fun reconstructRecovery_runningCountdownAddsWallClockDelta() {
    val snapshot =
      PersistedFocusSessionSnapshot(
        taskId = "task-focus-1",
        suggestedMinutes = 25,
        plannedMinutes = 25,
        timerMode = FocusTimerMode.COUNTDOWN.name,
        isPaused = false,
        startedAtMillis = 1_765_000_000_000L,
        accumulatedElapsedMillis = 300_000L, // 5m previously accumulated
        activeSegmentStartedAtMillis = 1_765_000_300_000L,
        energyBandAtStart = EnergyBand.STABLE.name,
        showOutcomePicker = false,
      )
    val now = 1_765_000_600_000L // +5m (300s) away -> 10m total
    val recovery = FocusSessionSnapshotSerializer.reconstructRecovery(snapshot, sampleTask(), now)
    assertNotNull(recovery)
    assertEquals(10 * 60, recovery.elapsedSeconds)
    assertEquals(15 * 60, recovery.remainingSeconds)
    assertFalse(recovery.expiredWhileAway)
  }

  @Test
  fun reconstructRecovery_pausedCountdownDoesNotAdvanceWhileAway() {
    val snapshot =
      PersistedFocusSessionSnapshot(
        taskId = "task-focus-1",
        suggestedMinutes = 25,
        plannedMinutes = 25,
        timerMode = FocusTimerMode.COUNTDOWN.name,
        isPaused = true,
        startedAtMillis = 1_765_000_000_000L,
        accumulatedElapsedMillis = 300_000L,
        activeSegmentStartedAtMillis = null,
        energyBandAtStart = EnergyBand.STABLE.name,
        showOutcomePicker = false,
      )
    val now = 1_765_005_000_000L
    val recovery = FocusSessionSnapshotSerializer.reconstructRecovery(snapshot, sampleTask(), now)
    assertEquals(5 * 60, recovery.elapsedSeconds)
    assertEquals(20 * 60, recovery.remainingSeconds)
    assertFalse(recovery.expiredWhileAway)
  }

  @Test
  fun reconstructRecovery_expiredCountdownMarksExpiredWhileAway() {
    val snapshot =
      PersistedFocusSessionSnapshot(
        taskId = "task-focus-1",
        suggestedMinutes = 25,
        plannedMinutes = 25,
        timerMode = FocusTimerMode.COUNTDOWN.name,
        isPaused = false,
        startedAtMillis = 1_765_000_000_000L,
        accumulatedElapsedMillis = 0L,
        activeSegmentStartedAtMillis = 1_765_000_000_000L,
        energyBandAtStart = EnergyBand.PEAK.name,
        showOutcomePicker = false,
      )
    val now = 1_765_002_000_000L // 2000s > 1500s
    val recovery = FocusSessionSnapshotSerializer.reconstructRecovery(snapshot, sampleTask(), now)
    assertEquals(0, recovery.remainingSeconds)
    assertTrue(recovery.expiredWhileAway)
    assertTrue(recovery.elapsedSeconds >= 25 * 60)
  }

  @Test
  fun reconstructRecovery_stopwatchTracksTotalElapsedMinutes() {
    val snapshot =
      PersistedFocusSessionSnapshot(
        taskId = "task-focus-1",
        suggestedMinutes = 25,
        plannedMinutes = 25,
        timerMode = FocusTimerMode.STOPWATCH.name,
        isPaused = false,
        startedAtMillis = 1_765_000_000_000L,
        accumulatedElapsedMillis = 60_000L,
        activeSegmentStartedAtMillis = 1_765_000_100_000L,
        energyBandAtStart = EnergyBand.LOW.name,
        showOutcomePicker = false,
      )
    val now = 1_765_000_280_000L // +180s -> total 240s
    val recovery = FocusSessionSnapshotSerializer.reconstructRecovery(snapshot, sampleTask(), now)
    assertEquals(FocusTimerMode.STOPWATCH, recovery.timerMode)
    assertEquals(240, recovery.elapsedSeconds)
    assertEquals(0, recovery.remainingSeconds)
    assertFalse(recovery.expiredWhileAway)
  }

  @Test
  fun decodeOrNull_preservesCompletionNotifiedAndDefaultsMissingFieldToFalse() {
    val legacyJson =
      """{"taskId":"t1","suggestedMinutes":25,"plannedMinutes":25,"timerMode":"COUNTDOWN","isPaused":false,"startedAtMillis":1765000000000,"accumulatedElapsedMillis":0,"energyBandAtStart":"PEAK","showOutcomePicker":false}"""
    val decodedLegacy = FocusSessionSnapshotSerializer.decodeOrNull(legacyJson)
    assertNotNull(decodedLegacy)
    assertFalse(decodedLegacy!!.completionNotified)

    val notifiedSnapshot = decodedLegacy.copy(completionNotified = true)
    val decodedNotified =
      FocusSessionSnapshotSerializer.decodeOrNull(
        FocusSessionSnapshotSerializer.encode(notifiedSnapshot),
      )
    assertNotNull(decodedNotified)
    assertTrue(decodedNotified!!.completionNotified)
  }

  @Test
  fun computeElapsedMillis_prefersMonotonicElapsedRealtimeWhenSameBootAndFallsBackOtherwise() {
    val snapshot =
      PersistedFocusSessionSnapshot(
        taskId = "t-monotonic",
        suggestedMinutes = 25,
        plannedMinutes = 25,
        timerMode = FocusTimerMode.COUNTDOWN.name,
        isPaused = false,
        startedAtMillis = 1_765_000_000_000L,
        accumulatedElapsedMillis = 60_000L,
        activeSegmentStartedAtMillis = 1_765_000_100_000L,
        energyBandAtStart = EnergyBand.PEAK.name,
        activeSegmentElapsedRealtimeMillis = 500_000L,
        syncRevision = 4L,
      )

    // System wall-clock jumped backward, but monotonic elapsedRealtime advanced +90s
    val monotonicElapsed =
      FocusSessionSnapshotSerializer.computeElapsedMillis(
        snapshot = snapshot,
        nowWallMillis = 1_765_000_050_000L,
        nowElapsedRealtimeMillis = 590_000L,
      )
    assertEquals(150_000L, monotonicElapsed)

    // Simulated reboot where elapsedRealtime reset below stored segment realtime -> fallback to wall clock
    val rebootFallbackElapsed =
      FocusSessionSnapshotSerializer.computeElapsedMillis(
        snapshot = snapshot,
        nowWallMillis = 1_765_000_220_000L,
        nowElapsedRealtimeMillis = 12_000L,
      )
    assertEquals(180_000L, rebootFallbackElapsed)

    val roundTrip =
      FocusSessionSnapshotSerializer.decodeOrNull(FocusSessionSnapshotSerializer.encode(snapshot))
    assertEquals(4L, roundTrip?.syncRevision)
    assertEquals(500_000L, roundTrip?.activeSegmentElapsedRealtimeMillis)
  }
}
