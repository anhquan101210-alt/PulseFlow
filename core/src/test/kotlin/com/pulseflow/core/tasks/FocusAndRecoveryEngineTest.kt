package com.pulseflow.core.tasks

import com.pulseflow.core.energy.AdaptiveRhythmLearner
import com.pulseflow.core.energy.DefaultEnergyEngine
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.CognitiveLoad
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.FocusSessionRecord
import com.pulseflow.core.model.RecoveryOptionType
import com.pulseflow.core.model.SessionOutcome
import com.pulseflow.core.model.TaskItem
import com.pulseflow.core.model.TaskPriority
import com.pulseflow.core.model.TaskStatus
import com.pulseflow.core.model.UserPreferences
import com.pulseflow.core.time.DefaultJvmTimeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusAndRecoveryEngineTest {

  private val focusLogic = FocusSessionLogic()
  private val recoveryEngine = PlanRecoveryEngine()
  private val fitNowFilter = FitNowFilter()
  private val energyEngine = DefaultEnergyEngine()

  @Test
  fun `FocusSessionLogic suggests 25, 45, 90 minutes and maps outcomes accurately`() {
    val deepTask = sampleTask("1", CognitiveLoad.DEEP, 90)
    val lightTask = sampleTask("2", CognitiveLoad.LIGHT, 45)

    assertEquals(90, focusLogic.suggestedDurationMinutes(deepTask))
    assertEquals(25, focusLogic.suggestedDurationMinutes(lightTask))

    val completed = focusLogic.applyOutcomeToTask(deepTask, SessionOutcome.COMPLETED, 5_000L)
    assertEquals(TaskStatus.COMPLETED, completed.status)

    val partial = focusLogic.applyOutcomeToTask(deepTask, SessionOutcome.PARTIAL, 5_000L)
    assertEquals(TaskStatus.IN_PROGRESS, partial.status)

    val overloaded = focusLogic.applyOutcomeToTask(deepTask, SessionOutcome.OVERLOADED, 5_000L)
    assertEquals(TaskStatus.POSTPONED, overloaded.status)
  }

  @Test
  fun `FocusSessionLogic records stopwatch elapsed seconds accurately`() {
    val task = sampleTask("sw", CognitiveLoad.MEDIUM, 45)
    val record =
      focusLogic.createSessionRecord(
        sessionId = "s-sw",
        task = task,
        plannedMinutes = 13,
        elapsedSeconds = 750,
        startedAtMillis = 1_000L,
        endedAtMillis = 751_000L,
        outcome = SessionOutcome.COMPLETED,
        energyBandAtStart = EnergyBand.STABLE,
      )
    assertEquals(12, record.actualMinutes)
    assertEquals(13, record.plannedMinutes)
  }

  @Test
  fun `PlanRecoveryEngine provides both reschedule tomorrow and convert to light options`() {
    val deepTask = sampleTask("1", CognitiveLoad.DEEP, 90)
    val profile = energyEngine.buildInitialProfile(UserPreferences())
    val tomorrowStart = 1_700_086_400_000L

    val suggestions = recoveryEngine.buildSuggestions(deepTask, profile, tomorrowStart)
    assertEquals(2, suggestions.size)
    assertEquals(RecoveryOptionType.RESCHEDULE_TOMORROW, suggestions[0].optionType)
    assertEquals(RecoveryOptionType.CONVERT_TO_LIGHT, suggestions[1].optionType)

    val rescheduled = recoveryEngine.applyRecovery(deepTask, suggestions[0], 2_000L)
    val rescheduledDeadline = rescheduled.deadlineMillis
    assertTrue(rescheduledDeadline != null && rescheduledDeadline >= tomorrowStart)
    assertEquals(TaskStatus.POSTPONED, rescheduled.status)

    val lightened = recoveryEngine.applyRecovery(deepTask, suggestions[1], 2_000L)
    assertEquals(CognitiveLoad.LIGHT, lightened.load)
    assertEquals(25, lightened.durationMinutes)
  }

  @Test
  fun `FitNowFilter matches current energy band accurately`() {
    val deep = sampleTask("d", CognitiveLoad.DEEP, 90)
    val medium = sampleTask("m", CognitiveLoad.MEDIUM, 45)
    val light = sampleTask("l", CognitiveLoad.LIGHT, 25)
    val shortMedium = sampleTask("sm", CognitiveLoad.MEDIUM, 20)
    val completed = sampleTask("c", CognitiveLoad.DEEP, 45, status = TaskStatus.COMPLETED)

    val all = listOf(deep, medium, light, shortMedium, completed)

    assertEquals(listOf("d"), fitNowFilter.filterMatchingTasks(all, EnergyBand.PEAK).map { it.id })
    assertEquals(listOf("m", "sm"), fitNowFilter.filterMatchingTasks(all, EnergyBand.STABLE).map { it.id })
    assertEquals(listOf("l", "sm"), fitNowFilter.filterMatchingTasks(all, EnergyBand.LOW).map { it.id })
  }

  @Test
  fun `PlanRecoveryEngine selects tomorrow slot strictly within reasonable awake hours`() {
    val nightOwlPrefs =
      UserPreferences(
        wakeMinutesFromMidnight = 9 * 60 + 30, // 09:30 (slot 19)
        sleepMinutesFromMidnight = 1 * 60 + 30, // 01:30 overnight (slot 3)
        chronotype = Chronotype.NIGHT_OWL,
      )
    val profile = energyEngine.buildInitialProfile(nightOwlPrefs)
    val deepTask = sampleTask("night", CognitiveLoad.DEEP, 90)

    val suggestions = recoveryEngine.buildSuggestions(deepTask, profile, 1_700_086_400_000L)
    val reschedule = suggestions.first { it.optionType == RecoveryOptionType.RESCHEDULE_TOMORROW }
    val slotIdx = reschedule.targetSlotIndex!!
    val chosenSlot = profile[slotIdx]
    assertTrue(chosenSlot.isAwake)
    assertTrue("Expected daytime/evening awake slot (>=10), got $slotIdx", slotIdx >= 10)
  }

  @Test
  fun `AdaptiveRhythmLearner clamps deltas within safe bounds across repeated sessions`() {
    val learner = AdaptiveRhythmLearner()
    val timeProvider = DefaultJvmTimeProvider(clockMillis = { 1_700_000_000_000L })
    var deltas = UserPreferences.emptyObservedDeltas()
    val task = sampleTask("clamp", CognitiveLoad.DEEP, 45)

    repeat(25) { idx ->
      val record =
        focusLogic.createSessionRecord(
          sessionId = "s-$idx",
          task = task,
          plannedMinutes = 45,
          elapsedSeconds = 2700,
          startedAtMillis = 1_700_000_000_000L,
          endedAtMillis = 1_700_002_700_000L,
          outcome = SessionOutcome.COMPLETED,
          energyBandAtStart = EnergyBand.PEAK,
        )
      deltas = learner.recordFocusSession(deltas, record, timeProvider)
    }

    assertTrue(deltas.all { it in -EnergyProfileSlot.MAX_LEARNED_DELTA..EnergyProfileSlot.MAX_LEARNED_DELTA })
  }

  @Test
  fun `FitNowFilter filterWithFallback suggests up to 2 light or short tasks when exact match is empty`() {
    val medium = sampleTask("m", CognitiveLoad.MEDIUM, 45)
    val light1 = sampleTask("l1", CognitiveLoad.LIGHT, 15)
    val light2 = sampleTask("l2", CognitiveLoad.LIGHT, 25)
    val shortMed = sampleTask("sm", CognitiveLoad.MEDIUM, 20)

    val resultWithFallback =
      fitNowFilter.filterWithFallback(
        tasks = listOf(medium, light1, light2, shortMed),
        currentBand = EnergyBand.PEAK,
        fallbackLimit = 2,
      )

    assertTrue(resultWithFallback.exactMatches.isEmpty())
    assertEquals(2, resultWithFallback.fallbackSuggestions.size)
    assertEquals(listOf("l1", "l2"), resultWithFallback.fallbackSuggestions.map { it.id })
  }

  private fun sampleTask(
    id: String,
    load: CognitiveLoad,
    duration: Int,
    status: TaskStatus = TaskStatus.PENDING,
  ) =
    TaskItem(
      id = id,
      title = "Task $id",
      load = load,
      durationMinutes = duration,
      priority = TaskPriority.MEDIUM,
      status = status,
      createdAtMillis = 1_000L,
      updatedAtMillis = 1_000L,
    )
}
