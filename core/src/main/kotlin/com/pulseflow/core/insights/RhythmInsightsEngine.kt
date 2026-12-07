package com.pulseflow.core.insights

import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.ConfidenceStage
import com.pulseflow.core.model.EnergyLog
import com.pulseflow.core.model.FocusSessionRecord
import com.pulseflow.core.model.SessionOutcome
import com.pulseflow.core.model.Task

data class InsightsSummary(
  val observationDays: Int,
  val confidenceStage: ConfidenceStage,
  val deepCompletionRate: Float?,
  val rescheduleRate: Float?,
  val scheduleAcceptanceRate: Float?,
  val energyFitRate: Float?,
  val totalFocusSessions: Int = 0,
  val totalFocusMinutes: Int = 0,
  val completedSessionCount: Int = 0,
  val partialSessionCount: Int = 0,
  val overloadedSessionCount: Int = 0,
)

interface RhythmInsightsEngine {
  fun confidenceStageFor(observationDays: Int): ConfidenceStage

  fun countObservationDays(
    tasks: List<Task>,
    sessions: List<FocusSessionRecord>,
    energyLogs: List<EnergyLog>,
    activeCheckInTimestampMillis: Long?,
    timeProvider: com.pulseflow.core.time.TimeProvider,
  ): Int

  fun summarize(
    observationDays: Int,
    tasks: List<Task>,
    sessions: List<FocusSessionRecord>,
    energyLogs: List<EnergyLog>,
  ): InsightsSummary
}

class DefaultRhythmInsightsEngine : RhythmInsightsEngine {
  override fun confidenceStageFor(observationDays: Int): ConfidenceStage =
    when {
      observationDays < 5 -> ConfidenceStage.LEARNING
      observationDays < 14 -> ConfidenceStage.PRELIMINARY
      else -> ConfidenceStage.PERSONALIZED
    }

  override fun countObservationDays(
    tasks: List<Task>,
    sessions: List<FocusSessionRecord>,
    energyLogs: List<EnergyLog>,
    activeCheckInTimestampMillis: Long?,
    timeProvider: com.pulseflow.core.time.TimeProvider,
  ): Int {
    val dateKeys = mutableSetOf<com.pulseflow.core.time.LocalDateKey>()
    tasks.forEach { task ->
      dateKeys.add(timeProvider.dateKeyFor(task.createdAtMillis))
      dateKeys.add(timeProvider.dateKeyFor(task.updatedAtMillis))
      task.completedAtMillis?.let { dateKeys.add(timeProvider.dateKeyFor(it)) }
    }
    sessions.forEach { session ->
      dateKeys.add(timeProvider.dateKeyFor(session.startedAtMillis))
      dateKeys.add(timeProvider.dateKeyFor(session.endedAtMillis))
    }
    energyLogs.forEach { log ->
      dateKeys.add(timeProvider.dateKeyFor(log.timestampMillis))
    }
    activeCheckInTimestampMillis?.let { dateKeys.add(timeProvider.dateKeyFor(it)) }
    return dateKeys.size
  }

  override fun summarize(
    observationDays: Int,
    tasks: List<Task>,
    sessions: List<FocusSessionRecord>,
    energyLogs: List<EnergyLog>,
  ): InsightsSummary {
    val stage = confidenceStageFor(observationDays)
    val deepTasks = tasks.filter { it.load == CognitiveLoad.DEEP }
    val deepRate =
      if (observationDays >= 5 && deepTasks.isNotEmpty()) {
        deepTasks.count { it.isCompleted }.toFloat() / deepTasks.size.toFloat()
      } else {
        null
      }

    val completedSessions = sessions.count { it.outcome == SessionOutcome.COMPLETED }
    val partialSessions = sessions.count { it.outcome == SessionOutcome.PARTIAL }
    val overloadedSessions = sessions.count { it.outcome == SessionOutcome.OVERLOADED }
    val totalMinutes = sessions.sumOf { it.actualMinutes }

    val taskById = tasks.associateBy { it.id }
    val energyFit =
      if (observationDays >= 5 && sessions.isNotEmpty()) {
        val alignedCount =
          sessions.count { record ->
            val task = taskById[record.taskId]
            when (task?.load) {
              CognitiveLoad.DEEP -> record.energyBandAtStart == com.pulseflow.core.model.EnergyBand.PEAK
              CognitiveLoad.MEDIUM -> record.energyBandAtStart == com.pulseflow.core.model.EnergyBand.STABLE
              CognitiveLoad.LIGHT -> true
              null -> false
            }
          }
        alignedCount.toFloat() / sessions.size.toFloat()
      } else {
        null
      }

    return InsightsSummary(
      observationDays = observationDays.coerceAtLeast(0),
      confidenceStage = stage,
      deepCompletionRate = deepRate,
      rescheduleRate = null,
      scheduleAcceptanceRate = null,
      energyFitRate = energyFit,
      totalFocusSessions = sessions.size,
      totalFocusMinutes = totalMinutes,
      completedSessionCount = completedSessions,
      partialSessionCount = partialSessions,
      overloadedSessionCount = overloadedSessions,
    )
  }
}
