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

class PulseEnergyEngine(
  private val learner: AdaptiveRhythmLearner = AdaptiveRhythmLearner(),
) : EnergyEngine {

  private val cacheLock = Any()
  private val profileCache =
    object : LinkedHashMap<ProfileCacheKey, List<EnergyProfileSlot>>(MAX_CACHE_ENTRIES + 1, 0.75f, true) {
      override fun removeEldestEntry(eldest: MutableMap.MutableEntry<ProfileCacheKey, List<EnergyProfileSlot>>?): Boolean =
        size > MAX_CACHE_ENTRIES
    }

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
    val wrapped = wrapMinutes(minutesOfDay)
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
   * Circular distance in minutes from [minutesOfDay] forward until user's sleep time (mod 1440).
   */
  fun minutesUntilSleep(
    minutesOfDay: Int,
    sleepMinutesFromMidnight: Int,
  ): Int {
    val wrappedMinute = wrapMinutes(minutesOfDay)
    val wrappedSleep = wrapMinutes(sleepMinutesFromMidnight)
    return (wrappedSleep - wrappedMinute + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
  }

  /**
   * Returns true when the current system minute is within the final 60 awake minutes
   * before [UserPreferences.sleepMinutesFromMidnight] (with full overnight mod-1440 wrap).
   */
  fun isInPreSleepWindDownWindow(
    minutesOfDay: Int,
    preferences: UserPreferences,
    windDownMinutes: Int = UserPreferences.PRE_SLEEP_WIND_DOWN_MINUTES,
  ): Boolean {
    val wrappedMinute = wrapMinutes(minutesOfDay)
    val wrappedWake = wrapMinutes(preferences.wakeMinutesFromMidnight)
    val wrappedSleep = wrapMinutes(preferences.sleepMinutesFromMidnight)
    val awakeSpanMinutes =
      ((wrappedSleep - wrappedWake + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY)
        .let { if (it == 0) 16 * 60 + 30 else it }
    val offsetFromWake = (wrappedMinute - wrappedWake + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY
    if (offsetFromWake >= awakeSpanMinutes) return false
    val remainingAwake = awakeSpanMinutes - offsetFromWake
    return remainingAwake in 1..windDownMinutes.coerceIn(15, 180)
  }

  /**
   * Returns true if a deep focus session (>= 45 minutes) ended recently enough to trigger recovery.
   */
  fun isInPostFocusRecoveryWindow(
    preferences: UserPreferences,
    nowMillis: Long,
    recentDeepFocusEndedAtMillis: Long? = preferences.lastDeepFocusEndedAtMillis,
    recentDeepFocusDurationMinutes: Int = preferences.lastDeepFocusDurationMinutes,
  ): Boolean {
    val endedAt = recentDeepFocusEndedAtMillis ?: return false
    if (recentDeepFocusDurationMinutes < DEEP_FOCUS_RECOVERY_THRESHOLD_MINUTES) return false
    val elapsedMinutes = (nowMillis - endedAt) / 60_000L
    return elapsedMinutes in 0L..POST_FOCUS_RECOVERY_HORIZON_MINUTES
  }

  override fun buildInitialProfile(preferences: UserPreferences): List<EnergyProfileSlot> =
    buildPersonalizedProfile(
      preferences = preferences,
      nowMillis = preferences.lastObservedTimestampMillis ?: System.currentTimeMillis(),
      zoneId = ZoneId.systemDefault(),
    )

  override fun buildProfile(
    preferences: UserPreferences,
    nowMillis: Long,
    zoneId: ZoneId,
  ): List<EnergyProfileSlot> =
    buildPersonalizedProfile(
      preferences = preferences,
      nowMillis = nowMillis,
      zoneId = zoneId,
    )

  fun buildBaselineProfile(preferences: UserPreferences): List<EnergyProfileSlot> {
    val cleanPrefs =
      preferences.copy(
        observedSlotDelta = UserPreferences.emptyObservedDeltas(),
        checkInSampleCount = 0,
        focusSampleCount = 0,
        lastObservedTimestampMillis = null,
        lastDeepFocusEndedAtMillis = null,
        lastDeepFocusDurationMinutes = 0,
      )
    return buildPersonalizedProfile(cleanPrefs, nowMillis = 0L, zoneId = ZoneId.systemDefault())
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
    lastDeepFocusEndedAtMillis: Long? = null,
    lastDeepFocusDurationMinutes: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): List<EnergyProfileSlot> {
    val wrappedWake = wrapMinutes(wakeMinutes)
    val wrappedSleep = wrapMinutes(sleepMinutes)
    val dipStart = if (hasAfternoonDip) wrapMinutes(afternoonDipMinutes) else null
    val dipEnd = dipStart?.let { UserPreferences.computeLowWindowEnd(it, afternoonDipDurationMinutes) }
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
        lastDeepFocusEndedAtMillis = lastDeepFocusEndedAtMillis,
        lastDeepFocusDurationMinutes = lastDeepFocusDurationMinutes,
      )
    return buildPersonalizedProfile(prefs, nowMillis = nowMillis, zoneId = zoneId)
  }

  /**
   * Builds the full 48-slot curve with O(48) memoization cache, circular 48-slot smoothing
   * across midnight (23:30 <-> 00:00), exponential recency decay, 60-minute pre-sleep wind-down,
   * and post-deep-focus recovery dip.
   */
  fun buildPersonalizedProfile(
    preferences: UserPreferences,
    nowMillis: Long = preferences.lastObservedTimestampMillis ?: System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    recentDeepFocusEndedAtMillis: Long? = preferences.lastDeepFocusEndedAtMillis,
    recentDeepFocusDurationMinutes: Int = preferences.lastDeepFocusDurationMinutes,
  ): List<EnergyProfileSlot> {
    val wakeMinutes = wrapMinutes(preferences.wakeMinutesFromMidnight)
    val sleepMinutes = wrapMinutes(preferences.sleepMinutesFromMidnight)
    val normalizedDeltas = learner.normalizeDeltas(preferences.observedSlotDelta)

    val deepFocusActive =
      recentDeepFocusEndedAtMillis != null &&
        recentDeepFocusDurationMinutes >= DEEP_FOCUS_RECOVERY_THRESHOLD_MINUTES &&
        (nowMillis - recentDeepFocusEndedAtMillis) in 0L..(POST_FOCUS_RECOVERY_HORIZON_MINUTES * 60_000L)

    val recencyBucket =
      if (preferences.lastObservedTimestampMillis != null && nowMillis > 0L) {
        (nowMillis - preferences.lastObservedTimestampMillis).coerceAtLeast(0L) / RECENCY_CACHE_BUCKET_MILLIS
      } else {
        -1L
      }

    val postFocusBucket =
      if (deepFocusActive) {
        val endedAt = checkNotNull(recentDeepFocusEndedAtMillis)
        val endSlot = currentSlotIndexFor(endedAt, zoneId)
        val elapsedBand = ((nowMillis - endedAt) / (15L * 60_000L)).toInt()
        (endSlot shl 8) or elapsedBand
      } else {
        -1
      }

    val cacheKey =
      ProfileCacheKey(
        wakeMinutes = wakeMinutes,
        sleepMinutes = sleepMinutes,
        lowStartMinutes = preferences.lowEnergyStartMinutes,
        lowEndMinutes = preferences.lowEnergyEndMinutes,
        chronotype = preferences.chronotype,
        ageYears = preferences.ageYears,
        biologicalSex = preferences.biologicalSex,
        observedSlotDelta = normalizedDeltas,
        checkInSampleCount = preferences.checkInSampleCount,
        focusSampleCount = preferences.focusSampleCount,
        lastObservedTimestampMillis = preferences.lastObservedTimestampMillis,
        recencyBucket = recencyBucket,
        postFocusBucket = postFocusBucket,
        deepFocusDurationBucket = if (deepFocusActive) recentDeepFocusDurationMinutes else 0,
      )

    synchronized(cacheLock) {
      profileCache[cacheKey]?.let { cached -> return cached }
    }

    val computed =
      computePersonalizedProfileUncached(
        preferences = preferences,
        wakeMinutes = wakeMinutes,
        sleepMinutes = sleepMinutes,
        normalizedDeltas = normalizedDeltas,
        nowMillis = nowMillis,
        zoneId = zoneId,
        recentDeepFocusEndedAtMillis = if (deepFocusActive) recentDeepFocusEndedAtMillis else null,
        recentDeepFocusDurationMinutes = if (deepFocusActive) recentDeepFocusDurationMinutes else 0,
      )

    synchronized(cacheLock) {
      profileCache[cacheKey] = computed
    }
    return computed
  }

  private fun computePersonalizedProfileUncached(
    preferences: UserPreferences,
    wakeMinutes: Int,
    sleepMinutes: Int,
    normalizedDeltas: List<Float>,
    nowMillis: Long,
    zoneId: ZoneId,
    recentDeepFocusEndedAtMillis: Long?,
    recentDeepFocusDurationMinutes: Int,
  ): List<EnergyProfileSlot> {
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

    val smoothedDeltas = learner.smoothDeltas(normalizedDeltas)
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

    val postFocusDipBySlot =
      computePostFocusRecoveryDip(
        endedAtMillis = recentDeepFocusEndedAtMillis,
        durationMinutes = recentDeepFocusDurationMinutes,
        nowMillis = nowMillis,
        zoneId = zoneId,
      )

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
        val distToSleep = minutesUntilSleep(slotMidMinute, sleepMinutes)
        val inPreSleepWindDown =
          isAwake && (progress >= PRE_SLEEP_WIND_DOWN_START || distToSleep in 1..UserPreferences.PRE_SLEEP_WIND_DOWN_MINUTES)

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
              inPreSleepWindDown = inPreSleepWindDown,
            )
          }

        val rawSlotDelta = smoothedDeltas.getOrElse(slot) { 0f }
        val learnedAdjustment =
          (rawSlotDelta * recencyDecay * confidenceWeight)
            .coerceIn(-EnergyProfileSlot.MAX_LEARNED_DELTA, EnergyProfileSlot.MAX_LEARNED_DELTA)
        val postFocusDip = if (isAwake) postFocusDipBySlot[slot] else 0f
        val rawPredicted = (baselineEnergy + learnedAdjustment - postFocusDip).coerceIn(0.05f, 0.98f)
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
          inPostFocusRecovery = postFocusDip >= 0.08f,
        )
      }

    // 3-tap circular smoothing on the 48-slot ring so 23:30 <-> 00:00 crosses seamlessly.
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
          current.inPreSleepWindDown ||
          current.inPostFocusRecovery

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

  private fun computePostFocusRecoveryDip(
    endedAtMillis: Long?,
    durationMinutes: Int,
    nowMillis: Long,
    zoneId: ZoneId,
  ): FloatArray {
    val dips = FloatArray(EnergyProfileSlot.SLOTS_PER_DAY)
    if (endedAtMillis == null || durationMinutes < DEEP_FOCUS_RECOVERY_THRESHOLD_MINUTES) return dips
    val elapsedMinutes = (nowMillis - endedAtMillis) / 60_000L
    if (elapsedMinutes !in 0L..POST_FOCUS_RECOVERY_HORIZON_MINUTES) return dips

    val recoveryScale =
      (1f - (elapsedMinutes.toFloat() / POST_FOCUS_RECOVERY_HORIZON_MINUTES.toFloat()) * 0.65f)
        .coerceIn(0.25f, 1f)
    val durationBoost = if (durationMinutes >= 75) 1.2f else 1f
    val endedSlot = currentSlotIndexFor(endedAtMillis, zoneId)
    val nextSlot1 = (endedSlot + 1) % EnergyProfileSlot.SLOTS_PER_DAY
    val nextSlot2 = (endedSlot + 2) % EnergyProfileSlot.SLOTS_PER_DAY

    dips[endedSlot] = (0.10f * recoveryScale * durationBoost).coerceAtMost(0.18f)
    dips[nextSlot1] = (0.15f * recoveryScale * durationBoost).coerceAtMost(0.22f)
    dips[nextSlot2] = (0.09f * recoveryScale * durationBoost).coerceAtMost(0.14f)
    return dips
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
    inPreSleepWindDown: Boolean,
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

    // Pre-sleep relaxation wind-down (final 60m or ~16% of awake span)
    if (progress > 0.80f || inPreSleepWindDown) {
      val t = if (progress > 0.80f) smoothstep(0.80f, 1f, progress) else 0.72f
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

  private fun wrapMinutes(minutes: Int): Int =
    ((minutes % UserPreferences.MINUTES_PER_DAY) + UserPreferences.MINUTES_PER_DAY) % UserPreferences.MINUTES_PER_DAY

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

  private data class ProfileCacheKey(
    val wakeMinutes: Int,
    val sleepMinutes: Int,
    val lowStartMinutes: Int?,
    val lowEndMinutes: Int?,
    val chronotype: Chronotype,
    val ageYears: Int?,
    val biologicalSex: com.pulseflow.core.model.BiologicalSex,
    val observedSlotDelta: List<Float>,
    val checkInSampleCount: Int,
    val focusSampleCount: Int,
    val lastObservedTimestampMillis: Long?,
    val recencyBucket: Long,
    val postFocusBucket: Int,
    val deepFocusDurationBucket: Int,
  )

  private data class SlotComputation(
    val slotIndex: Int,
    val baselineEnergy: Float,
    val learnedDelta: Float,
    val rawPredicted: Float,
    val confidence: Float,
    val isAwake: Boolean,
    val inPostLunchDip: Boolean,
    val inPreSleepWindDown: Boolean,
    val inPostFocusRecovery: Boolean,
  )

  companion object {
    private const val PRE_SLEEP_WIND_DOWN_START = 0.86f
    private const val RECENCY_CACHE_BUCKET_MILLIS = 60_000L
    const val DEEP_FOCUS_RECOVERY_THRESHOLD_MINUTES = 45
    private const val POST_FOCUS_RECOVERY_HORIZON_MINUTES = 90L
    private const val MAX_CACHE_ENTRIES = 16
  }
}
