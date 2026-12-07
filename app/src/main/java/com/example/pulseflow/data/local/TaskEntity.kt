package com.example.pulseflow.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.FocusSessionRecord
import com.pulseflow.core.model.ReminderOffsetType
import com.pulseflow.core.model.SessionOutcome
import com.pulseflow.core.model.Task
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.TaskStatus

@Entity(tableName = "tasks")
data class TaskEntity(
  @PrimaryKey val id: String,
  val title: String,
  val notes: String,
  val load: CognitiveLoad,
  val durationMinutes: Int,
  val deadlineMillis: Long?,
  val priority: TaskPriority,
  val status: TaskStatus,
  val reminderEnabled: Boolean,
  val reminderOffset: ReminderOffsetType,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val completedAtMillis: Long?,
)

@Entity(
  tableName = "focus_sessions",
  foreignKeys = [
    ForeignKey(
      entity = TaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["taskId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["taskId"])],
)
data class FocusSessionEntity(
  @PrimaryKey val id: String,
  val taskId: String,
  val plannedMinutes: Int,
  val actualMinutes: Int,
  val startedAtMillis: Long,
  val endedAtMillis: Long,
  val outcome: SessionOutcome,
  val energyBandAtStart: EnergyBand,
)

fun TaskEntity.toDomain(): Task =
  Task(
    id = id,
    title = title,
    notes = notes,
    load = load,
    durationMinutes = durationMinutes,
    deadlineMillis = deadlineMillis,
    priority = priority,
    status = status,
    reminderEnabled = reminderEnabled,
    reminderOffset = reminderOffset,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    completedAtMillis = completedAtMillis,
  )

fun Task.toEntity(): TaskEntity =
  TaskEntity(
    id = id,
    title = title,
    notes = notes,
    load = load,
    durationMinutes = durationMinutes,
    deadlineMillis = deadlineMillis,
    priority = priority,
    status = status,
    reminderEnabled = reminderEnabled,
    reminderOffset = reminderOffset,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    completedAtMillis = completedAtMillis,
  )

fun FocusSessionEntity.toDomain(): FocusSessionRecord =
  FocusSessionRecord(
    id = id,
    taskId = taskId,
    plannedMinutes = plannedMinutes,
    actualMinutes = actualMinutes,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    outcome = outcome,
    energyBandAtStart = energyBandAtStart,
  )

fun FocusSessionRecord.toEntity(): FocusSessionEntity =
  FocusSessionEntity(
    id = id,
    taskId = taskId,
    plannedMinutes = plannedMinutes,
    actualMinutes = actualMinutes,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    outcome = outcome,
    energyBandAtStart = energyBandAtStart,
  )

class PulseFlowConverters {
  @TypeConverter
  fun fromCognitiveLoad(value: CognitiveLoad): String = value.name

  @TypeConverter
  fun toCognitiveLoad(value: String): CognitiveLoad =
    runCatching { CognitiveLoad.valueOf(value) }.getOrDefault(CognitiveLoad.MEDIUM)

  @TypeConverter
  fun fromTaskPriority(value: TaskPriority): String = value.name

  @TypeConverter
  fun toTaskPriority(value: String): TaskPriority =
    runCatching { TaskPriority.valueOf(value) }.getOrDefault(TaskPriority.MEDIUM)

  @TypeConverter
  fun fromTaskStatus(value: TaskStatus): String = value.name

  @TypeConverter
  fun toTaskStatus(value: String): TaskStatus =
    runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.PENDING)

  @TypeConverter
  fun fromReminderOffset(value: ReminderOffsetType): String = value.name

  @TypeConverter
  fun toReminderOffset(value: String): ReminderOffsetType =
    runCatching { ReminderOffsetType.valueOf(value) }.getOrDefault(ReminderOffsetType.BEFORE_15_MIN)

  @TypeConverter
  fun fromSessionOutcome(value: SessionOutcome): String = value.name

  @TypeConverter
  fun toSessionOutcome(value: String): SessionOutcome =
    runCatching { SessionOutcome.valueOf(value) }.getOrDefault(SessionOutcome.PARTIAL)

  @TypeConverter
  fun fromEnergyBand(value: EnergyBand): String = value.name

  @TypeConverter
  fun toEnergyBand(value: String): EnergyBand =
    runCatching { EnergyBand.valueOf(value) }.getOrDefault(EnergyBand.STABLE)
}
