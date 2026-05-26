package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.action.ActionQueue
import com.example.brain.CoreController
import com.example.brain.GameLauncher
import com.example.brain.ServiceCoordinator
import com.example.db.AppDatabase
import com.example.db.PreferencesManager
import com.example.db.SessionLog
import com.example.telemetry.CrashTracker
import com.example.telemetry.JvmMemoryMetrics
import com.example.telemetry.Logger
import com.example.telemetry.MetricsCollector
import com.example.ui.overlay.DebugHUD
import com.example.ui.overlay.FloatingWidget
import com.example.ui.overlay.MetricsOverlay
import com.example.ui.overlay.OverlayController
import com.example.ui.theme.MyApplicationTheme
import com.example.vision.Detection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private lateinit var coordinator: ServiceCoordinator
    private var coreController: CoreController? by mutableStateOf(null)
    private lateinit var prefs: PreferencesManager
    private val metricsCollector = MetricsCollector()
    private val overlayController = OverlayController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = PreferencesManager(this)
        
        // Trap unhandled exceptions for persistent logging
        CrashTracker(this)

        coordinator = ServiceCoordinator(this) { boundService ->
            coreController = boundService
            Logger.logEvent("MainActivity", "INFO", "Foreground Neural Controller linked successfully.")
        }
        coordinator.startAndBindService()

        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0F172A)), // Deep Dark Slate background fallback
                    contentColor = Color.White
                ) { innerPadding ->
                    DashboardScreen(
                        modifier = Modifier.padding(innerPadding),
                        prefs = prefs,
                        coordinator = coordinator,
                        coreService = coreController,
                        metrics = metricsCollector,
                        overlays = overlayController
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        coordinator.unbindService()
        super.onDestroy()
    }
}

@Composable
fun DashboardScreen(
    prefs: PreferencesManager,
    coordinator: ServiceCoordinator,
    coreService: CoreController?,
    metrics: MetricsCollector,
    overlays: OverlayController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context) }
    
    // Room Session Live Stream Flows
    val pastSessions by db.sessionDao().getAllSessions().collectAsStateWithLifecycle(initialValue = emptyList())

    // UI Performance state observables
    var jvmMetrics by remember { mutableStateOf(JvmMemoryMetrics(0, 0, 0)) }
    var cpuLoad by remember { mutableStateOf(0f) }
    var liveDetections by remember { mutableStateOf<List<Detection>>(emptyList()) }
    var terminalLogs by remember { mutableStateOf<List<String>>(emptyList()) }

    // Service activity states
    val isServiceRunning = coreService != null
    var isProcessingActive by remember { mutableStateOf(false) }
    var fpsState by remember { mutableStateOf(0f) }
    var queueSize by remember { mutableStateOf(0) }
    var totalDispatched by remember { mutableStateOf(0) }
    var lastActionText by remember { mutableStateOf("Standby") }

    // Collect bound service states
    if (coreService != null) {
        val active by coreService.isProcessingActive.collectAsState()
        val fps by coreService.fpsState.collectAsState()
        val actionCount by coreService.actionQueue.actionsDispatchedCount.collectAsState()
        val pendingCount by coreService.actionQueue.queueSize.collectAsState()
        val lastAction by coreService.actionQueue.lastActionString.collectAsState()

        isProcessingActive = active
        fpsState = fps
        totalDispatched = actionCount
        queueSize = pendingCount
        lastActionText = lastAction

        LaunchedEffect(active) {
            // Subscribe to active target detections flow
            coreService.vision.detectionFlow.collect { results ->
                liveDetections = results
                // Also parse onto Decision Engine in real-time
                val decisionEngine = com.example.brain.DecisionEngine(coreService.actionQueue)
                decisionEngine.evaluateEnvironmentState(results)
            }
        }
    } else {
        isProcessingActive = false
        fpsState = 0f
    }

    // Diagnostics telemetry polling coroutine loops
    LaunchedEffect(Unit) {
        while (true) {
            jvmMetrics = metrics.obtainJvmMemoryUsage()
            cpuLoad = metrics.obtainCpuUtilization()
            terminalLogs = Logger.getFormattedLogs()
            delay(800)
        }
    }

    // App layout starts
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090A0F)) // Deep luxury space backgrounds
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // Top branding title block
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AGAA RESEARCH LABS",
                        color = Color(0xFF00FFCC),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Edge-AI Mobile Game Automated Vision Frame Analysis Suite",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Game Installation Checker HUD Bar
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("launcher_card")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val isInstalled = GameLauncher.isGameInstalled(context)
                        Text(
                            text = if (isInstalled) "PUBG MOBILE DETECTED" else "PUBG MOBILE PORT INTENT SIMULATED",
                            color = if (isInstalled) Color(0xFF00FFCC) else Color.Yellow,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Target Namespace: com.tencent.ig",
                            color = Color.Gray,
                            fontSize = 10.sp
                        )
                    }

                    Button(
                        onClick = {
                            val launchOk = GameLauncher.launchGameTarget(context)
                            if (launchOk) {
                                Toast.makeText(context, "Initiating Game Launch with Research Sandbox overlays", Toast.LENGTH_SHORT).show()
                                Logger.logEvent("UI", "INFO", "Started Game package launch sequence.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp).testTag("package_launcher_btn")
                    ) {
                        Text("LAUNCH GAME", fontSize = 10.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Visual Screen Simulation HUD Overlay
            DebugHUD(
                detections = liveDetections,
                isProcessingActive = isProcessingActive,
                modifier = Modifier.testTag("debug_hud")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Metrics overlay parameters
            MetricsOverlay(
                jvmMetrics = jvmMetrics,
                cpuUsage = cpuLoad,
                targetPackage = prefs.targetPackage,
                avgInferenceMs = if (coreService != null) coreService.vision.getAverageInferenceTimeMs() else 0f,
                totalDispatched = totalDispatched,
                lastAction = lastActionText,
                modifier = Modifier.testTag("metrics_hud")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Terminal Log Viewer inside scroll view
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                    .testTag("terminal_card")
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "LIVE CONSOLE DIAGNOSTICS LOGS",
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        reverseLayout = true
                    ) {
                        items(terminalLogs.reversed()) { logLine ->
                            Text(
                                text = logLine,
                                color = if (logLine.contains("[ERROR]")) Color.Red else if (logLine.contains("[WARN]")) Color.Yellow else Color.LightGray,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Saved Runs History (Direct Room persistent reads)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth().testTag("saved_sessions_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PERSISTED EVALUATION HISTORY (ROOM)",
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )

                        if (pastSessions.isNotEmpty()) {
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        withContext(Dispatchers.IO) {
                                            db.sessionDao().clearAllSessions()
                                        }
                                        Toast.makeText(context, "Session logs database cleared.", Toast.LENGTH_SHORT).show()
                                        Logger.logEvent("UI", "INFO", "Cleared Room historical archives.")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF991B1B)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(24.dp).testTag("clear_db_btn")
                            ) {
                                Text("CLEAR", fontSize = 8.sp, color = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (pastSessions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No persisted trial logs. Initiate an active run above to record.",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        Column {
                            pastSessions.take(5).forEach { session ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Trial #${session.id} | Target: ${session.targetPackage}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Duration: ${session.durationSeconds}s | Frames: ${session.totalFramesProcessed}",
                                            color = Color.Gray,
                                            fontSize = 9.sp
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Avg ${"%.1f".format(session.averageInferenceTimeMs)}ms",
                                            color = Color(0xFF00FFCC),
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "${"%.1f".format(session.averageFps)} FPS avg",
                                            color = Color.Gray,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                                Divider(color = Color(0x1AFFFFFF), modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        }

        // Draggable floating engineering control overlay menu widget
        FloatingWidget(
            isServiceActive = coreService != null,
            isProcessingActive = isProcessingActive,
            fps = fpsState,
            onStartService = {
                coordinator.startAndBindService()
                Toast.makeText(context, "Initializing Background Screen Listeners", Toast.LENGTH_SHORT).show()
                Logger.logEvent("UI", "INFO", "Started and bound core Service Controllers.")
            },
            onStopService = {
                coreService?.stopFrameCapturing()
                coordinator.unbindService()
                coreService?.stopSelf()
                Toast.makeText(context, "Core orchestration service unbound.", Toast.LENGTH_SHORT).show()
                Logger.logEvent("UI", "WARN", "Stopped and released Service Controllers.")
            },
            onToggleProcessing = {
                if (coreService != null) {
                    if (isProcessingActive) {
                        coreService.stopFrameCapturing()
                        Toast.makeText(context, "Frame Capturing Suspended", Toast.LENGTH_SHORT).show()
                    } else {
                        coreService.startFrameCapturing()
                        Toast.makeText(context, "Inference processing pipeline armed.", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onConfigureClick = {
                overlays.launchTuningDialog()
            },
            modifier = Modifier.align(Alignment.TopEnd)
        )

        // Options Tuning Interactive Dialog
        if (overlays.showTuningHUD) {
            AlertDialog(
                onDismissRequest = { overlays.dismissTuningDialog() },
                containerColor = Color(0xFF1E293B),
                title = {
                    Text(
                        text = "EDGE PARAMETERS TUNING",
                        color = Color(0xFF00FFCC),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace
                    )
                },
                text = {
                    var editPackage by remember { mutableStateOf(prefs.targetPackage) }
                    var editConf by remember { mutableStateOf(prefs.confidenceThreshold) }
                    var editFps by remember { mutableStateOf(prefs.frameRateLimit.toFloat()) }
                    var editDelegate by remember { mutableStateOf(prefs.inferenceDelegate) }
                    var editQuant by remember { mutableStateOf(prefs.isQuantizationInt8) }

                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        OutlinedTextField(
                            value = editPackage,
                            onValueChange = { editPackage = it },
                            label = { Text("Simulation Context Package") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF00FFCC),
                                unfocusedBorderColor = Color.Gray,
                                focusedLabelColor = Color(0xFF00FFCC),
                                unfocusedLabelColor = Color.LightGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("config_package_input")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Confidence slider
                        Text("Confidence Threshold: ${"%.2f".format(editConf)}", color = Color.LightGray, fontSize = 11.sp)
                        Slider(
                            value = editConf,
                            onValueChange = { editConf = it },
                            valueRange = 0.1f..0.95f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF00FFCC),
                                activeTrackColor = Color(0xFF00FFCC),
                                inactiveTrackColor = Color.Gray
                            ),
                            modifier = Modifier.testTag("config_conf_slider")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Target FPS limits slider
                        Text("YOLO Frame rate limits: ${editFps.toInt()} FPS", color = Color.LightGray, fontSize = 11.sp)
                        Slider(
                            value = editFps,
                            onValueChange = { editFps = it },
                            valueRange = 5f..60f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF38BDF8),
                                activeTrackColor = Color(0xFF38BDF8),
                                inactiveTrackColor = Color.Gray
                            ),
                            modifier = Modifier.testTag("config_fps_slider")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Hardware delegation selector
                        Text("Hardware Acceleration Delegate", color = Color.White, fontSize = 11.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Button(
                                onClick = { editDelegate = 0 },
                                colors = ButtonDefaults.buttonColors(containerColor = if (editDelegate == 0) Color(0xFF00FFCC) else Color.DarkGray),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.weight(1f).height(28.dp).padding(horizontal = 2.dp)
                            ) { Text("CPU", fontSize = 8.sp, color = if (editDelegate == 0) Color.Black else Color.White) }

                            Button(
                                onClick = { editDelegate = 1 },
                                colors = ButtonDefaults.buttonColors(containerColor = if (editDelegate == 1) Color(0xFF00FFCC) else Color.DarkGray),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.weight(1f).height(28.dp).padding(horizontal = 2.dp)
                            ) { Text("GPU", fontSize = 8.sp, color = if (editDelegate == 1) Color.Black else Color.White) }

                            Button(
                                onClick = { editDelegate = 2 },
                                colors = ButtonDefaults.buttonColors(containerColor = if (editDelegate == 2) Color(0xFF00FFCC) else Color.DarkGray),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.weight(1f).height(28.dp).padding(horizontal = 2.dp)
                            ) { Text("NNAPI", fontSize = 8.sp, color = if (editDelegate == 2) Color.Black else Color.White) }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Quantization Option
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Fast INT8 Neural Quantization", color = Color.LightGray, fontSize = 11.sp)
                            Switch(
                                checked = editQuant,
                                onCheckedChange = { editQuant = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF00FFCC),
                                    checkedTrackColor = Color(0x3300FFCC)
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Trigger Commit Saves
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Button(
                                onClick = { overlays.dismissTuningDialog() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f).testTag("cancel_tuning_btn")
                            ) {
                                Text("Discard Changes", fontSize = 11.sp)
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Button(
                                onClick = {
                                    prefs.targetPackage = editPackage
                                    prefs.confidenceThreshold = editConf
                                    prefs.frameRateLimit = editFps.toInt()
                                    prefs.inferenceDelegate = editDelegate
                                    prefs.isQuantizationInt8 = editQuant

                                    overlays.dismissTuningDialog()
                                    Toast.makeText(context, "Hardware optimization parameters written.", Toast.LENGTH_SHORT).show()
                                    Logger.logEvent("Config", "INFO", "Saved preferences configuration changes.")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f).testTag("save_tuning_btn")
                            ) {
                                Text("Commit Writes", fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                },
                confirmButton = {}
            )
        }
    }
}
