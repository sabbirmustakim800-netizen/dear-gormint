package bd.priyosarkar.app

import bd.priyosarkar.app.detect.ImpactDetector
import bd.priyosarkar.app.model.ImpactEvent
import bd.priyosarkar.app.model.ImpactSeverity
import bd.priyosarkar.app.model.LocationSample
import bd.priyosarkar.app.model.MotionSample
import bd.priyosarkar.app.model.ProtestRateCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ImpactDetectorTest {
    private fun motion(elapsed: Double, vertical: Double) = MotionSample(
        elapsedTime = elapsed,
        userAccelerationX = 0.0, userAccelerationY = 0.0, userAccelerationZ = 0.0,
        gravityX = 0.0, gravityY = 0.0, gravityZ = -1.0,
        rotationX = 0.0, rotationY = 0.0, rotationZ = 0.0,
        pitch = 0.0, roll = 0.0, yaw = 0.0,
        verticalAcceleration = vertical,
    )

    private fun location(elapsed: Double, speed: Double) = LocationSample(
        elapsedTime = elapsed,
        latitude = 23.8103, longitude = 90.4125,
        altitude = 8.0, horizontalAccuracy = 5.0,
        speedMetersPerSecond = speed, course = 0.0,
    )

    @Test
    fun ignoresCalibrationAndDetectsSharpMovingImpact() {
        val detector = ImpactDetector()
        var detected: ImpactEvent? = null

        for (index in 0 until 400) {
            val elapsed = index / 100.0
            val baseline = motion(elapsed, if (index % 2 == 0) 0.18 else -0.18)
            assertNull(detector.process(baseline, location(elapsed, 8.0)))
        }

        val impactValues = listOf(0.2, 24.0, -20.0, 2.0)
        for ((index, value) in impactValues.withIndex()) {
            val elapsed = 4.0 + index / 100.0
            val event = detector.process(motion(elapsed, value), location(elapsed, 8.0))
            if (detected == null) detected = event
        }

        assertNotNull(detected)
        assertEquals("motorcycle-rule-v0.1", detected?.detectorVersion)
    }

    @Test
    fun suppressesKnownStationaryImpact() {
        val detector = ImpactDetector()
        var detected: ImpactEvent? = null

        for (index in 0 until 400) {
            val elapsed = index / 100.0
            detector.process(motion(elapsed, 0.1), location(elapsed, 0.0))
        }
        for ((index, value) in listOf(0.0, 24.0, -20.0).withIndex()) {
            val elapsed = 4.0 + index / 100.0
            if (detected == null) {
                detected = detector.process(motion(elapsed, value), location(elapsed, 0.0))
            }
        }
        assertNull(detected)
    }

    @Test
    fun rateCardUsesOneDeterministicCalculation() {
        val events = listOf(ImpactSeverity.MINOR, ImpactSeverity.MAJOR, ImpactSeverity.CATASTROPHIC).map { severity ->
            ImpactEvent(
                elapsedTime = 5.0,
                severity = severity,
                impactScore = 60,
                verticalAcceleration = 10.0,
                verticalJerk = 100.0,
                latitude = null,
                longitude = null,
                speedMetersPerSecond = null,
                detectorVersion = "test",
            )
        }
        assertEquals(10 + 50 + 200 + 250, ProtestRateCard.total(events))
    }
}
