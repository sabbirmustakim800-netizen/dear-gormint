package bd.priyosarkar.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bd.priyosarkar.app.model.ImpactEvent
import bd.priyosarkar.app.model.ImpactSeverity
import bd.priyosarkar.app.model.ProtestRateCard
import bd.priyosarkar.app.model.RideSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReceiptCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = ReceiptPaper,
        border = BorderStroke(1.dp, ReceiptInk.copy(alpha = 0.14f)),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            content()
        }
    }
}

@Composable
fun ImpactCost(title: String, amount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = ReceiptMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Text(Formats.taka(amount), color = ReceiptInk, fontSize = 34.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MetricTile(title: String, value: String, modifier: Modifier = Modifier) {
    ReceiptCard(modifier) {
        Text(title, fontSize = 12.sp, color = ReceiptMuted)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun RideRow(ride: RideSummary) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("bn", "BD"))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(dateFormat.format(Date(ride.startedAt)), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ReceiptInk)
        Text(
            "${Formats.distance(ride.distanceMeters)} · ${Formats.duration(ride.duration)} · ${ride.events.size} ঝাঁকুনি",
            fontSize = 12.sp,
            color = ReceiptMuted,
        )
    }
}

private fun severityColor(severity: ImpactSeverity): Color = when (severity) {
    ImpactSeverity.MINOR -> Color(0xFFF59E0B)
    ImpactSeverity.MAJOR -> Color(0xFFDC2626)
    ImpactSeverity.CATASTROPHIC -> Color(0xFF7C3AED)
}

@Composable
fun ImpactRow(event: ImpactEvent) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("●", color = severityColor(event.severity), fontSize = 16.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("${event.severity.title} ঝাঁকুনি", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ReceiptInk)
            Text(
                "স্কোর ${event.impactScore} · ${Formats.duration(event.elapsedTime)}",
                fontSize = 12.sp,
                color = ReceiptMuted,
            )
        }
        Text(
            Formats.taka(ProtestRateCard.amount(event.severity)),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ReceiptInk,
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = ReceiptInk)
}

@Composable
fun ReceiptDivider() {
    HorizontalDivider(color = ReceiptInk.copy(alpha = 0.12f))
}
