package bd.priyosarkar.app.model

import java.util.UUID

enum class ImpactSeverity(val title: String, val amount: Int) {
    MINOR("সামান্য", 10),
    MAJOR("মাঝারি", 50),
    CATASTROPHIC("তীব্র", 200);

    companion object {
        fun valueOfOrMinor(raw: String): ImpactSeverity =
            entries.firstOrNull { it.name == raw } ?: MINOR
    }
}

object ProtestRateCard {
    const val RIDER_DISCOMFORT_SURCHARGE = 250

    fun amount(severity: ImpactSeverity): Int = severity.amount

    fun total(events: List<ImpactEvent>): Int {
        val impactTotal = events.sumOf { amount(it.severity) }
        val hasSeriousImpact = events.any {
            it.severity == ImpactSeverity.MAJOR || it.severity == ImpactSeverity.CATASTROPHIC
        }
        return impactTotal + if (hasSeriousImpact) RIDER_DISCOMFORT_SURCHARGE else 0
    }
}

data class MotionSample(
    val elapsedTime: Double,
    val userAccelerationX: Double,
    val userAccelerationY: Double,
    val userAccelerationZ: Double,
    val gravityX: Double,
    val gravityY: Double,
    val gravityZ: Double,
    val rotationX: Double,
    val rotationY: Double,
    val rotationZ: Double,
    val pitch: Double,
    val roll: Double,
    val yaw: Double,
    val verticalAcceleration: Double,
)

data class LocationSample(
    val elapsedTime: Double,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,
    val horizontalAccuracy: Double,
    val speedMetersPerSecond: Double?,
    val course: Double?,
)

data class ImpactEvent(
    val id: String = UUID.randomUUID().toString(),
    val elapsedTime: Double,
    val severity: ImpactSeverity,
    val impactScore: Int,
    val verticalAcceleration: Double,
    val verticalJerk: Double,
    val latitude: Double?,
    val longitude: Double?,
    val speedMetersPerSecond: Double?,
    val detectorVersion: String,
)

data class RideSummary(
    val id: String,
    val startedAt: Long,
    val endedAt: Long,
    val duration: Double,
    val distanceMeters: Double,
    val events: List<ImpactEvent>,
    val route: List<LocationSample>,
    val motionSampleCount: Int,
    val locationSampleCount: Int,
    val motionCSVRelativePath: String,
    val locationCSVRelativePath: String,
    val detectorVersion: String,
) {
    val protestTotal: Int get() = ProtestRateCard.total(events)
    val minorCount: Int get() = events.count { it.severity == ImpactSeverity.MINOR }
    val majorCount: Int get() = events.count { it.severity == ImpactSeverity.MAJOR }
    val catastrophicCount: Int get() = events.count { it.severity == ImpactSeverity.CATASTROPHIC }
}

data class LiveRideSnapshot(
    val elapsedTime: Double,
    val distanceMeters: Double,
    val events: List<ImpactEvent>,
    val motionSampleCount: Int,
    val estimatedSampleRate: Double,
    val latestVerticalAcceleration: Double,
    val locationAccuracy: Double?,
    val isCalibrating: Boolean,
)
