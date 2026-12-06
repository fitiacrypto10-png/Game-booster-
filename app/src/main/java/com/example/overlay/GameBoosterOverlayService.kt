package com.example.overlay

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DeviceTelemetryHelper
import com.example.data.GamingPreferencesRepository
import com.example.model.PerformanceMode
import com.example.model.SavedAudioVolumes
import com.example.shizuku.BoostCommandBuilder
import com.example.shizuku.ShizukuDirectShell
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import kotlin.math.abs
import kotlin.math.roundToInt

class GameBoosterOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var telemetryHelper: DeviceTelemetryHelper
    private lateinit var repository: GamingPreferencesRepository
    private val mainHandler = Handler(Looper.getMainLooper())

    private var edgeHandleView: View? = null
    private var edgeParams: WindowManager.LayoutParams? = null
    private var fpsPillView: View? = null
    private var fpsPillText: TextView? = null
    private var expandedOverlayView: View? = null

    private var isExpanded = false
    private var showFpsCounter = true
    private var isSilentMode = false
    private var isDndEnabled = false
    private var isMiuiAntiThrottle = true
    private var performanceMode = PerformanceMode.BALANCED
    private var activeGamePackage: String? = null
    private var brightnessStepIndex = 1 // 0 -> 40%, 1 -> 75%, 2 -> 100%

    private var savedAudioVolumes: SavedAudioVolumes? = null
    private var currentFps = 60
    private var displayRefreshHz = 60
    private var batteryTempCelsius = 0f
    private var availableRamMb = 0L

    // UI references inside expanded card for live updates
    private var headerTelemetryText: TextView? = null
    private var ramStatusValueText: TextView? = null
    private var silentStatusValueText: TextView? = null
    private var fpsStatusValueText: TextView? = null
    private var boostActionButton: TextView? = null
    private var modeGridLabel: TextView? = null
    private var silentTileIconBg: View? = null
    private var dndTileIconBg: View? = null
    private var fpsTileIconBg: View? = null
    private var miuiTileIconBg: View? = null
    private var cachedQuickApps: List<Pair<String, Drawable>> = emptyList()

    private var choreographer: Choreographer? = null
    private var frameCount = 0
    private var windowStartNs = 0L

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (windowStartNs == 0L) windowStartNs = frameTimeNanos
            frameCount++
            val elapsedNs = frameTimeNanos - windowStartNs
            if (elapsedNs >= 500_000_000L) {
                currentFps = ((frameCount * 1_000_000_000.0) / elapsedNs)
                    .roundToInt()
                    .coerceIn(1, displayRefreshHz)
                frameCount = 0
                windowStartNs = frameTimeNanos
                updateTelemetryViews()
            }
            choreographer?.postFrameCallback(this)
        }
    }

    private val telemetryRunnable = object : Runnable {
        override fun run() {
            refreshDeviceTelemetry()
            updateTelemetryViews()
            mainHandler.postDelayed(this, 1_200L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        telemetryHelper = DeviceTelemetryHelper(this)
        repository = GamingPreferencesRepository(this)

        performanceMode = repository.getPerformanceMode()
        val opts = repository.getBoostOptions()
        isDndEnabled = opts.enableDnd
        isMiuiAntiThrottle = opts.miuiAntiThrottle
        isSilentMode = telemetryHelper.isCurrentlyMuted()
        activeGamePackage = repository.getSelectedGamePackage()

        displayRefreshHz = runCatching {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display?.refreshRate
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay?.refreshRate
            }
            (raw ?: 60f).roundToInt().coerceIn(30, 240)
        }.getOrDefault(60)
        currentFps = displayRefreshHz

        preloadQuickApps()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_UPDATE_STATE -> {
                if (intent.hasExtra(EXTRA_SILENT_MODE)) {
                    isSilentMode = intent.getBooleanExtra(EXTRA_SILENT_MODE, isSilentMode)
                }
                if (intent.hasExtra(EXTRA_SHOW_FPS)) {
                    showFpsCounter = intent.getBooleanExtra(EXTRA_SHOW_FPS, showFpsCounter)
                }
                if (intent.hasExtra(EXTRA_DND_ENABLED)) {
                    isDndEnabled = intent.getBooleanExtra(EXTRA_DND_ENABLED, isDndEnabled)
                }
                if (intent.hasExtra(EXTRA_GAME_PACKAGE)) {
                    activeGamePackage = intent.getStringExtra(EXTRA_GAME_PACKAGE)
                }
                syncFpsPillVisibility()
                refreshExpandedPanelState()
                return START_STICKY
            }

            else -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (intent?.hasExtra(EXTRA_SILENT_MODE) == true) {
                    isSilentMode = intent.getBooleanExtra(EXTRA_SILENT_MODE, isSilentMode)
                }
                if (intent?.hasExtra(EXTRA_SHOW_FPS) == true) {
                    showFpsCounter = intent.getBooleanExtra(EXTRA_SHOW_FPS, showFpsCounter)
                }
                if (intent?.hasExtra(EXTRA_DND_ENABLED) == true) {
                    isDndEnabled = intent.getBooleanExtra(EXTRA_DND_ENABLED, isDndEnabled)
                }
                if (intent?.hasExtra(EXTRA_GAME_PACKAGE) == true) {
                    activeGamePackage = intent.getStringExtra(EXTRA_GAME_PACKAGE)
                }

                startForegroundOverlayNotification()
                attachBaseOverlaysIfNeeded()
                startMonitors()
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        stopMonitors()
        removeAllOverlays()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundOverlayNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIF_CHANNEL_ID,
                getString(R.string.overlay_notif_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, GameBoosterOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(getString(R.string.overlay_notif_text))
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.settings_back), stopIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun attachBaseOverlaysIfNeeded() {
        if (edgeHandleView == null) {
            val handle = createEdgeHandleView()
            val params = WindowManager.LayoutParams(
                dp(24),
                dp(88),
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.START or Gravity.TOP
                x = 0
                y = dp(76)
            }
            runCatching {
                windowManager.addView(handle, params)
                edgeHandleView = handle
                edgeParams = params
            }
        }
        syncFpsPillVisibility()
    }

    private fun syncFpsPillVisibility() {
        if (showFpsCounter && !isExpanded) {
            if (fpsPillView == null) {
                val pill = createFpsPillView()
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    overlayWindowType(),
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = dp(16)
                    y = dp(10)
                }
                runCatching {
                    windowManager.addView(pill, params)
                    fpsPillView = pill
                }
            }
        } else {
            fpsPillView?.let { v ->
                runCatching { windowManager.removeView(v) }
                fpsPillView = null
                fpsPillText = null
            }
        }
    }

    private fun createEdgeHandleView(): View {
        val container = FrameLayout(this).apply {
            setPadding(dp(2), dp(8), dp(10), dp(8))
        }
        val glowingBar = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(99).toFloat()
                setColor(Color.parseColor("#CC1F8FFF"))
                setStroke(dp(1), Color.parseColor("#CC80D4FF"))
            }
        }
        container.addView(
            glowingBar,
            FrameLayout.LayoutParams(dp(5), dp(64), Gravity.START or Gravity.CENTER_VERTICAL)
        )

        var downRawX = 0f
        var downRawY = 0f
        var startY = 0
        var draggedVertically = false
        var triggeredExpand = false

        container.setOnTouchListener { _, event ->
            val params = edgeParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startY = params.y
                    draggedVertically = false
                    triggeredExpand = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!triggeredExpand && dx > dp(22) && dx > abs(dy)) {
                        triggeredExpand = true
                        expandMenu()
                    } else if (!triggeredExpand && abs(dy) > dp(12)) {
                        draggedVertically = true
                        val maxY = (resources.displayMetrics.heightPixels - dp(104)).coerceAtLeast(dp(64))
                        params.y = (startY + dy.toInt()).coerceIn(dp(16), maxY)
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!triggeredExpand && !draggedVertically && abs(dx) < dp(12) && abs(dy) < dp(12)) {
                        expandMenu()
                    }
                    true
                }

                else -> false
            }
        }
        return container
    }

    private fun createFpsPillView(): View {
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(99).toFloat()
                setColor(Color.parseColor("#BF0D111C"))
                setStroke(dp(1), Color.parseColor("#9919E6C1"))
            }
        }
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#30D158"))
            }
        }
        pill.addView(dot, LinearLayout.LayoutParams(dp(7), dp(7)).apply {
            marginEnd = dp(6)
        })
        val tv = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            text = formatTelemetryLine()
        }
        fpsPillText = tv
        pill.addView(tv)
        return pill
    }

    private fun expandMenu() {
        if (isExpanded) return
        isExpanded = true
        syncFpsPillVisibility()
        edgeHandleView?.visibility = View.GONE

        val root = createExpandedOverlayView()
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        val added = runCatching {
            windowManager.addView(root, params)
            expandedOverlayView = root
        }.isSuccess

        if (!added) {
            isExpanded = false
            edgeHandleView?.visibility = View.VISIBLE
            syncFpsPillVisibility()
        } else {
            refreshDeviceTelemetry()
            updateTelemetryViews()
            refreshExpandedPanelState()
        }
    }

    private fun collapseMenu() {
        if (!isExpanded) return
        isExpanded = false
        expandedOverlayView?.let { v ->
            runCatching { windowManager.removeView(v) }
        }
        expandedOverlayView = null
        headerTelemetryText = null
        ramStatusValueText = null
        silentStatusValueText = null
        fpsStatusValueText = null
        boostActionButton = null
        modeGridLabel = null
        silentTileIconBg = null
        dndTileIconBg = null
        fpsTileIconBg = null
        miuiTileIconBg = null
        edgeHandleView?.visibility = View.VISIBLE
        syncFpsPillVisibility()
    }

    private fun createExpandedOverlayView(): View {
        val backdrop = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#59000000"))
            setOnClickListener { collapseMenu() }
        }

        // Main floating container mimicking the Xiaomi Game Turbo dual-pane overlay
        val panelRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isClickable = true // consume taps inside panel so backdrop doesn't close prematurely
        }

        // Swipe-left to collapse on the panel itself
        var swipeStartX = 0f
        panelRow.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    swipeStartX = ev.rawX
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (ev.rawX - swipeStartX < -dp(52)) {
                        collapseMenu()
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }

        // 1) Left Quick App Shortcuts Dock (WhatsApp, Messenger, Telegram, Gaming app, etc.)
        val appStrip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(8), dp(6), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#E0181A22"))
                setStroke(dp(1), Color.parseColor("#2AFFFFFF"))
            }
        }
        val appStripScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(appStrip)
        }

        val appsToShow = cachedQuickApps.take(6)
        if (appsToShow.isEmpty()) {
            appStrip.addView(createQuickAppIconView(packageName, packageManager.getApplicationIcon(packageName)))
        } else {
            appsToShow.forEachIndexed { idx, (pkg, icon) ->
                val itemView = createQuickAppIconView(pkg, icon)
                val lp = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                    if (idx > 0) topMargin = dp(8)
                }
                appStrip.addView(itemView, lp)
            }
        }

        panelRow.addView(
            appStripScroll,
            LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(8)
            }
        )

        // 2) Right Main GAME TURBO Floating Card
        val mainCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), dp(9), dp(11), dp(9))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#EB171A23"))
                setStroke(dp(1), Color.parseColor("#38FFFFFF"))
            }
        }
        val mainCardScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(mainCard)
        }

        // Header Row: GAMETURBO + Live FPS/Temp/RAM + Close button
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandTitle = TextView(this).apply {
            text = "GAMETURBO"
            setTextColor(Color.parseColor("#2E8BFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val telemetryPill = TextView(this).apply {
            text = formatTelemetryLine()
            setTextColor(Color.parseColor("#30D158"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.MONOSPACE
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.END
        }
        headerTelemetryText = telemetryPill
        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#CCFFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(4), dp(4))
            setOnClickListener { collapseMenu() }
        }
        headerRow.addView(brandTitle, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        headerRow.addView(telemetryPill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(8)
        })
        headerRow.addView(closeBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        mainCard.addView(headerRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(7)
        })

        // Upper Boost Summary Box
        val boostBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(9))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#CC232734"))
            }
        }

        val ramRow = createStatusActionRow(
            iconRes = android.R.drawable.ic_menu_manage,
            title = "Vider la mémoire",
            statusText = "${availableRamMb} Mo libre",
            accentHex = "#2E8BFF",
            onValueView = { ramStatusValueText = it },
            onClick = { runOverlayClearRam() }
        )
        val silentRow = createStatusActionRow(
            iconRes = android.R.drawable.ic_lock_silent_mode,
            title = getString(R.string.hud_silent_mode),
            statusText = if (isSilentMode) "Son coupé" else "Normal",
            accentHex = "#FF375F",
            onValueView = { silentStatusValueText = it },
            onClick = { toggleSilentFromOverlay() }
        )
        val fpsRow = createStatusActionRow(
            iconRes = android.R.drawable.ic_menu_compass,
            title = "Surveiller la performance",
            statusText = if (showFpsCounter) "FPS Actif" else "Masqué",
            accentHex = "#30D158",
            onValueView = { fpsStatusValueText = it },
            onClick = { toggleFpsOverlayFromOverlay() }
        )

        boostBox.addView(ramRow)
        boostBox.addView(silentRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(5)
        })
        boostBox.addView(fpsRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(5)
        })

        val boostBtn = TextView(this).apply {
            text = "Augmenter • Booster"
            setTextColor(Color.parseColor("#3898FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#1A2E8BFF"))
                setStroke(dp(1), Color.parseColor("#CC2E8BFF"))
            }
            setOnClickListener { runOverlayFullBoost() }
        }
        boostActionButton = boostBtn
        boostBox.addView(boostBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })

        mainCard.addView(boostBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        })

        // Lower 2x4 Action Grid
        val gridRow1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        gridRow1.addView(
            createGridTile(
                iconRes = android.R.drawable.ic_menu_preferences,
                label = modeShortLabel(),
                active = performanceMode == PerformanceMode.TURBO,
                activeColorHex = "#FF375F",
                onLabelView = { modeGridLabel = it },
                onClick = { cyclePerformanceModeFromOverlay() }
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        gridRow1.addView(
            createGridTile(
                iconRes = android.R.drawable.ic_menu_send,
                label = "Vider RAM",
                active = false,
                activeColorHex = "#2E8BFF",
                onClick = { runOverlayClearRam() }
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        gridRow1.addView(
            createGridTile(
                iconRes = android.R.drawable.ic_lock_silent_mode,
                label = "Silencieux",
                active = isSilentMode,
                activeColorHex = "#FF375F",
                onBgView = { silentTileIconBg = it },
                onClick = { toggleSilentFromOverlay() }
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        gridRow1.addView(
            createGridTile(
                iconRes = android.R.drawable.ic_menu_close_clear_cancel,
                label = "NPD",
                active = isDndEnabled,
                activeColorHex = "#5E5CE6",
                onBgView = { dndTileIconBg = it },
                onClick = { toggleDndFromOverlay() }
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )

        val gridRow2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        gridRow2.addView(
            createGridTile(
                iconRes = android.R.drawable.ic_menu_view,
                label = "FPS HUD",
                active = showFpsCounter,
                activeColorHex = "#30D158",
                onBgView = { fpsTileIconBg = it },
                onClick = { toggleFpsOverlayFromOverlay() }
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        gridRow2.addView(
            createGridTile(
                iconRes = android.R.drawable.ic_menu_always_landscape_portrait,
                label = "Anti-Bride",
                active = isMiuiAntiThrottle,
                activeColorHex = "#FF9F0A",
                onBgView = { miuiTileIconBg = it },
                onClick = { toggleMiuiAntiThrottleFromOverlay() }
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        gridRow2.addView(
            createGridTile(
                iconRes = android.R.drawable.ic_menu_day,
                label = "Luminosité",
                active = false,
                activeColorHex = "#FF9F0A",
                onClick = { cycleBrightnessFromOverlay() }
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        gridRow2.addView(
            createGridTile(
                iconRes = android.R.drawable.ic_menu_revert,
                label = "Espace App",
                active = false,
                activeColorHex = "#2E8BFF",
                onClick = {
                    collapseMenu()
                    startActivity(
                        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )

        mainCard.addView(gridRow1, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(6)
        })
        mainCard.addView(gridRow2, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        panelRow.addView(
            mainCardScroll,
            LinearLayout.LayoutParams(dp(278), ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        backdrop.addView(
            panelRow,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START or Gravity.CENTER_VERTICAL)
        )

        panelRow.translationX = -dp(260).toFloat()
        panelRow.alpha = 0f
        panelRow.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(220L)
            .setInterpolator(DecelerateInterpolator())
            .start()

        return backdrop
    }

    private fun createQuickAppIconView(pkg: String, drawable: Drawable): ImageView {
        return ImageView(this).apply {
            setImageDrawable(drawable)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener {
                collapseMenu()
                runCatching {
                    val launchIntent = packageManager.getLaunchIntentForPackage(pkg)?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (launchIntent != null) startActivity(launchIntent)
                }
            }
        }
    }

    private fun createStatusActionRow(
        iconRes: Int,
        title: String,
        statusText: String,
        accentHex: String,
        onValueView: (TextView) -> Unit,
        onClick: () -> Unit
    ): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(3), dp(2), dp(3))
            setOnClickListener { onClick() }
        }
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            setColorFilter(Color.parseColor(accentHex))
        }
        val label = TextView(this).apply {
            text = title
            setTextColor(Color.parseColor("#E6FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val valueTv = TextView(this).apply {
            text = statusText
            setTextColor(Color.parseColor(accentHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.MONOSPACE
            maxLines = 1
        }
        onValueView(valueTv)
        row.addView(icon, LinearLayout.LayoutParams(dp(16), dp(16)).apply { marginEnd = dp(8) })
        row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        row.addView(valueTv)
        return row
    }

    private fun createGridTile(
        iconRes: Int,
        label: String,
        active: Boolean,
        activeColorHex: String,
        onBgView: ((View) -> Unit)? = null,
        onLabelView: ((TextView) -> Unit)? = null,
        onClick: () -> Unit
    ): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(2), dp(2), dp(2), dp(2))
            setOnClickListener { onClick() }
        }
        val circle = FrameLayout(this).apply {
            background = createTileCircleBg(active, activeColorHex)
        }
        onBgView?.invoke(circle)
        val iv = ImageView(this).apply {
            setImageResource(iconRes)
            setColorFilter(Color.WHITE)
        }
        circle.addView(iv, FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER))

        val tv = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#CCFFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        onLabelView?.invoke(tv)

        col.addView(circle, LinearLayout.LayoutParams(dp(36), dp(36)))
        col.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(3)
        })
        return col
    }

    private fun createTileCircleBg(active: Boolean, activeColorHex: String): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(
                if (active) Color.parseColor(activeColorHex)
                else Color.parseColor("#33FFFFFF")
            )
            if (active) {
                setStroke(dp(1), Color.parseColor("#99FFFFFF"))
            }
        }
    }

    private fun toggleSilentFromOverlay() {
        val next = !isSilentMode
        isSilentMode = next
        if (next) {
            savedAudioVolumes = telemetryHelper.muteDeviceImmediately()
        } else {
            telemetryHelper.restoreDeviceAudio(savedAudioVolumes)
        }
        runShizukuBatch(
            if (next) {
                listOf(
                    "cmd media_session volume --stream 3 --set 0",
                    "cmd media_session volume --stream 1 --set 0",
                    "cmd media_session volume --stream 2 --set 0",
                    "cmd media_session volume --stream 5 --set 0",
                    "cmd notification set_dnd on"
                )
            } else {
                val targetMusic = (savedAudioVolumes?.musicVolume ?: 7).coerceAtLeast(1)
                buildList {
                    add("cmd media_session volume --stream 3 --set $targetMusic")
                    savedAudioVolumes?.let {
                        add("cmd media_session volume --stream 1 --set ${it.systemVolume}")
                        add("cmd media_session volume --stream 2 --set ${it.ringVolume}")
                        add("cmd media_session volume --stream 5 --set ${it.notificationVolume}")
                    }
                    if (!isDndEnabled) add("cmd notification set_dnd off")
                }
            }
        )
        refreshExpandedPanelState()
        updateTelemetryViews()
        broadcastOverlayStateSync()
    }

    private fun toggleDndFromOverlay() {
        isDndEnabled = !isDndEnabled
        val updatedOpts = repository.getBoostOptions().copy(enableDnd = isDndEnabled)
        repository.saveBoostOptions(updatedOpts)
        runShizukuBatch(listOf(if (isDndEnabled) "cmd notification set_dnd on" else "cmd notification set_dnd off"))
        refreshExpandedPanelState()
        broadcastOverlayStateSync()
    }

    private fun toggleFpsOverlayFromOverlay() {
        showFpsCounter = !showFpsCounter
        refreshExpandedPanelState()
        broadcastOverlayStateSync()
    }

    private fun toggleMiuiAntiThrottleFromOverlay() {
        isMiuiAntiThrottle = !isMiuiAntiThrottle
        val updatedOpts = repository.getBoostOptions().copy(miuiAntiThrottle = isMiuiAntiThrottle)
        repository.saveBoostOptions(updatedOpts)
        if (isMiuiAntiThrottle) {
            runShizukuBatch(
                listOf(
                    "settings put system speed_mode 1",
                    "settings put system POWER_PERFORMANCE_MODE_OPEN 1",
                    "am force-stop ${BoostCommandBuilder.MIUI_JOYOSE_PKG}"
                )
            )
        } else {
            runShizukuBatch(listOf("settings put system speed_mode 0"))
        }
        refreshExpandedPanelState()
        broadcastOverlayStateSync()
    }

    private fun cyclePerformanceModeFromOverlay() {
        performanceMode = when (performanceMode) {
            PerformanceMode.ECO -> PerformanceMode.BALANCED
            PerformanceMode.BALANCED -> PerformanceMode.TURBO
            PerformanceMode.TURBO -> PerformanceMode.ECO
        }
        repository.setPerformanceMode(performanceMode)
        modeGridLabel?.text = modeShortLabel()
        runOverlayFullBoost()
        broadcastOverlayStateSync()
    }

    private fun cycleBrightnessFromOverlay() {
        brightnessStepIndex = (brightnessStepIndex + 1) % 3
        val level = when (brightnessStepIndex) {
            0 -> 95
            1 -> 185
            else -> 255
        }
        runShizukuBatch(listOf("settings put system screen_brightness $level"))
    }

    private fun runOverlayClearRam() {
        val beforeMb = availableRamMb
        boostActionButton?.text = "Nettoyage RAM…"
        serviceScope.launch {
            val steps = BoostCommandBuilder.buildFreeRamAndCacheSteps()
            withContext(Dispatchers.IO) {
                if (isShizukuReady()) {
                    steps.forEach { ShizukuDirectShell.executeShell(it.command) }
                }
            }
            refreshDeviceTelemetry()
            val gained = (availableRamMb - beforeMb).coerceAtLeast(0L)
            boostActionButton?.text = if (gained > 0) "✓ +$gained Mo libérés" else "✓ RAM nettoyée ($availableRamMb Mo)"
            updateTelemetryViews()
            refreshExpandedPanelState()
        }
    }

    private fun runOverlayFullBoost() {
        val beforeMb = availableRamMb
        boostActionButton?.text = "Optimisation en cours…"
        val targetPkg = activeGamePackage ?: packageName
        val heavyPkgs = repository.getHeavyApps().filter { it.isEnabled }.map { it.packageName }
        val opts = repository.getBoostOptions()
        val steps = BoostCommandBuilder.buildBoostCommands(
            gamePackage = targetPkg,
            heavyPackages = heavyPkgs,
            selfPackage = packageName,
            performanceMode = performanceMode,
            options = opts,
            sdkInt = Build.VERSION.SDK_INT
        )
        serviceScope.launch {
            withContext(Dispatchers.IO) {
                if (isShizukuReady()) {
                    steps.forEach { ShizukuDirectShell.executeShell(it.command) }
                }
            }
            refreshDeviceTelemetry()
            val gained = (availableRamMb - beforeMb).coerceAtLeast(0L)
            boostActionButton?.text = "✓ Boost ${modeShortLabel()} (+${gained} Mo)"
            updateTelemetryViews()
            refreshExpandedPanelState()
        }
    }

    private fun runShizukuBatch(commands: List<String>) {
        if (commands.isEmpty()) return
        serviceScope.launch(Dispatchers.IO) {
            if (isShizukuReady()) {
                commands.forEach { ShizukuDirectShell.executeShell(it) }
            }
        }
    }

    private fun isShizukuReady(): Boolean {
        return runCatching {
            Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    private fun broadcastOverlayStateSync() {
        val syncIntent = Intent(ACTION_OVERLAY_STATE_SYNC).apply {
            setPackage(packageName)
            putExtra(EXTRA_SILENT_MODE, isSilentMode)
            putExtra(EXTRA_SHOW_FPS, showFpsCounter)
            putExtra(EXTRA_DND_ENABLED, isDndEnabled)
            putExtra(EXTRA_MIUI_ANTI_THROTTLE, isMiuiAntiThrottle)
            putExtra(EXTRA_PERFORMANCE_MODE, performanceMode.name)
        }
        sendBroadcast(syncIntent)
    }

    private fun refreshExpandedPanelState() {
        ramStatusValueText?.text = "${availableRamMb} Mo libre"
        silentStatusValueText?.apply {
            text = if (isSilentMode) "Son coupé" else "Normal"
            setTextColor(Color.parseColor(if (isSilentMode) "#FF375F" else "#9EA8C0"))
        }
        fpsStatusValueText?.apply {
            text = if (showFpsCounter) "FPS Actif" else "Masqué"
            setTextColor(Color.parseColor(if (showFpsCounter) "#30D158" else "#9EA8C0"))
        }
        silentTileIconBg?.background = createTileCircleBg(isSilentMode, "#FF375F")
        dndTileIconBg?.background = createTileCircleBg(isDndEnabled, "#5E5CE6")
        fpsTileIconBg?.background = createTileCircleBg(showFpsCounter, "#30D158")
        miuiTileIconBg?.background = createTileCircleBg(isMiuiAntiThrottle, "#FF9F0A")
        modeGridLabel?.text = modeShortLabel()
    }

    private fun modeShortLabel(): String = when (performanceMode) {
        PerformanceMode.ECO -> "Éco"
        PerformanceMode.BALANCED -> "Équilibré"
        PerformanceMode.TURBO -> "Turbo"
    }

    private fun startMonitors() {
        if (choreographer == null) {
            choreographer = Choreographer.getInstance()
            frameCount = 0
            windowStartNs = 0L
            choreographer?.postFrameCallback(frameCallback)
        }
        mainHandler.removeCallbacks(telemetryRunnable)
        mainHandler.post(telemetryRunnable)
    }

    private fun stopMonitors() {
        choreographer?.removeFrameCallback(frameCallback)
        choreographer = null
        mainHandler.removeCallbacks(telemetryRunnable)
    }

    private fun removeAllOverlays() {
        collapseMenu()
        edgeHandleView?.let { v -> runCatching { windowManager.removeView(v) } }
        edgeHandleView = null
        fpsPillView?.let { v -> runCatching { windowManager.removeView(v) } }
        fpsPillView = null
        fpsPillText = null
    }

    private fun refreshDeviceTelemetry() {
        val (_, temp) = telemetryHelper.readBatteryStats()
        batteryTempCelsius = temp
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am != null) {
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            availableRamMb = memInfo.availMem / (1024L * 1024L)
        }
    }

    private fun formatTelemetryLine(): String {
        val tempStr = if (batteryTempCelsius > 0f) {
            String.format(Locale.US, "%.0f°C", batteryTempCelsius)
        } else {
            "${displayRefreshHz}Hz"
        }
        val ramStr = String.format(Locale.US, "%.1f Go", availableRamMb / 1024f)
        val muteSuffix = if (isSilentMode) " • MUET" else ""
        return "$currentFps FPS • $tempStr • $ramStr$muteSuffix"
    }

    private fun updateTelemetryViews() {
        val line = formatTelemetryLine()
        fpsPillText?.text = line
        headerTelemetryText?.text = line
        ramStatusValueText?.text = "${availableRamMb} Mo libre"
    }

    private fun preloadQuickApps() {
        serviceScope.launch(Dispatchers.IO) {
            val candidates = listOf(
                "com.whatsapp",
                "com.facebook.orca",
                "org.telegram.messenger",
                "com.discord",
                "com.facebook.katana",
                "ru.zdevs.zarchiver",
                "com.miui.screenrecorder",
                packageName
            )
            val loaded = mutableListOf<Pair<String, Drawable>>()
            for (pkg in candidates) {
                if (pkg == activeGamePackage) continue
                val hasLauncher = packageManager.getLaunchIntentForPackage(pkg) != null
                if (hasLauncher) {
                    val icon = runCatching { packageManager.getApplicationIcon(pkg) }.getOrNull()
                    if (icon != null) loaded += pkg to icon
                }
                if (loaded.size >= 5) break
            }
            if (loaded.none { it.first == packageName }) {
                runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()?.let {
                    loaded += packageName to it
                }
            }
            withContext(Dispatchers.Main) {
                cachedQuickApps = loaded
            }
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).roundToInt()
    }

    companion object {
        const val ACTION_START = "com.example.overlay.ACTION_START"
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
        const val ACTION_UPDATE_STATE = "com.example.overlay.ACTION_UPDATE_STATE"
        const val ACTION_OVERLAY_STATE_SYNC = "com.example.overlay.ACTION_OVERLAY_STATE_SYNC"

        const val EXTRA_SILENT_MODE = "extra_silent_mode"
        const val EXTRA_SHOW_FPS = "extra_show_fps"
        const val EXTRA_DND_ENABLED = "extra_dnd_enabled"
        const val EXTRA_MIUI_ANTI_THROTTLE = "extra_miui_anti_throttle"
        const val EXTRA_PERFORMANCE_MODE = "extra_performance_mode"
        const val EXTRA_GAME_PACKAGE = "extra_game_package"

        private const val NOTIF_CHANNEL_ID = "game_booster_overlay_channel"
        private const val NOTIF_ID = 4022
    }
}
