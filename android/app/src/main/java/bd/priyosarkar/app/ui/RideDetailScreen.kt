package bd.priyosarkar.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import bd.priyosarkar.app.data.RideStore
import bd.priyosarkar.app.model.ProtestRateCard
import bd.priyosarkar.app.model.RideSummary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RideDetailScreen(ride: RideSummary, store: RideStore, onBack: () -> Unit, onDelete: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val year = SimpleDateFormat("yyyy", Locale.US).format(Date(ride.startedAt))
    val reportID = "DHK/$year/${ride.id.take(6).uppercase()}"

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text("← ফিরে যান") }
            Text(
                "ট্রিপের বিবরণ",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = ReceiptInk,
                modifier = Modifier.padding(start = 12.dp).weight(1f),
            )
            Button(
                onClick = onDelete,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
            ) { Text("মুছুন") }
        }

        ReceiptCard {
            Text("বাইক ঠিক আছে। জিজ্ঞেস করার জন্য ধন্যবাদ।", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ReceiptInk)
            ImpactCost("গর্তের বিল", ride.protestTotal)
            Text("ফোনে রেকর্ড করা ঝাঁকুনি থেকে হিসাব করা হয়েছে।", fontSize = 13.sp, color = ReceiptMuted)
            Text("রিপোর্ট আইডি $reportID", fontSize = 12.sp, color = ReceiptMuted)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile("দূরত্ব", Formats.distance(ride.distanceMeters), Modifier.weight(1f))
            MetricTile("সময়কাল", Formats.duration(ride.duration), Modifier.weight(1f))
            MetricTile("ঝাঁকুনি", "${ride.events.size}", Modifier.weight(1f))
        }

        ReceiptCard {
            SectionTitle("এই টাকা কীভাবে এলো")
            InvoiceLine("সামান্য ঝাঁকুনি × ${ride.minorCount}", ride.minorCount * ProtestRateCard.amount(bd.priyosarkar.app.model.ImpactSeverity.MINOR))
            InvoiceLine("মাঝারি ঝাঁকুনি × ${ride.majorCount}", ride.majorCount * ProtestRateCard.amount(bd.priyosarkar.app.model.ImpactSeverity.MAJOR))
            InvoiceLine("তীব্র ঝাঁকুনি × ${ride.catastrophicCount}", ride.catastrophicCount * ProtestRateCard.amount(bd.priyosarkar.app.model.ImpactSeverity.CATASTROPHIC))
            if (ride.majorCount + ride.catastrophicCount > 0) {
                InvoiceLine("খারাপ রাস্তার অতিরিক্ত চার্জ", ProtestRateCard.RIDER_DISCOMFORT_SURCHARGE)
            }
            ReceiptDivider()
            InvoiceLine("আনুমানিক মোট", ride.protestTotal, bold = true)
        }

        ReceiptCard {
            SectionTitle("রেকর্ড করা ঝাঁকুনি")
            if (ride.events.isEmpty()) {
                Text("কোনো ঝাঁকুনি রেকর্ড হয়নি। কাল আবার একই রাস্তা?", fontSize = 15.sp, color = ReceiptMuted)
            } else {
                ride.events.forEachIndexed { index, event ->
                    ImpactRow(event)
                    if (index != ride.events.lastIndex) ReceiptDivider()
                }
            }
        }

        ReceiptCard {
            SectionTitle("শেয়ার ও এক্সপোর্ট")
            Button(
                onClick = { shareText(context, protestShareText(ride, reportID)) },
                colors = ButtonDefaults.buttonColors(containerColor = ReceiptInk, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("ট্রিপের সারাংশ শেয়ার করুন") }
            OutlinedButton(
                onClick = { shareFile(context, store.fileFor(ride.motionCSVRelativePath), "text/csv") },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("মোশন CSV শেয়ার করুন") }
            OutlinedButton(
                onClick = { shareFile(context, store.fileFor(ride.locationCSVRelativePath), "text/csv") },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("লোকেশন CSV শেয়ার করুন") }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ঝাঁকুনি কীভাবে মাপা হয়", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ReceiptInk)
            Text(
                "ফোনের সেন্সর রাস্তার ঝাঁকুনি ধরে। গর্ত নিশ্চিত করতে চোখে দেখে যাচাই দরকার। ডিটেক্টর ${ride.detectorVersion} ${ride.motionSampleCount}টি মোশন স্যাম্পল ও ${ride.locationSampleCount}টি GPS স্যাম্পল রেকর্ড করেছে।",
                fontSize = 12.sp,
                color = ReceiptMuted,
            )
        }
    }
}

@Composable
private fun InvoiceLine(title: String, amount: Int, bold: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            fontSize = if (bold) 17.sp else 15.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = ReceiptInk,
            modifier = Modifier.weight(1f),
        )
        Text(
            Formats.taka(amount),
            fontSize = if (bold) 17.sp else 15.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = ReceiptInk,
        )
    }
}

private fun protestShareText(ride: RideSummary, reportID: String): String {
    val year = SimpleDateFormat("yyyy", Locale.US).format(Date(ride.startedAt))
    return """
        প্রিয় সরকার · ট্রিপের সারাংশ
        রিপোর্ট আইডি $reportID

        ${Formats.distance(ride.distanceMeters)} চড়া হয়েছে · ${ride.events.size}টি সেন্সরে ধরা পড়া ঝাঁকুনি
        আনুমানিক ক্ষতির হিসাব: ${Formats.taka(ride.protestTotal)}

        হিসাবটি প্রিয় সরকারের ঝাঁকুনির হার অনুযায়ী। ফোনের সেন্সর ঝাঁকুনি ধরে; গর্ত নিশ্চিত করতে চোখে দেখে যাচাই দরকার। ($year)
    """.trimIndent()
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
}

private fun shareFile(context: Context, file: File, mimeType: String) {
    if (!file.exists()) return
    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
}
