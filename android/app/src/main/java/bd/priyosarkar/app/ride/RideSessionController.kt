package bd.priyosarkar.app.ride

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import bd.priyosarkar.app.data.RideDataWriter
import bd.priyosarkar.app.data.RideFileSystem
import bd.priyosarkar.app.data.RideStore
import bd.priyosarkar.app.data.newRideID
import bd.priyosarkar.app.detect.DetectionConfiguration
import bd.priyosarkar.app.detect.ImpactDetector
import bd.priyosarkar.app.model.ImpactEvent
import bd.priyosarkar.app.model.LocationSample
import bd.priyosarkar.app.model.MotionSample
import bd.priyosarkar.app.model.ProtestRateCard
import bd.priyosarkar.app.model.RideSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.sqrt

enum class RideState { IDLE, PREPARING, RECORDING, STOPPING }

class RideSessionController(private val context: Context, private val store: RideStore) :
    SensorEventListener, LocationListener {

    private val _state = MutableStateFlow(RideState.IDLE)
    val state: StateFlow<RideState> = _state.asStateFlow()

    private val _elapsedTime = MutableStateFlow(0.0)
    val elapsedTime: StateFlow<Double> = _elapsedTime.asStateFlow()

    private val _distanceMeters = MutableStateFlow(0.0)
    val distanceMeters: StateFlow<Double> = _distanceMeters.asStateFlow()

    private val _events = MutableStateFlow<List<ImpactEvent>>(emptyList())
    val events: StateFlow<List<ImpactEvent>> = _events.asStateFlow()

    private val _estimatedSampleRate = MutableStateFlow(0.0)
    val estimatedSampleRate: StateFlow<Double> = _estimatedSampleRate.asStateFlow()

    private val _latestVerticalAcceleration = MutableStateFlow(0.0)
    val latestVerticalAcceleration: StateFlow<Double> = _latestVerticalAcceleration.asStateFlow()

    private val _locationAccuracy = MutableStateFlow<Double?>(null)
    val locationAccuracy: StateFlow<Double?> = _locationAccuracy.asStateFlow()

    private val _isCalibrating = MutableStateFlow(false)
    val isCalibrating: StateFlow<Boolean> = _isCalibrating.asStateFlow()

    private val _locationStatusText = MutableStateFlow("লোকেশন চালু হয়নি")
    val locationStatusText: StateFlow<String> = _locationStatusText.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private var detector = ImpactDetector(DetectionConfiguration.Default)
    private var writer: RideDataWriter? = null
    private var rideID = ""
    private var startedAtMillis = 0L
    private var startedAtNanos = 0L
    private var latestLocation: LocationSample? = null
    private var lastDistanceLocation: LocationSample? = null
    private var lastRouteLocation: LocationSample? = null
    private var lastSnapshotNanos = 0L
    private var motionSampleCount = 0
    private var locationSampleCount = 0
    private var lastMotionElapsed = 0.0
    private var currentDistance = 0.0
    private val sessionEvents = mutableListOf<ImpactEvent>()
    private val route = mutableListOf<LocationSample>()
    private var warnings = mutableListOf<String>()

    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 0f
    private var gravityInitialized = false
    private var gyroX = 0f
    private var gyroY = 0f
    private var gyroZ = 0f
    private var rotationYaw = 0.0
    private var rotationPitch = 0.0
    private var rotationRoll = 0.0

    private val am = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyro = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    val isPresentingRecorder: Boolean get() = _state.value != RideState.IDLE

    val protestTotal: Int get() = ProtestRateCard.total(_events.value)

    fun startRide() {
        if (_state.value != RideState.IDLE) return
        if (am == null) {
            _errorMessage.value = "এই ফোনে অ্যাক্সিলারোমিটার নেই।"
            return
        }

        _state.value = RideState.PREPARING
        resetLiveValues()

        rideID = newRideID()
        startedAtMillis = System.currentTimeMillis()
        startedAtNanos = System.nanoTime()

        val newWriter = runCatching {
            RideDataWriter(RideFileSystem.rootDirectory(context), rideID)
        }.getOrNull()
        if (newWriter == null) {
            _state.value = RideState.IDLE
            _errorMessage.value = "ট্রিপের রেকর্ডিং বানানো যায়নি।"
            return
        }
        writer = newWriter

        detector = ImpactDetector(DetectionConfiguration.Default)
        if (!sensorManager.registerListener(this, am, SensorManager.SENSOR_DELAY_GAME)) {
            writer?.finish()
            _state.value = RideState.IDLE
            _errorMessage.value = "মোশন সেন্সর চালু করা যায়নি।"
            return
        }
        gyro?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        rotationVector?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }

        startLocationUpdates()
        _state.value = RideState.RECORDING
    }

    fun stopRide() {
        if (_state.value != RideState.RECORDING) return
        _state.value = RideState.STOPPING
        sensorManager.unregisterListener(this)
        stopLocationUpdates()

        writer?.finish()
        val endedAt = System.currentTimeMillis()
        val duration = maxOf(lastMotionElapsed, (endedAt - startedAtMillis) / 1000.0)
        val finalWriter = writer ?: return
        val ride = RideSummary(
            id = rideID,
            startedAt = startedAtMillis,
            endedAt = endedAt,
            duration = duration,
            distanceMeters = currentDistance,
            events = sessionEvents.toList(),
            route = route.toList(),
            motionSampleCount = motionSampleCount,
            locationSampleCount = locationSampleCount,
            motionCSVRelativePath = finalWriter.motionCSVRelativePath,
            locationCSVRelativePath = finalWriter.locationCSVRelativePath,
            detectorVersion = DetectionConfiguration.Default.version,
        )
        writer = null
        store.add(ride)
        _state.value = RideState.IDLE
        warnings.firstOrNull()?.let { _errorMessage.value = it }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private fun resetLiveValues() {
        _elapsedTime.value = 0.0
        _distanceMeters.value = 0.0
        _events.value = emptyList()
        _estimatedSampleRate.value = 0.0
        _latestVerticalAcceleration.value = 0.0
        _locationAccuracy.value = null
        _isCalibrating.value = true
        _locationStatusText.value = "GPS অনুমতির অপেক্ষায়"
        _errorMessage.value = null
        latestLocation = null
        lastDistanceLocation = null
        lastRouteLocation = null
        lastSnapshotNanos = 0L
        motionSampleCount = 0
        locationSampleCount = 0
        lastMotionElapsed = 0.0
        currentDistance = 0.0
        sessionEvents.clear()
        route.clear()
        warnings.clear()
        gravityInitialized = false
        gyroX = 0f; gyroY = 0f; gyroZ = 0f
        rotationYaw = 0.0; rotationPitch = 0.0; rotationRoll = 0.0
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            _locationStatusText.value = "লোকেশন অনুমতি নেই — শুধু মোশন"
            return
        }
        val providers = buildList {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
        }
        if (providers.isEmpty()) {
            _locationStatusText.value = "GPS নেই"
            return
        }
        runCatching {
            for (provider in providers) {
                locationManager.requestLocationUpdates(provider, 1000L, 0f, this, Looper.getMainLooper())
            }
            _locationStatusText.value = "GPS রেকর্ড হচ্ছে"
        }.onFailure {
            _locationStatusText.value = "GPS নেই: ${it.localizedMessage ?: "অজানা সমস্যা"}"
        }
    }

    private fun stopLocationUpdates() {
        runCatching { locationManager.removeUpdates(this) }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (_state.value != RideState.RECORDING) return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> onAccelerometer(event)
            Sensor.TYPE_GYROSCOPE -> {
                gyroX = event.values[0]; gyroY = event.values[1]; gyroZ = event.values[2]
            }
            Sensor.TYPE_ROTATION_VECTOR -> {
                val rotationMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)
                rotationYaw = orientation[0].toDouble()
                rotationPitch = orientation[1].toDouble()
                rotationRoll = orientation[2].toDouble()
            }
        }
    }

    private fun onAccelerometer(event: SensorEvent) {
        val elapsed = (System.nanoTime() - startedAtNanos) / 1_000_000_000.0
        val ax = event.values[0]
        val ay = event.values[1]
        val az = event.values[2]

        if (!gravityInitialized) {
            gravityX = ax; gravityY = ay; gravityZ = az
            gravityInitialized = true
        } else {
            val alpha = 0.8f
            gravityX = alpha * gravityX + (1 - alpha) * ax
            gravityY = alpha * gravityY + (1 - alpha) * ay
            gravityZ = alpha * gravityZ + (1 - alpha) * az
        }

        val gravityNorm = sqrt(gravityX * gravityX + gravityY * gravityY + gravityZ * gravityZ)
            .coerceAtLeast(0.0001f)
        val linearX = ax - gravityX
        val linearY = ay - gravityY
        val linearZ = az - gravityZ
        val verticalAcceleration = (
            linearX * (gravityX / gravityNorm) +
                linearY * (gravityY / gravityNorm) +
                linearZ * (gravityZ / gravityNorm)
            ).toDouble()

        val pitchFromGravity = atan2(-gravityY.toDouble(), sqrt((gravityX * gravityX + gravityZ * gravityZ).toDouble()))
        val rollFromGravity = atan2(gravityX.toDouble(), gravityZ.toDouble())

        val sample = MotionSample(
            elapsedTime = elapsed,
            userAccelerationX = (linearX / 9.80665f).toDouble(),
            userAccelerationY = (linearY / 9.80665f).toDouble(),
            userAccelerationZ = (linearZ / 9.80665f).toDouble(),
            gravityX = (gravityX / 9.80665f).toDouble(),
            gravityY = (gravityY / 9.80665f).toDouble(),
            gravityZ = (gravityZ / 9.80665f).toDouble(),
            rotationX = gyroX.toDouble(),
            rotationY = gyroY.toDouble(),
            rotationZ = gyroZ.toDouble(),
            pitch = if (rotationVector != null) rotationPitch else pitchFromGravity,
            roll = if (rotationVector != null) rotationRoll else rollFromGravity,
            yaw = rotationYaw,
            verticalAcceleration = verticalAcceleration,
        )

        motionSampleCount += 1
        lastMotionElapsed = elapsed

        runCatching { writer?.append(sample) }.onFailure { captureWriteWarning(it) }

        detector.process(sample, latestLocation)?.let { event ->
            sessionEvents += event
        }

        val elapsedSinceSnapshot = (System.nanoTime() - lastSnapshotNanos) / 1_000_000_000.0
        val isImpactMoment = sessionEvents.lastOrNull()?.elapsedTime == elapsed
        if (lastSnapshotNanos == 0L || elapsedSinceSnapshot >= 0.2 || isImpactMoment) {
            lastSnapshotNanos = System.nanoTime()
            _elapsedTime.value = elapsed
            _distanceMeters.value = currentDistance
            _events.value = sessionEvents.toList()
            _estimatedSampleRate.value = if (elapsed > 0) motionSampleCount / elapsed else 0.0
            _latestVerticalAcceleration.value = verticalAcceleration
            _locationAccuracy.value = latestLocation?.horizontalAccuracy
            _isCalibrating.value = elapsed < DetectionConfiguration.Default.calibrationDuration
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onLocationChanged(location: Location) {
        if (_state.value != RideState.RECORDING) return
        val sample = LocationSample(
            elapsedTime = maxOf(0.0, (System.nanoTime() - startedAtNanos) / 1_000_000_000.0),
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = location.altitude,
            horizontalAccuracy = location.accuracy.toDouble(),
            speedMetersPerSecond = if (location.hasSpeed()) location.speed.toDouble() else null,
            course = if (location.hasBearing()) location.bearing.toDouble() else null,
        )
        latestLocation = sample
        locationSampleCount += 1

        runCatching { writer?.append(sample) }.onFailure { captureWriteWarning(it) }

        if (sample.horizontalAccuracy <= 50) {
            val previous = lastDistanceLocation
            if (previous != null) {
                val results = FloatArray(1)
                Location.distanceBetween(
                    previous.latitude, previous.longitude,
                    sample.latitude, sample.longitude, results,
                )
                val increment = results[0].toDouble()
                if (increment >= 1 && increment <= 200) {
                    currentDistance += increment
                }
            }
            lastDistanceLocation = sample
        }

        val lastRoute = lastRouteLocation
        if (lastRoute == null || sample.elapsedTime - lastRoute.elapsedTime >= 2) {
            route += sample
            lastRouteLocation = sample
        } else {
            val results = FloatArray(1)
            Location.distanceBetween(lastRoute.latitude, lastRoute.longitude, sample.latitude, sample.longitude, results)
            if (results[0] >= 10) {
                route += sample
                lastRouteLocation = sample
            }
        }
        _locationAccuracy.value = sample.horizontalAccuracy
        _distanceMeters.value = currentDistance
    }

    @Deprecated("Deprecated in API 29")
    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit

    override fun onProviderEnabled(provider: String) = Unit

    override fun onProviderDisabled(provider: String) {
        _locationStatusText.value = "GPS নেই"
    }

    private fun captureWriteWarning(error: Throwable) {
        if (warnings.isEmpty()) {
            warnings += "ট্রিপ সেভ হয়েছে, তবে কাঁচা CSV এক্সপোর্ট অসম্পূর্ণ হতে পারে: ${error.localizedMessage ?: "অজানা সমস্যা"}"
        }
    }

    fun release() {
        if (_state.value == RideState.RECORDING) {
            sensorManager.unregisterListener(this)
            stopLocationUpdates()
        }
    }
}

