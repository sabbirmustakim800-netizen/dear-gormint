package bd.priyosarkar.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bd.priyosarkar.app.model.RideSummary

@Composable
fun HistoryScreen(
    rides: List<RideSummary>,
    totalClaimed: Int,
    totalEvents: Int,
    onOpenRide: (RideSummary) -> Unit,
    onDelete: (RideSummary) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("প্রিয় সরকার", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ReceiptInk)
            Text("বাংলাদেশ", fontSize = 12.sp, color = ReceiptMuted)
            Text("ইতিহাস", fontSize = 34.sp, color = ReceiptInk, modifier = Modifier.padding(top = 12.dp))
        }

        ReceiptCard {
            ImpactCost("সর্বকালের গর্তের বিল", totalClaimed)
            Text("${rides.size} ট্রিপ · $totalEvents ঝাঁকুনি", fontSize = 12.sp, color = ReceiptInk)
            if (rides.isEmpty()) {
                ReceiptDivider()
                Text("কোনো সেভ করা ট্রিপ নেই", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ReceiptInk)
                Text("হয়তো রাস্তা ঠিক আছে। আমরা যাচাই করিনি।", fontSize = 12.sp, color = ReceiptMuted)
            }
        }

        if (rides.isNotEmpty()) {
            SectionTitle("সেভ করা ট্রিপ")
            ReceiptCard {
                rides.forEachIndexed { index, ride ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { RideRow(ride) }
                        Text(Formats.taka(ride.protestTotal), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ReceiptInk)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onOpenRide(ride) }) { Text("বিস্তারিত") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { onDelete(ride) }) { Text("মুছুন") }
                    }
                    if (index != rides.lastIndex) ReceiptDivider()
                }
            }
        }
    }
}
