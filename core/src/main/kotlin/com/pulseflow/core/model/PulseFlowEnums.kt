package com.pulseflow.core.model

enum class EnergyBand {
  PEAK,
  STABLE,
  LOW,
}

enum class CheckInFeeling(val observedScore: Float) {
  TIRED(0.25f),
  NORMAL(0.58f),
  ENERGIZED(0.90f),
}

enum class CognitiveLoad {
  DEEP,
  MEDIUM,
  LIGHT,
}

enum class DurationPreset(val minutes: Int) {
  SHORT_25(25),
  MEDIUM_45(45),
  DEEP_90(90),
}

enum class TaskPriority(val weight: Int) {
  LOW(1),
  MEDIUM(2),
  HIGH(3),
  URGENT(4),
}

enum class TaskStatus {
  PENDING,
  SCHEDULED,
  IN_PROGRESS,
  COMPLETED,
  POSTPONED,
}

enum class ReminderOffsetType(val minutesBeforeDeadline: Int?) {
  AT_DEADLINE(0),
  BEFORE_15_MIN(15),
  BEFORE_1_HOUR(60),
  ENERGY_WINDOW(null),
}

enum class DeadlineUrgency {
  NONE,
  ON_TRACK,
  UPCOMING,
  OVERDUE,
}

enum class TaskFilter {
  ACTIVE,
  ALL,
  COMPLETED,
}

enum class TaskSortOrder {
  SMART_PRIORITY,
  DEADLINE,
  IMPORTANCE,
  COGNITIVE_LOAD,
}

enum class ScheduleBlockType {
  TASK,
  RECOVERY_BUFFER,
  FIXED_UNAVAILABLE,
}

enum class FocusSessionResult {
  COMPLETED,
  PARTIAL,
  CANCELLED,
}

enum class SessionOutcome {
  COMPLETED,
  PARTIAL,
  OVERLOADED,
}

enum class FocusTimerMode {
  COUNTDOWN,
  STOPWATCH,
}

enum class RecoveryOptionType {
  RESCHEDULE_TOMORROW,
  CONVERT_TO_LIGHT,
}

enum class ConfidenceStage {
  LEARNING,
  PRELIMINARY,
  PERSONALIZED,
}

enum class Chronotype(val phaseShiftProgress: Float) {
  EARLY_BIRD(-0.07f),
  BALANCED(0f),
  NIGHT_OWL(0.09f),
}

enum class BiologicalSex(val amplitudeNudge: Float, val phaseNudge: Float) {
  UNSPECIFIED(0f, 0f),
  FEMALE(0.01f, -0.015f),
  MALE(0.01f, 0.01f),
  OTHER(0f, 0f),
}

enum class RhythmLearningState {
  INITIAL_ESTIMATE,
  ADAPTING,
  PERSONALIZED,
}
