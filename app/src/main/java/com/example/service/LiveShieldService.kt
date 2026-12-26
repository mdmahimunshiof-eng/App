package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ShieldPreferencesRepository
import com.example.engine.LocalBlurEngine
import com.example.model.BlurStyle
import com.example.model.DetectedRegion
import com.example.model.LiveTelemetry
import com.example.model.ShieldSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class LiveShieldService : Service() {

    companion object {
        const val ACTION_START = "com.example.action.START_SHIELD"
        const val ACTION_STOP = "com.example.action.STOP_SHIELD"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.TOGGLE_PAUSE"

        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_DATA_INTENT = "extra_data_intent"

        private const val CHANNEL_ID = "porda_shield_live_channel"
        private const val NOTIFICATION_ID = 2701

        private val _telemetry = MutableStateFlow(LiveTelemetry())
        val telemetry: StateFlow<LiveTelemetry> = _telemetry.asStateFlow()

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, LiveShieldService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_DATA_INTENT, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun togglePause(context: Context) {
            val intent = Intent(context, LiveShieldService::class.java).apply {
                action = ACTION_TOGGLE_PAUSE
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, LiveShieldService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var preferencesRepo: ShieldPreferencesRepository
    private val blurEngine = LocalBlurEngine()

    private var currentSettings = ShieldSettings()
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null

    private var windowManager: WindowManager? = null
    private var overlayView: LiquidBlurOverlayView? = null
    private var floatingPill: View? = null

    private var screenWidth = 1080
    private var screenHeight = 2400
    private var screenDensity = 420

    @Volatile private var isPaused = false
    @Volatile private var isProcessingFrame = false
    @Volatile private var lastFrameProcessedAt = 0L
    private var sessionFaces = 0
    private var sessionFrames = 0
    private var lastSavedFaces = 0
    private var lastSavedFrames = 0

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!currentSettings.autoPauseInSensitiveApps) return
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isPaused = true
                    overlayView?.updateRegions(emptyList(), currentSettings.blurStyle, currentSettings.blurIntensity)
                    updateNotification()
                    _telemetry.update { it.copy(isPaused = true, activeFacesCount = 0) }
                }
                Intent.ACTION_USER_PRESENT -> {
                    isPaused = false
                    updateNotification()
                    _telemetry.update { it.copy(isPaused = false) }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepo = ShieldPreferencesRepository(applicationContext)
        windowManager = getSystemService(WindowManager::class.java)
        createNotificationChannel()
        readDisplayMetrics()

        serviceScope.launch {
            preferencesRepo.settingsFlow.collect { updated ->
                val prevPill = currentSettings.showFloatingPill
                currentSettings = updated
                if (prevPill != updated.showFloatingPill && _telemetry.value.isRunning) {
                    Handler(mainLooper).post {
                        if (updated.showFloatingPill) attachFloatingPill() else detachFloatingPill()
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, -1)
                @Suppress("DEPRECATION")
                val dataIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_DATA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(EXTRA_DATA_INTENT)
                }

                // Android 14+ requires starting foreground service with mediaProjection type BEFORE getMediaProjection()
                startForegroundWithType()

                if (resultCode != -1 && dataIntent != null) {
                    startProjection(resultCode, dataIntent)
                } else {
                    stopSelf()
                }
            }

            ACTION_TOGGLE_PAUSE -> {
                isPaused = !isPaused
                if (isPaused) {
                    overlayView?.updateRegions(emptyList(), currentSettings.blurStyle, currentSettings.blurIntensity)
                }
                updatePillText()
                updateNotification()
                _telemetry.update { it.copy(isPaused = isPaused, activeFacesCount = if (isPaused) 0 else it.activeFacesCount) }
            }

            ACTION_STOP -> {
                stopEverything()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithType() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        if (!Settings.canDrawOverlays(this)) {
            _telemetry.update { it.copy(isRunning = false, errorMessage = "Overlay permission missing") }
            stopSelf()
            return
        }

        readDisplayMetrics()
        isPaused = false
        sessionFaces = 0
        sessionFrames = 0
        lastSavedFaces = 0
        lastSavedFrames = 0

        val manager = getSystemService(MediaProjectionManager::class.java)
        val projection = manager?.getMediaProjection(resultCode, data) ?: run {
            stopSelf()
            return
        }

        // Android 14+ requires registering a callback before calling createVirtualDisplay()
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                stopEverything()
                stopSelf()
            }
        }, Handler(mainLooper))

        mediaProjection = projection
        attachOverlayView()
        if (currentSettings.showFloatingPill) {
            attachFloatingPill()
        }

        val capW = currentSettings.speedPreset.captureWidthPx
        val aspect = screenHeight.toFloat() / max(1, screenWidth).toFloat()
        val capH = max(240, (capW * aspect).toInt())

        captureThread = HandlerThread("PordaShieldCapture").also { it.start() }
        captureHandler = Handler(captureThread!!.looper)

        imageReader = ImageReader.newInstance(capW, capH, PixelFormat.RGBA_8888, 2).apply {
            setOnImageAvailableListener({ reader -> handleCapturedFrame(reader, capW, capH) }, captureHandler)
        }

        virtualDisplay = projection.createVirtualDisplay(
            "PordaShieldCapture",
            capW,
            capH,
            screenDensity,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader!!.surface,
            null,
            captureHandler,
        )

        _telemetry.value = LiveTelemetry(isRunning = true, isPaused = false)
    }

    private fun handleCapturedFrame(reader: ImageReader, capW: Int, capH: Int) {
        val image = try {
            reader.acquireLatestImage()
        } catch (_: Exception) {
            null
        } ?: return

        val now = SystemClock.elapsedRealtime()
        val minIntervalMs = 1000L / max(4, currentSettings.speedPreset.targetFps)

        if (isPaused || isProcessingFrame || (now - lastFrameProcessedAt) < minIntervalMs) {
            image.close()
            return
        }

        val plane = image.planes.firstOrNull()
        if (plane == null) {
            image.close()
            return
        }

        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * capW
        val paddedWidth = capW + rowPadding / max(1, pixelStride)

        val rawBitmap = Bitmap.createBitmap(paddedWidth, capH, Bitmap.Config.ARGB_8888)
        rawBitmap.copyPixelsFromBuffer(buffer)
        image.close()

        val frameBitmap = if (paddedWidth != capW) {
            val cropped = Bitmap.createBitmap(rawBitmap, 0, 0, capW, capH)
            rawBitmap.recycle()
            cropped
        } else {
            rawBitmap
        }

        isProcessingFrame = true
        lastFrameProcessedAt = now

        serviceScope.launch {
            try {
                val scaleX = screenWidth.toFloat() / capW.toFloat()
                val scaleY = screenHeight.toFloat() / capH.toFloat()
                val result = blurEngine.detectRegions(
                    bitmap = frameBitmap,
                    coverageMode = currentSettings.coverageMode,
                    shieldMode = currentSettings.mode,
                    scaleX = scaleX,
                    scaleY = scaleY,
                )

                sessionFrames++
                sessionFaces += result.regions.size

                overlayView?.post {
                    if (!isPaused) {
                        overlayView?.updateRegions(
                            regions = result.regions,
                            style = currentSettings.blurStyle,
                            intensity = currentSettings.blurIntensity,
                        )
                    }
                }

                val fps = (1000f / max(16, result.latencyMs)).coerceAtMost(currentSettings.speedPreset.targetFps.toFloat())
                _telemetry.update {
                    it.copy(
                        activeFacesCount = result.regions.size,
                        lastLatencyMs = result.latencyMs,
                        currentFps = fps,
                        sessionFacesBlurred = sessionFaces,
                        sessionFramesScanned = sessionFrames,
                    )
                }

                // Periodically persist local counters without hammering disk
                if (sessionFrames - lastSavedFrames >= 25) {
                    val deltaFaces = (sessionFaces - lastSavedFaces).toLong()
                    val deltaFrames = (sessionFrames - lastSavedFrames).toLong()
                    lastSavedFaces = sessionFaces
                    lastSavedFrames = sessionFrames
                    preferencesRepo.recordSessionStats(deltaFaces, deltaFrames, result.latencyMs)
                }
            } finally {
                frameBitmap.recycle()
                isProcessingFrame = false
            }
        }
    }

    private fun readDisplayMetrics() {
        val dm = resources.displayMetrics
        screenDensity = resources.configuration.densityDpi
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager?.currentWindowMetrics?.bounds
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                screenWidth = bounds.width()
                screenHeight = bounds.height()
                return
            }
        }
        screenWidth = dm.widthPixels
        screenHeight = dm.heightPixels
    }

    private fun attachOverlayView() {
        if (overlayView != null) return
        val view = LiquidBlurOverlayView(this)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        overlayView = view
        runCatching { windowManager?.addView(view, params) }
    }

    private fun attachFloatingPill() {
        if (floatingPill != null || !Settings.canDrawOverlays(this)) return

        val pill = FrameLayout(this).apply {
            val label = TextView(context).apply {
                text = if (isPaused) "▶" else "⏸"
                setTextColor(Color.WHITE)
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(30, 16, 30, 16)
            }
            addView(label)
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 100f
                setColor(Color.argb(210, 32, 68, 48))
                setStroke(2, Color.argb(170, 255, 255, 255))
            }
            elevation = 16f
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 24
            y = 260
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        pill.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (touchX - event.rawX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager?.updateViewLayout(pill, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        togglePause(this)
                    }
                    true
                }
                else -> false
            }
        }

        floatingPill = pill
        runCatching { windowManager?.addView(pill, params) }
    }

    private fun updatePillText() {
        val pill = floatingPill as? FrameLayout ?: return
        val tv = pill.getChildAt(0) as? TextView ?: return
        tv.text = if (isPaused) "▶" else "⏸"
    }

    private fun detachFloatingPill() {
        floatingPill?.let {
            runCatching { windowManager?.removeView(it) }
        }
        floatingPill = null
    }

    private fun detachOverlayView() {
        overlayView?.let {
            runCatching { windowManager?.removeView(it) }
        }
        overlayView = null
    }

    private fun stopEverything() {
        detachOverlayView()
        detachFloatingPill()
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        mediaProjection?.stop()
        mediaProjection = null
        captureThread?.quitSafely()
        captureThread = null
        captureHandler = null

        val deltaFaces = (sessionFaces - lastSavedFaces).toLong()
        val deltaFrames = (sessionFrames - lastSavedFrames).toLong()
        if (deltaFrames > 0 || deltaFaces > 0) {
            serviceScope.launch {
                preferencesRepo.recordSessionStats(deltaFaces, deltaFrames, _telemetry.value.lastLatencyMs)
            }
        }

        _telemetry.value = LiveTelemetry(isRunning = false, isPaused = false)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, LiveShieldService::class.java).apply { action = ACTION_TOGGLE_PAUSE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, LiveShieldService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val title = if (isPaused) {
            getString(R.string.notification_title_paused)
        } else {
            getString(R.string.notification_title_active)
        }
        val pauseLabel = if (isPaused) getString(R.string.action_resume) else getString(R.string.action_pause)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(getString(R.string.notification_body_local))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, pauseLabel, pauseIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopEverything()
        runCatching { unregisterReceiver(screenReceiver) }
        blurEngine.close()
        serviceScope.cancel()
        super.onDestroy()
    }
}

/**
 * Hardware-accelerated translucent floating overlay rendering smooth frosted Liquid Glass
 * privacy shields over detected on-screen faces and portraits.
 */
private class LiquidBlurOverlayView(context: Context) : View(context) {

    private var targetRegions: List<DetectedRegion> = emptyList()
    private var displayRegions: MutableList<RectF> = mutableListOf()
    private var blurStyle: BlurStyle = BlurStyle.LIQUID_FROST
    private var blurIntensity: Float = 0.8f

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun updateRegions(regions: List<DetectedRegion>, style: BlurStyle, intensity: Float) {
        targetRegions = regions
        blurStyle = style
        blurIntensity = intensity.coerceIn(0.2f, 1.0f)

        // Smooth interpolation to avoid jarring flicker between frames
        if (regions.size != displayRegions.size) {
            displayRegions = regions.map { RectF(it.rect) }.toMutableList()
        } else {
            regions.forEachIndexed { idx, reg ->
                val cur = displayRegions[idx]
                cur.left += (reg.rect.left - cur.left) * 0.62f
                cur.top += (reg.rect.top - cur.top) * 0.62f
                cur.right += (reg.rect.right - cur.right) * 0.62f
                cur.bottom += (reg.rect.bottom - cur.bottom) * 0.62f
            }
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (displayRegions.isEmpty()) return

        displayRegions.forEachIndexed { idx, rect ->
            val radius = targetRegions.getOrNull(idx)?.cornerRadius ?: 38f
            val alpha = (185 + blurIntensity * 65).toInt().coerceIn(160, 252)

            when (blurStyle) {
                BlurStyle.LIQUID_FROST -> {
                    fillPaint.shader = LinearGradient(
                        rect.left, rect.top, rect.right, rect.bottom,
                        Color.argb(alpha, 232, 240, 235),
                        Color.argb(alpha, 198, 214, 204),
                        Shader.TileMode.CLAMP,
                    )
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)

                    rimPaint.shader = LinearGradient(
                        rect.left, rect.top, rect.right, rect.bottom,
                        Color.argb(220, 255, 255, 255),
                        Color.argb(90, 255, 255, 255),
                        Shader.TileMode.CLAMP,
                    )
                    canvas.drawRoundRect(rect, radius, radius, rimPaint)
                }

                BlurStyle.HEAVY_BLUR -> {
                    fillPaint.shader = LinearGradient(
                        rect.left, rect.top, rect.right, rect.bottom,
                        Color.argb((225 + blurIntensity * 30).toInt().coerceAtMost(255), 26, 40, 33),
                        Color.argb((225 + blurIntensity * 30).toInt().coerceAtMost(255), 14, 24, 20),
                        Shader.TileMode.CLAMP,
                    )
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)
                    rimPaint.shader = null
                    rimPaint.color = Color.argb(80, 158, 239, 208)
                    canvas.drawRoundRect(rect, radius, radius, rimPaint)
                }

                BlurStyle.MOSAIC -> {
                    val cell = max(18f, 36f - blurIntensity * 14f)
                    val cols = max(2, (rect.width() / cell).toInt())
                    val rows = max(2, (rect.height() / cell).toInt())
                    val cw = rect.width() / cols
                    val ch = rect.height() / rows
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val shade = if ((r + c) % 2 == 0) 216 else 188
                            gridPaint.color = Color.argb(alpha, shade, shade + 8, shade + 3)
                            canvas.drawRect(
                                rect.left + c * cw,
                                rect.top + r * ch,
                                rect.left + (c + 1) * cw,
                                rect.top + (r + 1) * ch,
                                gridPaint,
                            )
                        }
                    }
                    rimPaint.shader = null
                    rimPaint.color = Color.argb(140, 255, 255, 255)
                    canvas.drawRoundRect(rect, 8f, 8f, rimPaint)
                }
            }
        }
    }
}
