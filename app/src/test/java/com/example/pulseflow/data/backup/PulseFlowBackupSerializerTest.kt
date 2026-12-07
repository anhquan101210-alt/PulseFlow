package com.example.pulseflow.data.backup

import com.pulseflow.core.model.BiologicalSex
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.FocusSessionRecord
import com.pulseflow.core.model.ReminderOffsetType
import com.pulseflow.core.model.SessionOutcome
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.TaskStatus
import com.pulseflow.core.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PulseFlowBackupSerializerTest {

  private fun samplePreferences(): UserPreferences {
    val deltas = MutableList(EnergyProfileSlot.SLOTS_PER_DAY) { index ->
      if (index == 18) 0.12f else 0f
    }
    return UserPreferences(
      wakeMinutesFromMidnight = 7 * 60,
      sleepMinutesFromMidnight = 23 * 60,
      lowEnergyStartMinutes = 13 * 60,
      lowEnergyEndMinutes = 14 * 60 + 30,
      hasCompletedOnboarding = true,
      chronotype = Chronotype.EARLY_BIRD,
      ageYears = 28,
      biologicalSex = BiologicalSex.FEMALE,
      observedSlotDelta = deltas,
      checkInSampleCount = 4,
      focusSampleCount = 3,
      lastObservedTimestampMillis = 1_765_000_000_000L,
    )
  }

  private fun sampleTask(
    id: String = "task-1",
    status: TaskStatus = TaskStatus.PENDING,
    completedAtMillis: Long? = null,
    deadlineMillis: Long? = 1_765_050_000_000L,
    reminderEnabled: Boolean = true,
    reminderOffset: ReminderOffsetType = ReminderOffsetType.BEFORE_15_MIN,
  ) =
    Task(
      id = id,
      title = "Hoàn thiện tài liệu thiết kế",
      notes = "Kiểm tra lại biểu đồ năng lượng",
      load = CognitiveLoad.DEEP,
      durationMinutes = 45,
      deadlineMillis = deadlineMillis,
      priority = TaskPriority.HIGH,
      status = status,
      reminderEnabled = reminderEnabled,
      reminderOffset = reminderOffset,
      createdAtMillis = 1_765_000_000_000L,
      updatedAtMillis = 1_765_001_000_000L,
      completedAtMillis = completedAtMillis,
    )

  private fun sampleSession(
    id: String = "session-1",
    taskId: String = "task-1",
  ) =
    FocusSessionRecord(
      id = id,
      taskId = taskId,
      plannedMinutes = 45,
      actualMinutes = 42,
      startedAtMillis = 1_765_002_000_000L,
      endedAtMillis = 1_765_004_520_000L,
      outcome = SessionOutcome.COMPLETED,
      energyBandAtStart = EnergyBand.PEAK,
    )

  @Test
  fun roundTrip_validBackup_preservesAllData() {
    val prefs = samplePreferences()
    val tasks =
      listOf(
        sampleTask(id = "task-1"),
        sampleTask(
          id = "task-2",
          status = TaskStatus.COMPLETED,
          completedAtMillis = 1_765_010_000_000L,
          deadlineMillis = null,
          reminderEnabled = false,
        ),
      )
    val sessions = listOf(sampleSession(id = "session-1", taskId = "task-1"))
    val exportedAt = 1_765_020_000_000L

    val json =
      PulseFlowBackupSerializer.encode(
        preferences = prefs,
        tasks = tasks,
        focusSessions = sessions,
        exportedAtMillis = exportedAt,
      )

    val decoded = PulseFlowBackupSerializer.validateAndDecode(json)
    assertTrue(decoded is BackupImportValidationResult.Valid)
    val bundle = (decoded as BackupImportValidationResult.Valid).bundle
    assertEquals(exportedAt, bundle.exportedAtMillis)
    assertEquals(prefs, bundle.preferences)
    assertEquals(tasks, bundle.tasks)
    assertEquals(sessions, bundle.focusSessions)
  }

  @Test
  fun validateAndDecode_rejectsBlankAndMalformedJson() {
    assertTrue(PulseFlowBackupSerializer.validateAndDecode("   ") is BackupImportValidationResult.Invalid)
    assertTrue(PulseFlowBackupSerializer.validateAndDecode("{not-json") is BackupImportValidationResult.Invalid)
  }

  @Test
  fun validateAndDecode_rejectsUnknownFieldsAndUnsupportedSchema() {
    val validJson =
      PulseFlowBackupSerializer.encode(
        preferences = samplePreferences(),
        tasks = listOf(sampleTask()),
        focusSessions = listOf(sampleSession()),
        exportedAtMillis = 1_765_020_000_000L,
      )
    val withExtraField = validJson.replaceFirst("{", "{\n  \"unexpectedKey\": 123,")
    assertTrue(PulseFlowBackupSerializer.validateAndDecode(withExtraField) is BackupImportValidationResult.Invalid)

    val wrongVersion = validJson.replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")
    assertTrue(PulseFlowBackupSerializer.validateAndDecode(wrongVersion) is BackupImportValidationResult.Invalid)
  }

  @Test
  fun validateAndDecode_rejectsInvalidPreferencesBoundsAndEnums() {
    val shortAwakePrefs = samplePreferences().copy(wakeMinutesFromMidnight = 10 * 60, sleepMinutesFromMidnight = 12 * 60)
    val shortAwakeJson =
      PulseFlowBackupSerializer.encode(
        preferences = shortAwakePrefs,
        tasks = emptyList(),
        focusSessions = emptyList(),
        exportedAtMillis = 1_765_020_000_000L,
      )
    assertTrue(PulseFlowBackupSerializer.validateAndDecode(shortAwakeJson) is BackupImportValidationResult.Invalid)

    val wrongDeltas = samplePreferences().copy(observedSlotDelta = listOf(0.1f, 0.2f))
    val wrongDeltasJson =
      PulseFlowBackupSerializer.encode(
        preferences = wrongDeltas,
        tasks = emptyList(),
        focusSessions = emptyList(),
        exportedAtMillis = 1_765_020_000_000L,
      )
    assertTrue(PulseFlowBackupSerializer.validateAndDecode(wrongDeltasJson) is BackupImportValidationResult.Invalid)

    val validJson =
      PulseFlowBackupSerializer.encode(
        preferences = samplePreferences(),
        tasks = emptyList(),
        focusSessions = emptyList(),
        exportedAtMillis = 1_765_020_000_000L,
      )
    val invalidEnumJson = validJson.replace("\"EARLY_BIRD\"", "\"INVALID_CHRONO\"")
    assertTrue(PulseFlowBackupSerializer.validateAndDecode(invalidEnumJson) is BackupImportValidationResult.Invalid)
  }

  @Test
  fun validateAndDecode_rejectsDuplicateIdsOrphanSessionsAndInvalidTasks() {
    val duplicateTaskJson =
      PulseFlowBackupSerializer.encode(
        preferences = samplePreferences(),
        tasks = listOf(sampleTask(id = "dup-1"), sampleTask(id = "dup-1")),
        focusSessions = emptyList(),
        exportedAtMillis = 1_765_020_000_000L,
      )
    assertTrue(PulseFlowBackupSerializer.validateAndDecode(duplicateTaskJson) is BackupImportValidationResult.Invalid)

    val orphanSessionJson =
      PulseFlowBackupSerializer.encode(
        preferences = samplePreferences(),
        tasks = listOf(sampleTask(id = "task-1")),
        focusSessions = listOf(sampleSession(id = "s-1", taskId = "missing-task")),
        exportedAtMillis = 1_765_020_000_000L,
      )
    assertTrue(PulseFlowBackupSerializer.validateAndDecode(orphanSessionJson) is BackupImportValidationResult.Invalid)

    val duplicateSessionJson =
      PulseFlowBackupSerializer.encode(
        preferences = samplePreferences(),
        tasks = listOf(sampleTask(id = "task-1")),
        focusSessions = listOf(
          sampleSession(id = "s-dup", taskId = "task-1"),
          sampleSession(id = "s-dup", taskId = "task-1"),
        ),
        exportedAtMillis = 1_765_020_000_000L,
      )
    assertTrue(PulseFlowBackupSerializer.validateAndDecode(duplicateSessionJson) is BackupImportValidationResult.Invalid)

    val completedWithoutTimestampJson =
      PulseFlowBackupSerializer.encode(
        preferences = samplePreferences(),
        tasks = listOf(sampleTask(id = "task-bad", status = TaskStatus.COMPLETED, completedAtMillis = null)),
        focusSessions = emptyList(),
        exportedAtMillis = 1_765_020_000_000L,
      )
    assertTrue(
      PulseFlowBackupSerializer.validateAndDecode(completedWithoutTimestampJson) is BackupImportValidationResult.Invalid
    )
  }
}
