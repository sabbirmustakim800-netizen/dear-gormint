package bd.priyosarkar.app.data

import android.content.Context
import bd.priyosarkar.app.model.LocationSample
import bd.priyosarkar.app.model.MotionSample
import java.io.BufferedWriter
import java.io.File
import java.io.FileWriter
import java.util.Locale
import java.util.UUID

object RideFileSystem {
    fun rootDirectory(context: Context): File {
        val root = File(context.filesDir, "PriyoSarkar")
        if (!root.exists()) root.mkdirs()
        return root
    }

    fun fileFor(context: Context, relativePath: String): File =
        File(rootDirectory(context), relativePath)
}

class RideDataWriter(private val rootDir: File, rideID: String) {
    val motionCSVRelativePath: String
    val locationCSVRelativePath: String

    private val motionWriter: BufferedWriter
    private val locationWriter: BufferedWriter
    private var finished = false

    init {
        val relativeDirectory = "Rides/$rideID"
        val rideDir = File(rootDir, relativeDirectory)
        if (!rideDir.exists()) rideDir.mkdirs()

        motionCSVRelativePath = "$relativeDirectory/motion.csv"
        locationCSVRelativePath = "$relativeDirectory/location.csv"

        motionWriter = BufferedWriter(FileWriter(File(rideDir, "motion.csv")))
        locationWriter = BufferedWriter(FileWriter(File(rideDir, "location.csv")))

        motionWriter.write(
            "elapsed_s,user_accel_x_g,user_accel_y_g,user_accel_z_g," +
                "gravity_x_g,gravity_y_g,gravity_z_g," +
                "rotation_x_rad_s,rotation_y_rad_s,rotation_z_rad_s," +
                "pitch_rad,roll_rad,yaw_rad,vertical_accel_m_s2\n",
        )
        locationWriter.write(
            "elapsed_s,latitude,longitude,altitude_m," +
                "horizontal_accuracy_m,speed_m_s,course_degrees\n",
        )
    }

    @Synchronized
    fun append(sample: MotionSample) {
        if (finished) return
        motionWriter.write(
            listOf(
                sample.elapsedTime,
                sample.userAccelerationX, sample.userAccelerationY, sample.userAccelerationZ,
                sample.gravityX, sample.gravityY, sample.gravityZ,
                sample.rotationX, sample.rotationY, sample.rotationZ,
                sample.pitch, sample.roll, sample.yaw, sample.verticalAcceleration,
            ).joinToString(",") { number(it) } + "\n",
        )
    }

    @Synchronized
    fun append(sample: LocationSample) {
        if (finished) return
        locationWriter.write(
            listOf(
                number(sample.elapsedTime),
                number(sample.latitude),
                number(sample.longitude),
                number(sample.altitude),
                number(sample.horizontalAccuracy),
                sample.speedMetersPerSecond?.let { number(it) } ?: "",
                sample.course?.let { number(it) } ?: "",
            ).joinToString(",") + "\n",
        )
    }

    @Synchronized
    fun finish() {
        if (finished) return
        finished = true
        runCatching { motionWriter.flush() }
        runCatching { locationWriter.flush() }
        runCatching { motionWriter.close() }
        runCatching { locationWriter.close() }
    }

    private fun number(value: Double): String = String.format(Locale.US, "%.8f", value)
}

fun newRideID(): String = UUID.randomUUID().toString()
