package bd.priyosarkar.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import bd.priyosarkar.app.model.RideSummary
import bd.priyosarkar.app.ride.RideSessionController
import bd.priyosarkar.app.ride.RideState

@Composable
fun HomeScreen(session: RideSessionController, rides: List<RideSummary>, totalClaimed: Int, totalEvents: Int, onStart: () -> Unit, onOpenRide: (RideSummary) -> Unit) {
    val state by session.state.collectAsState()

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("প্রিয় সরকার", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ReceiptInk)
            Text("বাংলাদেশ", fontSize = 12.sp, color = ReceiptMuted)
            Spacer(Modifier.padding(top = 8.dp))
            Text("গর্তের বিল", fontSize = 34.sp, color = ReceiptInk)
            Text("ঢাকার রাস্তা। আমার কোমর বলে—ধন্যবাদ।", fontSize = 15.sp, color = ReceiptMuted)
        }

        ReceiptCard {
            ImpactCost("মোট আনুমানিক", totalClaimed)
            Text("${rides.size} ট্রিপ · $totalEvents ঝাঁকুনি", fontSize = 12.sp, color = ReceiptInk)
            ReceiptDivider()
            if (rides.isEmpty()) {
                Text("এখনো কোনো ট্রিপ নেই", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ReceiptInk)
                Text(
                    "যে রাস্তার ব্যাপারে আপনি সবাইকে সাবধান করেন, সেদিকেই একবার যান।",
                    fontSize = 12.sp,
                    color = ReceiptMuted,
                )
            } else {
                rides.take(3).forEachIndexed { index, ride ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRide(ride) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) { RideRow(ride) }
                        Text(Formats.taka(ride.protestTotal), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ReceiptInk)
                    }
                    if (index != rides.take(3).lastIndex) ReceiptDivider()
                }
            }
            Text("ফোনে রেকর্ড করা ঝাঁকুনি থেকে হিসাব করা হয়েছে।", fontSize = 13.sp, color = ReceiptMuted)
        }

        Button(
            onClick = onStart,
            enabled = state == RideState.IDLE,
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ReceiptInk, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("রাইড শুরু করুন", fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 6.dp))
        }

        Text(
            "ভাইব্রেশন-ড্যাম্পিং মাউন্ট ব্যবহার করুন। চলার আগেই মাউন্ট করুন, আর ফোন ব্যবহার করুন শুধু থেমে থাকা অবস্থায়।",
            fontSize = 12.sp,
            color = ReceiptMuted,
        )
    }
}
