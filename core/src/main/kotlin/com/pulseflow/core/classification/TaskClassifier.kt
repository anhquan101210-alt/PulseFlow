package com.pulseflow.core.classification

import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.Task

interface TaskClassifier {
  fun preferredBandFor(load: CognitiveLoad): EnergyBand

  fun requiredRecoveryMinutes(task: Task): Int
}

class DefaultTaskClassifier : TaskClassifier {
  override fun preferredBandFor(load: CognitiveLoad): EnergyBand =
    when (load) {
      CognitiveLoad.DEEP -> EnergyBand.PEAK
      CognitiveLoad.MEDIUM -> EnergyBand.STABLE
      CognitiveLoad.LIGHT -> EnergyBand.LOW
    }

  override fun requiredRecoveryMinutes(task: Task): Int =
    when {
      task.load == CognitiveLoad.DEEP && task.durationMinutes >= 45 -> 15
      task.durationMinutes >= 60 -> 10
      else -> 0
    }
}
