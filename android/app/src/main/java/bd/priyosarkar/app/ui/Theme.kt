package bd.priyosarkar.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

val ReceiptCanvas = Color(0xFFF2F3F5)
val ReceiptPaper = Color(0xFFFFFEFA)
val ReceiptInk = Color(0xFF202124)
val ReceiptMuted = Color(0xFF565B66)

private val PriyoColors = lightColorScheme(
    primary = ReceiptInk,
    onPrimary = Color.White,
    background = ReceiptCanvas,
    onBackground = ReceiptInk,
    surface = ReceiptPaper,
    onSurface = ReceiptInk,
    surfaceVariant = ReceiptPaper,
    onSurfaceVariant = ReceiptMuted,
    outline = Color(0x24202124),
)

@Composable
fun PriyoSarkarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PriyoColors,
        typography = Typography(
            bodyLarge = TextStyle(fontSize = 17.sp),
            bodyMedium = TextStyle(fontSize = 15.sp),
        ),
        content = content,
    )
}

object Formats {
    private val numberFormatter = java.text.NumberFormat.getIntegerInstance(java.util.Locale("bn", "BD"))

    fun taka(amount: Int): String = "৳" + numberFormatter.format(amount)

    fun distance(meters: Double): String =
        if (meters >= 1000) String.format(java.util.Locale.US, "%.1f কিমি", meters / 1000)
        else "${meters.toInt()} মি"

    fun duration(seconds: Double): String {
        val total = maxOf(0, seconds.toInt())
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }
}
