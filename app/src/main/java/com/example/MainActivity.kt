package com.example

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.model.AppFilter
import com.example.model.PerformanceMode
import com.example.model.SettingsTab
import com.example.model.ShizukuConnectionState
import com.example.overlay.GameBoosterOverlayService
import com.example.shizuku.GameBoostUserService
import com.example.shizuku.ShizukuDirectShell
import com.example.ui.GamingUiState
import com.example.ui.MainViewModel
import com.example.ui.components.BoostShockwaveOverlay
import com.example.ui.components.GameSpaceIntroAnimation
import com.example.ui.components.ShizukuHelperDialog
import com.example.ui.screens.GameSpaceHomeScreen
import com.example.ui.screens.SettingsOverlayScreen
import com.example.ui.theme.EspaceGamingProTheme
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var isUserServiceBound = false
    private var isDirectShellActive = false
    private var isBindingInProgress = false
    private var hasAutoPromptedPermission = false
    private var permissionRequestResultReceived = false
    private var isOverlayServiceStarted = false
    private var isOverlayReceiverRegistered = false
    private var bindTimeoutJob: Job? = null
    private var permissionMonitorJob: Job? = null
    private var binderPollJob: Job? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Overlay foreground service works regardless, notification is optional */ }

    private val overlaySyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != GameBoosterOverlayService.ACTION_OVERLAY_STATE_SYNC) return
            viewModel.syncStateFromInGameOverlay(
                isSilent = intent.getBooleanExtra(GameBoosterOverlayService.EXTRA_SILENT_MODE, false),
                showFps = intent.getBooleanExtra(GameBoosterOverlayService.EXTRA_SHOW_FPS, true),
                enableDnd = intent.getBooleanExtra(GameBoosterOverlayService.EXTRA_DND_ENABLED, false),
                miuiAntiThrottle = intent.getBooleanExtra(GameBoosterOverlayService.EXTRA_MIUI_ANTI_THROTTLE, true),
                modeName = intent.getStringExtra(GameBoosterOverlayService.EXTRA_PERFORMANCE_MODE)
            )
        }
    }

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(packageName, GameBoostUserService::class.java.name)
        )
            .daemon(false)
            .tag("gameboost")
            .processNameSuffix("gameboost_service")
            .debuggable(false)
            .version(BuildConfig.VERSION_CODE)
    }

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            bindTimeoutJob?.cancel()
            isBindingInProgress = false
            val aidlService = IGameBoostService.Stub.asInterface(service)
            if (aidlService != null) {
                isUserServiceBound = true
                isDirectShellActive = false
                val uid = runCatching { Shizuku.getUid() }.getOrDefault(2000)
                val apiVersion = runCatching { Shizuku.getVersion() }.getOrDefault(13)
                viewModel.onUserServiceConnected(
                    service = aidlService,
                    uid = uid,
                    apiVersion = apiVersion,
                    isFallbackDirectShell = false
                )
            } else {
                isUserServiceBound = false
                refreshShizukuConnectionState()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            bindTimeoutJob?.cancel()
            isUserServiceBound = false
            isBindingInProgress = false
            if (!isDirectShellActive) {
                val next = computeBaseShizukuState()
                viewModel.onUserServiceDisconnected(next)
            }
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshShizukuConnectionState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        bindTimeoutJob?.cancel()
        isUserServiceBound = false
        isDirectShellActive = false
        isBindingInProgress = false
        viewModel.onUserServiceDisconnected(ShizukuConnectionState.NotRunning)
    }

    private val requestPermissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
                permissionRequestResultReceived = true
                permissionMonitorJob?.cancel()
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    bindGameBoostUserService(forceRetry = false)
                } else {
                    isBindingInProgress = false
                    val rationale = runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(true)
                    viewModel.updateShizukuState(ShizukuConnectionState.Unauthorized(rationale = rationale))
                    viewModel.setShowShizukuHelperDialog(true)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.setShizukuInstalled(isShizukuAppInstalled())
        viewModel.setHasOverlayPermission(Settings.canDrawOverlays(this))

        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(requestPermissionResultListener)

        refreshShizukuConnectionState()
        registerOverlaySyncReceiverIfNeeded()

        setContent {
            EspaceGamingProTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(uiState.snackbarMessage) {
                    val msg = uiState.snackbarMessage
                    if (!msg.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.consumeSnackbar()
                    }
                }

                // Automatically prompt Shizuku permission once after intro finishes if Unauthorized
                LaunchedEffect(uiState.showEntryAnimation, uiState.shizukuState) {
                    if (!uiState.showEntryAnimation &&
                        uiState.shizukuState is ShizukuConnectionState.Unauthorized &&
                        !hasAutoPromptedPermission
                    ) {
                        hasAutoPromptedPermission = true
                        requestShizukuPermission(autoTriggered = true)
                    }
                }

                LaunchedEffect(uiState.brightnessOverride) {
                    val attrs = window.attributes
                    attrs.screenBrightness = uiState.brightnessOverride
                        ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    window.attributes = attrs
                }

                LaunchedEffect(
                    uiState.isSilentMode,
                    uiState.showFpsCounter,
                    uiState.boostOptions.enableDnd,
                    uiState.selectedGamePackage
                ) {
                    if (isOverlayServiceStarted && Settings.canDrawOverlays(this@MainActivity)) {
                        pushOverlayStateUpdate(GameBoosterOverlayService.ACTION_UPDATE_STATE)
                    }
                }

                EspaceGamingProRoot(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onIntroFinished = viewModel::finishEntryAnimation,
                    onReplayIntro = viewModel::replayEntryAnimation,
                    onOpenSettings = { tab -> viewModel.openSettings(tab) },
                    onCloseSettings = viewModel::closeSettings,
                    onSelectSettingsTab = viewModel::selectSettingsTab,
                    onOpenShizukuApp = ::openShizukuApp,
                    onOpenShizukuAppSettings = ::openShizukuAppSystemSettings,
                    onRequestShizukuPermission = { requestShizukuPermission(autoTriggered = false) },
                    onRetryShizukuBind = { bindGameBoostUserService(forceRetry = true) },
                    onOpenShizukuHelper = { viewModel.setShowShizukuHelperDialog(true) },
                    onDismissShizukuHelper = { viewModel.setShowShizukuHelperDialog(false) },
                    isBinderAlive = { runCatching { Shizuku.pingBinder() }.getOrDefault(false) },
                    isPermissionGranted = {
                        runCatching {
                            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                        }.getOrDefault(false)
                    },
                    onSelectGame = viewModel::selectGame,
                    onSelectPerformanceMode = viewModel::selectPerformanceMode,
                    onUpdateLiveFps = viewModel::updateLiveFps,
                    onSetHudMenuOpen = viewModel::setHudMenuOpen,
                    onToggleSilentMode = viewModel::toggleSilentMode,
                    onToggleInGameOverlay = ::handleToggleInGameOverlay,
                    onToggleHudDnd = viewModel::toggleHudDnd,
                    onToggleShowFps = viewModel::setShowFpsCounter,
                    onToggleFastAnimations = viewModel::toggleFastAnimations,
                    onBrightnessChange = viewModel::setBrightnessOverride,
                    onBrightnessChangeFinished = viewModel::applySystemBrightnessViaShizuku,
                    onHudBoostNow = viewModel::quickBoostFromHud,
                    onToggleDnd = viewModel::setEnableDnd,
                    onToggleDeepFreeze = viewModel::setDeepFreeze,
                    onToggleDownscale80 = viewModel::setDownscale80,
                    onToggleMiuiAntiThrottle = viewModel::setMiuiAntiThrottle,
                    onToggleWifiAntiPing = viewModel::setWifiAntiPing,
                    onToggleTrimCaches = viewModel::setTrimCachesBeforePlay,
                    onFreeRamNow = viewModel::freeRamAndCachesNow,
                    onCompileGameAot = viewModel::compileSelectedGameSpeed,
                    onAddMiuiBloatware = viewModel::addMiuiBloatwareToHeavyApps,
                    onBoostAndLaunch = { viewModel.activateBoostAndLaunchGame(::launchAppByPackage) },
                    onRestoreNormal = viewModel::restoreNormalMode,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onFilterChange = viewModel::updateAppFilter,
                    onToggleHeavyApp = viewModel::toggleHeavyApp,
                    onAddCustomHeavyApp = viewModel::addOrToggleHeavyPackage,
                    onRemoveCustomHeavyApp = viewModel::removeCustomHeavyApp,
                    onRunTerminalCommand = viewModel::runTerminalCommand,
                    onClearTerminalLogs = viewModel::clearTerminalLogs,
                    onGithubRepoChange = viewModel::updateGithubRepoSlug,
                    onCheckGithubUpdates = viewModel::checkGitHubUpdates,
                    onOpenUrl = ::openExternalUrl
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val canDraw = Settings.canDrawOverlays(this)
        viewModel.setHasOverlayPermission(canDraw)
        viewModel.setShizukuInstalled(isShizukuAppInstalled())
        refreshShizukuConnectionState()
        startBinderPollingIfNeeded()
    }

    override fun onPause() {
        binderPollJob?.cancel()
        super.onPause()
    }

    override fun onDestroy() {
        bindTimeoutJob?.cancel()
        permissionMonitorJob?.cancel()
        binderPollJob?.cancel()
        if (isOverlayReceiverRegistered) {
            runCatching { unregisterReceiver(overlaySyncReceiver) }
            isOverlayReceiverRegistered = false
        }
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(requestPermissionResultListener)
        unbindGameBoostUserService()
        super.onDestroy()
    }

    private fun isShizukuAppInstalled(): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(SHIZUKU_PACKAGE_NAME, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(SHIZUKU_PACKAGE_NAME, 0)
            }
            true
        }.getOrDefault(false)
    }

    private fun startBinderPollingIfNeeded() {
        binderPollJob?.cancel()
        binderPollJob = lifecycleScope.launch {
            repeat(10) {
                delay(2_000L)
                val current = viewModel.uiState.value.shizukuState
                if (current is ShizukuConnectionState.Ready) return@launch
                val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
                if (binderAlive && current is ShizukuConnectionState.NotRunning) {
                    refreshShizukuConnectionState()
                    return@launch
                }
            }
        }
    }

    private fun computeBaseShizukuState(): ShizukuConnectionState {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive) return ShizukuConnectionState.NotRunning
        if (runCatching { Shizuku.isPreV11() }.getOrDefault(false)) {
            return ShizukuConnectionState.BindingTimeout("Version Shizuku obsolète (< v11). Mettez à jour Shizuku.")
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        return if (granted) {
            ShizukuConnectionState.Binding
        } else {
            val rationale = runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(false)
            ShizukuConnectionState.Unauthorized(rationale = rationale)
        }
    }

    private fun refreshShizukuConnectionState() {
        val baseState = computeBaseShizukuState()
        when (baseState) {
            ShizukuConnectionState.NotRunning -> {
                bindTimeoutJob?.cancel()
                isUserServiceBound = false
                isDirectShellActive = false
                isBindingInProgress = false
                viewModel.onUserServiceDisconnected(ShizukuConnectionState.NotRunning)
            }

            is ShizukuConnectionState.Unauthorized -> {
                bindTimeoutJob?.cancel()
                isUserServiceBound = false
                isDirectShellActive = false
                isBindingInProgress = false
                viewModel.onUserServiceDisconnected(baseState)
            }

            is ShizukuConnectionState.BindingTimeout -> {
                bindTimeoutJob?.cancel()
                isUserServiceBound = false
                isDirectShellActive = false
                isBindingInProgress = false
                viewModel.onUserServiceDisconnected(baseState)
            }

            ShizukuConnectionState.Binding -> {
                if (!isUserServiceBound && !isDirectShellActive && !isBindingInProgress) {
                    viewModel.updateShizukuState(ShizukuConnectionState.Binding)
                    bindGameBoostUserService(forceRetry = false)
                }
            }

            is ShizukuConnectionState.Ready -> Unit
        }
    }

    private fun requestShizukuPermission(autoTriggered: Boolean) {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive) {
            viewModel.updateShizukuState(ShizukuConnectionState.NotRunning)
            if (!autoTriggered) {
                viewModel.setShowShizukuHelperDialog(true)
            }
            return
        }

        val alreadyGranted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (alreadyGranted) {
            bindGameBoostUserService(forceRetry = true)
            return
        }

        permissionRequestResultReceived = false
        val requested = runCatching {
            Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
        }

        if (requested.isFailure) {
            viewModel.setShowShizukuHelperDialog(true)
            return
        }

        // If MIUI blocks Shizuku's background permission Activity, open helper dialog after 1.8s
        if (!autoTriggered) {
            permissionMonitorJob?.cancel()
            permissionMonitorJob = lifecycleScope.launch {
                delay(1_800L)
                val nowGranted = runCatching {
                    Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                }.getOrDefault(false)
                if (nowGranted) {
                    bindGameBoostUserService(forceRetry = false)
                } else if (!permissionRequestResultReceived) {
                    viewModel.setShowShizukuHelperDialog(true)
                }
            }
        }
    }

    private fun bindGameBoostUserService(forceRetry: Boolean) {
        if (isUserServiceBound && !forceRetry) return
        if (isBindingInProgress && !forceRetry) return

        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive) {
            isBindingInProgress = false
            isUserServiceBound = false
            viewModel.onUserServiceDisconnected(ShizukuConnectionState.NotRunning)
            return
        }

        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!granted) {
            isBindingInProgress = false
            isUserServiceBound = false
            viewModel.onUserServiceDisconnected(ShizukuConnectionState.Unauthorized())
            return
        }

        if (forceRetry) {
            unbindGameBoostUserService()
        }

        isBindingInProgress = true
        viewModel.updateShizukuState(ShizukuConnectionState.Binding)

        runCatching {
            Shizuku.bindUserService(userServiceArgs, userServiceConnection)
            scheduleBindWatchdog()
        }.onFailure { err ->
            isUserServiceBound = false
            isBindingInProgress = false
            lifecycleScope.launch {
                val activatedFallback = tryActivateDirectShellFallback()
                if (!activatedFallback) {
                    viewModel.updateShizukuState(
                        ShizukuConnectionState.BindingTimeout(
                            "Erreur IPC Shizuku : ${err.message ?: "inconnue"}"
                        )
                    )
                }
            }
        }
    }

    private fun scheduleBindWatchdog() {
        bindTimeoutJob?.cancel()
        bindTimeoutJob = lifecycleScope.launch {
            delay(1_200L)
            if (isUserServiceBound) return@launch

            val base = computeBaseShizukuState()
            if (base != ShizukuConnectionState.Binding) {
                isBindingInProgress = false
                viewModel.updateShizukuState(base)
                return@launch
            }

            // If UserService IPC is delayed/blocked on MIUI (LoadedApk NPE), use IShizukuService.newProcess
            if (tryActivateDirectShellFallback()) {
                isBindingInProgress = false
                return@launch
            }

            delay(3_200L)
            if (!isUserServiceBound && !isDirectShellActive) {
                if (tryActivateDirectShellFallback()) {
                    isBindingInProgress = false
                    return@launch
                }
                isBindingInProgress = false
                val detail = ShizukuDirectShell.lastErrorMessage?.let { " ($it)" }.orEmpty()
                viewModel.updateShizukuState(
                    ShizukuConnectionState.BindingTimeout(
                        "Le service Shizuku ne répond pas sur cet appareil$detail. Vérifiez l'autorisation dans Shizuku et le démarrage automatique MIUI."
                    )
                )
            }
        }
    }

    private suspend fun tryActivateDirectShellFallback(): Boolean {
        val ok = withContext(Dispatchers.IO) {
            ShizukuDirectShell.testAvailable()
        }
        if (!ok) return false
        isDirectShellActive = true
        val uid = runCatching { Shizuku.getUid() }.getOrDefault(2000)
        val apiVersion = runCatching { Shizuku.getVersion() }.getOrDefault(13)
        viewModel.onUserServiceConnected(
            service = ShizukuDirectShell.createServiceAdapter(),
            uid = uid,
            apiVersion = apiVersion,
            isFallbackDirectShell = true
        )
        return true
    }

    private fun unbindGameBoostUserService() {
        bindTimeoutJob?.cancel()
        isBindingInProgress = false
        isDirectShellActive = false
        runCatching {
            Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true)
        }
        isUserServiceBound = false
    }

    private fun openShizukuApp() {
        val launchIntent = packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE_NAME)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
        } else {
            viewModel.showMessage(getString(R.string.shizuku_not_installed_msg))
            runCatching {
                val playIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$SHIZUKU_PACKAGE_NAME")
                )
                startActivity(playIntent)
            }
        }
    }

    private fun openShizukuAppSystemSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", SHIZUKU_PACKAGE_NAME, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }.onFailure {
            openShizukuApp()
        }
    }

    private fun registerOverlaySyncReceiverIfNeeded() {
        if (isOverlayReceiverRegistered) return
        val filter = IntentFilter(GameBoosterOverlayService.ACTION_OVERLAY_STATE_SYNC)
        ContextCompat.registerReceiver(
            this,
            overlaySyncReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        isOverlayReceiverRegistered = true
    }

    private fun handleToggleInGameOverlay(enable: Boolean) {
        if (enable) {
            if (!Settings.canDrawOverlays(this)) {
                viewModel.showMessage(getString(R.string.overlay_permission_needed))
                runCatching {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                }
                return
            }
            requestPostNotificationsIfNeeded()
            viewModel.setInGameOverlayEnabled(true)
            startInGameOverlayService(viewModel.uiState.value.selectedGamePackage)
            viewModel.showMessage("Menu flottant en jeu activé : glissez depuis le bord gauche.")
        } else {
            viewModel.setInGameOverlayEnabled(false)
            stopInGameOverlayService()
            viewModel.showMessage("Menu flottant en jeu désactivé.")
        }
    }

    private fun requestPostNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    private fun startInGameOverlayService(gamePackage: String?) {
        if (!Settings.canDrawOverlays(this)) return
        requestPostNotificationsIfNeeded()
        val state = viewModel.uiState.value
        val intent = Intent(this, GameBoosterOverlayService::class.java).apply {
            action = GameBoosterOverlayService.ACTION_START
            putExtra(GameBoosterOverlayService.EXTRA_SILENT_MODE, state.isSilentMode)
            putExtra(GameBoosterOverlayService.EXTRA_SHOW_FPS, state.showFpsCounter)
            putExtra(GameBoosterOverlayService.EXTRA_DND_ENABLED, state.boostOptions.enableDnd)
            putExtra(GameBoosterOverlayService.EXTRA_GAME_PACKAGE, gamePackage)
        }
        runCatching {
            ContextCompat.startForegroundService(this, intent)
            isOverlayServiceStarted = true
        }
    }

    private fun pushOverlayStateUpdate(actionName: String) {
        val state = viewModel.uiState.value
        val intent = Intent(this, GameBoosterOverlayService::class.java).apply {
            action = actionName
            putExtra(GameBoosterOverlayService.EXTRA_SILENT_MODE, state.isSilentMode)
            putExtra(GameBoosterOverlayService.EXTRA_SHOW_FPS, state.showFpsCounter)
            putExtra(GameBoosterOverlayService.EXTRA_DND_ENABLED, state.boostOptions.enableDnd)
            putExtra(GameBoosterOverlayService.EXTRA_GAME_PACKAGE, state.selectedGamePackage)
        }
        runCatching { startService(intent) }
    }

    private fun stopInGameOverlayService() {
        isOverlayServiceStarted = false
        val intent = Intent(this, GameBoosterOverlayService::class.java).apply {
            action = GameBoosterOverlayService.ACTION_STOP
        }
        runCatching { startService(intent) }
    }

    private fun launchAppByPackage(pkg: String): Boolean {
        if (viewModel.uiState.value.isInGameOverlayEnabled && Settings.canDrawOverlays(this)) {
            startInGameOverlayService(pkg)
        }

        val directIntent = packageManager.getLaunchIntentForPackage(pkg)
        if (directIntent != null) {
            directIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { startActivity(directIntent) }.isSuccess) {
                return true
            }
        }

        val queryIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(pkg)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(queryIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(queryIntent, 0)
        }
        val activityInfo = resolved.firstOrNull()?.activityInfo ?: return false
        val fallbackIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(activityInfo.packageName, activityInfo.name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            startActivity(fallbackIntent)
            true
        }.getOrDefault(false)
    }

    private fun openExternalUrl(url: String) {
        if (!url.startsWith("https://")) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }.onFailure {
            viewModel.showMessage("Impossible d'ouvrir le lien GitHub.")
        }
    }

    companion object {
        private const val SHIZUKU_PERMISSION_REQUEST_CODE = 1001
        private const val SHIZUKU_PACKAGE_NAME = "moe.shizuku.privileged.api"
    }
}

@Composable
private fun EspaceGamingProRoot(
    uiState: GamingUiState,
    snackbarHostState: SnackbarHostState,
    onIntroFinished: () -> Unit,
    onReplayIntro: () -> Unit,
    onOpenSettings: (SettingsTab) -> Unit,
    onCloseSettings: () -> Unit,
    onSelectSettingsTab: (SettingsTab) -> Unit,
    onOpenShizukuApp: () -> Unit,
    onOpenShizukuAppSettings: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onRetryShizukuBind: () -> Unit,
    onOpenShizukuHelper: () -> Unit,
    onDismissShizukuHelper: () -> Unit,
    isBinderAlive: () -> Boolean,
    isPermissionGranted: () -> Boolean,
    onSelectGame: (String) -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onUpdateLiveFps: (fps: Int, refreshHz: Int) -> Unit,
    onSetHudMenuOpen: (Boolean) -> Unit,
    onToggleSilentMode: (Boolean) -> Unit,
    onToggleInGameOverlay: (Boolean) -> Unit,
    onToggleHudDnd: (Boolean) -> Unit,
    onToggleShowFps: (Boolean) -> Unit,
    onToggleFastAnimations: (Boolean) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onBrightnessChangeFinished: (Float) -> Unit,
    onHudBoostNow: () -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onToggleDeepFreeze: (Boolean) -> Unit,
    onToggleDownscale80: (Boolean) -> Unit,
    onToggleMiuiAntiThrottle: (Boolean) -> Unit,
    onToggleWifiAntiPing: (Boolean) -> Unit,
    onToggleTrimCaches: (Boolean) -> Unit,
    onFreeRamNow: () -> Unit,
    onCompileGameAot: () -> Unit,
    onAddMiuiBloatware: () -> Unit,
    onBoostAndLaunch: () -> Unit,
    onRestoreNormal: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (AppFilter) -> Unit,
    onToggleHeavyApp: (String) -> Unit,
    onAddCustomHeavyApp: (String, String?) -> Unit,
    onRemoveCustomHeavyApp: (String) -> Unit,
    onRunTerminalCommand: (String) -> Unit,
    onClearTerminalLogs: () -> Unit,
    onGithubRepoChange: (String) -> Unit,
    onCheckGithubUpdates: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            GameSpaceHomeScreen(
                uiState = uiState,
                onOpenShizukuApp = onOpenShizukuApp,
                onRequestShizukuPermission = onRequestShizukuPermission,
                onRetryShizukuBind = onRetryShizukuBind,
                onOpenShizukuHelper = onOpenShizukuHelper,
                onOpenSettings = { onOpenSettings(SettingsTab.OPTIONS) },
                onOpenAppsPicker = { onOpenSettings(SettingsTab.ALL_APPS) },
                onSelectGame = onSelectGame,
                onSelectPerformanceMode = onSelectPerformanceMode,
                onLaunchGame = onBoostAndLaunch,
                onUpdateLiveFps = onUpdateLiveFps,
                onSetHudMenuOpen = onSetHudMenuOpen,
                onToggleSilentMode = onToggleSilentMode,
                onToggleInGameOverlay = onToggleInGameOverlay,
                onToggleHudDnd = onToggleHudDnd,
                onToggleShowFps = onToggleShowFps,
                onToggleFastAnimations = onToggleFastAnimations,
                onToggleMiuiAntiThrottle = onToggleMiuiAntiThrottle,
                onToggleWifiAntiPing = onToggleWifiAntiPing,
                onBrightnessChange = onBrightnessChange,
                onBrightnessChangeFinished = onBrightnessChangeFinished,
                onHudClearRam = onFreeRamNow,
                onHudBoostNow = onHudBoostNow
            )

            AnimatedVisibility(
                visible = uiState.isSettingsOpen,
                enter = fadeIn(tween(260)) +
                    scaleIn(initialScale = 0.96f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                    slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it / 10 },
                exit = fadeOut(tween(200)) +
                    scaleOut(targetScale = 0.96f) +
                    slideOutVertically { it / 10 }
            ) {
                SettingsOverlayScreen(
                    uiState = uiState,
                    onClose = onCloseSettings,
                    onSelectSettingsTab = onSelectSettingsTab,
                    onOpenShizukuApp = onOpenShizukuApp,
                    onRequestShizukuPermission = onRequestShizukuPermission,
                    onRetryShizukuBind = onRetryShizukuBind,
                    onOpenShizukuHelper = onOpenShizukuHelper,
                    onToggleDnd = onToggleDnd,
                    onToggleDeepFreeze = onToggleDeepFreeze,
                    onToggleDownscale80 = onToggleDownscale80,
                    onToggleMiuiAntiThrottle = onToggleMiuiAntiThrottle,
                    onToggleWifiAntiPing = onToggleWifiAntiPing,
                    onToggleTrimCaches = onToggleTrimCaches,
                    onFreeRamNow = onFreeRamNow,
                    onCompileGameAot = onCompileGameAot,
                    onAddMiuiBloatware = onAddMiuiBloatware,
                    onRestoreNormal = onRestoreNormal,
                    onReplayIntro = onReplayIntro,
                    onSearchQueryChange = onSearchQueryChange,
                    onFilterChange = onFilterChange,
                    onSelectGame = onSelectGame,
                    onToggleHeavyApp = onToggleHeavyApp,
                    onAddCustomHeavyApp = onAddCustomHeavyApp,
                    onRemoveCustomHeavyApp = onRemoveCustomHeavyApp,
                    onRunTerminalCommand = onRunTerminalCommand,
                    onClearTerminalLogs = onClearTerminalLogs,
                    onGithubRepoChange = onGithubRepoChange,
                    onCheckGithubUpdates = onCheckGithubUpdates,
                    onOpenUrl = onOpenUrl
                )
            }

            if (uiState.showShizukuHelperDialog) {
                ShizukuHelperDialog(
                    state = uiState.shizukuState,
                    isShizukuInstalled = uiState.isShizukuInstalled,
                    binderAlive = isBinderAlive(),
                    permissionGranted = isPermissionGranted(),
                    onRequestPermission = onRequestShizukuPermission,
                    onOpenShizukuApp = onOpenShizukuApp,
                    onOpenShizukuAppSettings = onOpenShizukuAppSettings,
                    onRetryConnection = onRetryShizukuBind,
                    onDismiss = onDismissShizukuHelper
                )
            }

            BoostShockwaveOverlay(
                visible = uiState.boostOverlay.isVisible,
                steps = uiState.boostOverlay.steps,
                completedCount = uiState.boostOverlay.completedCount
            )

            AnimatedVisibility(
                visible = uiState.showEntryAnimation,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(420)) + scaleOut(targetScale = 1.04f, animationSpec = tween(420))
            ) {
                GameSpaceIntroAnimation(onFinished = onIntroFinished)
            }
        }
    }
}
