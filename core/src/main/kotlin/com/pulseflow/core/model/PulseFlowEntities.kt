package com.pulseflow.core.model

data class Task(
  val id: String,
  val title: String,
  val notes: String = "",
  val load: CognitiveLoad,
  val durationMinutes: Int,
  val deadlineMillis: Long? = null,
  val priority: TaskPriority = TaskPriority.MEDIUM,
  val status: TaskStatus = TaskStatus.PENDING,
  val reminderEnabled: Boolean = false,
  val reminderOffset: ReminderOffsetType = ReminderOffsetType.BEFORE_15_MIN,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val completedAtMillis: Long? = null,
) {
  init {
    require(id.isNotBlank()) { "Task id must not be blank" }
    require(title.isNotBlank()) { "Task title must not be blank" }
    require(durationMinutes > 0) { "Task duration must be positive" }
  }

  val isCompleted: Boolean
    get() = status == TaskStatus.COMPLETED
}

typealias TaskItem = Task

data class FocusSessionRecord(
  val id: String,
  val taskId: String,
  val plannedMinutes: Int,
  val actualMinutes: Int,
  val startedAtMillis: Long,
  val endedAtMillis: Long,
  val outcome: SessionOutcome,
  val energyBandAtStart: EnergyBand,
) {
  init {
    require(id.isNotBlank()) { "FocusSessionRecord id must not be blank" }
    require(taskId.isNotBlank()) { "FocusSessionRecord taskId must not be blank" }
    require(plannedMinutes > 0) { "plannedMinutes must be positive" }
    require(actualMinutes >= 0) { "actualMinutes must be non-negative" }
  }
}

data class RecoverySuggestion(
  val task: TaskItem,
  val optionType: RecoveryOptionType,
  val targetDeadlineMillis: Long?,
  val targetSlotIndex: Int?,
  val resultingDurationMinutes: Int,
  val resultingLoad: CognitiveLoad,
  val reasonSummary: String,
)

data class EnergyLog(
  val id: String,
  val timestampMillis: Long,
  val feeling: CheckInFeeling,
)

data class EnergyProfileSlot(
  val slotIndex: Int,
  val predictedEnergy: Float,
  val confidence: Float,
  val band: EnergyBand,
  val baselineEnergy: Float = predictedEnergy,
  val learnedDelta: Float = 0f,
  val isRelaxationWindow: Boolean = band == EnergyBand.LOW,
  val isAwake: Boolean = true,
) {
  init {
    require(slotIndex in 0 until SLOTS_PER_DAY) {
      "slotIndex must be in 0..${SLOTS_PER_DAY - 1}"
    }
    require(predictedEnergy in 0f..1f) { "predictedEnergy must be in 0f..1f" }
    require(confidence in 0f..1f) { "confidence must be in 0f..1f" }
    require(baselineEnergy in 0f..1f) { "baselineEnergy must be in 0f..1f" }
    require(learnedDelta in -MAX_LEARNED_DELTA..MAX_LEARNED_DELTA) {
      "learnedDelta must be in -$MAX_LEARNED_DELTA..$MAX_LEARNED_DELTA"
    }
  }

  val startMinuteOfDay: Int
    get() = slotIndex * SLOT_DURATION_MINUTES

  val endMinuteOfDay: Int
    get() = startMinuteOfDay + SLOT_DURATION_MINUTES

  companion object {
    const val SLOT_DURATION_MINUTES = 30
    const val SLOTS_PER_DAY = 48
    const val MAX_LEARNED_DELTA = 0.35f
  }
}

data class ScheduleBlock(
  val id: String,
  val taskId: String? = null,
  val startMillis: Long,
  val endMillis: Long,
  val type: ScheduleBlockType,
  val explanationKey: String? = null,
  val isManuallyPinned: Boolean = false,
) {
  init {
    require(endMillis > startMillis) { "ScheduleBlock endMillis must be after startMillis" }
  }
}

data class FocusSession(
  val id: String,
  val taskId: String,
  val startedAtMillis: Long,
  val endedAtMillis: Long,
  val result: FocusSessionResult,
)

data class UserPreferences(
  val wakeMinutesFromMidnight: Int = DEFAULT_WAKE_MINUTES,
  val sleepMinutesFromMidnight: Int = DEFAULT_SLEEP_MINUTES,
  val lowEnergyStartMinutes: Int? = DEFAULT_LOW_START_MINUTES,
  val lowEnergyEndMinutes: Int? = DEFAULT_LOW_END_MINUTES,
  val hasCompletedOnboarding: Boolean = false,
  val chronotype: Chronotype = Chronotype.BALANCED,
  val ageYears: Int? = null,
  val biologicalSex: BiologicalSex = BiologicalSex.UNSPECIFIED,
  val observedSlotDelta: List<Float> = emptyObservedDeltas(),
  val checkInSampleCount: Int = 0,
  val focusSampleCount: Int = 0,
  val lastObservedTimestampMillis: Long? = null,
  val lastDeepFocusEndedAtMillis: Long? = null,
  val lastDeepFocusDurationMinutes: Int = 0,
) {
  val totalObservedSamples: Int
    get() = (checkInSampleCount + focusSampleCount).coerceAtLeast(0)

  val lowEnergyDurationMinutes: Int
    get() {
      val start = lowEnergyStartMinutes ?: return 0
      val end = lowEnergyEndMinutes ?: return 0
      val diff = (end - start).let { if (it <= 0) it + MINUTES_PER_DAY else it }
      return diff.coerceIn(30, 240)
    }

  val sleepsPastMidnight: Boolean
    get() = sleepMinutesFromMidnight < wakeMinutesFromMidnight

  companion object {
    const val MINUTES_PER_DAY = 24 * 60
    const val DEFAULT_WAKE_MINUTES = 6 * 60 + 30
    const val DEFAULT_SLEEP_MINUTES = 23 * 60
    const val DEFAULT_LOW_START_MINUTES = 13 * 60
    const val DEFAULT_LOW_END_MINUTES = 14 * 60 + 30
    const val DEFAULT_LOW_DURATION_MINUTES = 90
    const val PRE_SLEEP_WIND_DOWN_MINUTES = 60
    const val MIN_AGE_YEARS = 13
    const val MAX_AGE_YEARS = 100

    fun emptyObservedDeltas(): List<Float> =
      List(EnergyProfileSlot.SLOTS_PER_DAY) { 0f }

    fun computeLowWindowEnd(startMinutes: Int, durationMinutes: Int): Int {
      val clampedDuration = durationMinutes.coerceIn(30, 240)
      return (startMinutes + clampedDuration) % MINUTES_PER_DAY
    }
  }
}
