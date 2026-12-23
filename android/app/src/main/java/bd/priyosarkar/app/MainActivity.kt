package bd.priyosarkar.app

import android.Manifest
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import bd.priyosarkar.app.data.RideStore
import bd.priyosarkar.app.model.RideSummary
import bd.priyosarkar.app.ride.RideSessionController
import bd.priyosarkar.app.ride.RideState
import bd.priyosarkar.app.ui.HistoryScreen
import bd.priyosarkar.app.ui.HomeScreen
import bd.priyosarkar.app.ui.ReceiptCanvas
import bd.priyosarkar.app.ui.RecordingScreen
import bd.priyosarkar.app.ui.RideDetailScreen
import bd.priyosarkar.app.ui.PriyoSarkarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PriyoSarkarTheme {
                PriyoSarkarRoot()
            }
        }
    }
}

@Composable
private fun PriyoSarkarRoot() {
    val context = LocalContext.current
    val store = remember { RideStore(context.applicationContext) }
    val session = remember { RideSessionController(context.applicationContext, store) }
    val rides by store.rides.collectAsState()
    val sessionState by session.state.collectAsState()
    val errorMessage by session.errorMessage.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    var selectedRide by remember { mutableStateOf<RideSummary?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }

    DisposableEffect(sessionState) {
        if (sessionState == RideState.RECORDING || sessionState == RideState.PREPARING) {
            context.findActivity()?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            context.findActivity()?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { }
    }

    DisposableEffect(Unit) {
        onDispose { session.release() }
    }

    BackHandler(enabled = selectedRide != null) { selectedRide = null }

    Box(
        Modifier
            .fillMaxSize()
            .background(ReceiptCanvas),
    ) {
        when {
            session.isPresentingRecorder -> RecordingScreen(session)

            selectedRide != null -> {
                val ride = selectedRide!!
                val current = store.ride(ride.id) ?: ride
                RideDetailScreen(
                    ride = current,
                    store = store,
                    onBack = { selectedRide = null },
                    onDelete = {
                        store.delete(current)
                        selectedRide = null
                    },
                )
            }

            else -> Scaffold(
                containerColor = ReceiptCanvas,
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFFFFFEFA), contentColor = Color(0xFF202124)) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Text("🏠") },
                            label = { Text("হোম") },
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Text("🕘") },
                            label = { Text("ইতিহাস") },
                        )
                    }
                },
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    if (selectedTab == 0) {
                        HomeScreen(
                            session = session,
                            rides = rides,
                            totalClaimed = store.totalClaimed,
                            totalEvents = store.totalEvents,
                            onStart = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                                session.startRide()
                            },
                            onOpenRide = { selectedRide = it },
                        )
                    } else {
                        HistoryScreen(
                            rides = rides,
                            totalClaimed = store.totalClaimed,
                            totalEvents = store.totalEvents,
                            onOpenRide = { selectedRide = it },
                            onDelete = { store.delete(it) },
                        )
                    }
                }
            }
        }
    }

    errorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { session.clearError() },
            title = { Text("প্রিয় সরকার") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { session.clearError() }) { Text("ঠিক আছে") }
            },
        )
    }
}

private fun android.content.Context.findActivity(): ComponentActivity? {
    var current = this
    while (current is android.content.ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return null
}
