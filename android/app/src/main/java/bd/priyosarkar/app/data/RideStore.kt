package bd.priyosarkar.app.data

import android.content.Context
import bd.priyosarkar.app.model.ImpactEvent
import bd.priyosarkar.app.model.ImpactSeverity
import bd.priyosarkar.app.model.LocationSample
import bd.priyosarkar.app.model.RideSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class RideStore(private val context: Context) {
    private val _rides = MutableStateFlow<List<RideSummary>>(emptyList())
    val rides: StateFlow<List<RideSummary>> = _rides.asStateFlow()

    val totalClaimed: Int get() = _rides.value.sumOf { it.protestTotal }
    val totalEvents: Int get() = _rides.value.sumOf { it.events.size }

    init {
        load()
    }

    @Synchronized
    fun add(ride: RideSummary) {
        _rides.value = listOf(ride) + _rides.value
        save()
    }

    fun ride(id: String): RideSummary? = _rides.value.firstOrNull { it.id == id }

    fun fileFor(relativePath: String): File = RideFileSystem.fileFor(context, relativePath)

    @Synchronized
    fun delete(ride: RideSummary) {
        _rides.value = _rides.value.filterNot { it.id == ride.id }
        val directory = File(RideFileSystem.rootDirectory(context), "Rides/${ride.id}")
        runCatching { directory.deleteRecursively() }
        save()
    }

    private fun summariesFile(): File = File(RideFileSystem.rootDirectory(context), "rides.json")

    private fun load() {
        val file = summariesFile()
        if (!file.exists()) return
        runCatching {
            val array = JSONArray(file.readText())
            _rides.value = (0 until array.length())
                .map { rideFromJson(array.getJSONObject(it)) }
                .sortedByDescending { it.startedAt }
        }
    }

    private fun save() {
        runCatching {
            val array = JSONArray()
            _rides.value.forEach { array.put(rideToJson(it)) }
            summariesFile().writeText(array.toString())
        }
    }

    private fun rideToJson(ride: RideSummary): JSONObject = JSONObject().apply {
        put("id", ride.id)
        put("startedAt", ride.startedAt)
        put("endedAt", ride.endedAt)
        put("duration", ride.duration)
        put("distanceMeters", ride.distanceMeters)
        put("motionSampleCount", ride.motionSampleCount)
        put("locationSampleCount", ride.locationSampleCount)
        put("motionCSVRelativePath", ride.motionCSVRelativePath)
        put("locationCSVRelativePath", ride.locationCSVRelativePath)
        put("detectorVersion", ride.detectorVersion)
        put("events", JSONArray().apply { ride.events.forEach { put(eventToJson(it)) } })
        put("route", JSONArray().apply { ride.route.forEach { put(locationToJson(it)) } })
    }

    private fun eventToJson(event: ImpactEvent): JSONObject = JSONObject().apply {
        put("id", event.id)
        put("elapsedTime", event.elapsedTime)
        put("severity", event.severity.name)
        put("impactScore", event.impactScore)
        put("verticalAcceleration", event.verticalAcceleration)
        put("verticalJerk", event.verticalJerk)
        put("latitude", event.latitude ?: JSONObject.NULL)
        put("longitude", event.longitude ?: JSONObject.NULL)
        put("speedMetersPerSecond", event.speedMetersPerSecond ?: JSONObject.NULL)
        put("detectorVersion", event.detectorVersion)
    }

    private fun locationToJson(sample: LocationSample): JSONObject = JSONObject().apply {
        put("elapsedTime", sample.elapsedTime)
        put("latitude", sample.latitude)
        put("longitude", sample.longitude)
        put("altitude", sample.altitude)
        put("horizontalAccuracy", sample.horizontalAccuracy)
        put("speedMetersPerSecond", sample.speedMetersPerSecond ?: JSONObject.NULL)
        put("course", sample.course ?: JSONObject.NULL)
    }

    private fun rideFromJson(json: JSONObject): RideSummary {
        val events = json.optJSONArray("events") ?: JSONArray()
        val route = json.optJSONArray("route") ?: JSONArray()
        return RideSummary(
            id = json.getString("id"),
            startedAt = json.getLong("startedAt"),
            endedAt = json.getLong("endedAt"),
            duration = json.getDouble("duration"),
            distanceMeters = json.getDouble("distanceMeters"),
            events = (0 until events.length()).map { index ->
                val e = events.getJSONObject(index)
                ImpactEvent(
                    id = e.getString("id"),
                    elapsedTime = e.getDouble("elapsedTime"),
                    severity = ImpactSeverity.valueOfOrMinor(e.getString("severity")),
                    impactScore = e.getInt("impactScore"),
                    verticalAcceleration = e.getDouble("verticalAcceleration"),
                    verticalJerk = e.getDouble("verticalJerk"),
                    latitude = if (e.isNull("latitude")) null else e.getDouble("latitude"),
                    longitude = if (e.isNull("longitude")) null else e.getDouble("longitude"),
                    speedMetersPerSecond = if (e.isNull("speedMetersPerSecond")) null else e.getDouble("speedMetersPerSecond"),
                    detectorVersion = e.getString("detectorVersion"),
                )
            },
            route = (0 until route.length()).map { index ->
                val l = route.getJSONObject(index)
                LocationSample(
                    elapsedTime = l.getDouble("elapsedTime"),
                    latitude = l.getDouble("latitude"),
                    longitude = l.getDouble("longitude"),
                    altitude = l.getDouble("altitude"),
                    horizontalAccuracy = l.getDouble("horizontalAccuracy"),
                    speedMetersPerSecond = if (l.isNull("speedMetersPerSecond")) null else l.getDouble("speedMetersPerSecond"),
                    course = if (l.isNull("course")) null else l.getDouble("course"),
                )
            },
            motionSampleCount = json.getInt("motionSampleCount"),
            locationSampleCount = json.getInt("locationSampleCount"),
            motionCSVRelativePath = json.getString("motionCSVRelativePath"),
            locationCSVRelativePath = json.getString("locationCSVRelativePath"),
            detectorVersion = json.getString("detectorVersion"),
        )
    }
}
