package bd.priyosarkar.app.detect

import bd.priyosarkar.app.model.ImpactEvent
import bd.priyosarkar.app.model.ImpactSeverity
import bd.priyosarkar.app.model.LocationSample
import bd.priyosarkar.app.model.MotionSample
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

data class DetectionConfiguration(
    val version: String = "motorcycle-rule-v0.1",
    val calibrationDuration: Double = 3.0,
    val smoothingAlpha: Double = 0.35,
    val minimumAccelerationThreshold: Double = 6.5,
    val minimumJerkThreshold: Double = 55.0,
    val accelerationNoiseMultiplier: Double = 5.0,
    val jerkNoiseMultiplier: Double = 5.0,
    val refractoryPeriod: Double = 0.65,
    val minimumMovingSpeed: Double = 1.5,
    val maximumLocationAge: Double = 5.0,
) {
    companion object {
        val Default = DetectionConfiguration()
    }
}

private class ExponentialNoiseEstimate {
    private var mean = 0.0
    private var variance = 1.0
    private var hasValue = false
    private val alpha = 0.015

    val meanValue: Double get() = mean

    val standardDeviation: Double get() = sqrt(max(variance, 0.01))

    fun add(value: Double) {
        if (!hasValue) {
            mean = value
            variance = 1.0
            hasValue = true
            return
        }
        val difference = value - mean
        mean += alpha * difference
        variance = (1 - alpha) * (variance + alpha * difference * difference)
    }
}

class ImpactDetector(private val configuration: DetectionConfiguration = DetectionConfiguration.Default) {
    private var previousElapsedTime: Double? = null
    private var previousFilteredAcceleration = 0.0
    private var accelerationNoise = ExponentialNoiseEstimate()
    private var jerkNoise = ExponentialNoiseEstimate()
    private var lastEventTime = Double.NEGATIVE_INFINITY

    fun process(sample: MotionSample, nearestLocation: LocationSample?): ImpactEvent? {
        val previousTime = previousElapsedTime
        if (previousTime == null) {
            previousElapsedTime = sample.elapsedTime
            previousFilteredAcceleration = sample.verticalAcceleration
            return null
        }

        val deltaTime = sample.elapsedTime - previousTime
        previousElapsedTime = sample.elapsedTime

        if (deltaTime <= 0.002 || deltaTime >= 0.1) {
            previousFilteredAcceleration = sample.verticalAcceleration
            return null
        }

        val filteredAcceleration =
            configuration.smoothingAlpha * sample.verticalAcceleration +
                (1 - configuration.smoothingAlpha) * previousFilteredAcceleration
        val verticalJerk = (filteredAcceleration - previousFilteredAcceleration) / deltaTime
        previousFilteredAcceleration = filteredAcceleration

        val accelerationMagnitude = abs(filteredAcceleration)
        val jerkMagnitude = abs(verticalJerk)

        val accelerationThreshold = max(
            configuration.minimumAccelerationThreshold,
            accelerationNoise.meanValue + configuration.accelerationNoiseMultiplier * accelerationNoise.standardDeviation,
        )
        val jerkThreshold = max(
            configuration.minimumJerkThreshold,
            jerkNoise.meanValue + configuration.jerkNoiseMultiplier * jerkNoise.standardDeviation,
        )

        val isCalibrating = sample.elapsedTime < configuration.calibrationDuration
        val isInsideRefractoryWindow = sample.elapsedTime - lastEventTime < configuration.refractoryPeriod
        val isKnownToBeStationary = nearestLocation?.speedMetersPerSecond?.let {
            it < configuration.minimumMovingSpeed
        } ?: false

        val isCandidate = !isCalibrating &&
            !isInsideRefractoryWindow &&
            !isKnownToBeStationary &&
            accelerationMagnitude >= accelerationThreshold &&
            jerkMagnitude >= jerkThreshold

        if (!isCandidate) {
            val isLikelyBaseline =
                accelerationMagnitude < accelerationThreshold && jerkMagnitude < jerkThreshold
            if (isLikelyBaseline || isCalibrating) {
                accelerationNoise.add(accelerationMagnitude)
                jerkNoise.add(jerkMagnitude)
            }
            return null
        }

        lastEventTime = sample.elapsedTime

        val accelerationRatio = accelerationMagnitude / accelerationThreshold
        val jerkRatio = jerkMagnitude / jerkThreshold
        val rawScore = 25 * accelerationRatio + 20 * jerkRatio
        val score = rawScore.toInt().coerceIn(1, 100)
        val severity = when {
            score < 55 -> ImpactSeverity.MINOR
            score < 78 -> ImpactSeverity.MAJOR
            else -> ImpactSeverity.CATASTROPHIC
        }

        val usableLocation = nearestLocation?.takeIf {
            abs(sample.elapsedTime - it.elapsedTime) <= configuration.maximumLocationAge
        }

        return ImpactEvent(
            id = Random.nextLong().toString() + "-" + sample.elapsedTime.toLong(),
            elapsedTime = sample.elapsedTime,
            severity = severity,
            impactScore = score,
            verticalAcceleration = filteredAcceleration,
            verticalJerk = verticalJerk,
            latitude = usableLocation?.latitude,
            longitude = usableLocation?.longitude,
            speedMetersPerSecond = usableLocation?.speedMetersPerSecond,
            detectorVersion = configuration.version,
        )
    }
}
