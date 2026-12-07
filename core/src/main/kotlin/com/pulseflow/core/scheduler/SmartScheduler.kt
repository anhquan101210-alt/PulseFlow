package com.pulseflow.core.scheduler

import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.ScheduleBlock
import com.pulseflow.core.model.Task

data class SchedulerWeights(
  val energyFitWeight: Float = 0.45f,
  val taskFitWeight: Float = 0.25f,
  val urgencyWeight: Float = 0.20f,
  val disruptionPenaltyWeight: Float = 0.15f,
)

data class ScheduleProposal(
  val blocks: List<ScheduleBlock>,
  val unscheduledTaskIds: List<String>,
)

data class LowerLoadProposal(
  val proposedBlocks: List<ScheduleBlock>,
  val deferredTaskIds: List<String>,
  val promotedLightTaskIds: List<String>,
  val summaryKey: String,
)

interface SmartScheduler {
  fun generateSchedule(
    tasks: List<Task>,
    energyProfile: List<EnergyProfileSlot>,
    existingBlocks: List<ScheduleBlock>,
    dayStartMillis: Long,
    weights: SchedulerWeights = SchedulerWeights(),
  ): ScheduleProposal

  fun proposeLowerLoad(
    tasks: List<Task>,
    currentBlocks: List<ScheduleBlock>,
    energyProfile: List<EnergyProfileSlot>,
    nowMillis: Long,
  ): LowerLoadProposal
}
