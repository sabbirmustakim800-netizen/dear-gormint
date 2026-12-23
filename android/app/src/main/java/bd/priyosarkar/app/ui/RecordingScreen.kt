package bd.priyosarkar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bd.priyosarkar.app.ride.RideSessionController
import bd.priyosarkar.app.ride.RideState
import kotlin.math.abs
import kotlin.math.min

@Composable
fun RecordingScreen(session: RideSessionController) {
    val state by session.state.collectAsState()
    val elapsed by session.elapsedTime.collectAsState()
    val distance by session.distanceMeters.collectAsState()
    val events by session.events.collectAsState()
    val sampleRate by session.estimatedSampleRate.collectAsState()
    val latestVertical by session.latestVerticalAcceleration.collectAsState()
    val accuracy by session.locationAccuracy.collectAsState()
    val isCalibrating by session.isCalibrating.collectAsState()
    val locationStatus by session.locationStatusText.collectAsState()

    Surface(color = ReceiptCanvas, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("●", color = Color(0xFFDC2626), fontSize = 14.sp)
                    Spacer(Modifier.padding(start = 6.dp))
                    Text(
                        if (isCalibrating) "ক্যালিব্রেট হচ্ছে" else "রেকর্ড হচ্ছে",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = ReceiptInk,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(Formats.duration(elapsed), fontSize = 17.sp, fontWeight = FontWeight.Medium, color = ReceiptInk)
                }

                ReceiptCard {
                    ImpactCost("গর্তের বিল", session.protestTotal)
                    Text("আমার কোমরও হিসাব রাখছে।", fontSize = 13.sp, color = ReceiptMuted)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile("দূরত্ব", Formats.distance(distance), Modifier.weight(1f))
                    MetricTile("ঝাঁকুনি", "${events.size}", Modifier.weight(1f))
                }

                ReceiptCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle("সেন্সরের অবস্থা")
                        Spacer(Modifier.weight(1f))
                        Text("${sampleRate.toInt()} Hz", fontSize = 15.sp, color = ReceiptInk)
                    }
                    LinearProgressIndicator(
                        progress = { min(abs(latestVertical) / 15.0, 1.0).toFloat() },
                        color = ReceiptInk,
                        trackColor = ReceiptInk.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(locationStatus, fontSize = 12.sp, color = ReceiptMuted)
                        Spacer(Modifier.weight(1f))
                        accuracy?.let {
                            Text("±${it.toInt()} মি", fontSize = 12.sp, color = ReceiptMuted)
                        }
                    }
                    if (isCalibrating) {
                        Text("৩ সেকেন্ড স্থির থাকুন। দাঁড়িয়ে থাকলেও চলবে।", fontSize = 12.sp, color = ReceiptInk)
                    }
                }

                if (events.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle("সাম্প্রতিক ঝাঁকুনি")
                        events.takeLast(3).reversed().forEach { event ->
                            ReceiptCard { ImpactRow(event) }
                        }
                    }
                }
            }

            Surface(color = ReceiptPaper, modifier = Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { session.stopRide() },
                        enabled = state == RideState.RECORDING,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ReceiptInk, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("রাইড থামান", fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 4.dp))
                    }
                    Text("ফোন ব্যবহার করুন শুধু থেমে থাকা অবস্থায়।", fontSize = 13.sp, color = ReceiptMuted)
                }
            }
        }
    }
}
