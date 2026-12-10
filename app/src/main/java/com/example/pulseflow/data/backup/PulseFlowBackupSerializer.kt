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
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PulseFlowBackupDto(
  val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
  val exportedAtMillis: Long,
  val preferences: BackupPreferencesDto,
  val tasks: List<BackupTaskDto>,
  val focusSessions: List<BackupFocusSessionDto>,
) {
  companion object {
    const val CURRENT_SCHEMA_VERSION = 1
  }
}

@Serializable
data class BackupPreferencesDto(
  val wakeMinutesFromMidnight: Int,
  val sleepMinutesFromMidnight: Int,
  val lowEnergyStartMinutes: Int? = null,
  val lowEnergyEndMinutes: Int? = null,
  val hasCompletedOnboarding: Boolean = true,
  val chronotype: String = Chronotype.BALANCED.name,
  val ageYears: Int? = null,
  val biologicalSex: String = BiologicalSex.UNSPECIFIED.name,
  val observedSlotDelta: List<Float> = UserPreferences.emptyObservedDeltas(),
  val checkInSampleCount: Int = 0,
  val focusSampleCount: Int = 0,
  val lastObservedTimestampMillis: Long? = null,
  val lastDeepFocusEndedAtMillis: Long? = null,
  val lastDeepFocusDurationMinutes: Int = 0,
)

@Serializable
data class BackupTaskDto(
  val id: String,
  val title: String,
  val notes: String = "",
  val load: String,
  val durationMinutes: Int,
  val deadlineMillis: Long? = null,
  val priority: String = TaskPriority.MEDIUM.name,
  val status: String = TaskStatus.PENDING.name,
  val reminderEnabled: Boolean = false,
  val reminderOffset: String = ReminderOffsetType.BEFORE_15_MIN.name,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val completedAtMillis: Long? = null,
)

@Serializable
data class BackupFocusSessionDto(
  val id: String,
  val taskId: String,
  val plannedMinutes: Int,
  val actualMinutes: Int,
  val startedAtMillis: Long,
  val endedAtMillis: Long,
  val outcome: String,
  val energyBandAtStart: String,
)

data class ValidatedBackupBundle(
  val exportedAtMillis: Long,
  val preferences: UserPreferences,
  val tasks: List<Task>,
  val focusSessions: List<FocusSessionRecord>,
)

sealed interface BackupImportValidationResult {
  data class Valid(val bundle: ValidatedBackupBundle) : BackupImportValidationResult
  data class Invalid(val message: String) : BackupImportValidationResult
}

object PulseFlowBackupSerializer {
  private const val MAX_JSON_CHAR_LENGTH = 5_000_000
  private const val MAX_TASK_TITLE_LENGTH = 200
  private const val MAX_TASK_NOTES_LENGTH = 2_000

  private val strictJson = Json {
    ignoreUnknownKeys = false
    isLenient = false
    prettyPrint = true
    encodeDefaults = true
  }

  fun encode(
    preferences: UserPreferences,
    tasks: List<Task>,
    focusSessions: List<FocusSessionRecord>,
    exportedAtMillis: Long,
  ): String {
    val dto =
      PulseFlowBackupDto(
        schemaVersion = PulseFlowBackupDto.CURRENT_SCHEMA_VERSION,
        exportedAtMillis = exportedAtMillis,
        preferences =
          BackupPreferencesDto(
            wakeMinutesFromMidnight = preferences.wakeMinutesFromMidnight,
            sleepMinutesFromMidnight = preferences.sleepMinutesFromMidnight,
            lowEnergyStartMinutes = preferences.lowEnergyStartMinutes,
            lowEnergyEndMinutes = preferences.lowEnergyEndMinutes,
            hasCompletedOnboarding = preferences.hasCompletedOnboarding,
            chronotype = preferences.chronotype.name,
            ageYears = preferences.ageYears,
            biologicalSex = preferences.biologicalSex.name,
            observedSlotDelta = preferences.observedSlotDelta,
            checkInSampleCount = preferences.checkInSampleCount,
            focusSampleCount = preferences.focusSampleCount,
            lastObservedTimestampMillis = preferences.lastObservedTimestampMillis,
            lastDeepFocusEndedAtMillis = preferences.lastDeepFocusEndedAtMillis,
            lastDeepFocusDurationMinutes = preferences.lastDeepFocusDurationMinutes,
          ),
        tasks =
          tasks.map { task ->
            BackupTaskDto(
              id = task.id,
              title = task.title,
              notes = task.notes,
              load = task.load.name,
              durationMinutes = task.durationMinutes,
              deadlineMillis = task.deadlineMillis,
              priority = task.priority.name,
              status = task.status.name,
              reminderEnabled = task.reminderEnabled,
              reminderOffset = task.reminderOffset.name,
              createdAtMillis = task.createdAtMillis,
              updatedAtMillis = task.updatedAtMillis,
              completedAtMillis = task.completedAtMillis,
            )
          },
        focusSessions =
          focusSessions.map { session ->
            BackupFocusSessionDto(
              id = session.id,
              taskId = session.taskId,
              plannedMinutes = session.plannedMinutes,
              actualMinutes = session.actualMinutes,
              startedAtMillis = session.startedAtMillis,
              endedAtMillis = session.endedAtMillis,
              outcome = session.outcome.name,
              energyBandAtStart = session.energyBandAtStart.name,
            )
          },
      )
    return strictJson.encodeToString(dto)
  }

  fun validateAndDecode(rawJson: String): BackupImportValidationResult {
    if (rawJson.isBlank()) {
      return BackupImportValidationResult.Invalid("Tệp sao lưu trống.")
    }
    if (rawJson.length > MAX_JSON_CHAR_LENGTH) {
      return BackupImportValidationResult.Invalid("Tệp sao lưu vượt quá kích thước cho phép.")
    }

    val dto =
      try {
        strictJson.decodeFromString<PulseFlowBackupDto>(rawJson)
      } catch (_: SerializationException) {
        return BackupImportValidationResult.Invalid(
          "Định dạng JSON không hợp lệ hoặc thiếu trường dữ liệu bắt buộc."
        )
      } catch (_: IllegalArgumentException) {
        return BackupImportValidationResult.Invalid("Cấu trúc tệp sao lưu không hợp lệ.")
      }

    if (dto.schemaVersion != PulseFlowBackupDto.CURRENT_SCHEMA_VERSION) {
      return BackupImportValidationResult.Invalid(
        "Phiên bản sao lưu không được hỗ trợ (v${dto.schemaVersion})."
      )
    }
    if (dto.exportedAtMillis <= 0L) {
      return BackupImportValidationResult.Invalid("Mốc thời gian xuất sao lưu không hợp lệ.")
    }

    val prefs = validatePreferences(dto.preferences)
      ?: return BackupImportValidationResult.Invalid("Thông tin nhịp sinh học trong sao lưu không hợp lệ.")

    val seenTaskIds = HashSet<String>(dto.tasks.size)
    val validatedTasks = ArrayList<Task>(dto.tasks.size)
    for (index in dto.tasks.indices) {
      val taskDto = dto.tasks[index]
      val validated = validateTask(taskDto)
        ?: return BackupImportValidationResult.Invalid(
          "Dữ liệu nhiệm vụ ở mục #${index + 1} không hợp lệ."
        )
      if (!seenTaskIds.add(validated.id)) {
        return BackupImportValidationResult.Invalid(
          "Tệp sao lưu chứa mã nhiệm vụ bị trùng lặp."
        )
      }
      validatedTasks.add(validated)
    }

    val seenSessionIds = HashSet<String>(dto.focusSessions.size)
    val validatedSessions = ArrayList<FocusSessionRecord>(dto.focusSessions.size)
    for (index in dto.focusSessions.indices) {
      val sessionDto = dto.focusSessions[index]
      val validated = validateSession(sessionDto, seenTaskIds)
        ?: return BackupImportValidationResult.Invalid(
          "Dữ liệu phiên tập trung ở mục #${index + 1} không hợp lệ hoặc thiếu nhiệm vụ liên kết."
        )
      if (!seenSessionIds.add(validated.id)) {
        return BackupImportValidationResult.Invalid(
          "Tệp sao lưu chứa mã phiên tập trung bị trùng lặp."
        )
      }
      validatedSessions.add(validated)
    }

    return BackupImportValidationResult.Valid(
      ValidatedBackupBundle(
        exportedAtMillis = dto.exportedAtMillis,
        preferences = prefs,
        tasks = validatedTasks,
        focusSessions = validatedSessions,
      )
    )
  }

  private fun validatePreferences(dto: BackupPreferencesDto): UserPreferences? {
    val dayMinutes = UserPreferences.MINUTES_PER_DAY
    if (dto.wakeMinutesFromMidnight !in 0 until dayMinutes) return null
    if (dto.sleepMinutesFromMidnight !in 0 until dayMinutes) return null
    val awakeSpan = (dto.sleepMinutesFromMidnight - dto.wakeMinutesFromMidnight + dayMinutes) % dayMinutes
    if (awakeSpan < 4 * 60) return null

    val hasLowStart = dto.lowEnergyStartMinutes != null
    val hasLowEnd = dto.lowEnergyEndMinutes != null
    if (hasLowStart != hasLowEnd) return null
    if (dto.lowEnergyStartMinutes != null && dto.lowEnergyEndMinutes != null) {
      if (dto.lowEnergyStartMinutes !in 0 until dayMinutes) return null
      if (dto.lowEnergyEndMinutes !in 0 until dayMinutes) return null
      val lowDiff =
        (dto.lowEnergyEndMinutes - dto.lowEnergyStartMinutes).let {
          if (it <= 0) it + dayMinutes else it
        }
      if (lowDiff !in 30..240) return null
    }

    val chronotype = Chronotype.entries.firstOrNull { it.name == dto.chronotype } ?: return null
    val biologicalSex = BiologicalSex.entries.firstOrNull { it.name == dto.biologicalSex } ?: return null
    if (dto.ageYears != null && dto.ageYears !in UserPreferences.MIN_AGE_YEARS..UserPreferences.MAX_AGE_YEARS) {
      return null
    }
    if (dto.observedSlotDelta.size != EnergyProfileSlot.SLOTS_PER_DAY) return null
    if (
      dto.observedSlotDelta.any {
        !it.isFinite() || it < -EnergyProfileSlot.MAX_LEARNED_DELTA || it > EnergyProfileSlot.MAX_LEARNED_DELTA
      }
    ) {
      return null
    }
    if (dto.checkInSampleCount < 0 || dto.focusSampleCount < 0) return null
    if (dto.lastObservedTimestampMillis != null && dto.lastObservedTimestampMillis <= 0L) return null
    if (dto.lastDeepFocusEndedAtMillis != null && dto.lastDeepFocusEndedAtMillis <= 0L) return null
    if (dto.lastDeepFocusDurationMinutes < 0) return null

    return UserPreferences(
      wakeMinutesFromMidnight = dto.wakeMinutesFromMidnight,
      sleepMinutesFromMidnight = dto.sleepMinutesFromMidnight,
      lowEnergyStartMinutes = dto.lowEnergyStartMinutes,
      lowEnergyEndMinutes = dto.lowEnergyEndMinutes,
      hasCompletedOnboarding = dto.hasCompletedOnboarding,
      chronotype = chronotype,
      ageYears = dto.ageYears,
      biologicalSex = biologicalSex,
      observedSlotDelta = dto.observedSlotDelta.toList(),
      checkInSampleCount = dto.checkInSampleCount,
      focusSampleCount = dto.focusSampleCount,
      lastObservedTimestampMillis = dto.lastObservedTimestampMillis,
      lastDeepFocusEndedAtMillis = dto.lastDeepFocusEndedAtMillis,
      lastDeepFocusDurationMinutes = dto.lastDeepFocusDurationMinutes,
    )
  }

  private fun validateTask(dto: BackupTaskDto): Task? {
    val trimmedId = dto.id.trim()
    val trimmedTitle = dto.title.trim()
    if (trimmedId.isEmpty()) return null
    if (trimmedTitle.isEmpty() || trimmedTitle.length > MAX_TASK_TITLE_LENGTH) return null
    if (dto.notes.length > MAX_TASK_NOTES_LENGTH) return null
    if (dto.durationMinutes !in 1..480) return null

    val load = CognitiveLoad.entries.firstOrNull { it.name == dto.load } ?: return null
    val priority = TaskPriority.entries.firstOrNull { it.name == dto.priority } ?: return null
    val status = TaskStatus.entries.firstOrNull { it.name == dto.status } ?: return null
    val reminderOffset = ReminderOffsetType.entries.firstOrNull { it.name == dto.reminderOffset } ?: return null

    if (dto.createdAtMillis <= 0L || dto.updatedAtMillis < dto.createdAtMillis) return null
    if (dto.deadlineMillis != null && dto.deadlineMillis <= 0L) return null
    if (dto.reminderEnabled && reminderOffset != ReminderOffsetType.ENERGY_WINDOW && dto.deadlineMillis == null) {
      return null
    }
    if (status == TaskStatus.COMPLETED && (dto.completedAtMillis == null || dto.completedAtMillis < dto.createdAtMillis)) {
      return null
    }
    if (dto.completedAtMillis != null && dto.completedAtMillis <= 0L) return null

    return Task(
      id = trimmedId,
      title = trimmedTitle,
      notes = dto.notes.trim(),
      load = load,
      durationMinutes = dto.durationMinutes,
      deadlineMillis = dto.deadlineMillis,
      priority = priority,
      status = status,
      reminderEnabled = dto.reminderEnabled,
      reminderOffset = reminderOffset,
      createdAtMillis = dto.createdAtMillis,
      updatedAtMillis = dto.updatedAtMillis,
      completedAtMillis = dto.completedAtMillis,
    )
  }

  private fun validateSession(
    dto: BackupFocusSessionDto,
    validTaskIds: Set<String>,
  ): FocusSessionRecord? {
    val trimmedId = dto.id.trim()
    val trimmedTaskId = dto.taskId.trim()
    if (trimmedId.isEmpty() || trimmedTaskId !in validTaskIds) return null
    if (dto.plannedMinutes !in 1..480 || dto.actualMinutes !in 0..1440) return null
    if (dto.startedAtMillis <= 0L || dto.endedAtMillis < dto.startedAtMillis) return null
    val outcome = SessionOutcome.entries.firstOrNull { it.name == dto.outcome } ?: return null
    val energyBand = EnergyBand.entries.firstOrNull { it.name == dto.energyBandAtStart } ?: return null

    return FocusSessionRecord(
      id = trimmedId,
      taskId = trimmedTaskId,
      plannedMinutes = dto.plannedMinutes,
      actualMinutes = dto.actualMinutes,
      startedAtMillis = dto.startedAtMillis,
      endedAtMillis = dto.endedAtMillis,
      outcome = outcome,
      energyBandAtStart = energyBand,
    )
  }
}
