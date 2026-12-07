package com.pulseflow.core.energy

import com.pulseflow.core.model.CheckInFeeling
import com.pulseflow.core.model.Chronotype
import com.pulseflow.core.model.EnergyBand
import com.pulseflow.core.model.EnergyProfileSlot
import com.pulseflow.core.model.UserPreferences
import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp

interface EnergyEngine {
  fun buildInitialProfile(preferences: UserPreferences): List<EnergyProfileSlot>

  fun buildProfile(
    preferences: UserPreferences,
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): List<EnergyProfileSlot> = buildInitialProfile(preferences)

  fun applyCheckIn(
    profile: List<EnergyProfileSlot>,
    slotIndex: Int,
    feeling: CheckInFeeling,
    alpha: Float = DEFAULT_ALPHA,
  ): List<EnergyProfileSlot>

  fun classifyBand(predictedEnergy: Float): EnergyBand

  companion object {
    const val DEFAULT_ALPHA = 0.25f
    const val PEAK_THRESHOLD = 0.72f
    const val STABLE_THRESHOLD = 0.45f
    const val CONFIDENCE_SAMPLE_K = 4.0f
  }
}

typealias DefaultEnergyEngine = PulseEnergyEngine

class PulseEnergyEngine(
  private val learner: AdaptiveRhythmLearner = AdaptiveRhythmLearner(),
) : EnergyEngine {

  /**
   * Computes system minutes-of-day [0..1439] cleanly from epoch millis and device timezone.
   */
  fun minutesOfDayFor(
    epochMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): Int {
    val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
    return zoned.hour * 60 + zoned.minute
  }

  /**
   * Maps a minute of day [0..1439] onto the 48-slot 30-minute grid (00:00..23:30).
   */
  fun slotIndexForMinutes(minutesOfDay: Int): Int {
    val wrapped = ((minutesOfDay % UserPreferences.MINUTES_PER_DAY) + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
    return (wrapped / EnergyProfileSlot.SLOT_DURATION_MINUTES).coerceIn(0, EnergyProfileSlot.SLOTS_PER_DAY - 1)
  }

  /**
   * Determines currentSlotIndex directly from system epoch millis and ZoneId.
   */
  fun currentSlotIndexFor(
    epochMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): Int = slotIndexForMinutes(minutesOfDayFor(epochMillis, zoneId))

  /**
   * Builds the full 48-slot curve combining physiological baseline estimation
   * (wake/sleep with mod 1440 overnight support, chronotype, optional post-lunch dip,
   * and pre-sleep wind-down) with confidence-weighted, recency-decayed learned adjustments.
   */
  override fun buildInitialProfile(preferences: UserPreferences): List<EnergyProfileSlot> =
    buildPersonalizedProfile(
      preferences = preferences,
      nowMillis = preferences.lastObservedTimestampMillis ?: System.currentTimeMillis(),
    )

  override fun buildProfile(
    preferences: UserPreferences,
    nowMillis: Long,
    zoneId: ZoneId,
  ): List<EnergyProfileSlot> =
    buildPersonalizedProfile(
      preferences = preferences,
      nowMillis = nowMillis,
    )

  fun buildBaselineProfile(preferences: UserPreferences): List<EnergyProfileSlot> {
    val cleanPrefs =
      preferences.copy(
        observedSlotDelta = UserPreferences.emptyObservedDeltas(),
        checkInSampleCount = 0,
        focusSampleCount = 0,
        lastObservedTimestampMillis = null,
      )
    return buildPersonalizedProfile(cleanPrefs, nowMillis = 0L)
  }

  fun buildProfileWithOptions(
    wakeMinutes: Int,
    sleepMinutes: Int,
    chronotype: Chronotype = Chronotype.BALANCED,
    hasAfternoonDip: Boolean = true,
    afternoonDipMinutes: Int = UserPreferences.DEFAULT_LOW_START_MINUTES,
    afternoonDipDurationMinutes: Int = UserPreferences.DEFAULT_LOW_DURATION_MINUTES,
    observedSlotDelta: List<Float> = UserPreferences.emptyObservedDeltas(),
    checkInSampleCount: Int = 0,
    focusSampleCount: Int = 0,
    lastObservedTimestampMillis: Long? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<EnergyProfileSlot> {
    val wrappedWake =
      ((wakeMinutes % UserPreferences.MINUTES_PER_DAY) + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
    val wrappedSleep =
      ((sleepMinutes % UserPreferences.MINUTES_PER_DAY) + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
    val dipStart =
      if (hasAfternoonDip) {
        ((afternoonDipMinutes % UserPreferences.MINUTES_PER_DAY) + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
      } else {
        null
      }
    val dipEnd =
      dipStart?.let { UserPreferences.computeLowWindowEnd(it, afternoonDipDurationMinutes) }
    val prefs =
      UserPreferences(
        wakeMinutesFromMidnight = wrappedWake,
        sleepMinutesFromMidnight = wrappedSleep,
        lowEnergyStartMinutes = dipStart,
        lowEnergyEndMinutes = dipEnd,
        hasCompletedOnboarding = true,
        chronotype = chronotype,
        observedSlotDelta = observedSlotDelta,
        checkInSampleCount = checkInSampleCount,
        focusSampleCount = focusSampleCount,
        lastObservedTimestampMillis = lastObservedTimestampMillis,
      )
    return buildPersonalizedProfile(prefs, nowMillis = nowMillis)
  }

  fun buildPersonalizedProfile(
    preferences: UserPreferences,
    nowMillis: Long = preferences.lastObservedTimestampMillis ?: System.currentTimeMillis(),
  ): List<EnergyProfileSlot> {
    val wakeMinutes =
      ((preferences.wakeMinutesFromMidnight % UserPreferences.MINUTES_PER_DAY) + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
    val sleepMinutes =
      ((preferences.sleepMinutesFromMidnight % UserPreferences.MINUTES_PER_DAY) + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY

    val rawWakeSlot = (wakeMinutes / EnergyProfileSlot.SLOT_DURATION_MINUTES)
      .coerceIn(0, EnergyProfileSlot.SLOTS_PER_DAY - 1)
    val rawSleepSlot = (sleepMinutes / EnergyProfileSlot.SLOT_DURATION_MINUTES)
      .coerceIn(0, EnergyProfileSlot.SLOTS_PER_DAY - 1)
    val wakeSlot = rawWakeSlot
    val sleepSlot =
      if (rawSleepSlot == rawWakeSlot) {
        (rawWakeSlot + 33) % EnergyProfileSlot.SLOTS_PER_DAY
      } else {
        rawSleepSlot
      }

    val agePhaseShift = agePhaseShiftFor(preferences.ageYears)
    val ageAfternoonNudge = ageAfternoonNudgeFor(preferences.ageYears)
    val sexPhaseNudge = preferences.biologicalSex.phaseNudge
    val sexAmpNudge = preferences.biologicalSex.amplitudeNudge
    val totalPhaseShift =
      (preferences.chronotype.phaseShiftProgress + agePhaseShift + sexPhaseNudge)
        .coerceIn(-0.14f, 0.14f)

    val smoothedDeltas = learner.smoothDeltas(preferences.observedSlotDelta)
    val recencyDecay = learner.computeRecencyDecay(preferences.lastObservedTimestampMillis, nowMillis)
    val rawSamples = preferences.totalObservedSamples.toFloat()
    val effectiveSamples =
      if (rawSamples > 0f) {
        rawSamples * recencyDecay
      } else if (smoothedDeltas.any { abs(it) > 0.0001f }) {
        1f * recencyDecay
      } else {
        0f
      }
    val confidenceWeight =
      if (effectiveSamples <= 0f) 0f
      else (effectiveSamples / (effectiveSamples + EnergyEngine.CONFIDENCE_SAMPLE_K)).coerceIn(0f, 1f)
    val sampleConfidenceBoost =
      (effectiveSamples / 16f).coerceIn(0f, 1f) * 0.50f

    val rawSlots =
      (0 until EnergyProfileSlot.SLOTS_PER_DAY).map { slot ->
        val slotMidMinute = slot * EnergyProfileSlot.SLOT_DURATION_MINUTES + 15
        val isAwake = isAwakeSlot(slot, wakeSlot, sleepSlot)
        val awakeSpan = awakeSlotSpan(wakeSlot, sleepSlot).coerceAtLeast(1)
        val offset = awakeOffset(slot, wakeSlot)
        val progress = offset.toFloat() / awakeSpan.toFloat()

        val inPostLunchDip =
          isAwake &&
            isInsideCircularWindow(
              minute = slotMidMinute,
              startMinutes = preferences.lowEnergyStartMinutes,
              endMinutes = preferences.lowEnergyEndMinutes,
            )
        val inPreSleepWindDown = isAwake && progress >= PRE_SLEEP_WIND_DOWN_START

        val baselineEnergy =
          if (!isAwake) {
            0.14f
          } else {
            computeAwakeBaseline(
              progress = progress,
              totalPhaseShift = totalPhaseShift,
              chronotype = preferences.chronotype,
              ageAfternoonNudge = ageAfternoonNudge,
              sexAmplitudeNudge = sexAmpNudge,
              slotMidMinute = slotMidMinute,
              lowStartMinutes = preferences.lowEnergyStartMinutes,
              lowEndMinutes = preferences.lowEnergyEndMinutes,
            )
          }

        val rawSlotDelta = smoothedDeltas.getOrElse(slot) { 0f }
        val learnedAdjustment =
          (rawSlotDelta * recencyDecay * confidenceWeight)
            .coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA)
        val rawPredicted = (baselineEnergy + learnedAdjustment).coerceIn(0.05f, 0.98f)
        val localConfidenceBoost = (abs(learnedAdjustment) * 0.8f).coerceIn(0f, 0.20f)
        val confidence =
          ((if (isAwake) 0.22f else 0.12f) + sampleConfidenceBoost + localConfidenceBoost)
            .coerceIn(0f, 0.96f)

        SlotComputation(
          slotIndex = slot,
          baselineEnergy = baselineEnergy,
          learnedDelta = learnedAdjustment,
          rawPredicted = rawPredicted,
          confidence = confidence,
          isAwake = isAwake,
          inPostLunchDip = inPostLunchDip,
          inPreSleepWindDown = inPreSleepWindDown,
        )
      }

    // 3-tap circular curve smoothing (wrapping 23:30 seamlessly back to 00:00)
    return rawSlots.mapIndexed { idx, current ->
      val prev = rawSlots[(idx - 1 + EnergyProfileSlot.SLOTS_PER_DAY) % EnergyProfileSlot.SLOTS_PER_DAY]
      val next = rawSlots[(idx + 1) % EnergyProfileSlot.SLOTS_PER_DAY]
      val finalEnergy =
        if (!current.isAwake && !prev.isAwake && !next.isAwake) {
          current.rawPredicted
        } else {
          (prev.rawPredicted * 0.14f + current.rawPredicted * 0.72f + next.rawPredicted * 0.14f)
            .coerceIn(0.05f, 0.98f)
        }
      val band = classifyBand(finalEnergy)
      val isRelaxation =
        band == EnergyBand.LOW ||
          !current.isAwake ||
          current.inPostLunchDip ||
          current.inPreSleepWindDown

      EnergyProfileSlot(
        slotIndex = current.slotIndex,
        predictedEnergy = finalEnergy,
        confidence = current.confidence,
        band = band,
        baselineEnergy = current.baselineEnergy,
        learnedDelta = current.learnedDelta,
        isRelaxationWindow = isRelaxation,
        isAwake = current.isAwake,
      )
    }
  }

  override fun applyCheckIn(
    profile: List<EnergyProfileSlot>,
    slotIndex: Int,
    feeling: CheckInFeeling,
    alpha: Float,
  ): List<EnergyProfileSlot> {
    require(profile.size == EnergyProfileSlot.SLOTS_PER_DAY) {
      "Profile must contain exactly ${EnergyProfileSlot.SLOTS_PER_DAY} slots"
    }
    require(slotIndex in 0 until EnergyProfileSlot.SLOTS_PER_DAY) {
      "slotIndex must be in 0..${EnergyProfileSlot.SLOTS_PER_DAY - 1}"
    }
    val clampedAlpha = alpha.coerceIn(0.05f, 0.5f)
    val observed = feeling.observedScore

    return profile.map { slot ->
      val distance = circularSlotDistance(slot.slotIndex, slotIndex)
      val weight =
        when (distance) {
          0 -> clampedAlpha
          1 -> clampedAlpha * 0.45f
          else -> 0f
        }
      if (weight <= 0f) {
        slot
      } else {
        val updatedEnergy = (weight * observed + (1f - weight) * slot.predictedEnergy)
          .coerceIn(0f, 1f)
        val updatedConfidence = (slot.confidence + 0.08f * (weight / clampedAlpha)).coerceIn(0f, 1f)
        val updatedBand = classifyBand(updatedEnergy)
        slot.copy(
          predictedEnergy = updatedEnergy,
          confidence = updatedConfidence,
          band = updatedBand,
          isRelaxationWindow = updatedBand == EnergyBand.LOW || !slot.isAwake,
        )
      }
    }
  }

  override fun classifyBand(predictedEnergy: Float): EnergyBand =
    when {
      predictedEnergy >= EnergyEngine.PEAK_THRESHOLD -> EnergyBand.PEAK
      predictedEnergy >= EnergyEngine.STABLE_THRESHOLD -> EnergyBand.STABLE
      else -> EnergyBand.LOW
    }

  private fun computeAwakeBaseline(
    progress: Float,
    totalPhaseShift: Float,
    chronotype: Chronotype,
    ageAfternoonNudge: Float,
    sexAmplitudeNudge: Float,
    slotMidMinute: Int,
    lowStartMinutes: Int?,
    lowEndMinutes: Int?,
  ): Float {
    val bioProgress = (progress - totalPhaseShift).coerceIn(0f, 1f)

    val morningAmp =
      when (chronotype) {
        Chronotype.EARLY_BIRD -> 0.37f
        Chronotype.BALANCED -> 0.35f
        Chronotype.NIGHT_OWL -> 0.32f
      } + sexAmplitudeNudge

    val afternoonAmp =
      when (chronotype) {
        Chronotype.EARLY_BIRD -> 0.17f
        Chronotype.BALANCED -> 0.22f
        Chronotype.NIGHT_OWL -> 0.27f
      } + ageAfternoonNudge

    val morningGaussian = gaussian(bioProgress, center = 0.24f, sigma = 0.15f)
    val afternoonGaussian = gaussian(bioProgress, center = 0.67f, sigma = 0.15f)

    var energy = 0.50f + morningAmp * morningGaussian + afternoonAmp * afternoonGaussian

    // Wake inertia ramp right after waking (first ~8% of awake span)
    if (progress < 0.09f) {
      val t = smoothstep(0f, 0.09f, progress)
      energy = lerp(0.49f, energy, t)
    }

    // Pre-sleep relaxation wind-down (final ~16% of awake span)
    if (progress > 0.80f) {
      val t = smoothstep(0.80f, 1f, progress)
      energy = lerp(energy, 0.28f, t)
    }

    // Optional post-lunch low dip trough
    if (lowStartMinutes != null && lowEndMinutes != null) {
      val dipStrength =
        postLunchDipStrength(
          minute = slotMidMinute,
          startMinutes = lowStartMinutes,
          endMinutes = lowEndMinutes,
        )
      if (dipStrength > 0f) {
        val dipTarget = 0.30f
        energy = lerp(energy, minOf(energy, dipTarget), dipStrength)
      }
    }

    return energy.coerceIn(0.10f, 0.95f)
  }

  private fun agePhaseShiftFor(ageYears: Int?): Float =
    when {
      ageYears == null -> 0f
      ageYears < 25 -> 0.035f
      ageYears <= 50 -> 0f
      else -> -0.035f
    }

  private fun ageAfternoonNudgeFor(ageYears: Int?): Float =
    when {
      ageYears == null -> 0f
      ageYears < 25 -> 0.025f
      ageYears > 55 -> -0.02f
      else -> 0f
    }

  private fun postLunchDipStrength(
    minute: Int,
    startMinutes: Int,
    endMinutes: Int,
  ): Float {
    val span = ((endMinutes - startMinutes + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY)
      .coerceAtLeast(30)
    val shoulder = 20
    val offset = (minute - startMinutes + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY

    return when {
      offset in 0..span -> {
        val u = offset.toFloat() / span.toFloat()
        // Smooth raised-cosine trough that keeps core window deeply relaxed
        val bell = (0.5f - 0.5f * cos(2.0 * PI * u)).toFloat()
        (0.78f + 0.22f * bell).coerceIn(0f, 1f)
      }
      offset in (UserPreferences.MINUTES_PER_DAY - shoulder) until UserPreferences.MINUTES_PER_DAY -> {
        val dist = UserPreferences.MINUTES_PER_DAY - offset
        0.35f * (1f - dist.toFloat() / shoulder.toFloat())
      }
      offset in (span + 1)..(span + shoulder) -> {
        val dist = offset - span
        0.35f * (1f - dist.toFloat() / shoulder.toFloat())
      }
      else -> 0f
    }
  }

  private fun isInsideCircularWindow(
    minute: Int,
    startMinutes: Int?,
    endMinutes: Int?,
  ): Boolean {
    if (startMinutes == null || endMinutes == null) return false
    val span = (endMinutes - startMinutes + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
    if (span == 0) return false
    val offset = (minute - startMinutes + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
    return offset < span
  }

  private fun gaussian(x: Float, center: Float, sigma: Float): Float {
    val d = (x - center) / sigma
    return exp((-0.5f * d * d).toDouble()).toFloat()
  }

  private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
  }

  private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

  private fun circularSlotDistance(a: Int, b: Int): Int {
    val direct = abs(a - b)
    return minOf(direct, EnergyProfileSlot.SLOTS_PER_DAY - direct)
  }

  private fun isAwakeSlot(slot: Int, wakeSlot: Int, sleepSlot: Int): Boolean =
    if (wakeSlot <= sleepSlot) {
      slot in wakeSlot until sleepSlot
    } else {
      slot >= wakeSlot || slot < sleepSlot
    }

  private fun awakeSlotSpan(wakeSlot: Int, sleepSlot: Int): Int =
    if (wakeSlot <= sleepSlot) {
      sleepSlot - wakeSlot
    } else {
      (EnergyProfileSlot.SLOTS_PER_DAY - wakeSlot) + sleepSlot
    }

  private fun awakeOffset(slot: Int, wakeSlot: Int): Int =
    if (slot >= wakeSlot) {
      slot - wakeSlot
    } else {
      (EnergyProfileSlot.SLOTS_PER_DAY - wakeSlot) + slot
    }

  private data class SlotComputation(
    val slotIndex: Int,
    val baselineEnergy: Float,
    val learnedDelta: Float,
    val rawPredicted: Float,
    val confidence: Float,
    val isAwake: Boolean,
    val inPostLunchDip: Boolean,
    val inPreSleepWindDown: Boolean,
  )

  private companion object {
    const val PRE_SLEEP_WIND_DOWN_START = 0.86f
  }
}
