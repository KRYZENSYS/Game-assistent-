package com.example.brain

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.action.ActionQueue
import com.example.action.ActionType
import com.example.action.GestureEngine
import com.example.action.AccessibilityBridge
import com.example.db.PreferencesManager
import com.example.vision.VisionModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CoreController : Service() {

    companion object {
        private const val TAG = "CoreController"
        private const val NOTIFICATION_ID = 8871
        private const val CHANNEL_ID = "agaa_foreground_channel"
        
        @Volatile
        var isServiceRunning = false
            private set
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // Sub-systems and orchestrator modules
    lateinit var prefs: PreferencesManager
    lateinit var vision: VisionModule
    lateinit var actionQueue: ActionQueue
    lateinit var powerControl: PowerManagerModule
    lateinit var sessions: SessionManager
    lateinit var recovery: RecoveryEngine
    lateinit var watchdog: WatchdogManager
    lateinit var supervisor: LifecycleSupervisor
    lateinit var decisionEngine: DecisionEngine

    private val _fpsState = MutableStateFlow(0f)
    val fpsState: StateFlow<Float> = _fpsState.asStateFlow()

    private val _isProcessingActive = MutableStateFlow(false)
    val isProcessingActive: StateFlow<Boolean> = _isProcessingActive.asStateFlow()

    inner class LocalBinder : Binder() {
        fun getService(): CoreController = this@CoreController
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "Initializing Central Neural Controller framework...")
        
        prefs = PreferencesManager(this)
        vision = VisionModule(this, prefs)
        actionQueue = ActionQueue()
        powerControl = PowerManagerModule(this)
        sessions = SessionManager(this)
        decisionEngine = DecisionEngine(actionQueue)

        recovery = RecoveryEngine {
            performHotRestartPipeline()
        }
        watchdog = WatchdogManager(recovery)
        supervisor = LifecycleSupervisor(recovery)

        registerComponentCallbacks(supervisor)
        isServiceRunning = true

        // Subscribe to real-time YOLO tracked elements to trigger action decisions
        serviceScope.launch {
            vision.detectionFlow.collect { detections ->
                if (_isProcessingActive.value) {
                    decisionEngine.evaluateEnvironmentState(detections)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "Process action intent received.")
        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            createNotificationChannel()
        } else {
            ""
        }

        val notification = buildForegroundNotification(channelId)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID, 
                notification, 
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        powerControl.acquireWakeLock()
        watchdog.startMonitoring()
        
        return START_NOT_STICKY
    }

    private fun performHotRestartPipeline() {
        Log.w(TAG, "Executing scheduled service hot-restart...")
        serviceScope.launch {
            stopFrameCapturing()
            delay(1000)
            startFrameCapturing()
        }
    }

    fun startFrameCapturing() {
        if (_isProcessingActive.value) return
        _isProcessingActive.value = true
        sessions.startSession()
        
        // Spawn active background loop simulating game analysis
        serviceScope.launch {
            var lastFrameTime = System.currentTimeMillis()
            while (_isProcessingActive.value) {
                // Read model constraints limit
                val maxFps = prefs.frameRateLimit
                val delayMs = (1000 / maxFps).toLong()
                
                delay(delayMs)
                
                // Simulate frame intake drawing (mock PUBG background colors and graphics)
                val mockBitmap = Bitmap.createBitmap(640, 640, Bitmap.Config.ARGB_8888)
                
                vision.digestFrame(mockBitmap)
                watchdog.feedWatchdog()
                
                // Track FPS State flow
                val currentTime = System.currentTimeMillis()
                val delta = currentTime - lastFrameTime
                if (delta > 0) {
                    _fpsState.value = 1000f / delta
                }
                lastFrameTime = currentTime

                // Handle scheduled action items
                val pendingAction = actionQueue.pollAction()
                if (pendingAction != null) {
                    val gesture = when (pendingAction) {
                        is ActionType.Tap -> GestureEngine.buildTapGesture(pendingAction.x, pendingAction.y)
                        is ActionType.Drag -> GestureEngine.buildSwipeGesture(
                            pendingAction.startX, pendingAction.startY,
                            pendingAction.endX, pendingAction.endY
                        )
                    }
                    
                    if (gesture != null && AccessibilityBridge.isServiceActive) {
                        AccessibilityBridge.instance?.dispatchGestureCompat(gesture, object : AccessibilityBridge.GestureResultCallback {
                            override fun onSuccess() {
                                actionQueue.incrementDispatched(when(pendingAction) {
                                    is ActionType.Tap -> pendingAction.label
                                    is ActionType.Drag -> pendingAction.label
                                })
                            }
                            override fun onFailure() {
                                Log.e(TAG, "Gesture rejected by access layers.")
                            }
                        })
                    } else {
                        // Software simulated backup dispatch for local research testing logs
                        actionQueue.incrementDispatched(when(pendingAction) {
                            is ActionType.Tap -> "${pendingAction.label} (Simulated)"
                            is ActionType.Drag -> "${pendingAction.label} (Simulated)"
                        })
                    }
                }
            }
        }
    }

    fun stopFrameCapturing() {
        if (!_isProcessingActive.value) return
        _isProcessingActive.value = false
        watchdog.stopMonitoring()
        
        serviceScope.launch {
            // Save metadata results
            sessions.stopAndPersistSession(
                targetPackage = prefs.targetPackage,
                totalFrames = vision.getFramesProcessed(),
                avgInferenceTime = vision.getAverageInferenceTimeMs(),
                detectedCount = vision.getFramesProcessed() * 3, // avg objects
                actionsDispatched = actionQueue.actionsDispatchedCount.value,
                avgFps = _fpsState.value,
                maxThermal = "NORMAL"
            )
            actionQueue.resetCounts()
        }
    }

    private fun createNotificationChannel(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = "AGAA Background Capture Notification"
            val chan = NotificationChannel(CHANNEL_ID, channelName, NotificationManager.IMPORTANCE_DEFAULT)
            chan.lightColor = Color.BLUE
            chan.lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            val service = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            service.createNotificationChannel(chan)
            return CHANNEL_ID
        }
        return ""
    }

    private fun buildForegroundNotification(channelId: String): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, channelId)
            .setOngoing(true)
            .setContentTitle("AGAA Eye Active")
            .setContentText("Edge-AI YOLO stream research service running safely.")
            .setSmallIcon(android.R.drawable.presence_online)
            .setContentIntent(pendingIntent)
            .build()
        }

    override fun onDestroy() {
        stopFrameCapturing()
        powerControl.releaseWakeLock()
        unregisterComponentCallbacks(supervisor)
        vision.shutdown()
        serviceScope.cancel()
        isServiceRunning = false
        Log.w(TAG, "Foreground controller service stopped.")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder = binder
}
