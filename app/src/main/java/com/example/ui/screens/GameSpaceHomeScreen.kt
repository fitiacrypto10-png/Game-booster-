package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.view.Choreographer
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.InstalledAppInfo
import com.example.model.PerformanceMode
import com.example.ui.GamingUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.GameBoosterHudMenu
import com.example.ui.components.HyperAmbientMeshBackground
import com.example.ui.components.HyperDynamicIsland
import com.example.ui.components.HyperGlassSurface
import com.example.ui.components.MiniRamRingGauge
import com.example.ui.components.hyperBounceClick
import com.example.ui.theme.AmberBoost
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.HyperIndigo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GameSpaceHomeScreen(
    uiState: GamingUiState,
    onOpenShizukuApp: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onRetryShizukuBind: () -> Unit,
    onOpenShizukuHelper: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppsPicker: () -> Unit,
    onSelectGame: (String) -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onLaunchGame: () -> Unit,
    onUpdateLiveFps: (fps: Int, refreshHz: Int) -> Unit,
    onSetHudMenuOpen: (Boolean) -> Unit,
    onToggleSilentMode: (Boolean) -> Unit,
    onToggleInGameOverlay: (Boolean) -> Unit,
    onToggleHudDnd: (Boolean) -> Unit,
    onToggleShowFps: (Boolean) -> Unit,
    onToggleFastAnimations: (Boolean) -> Unit,
    onToggleMiuiAntiThrottle: (Boolean) -> Unit,
    onToggleWifiAntiPing: (Boolean) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onBrightnessChangeFinished: (Float) -> Unit,
    onHudClearRam: () -> Unit,
    onHudBoostNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Live Choreographer FPS + Display Refresh Rate monitor
    DisposableEffect(context) {
        val refreshHz = runCatching {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display?.refreshRate
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.refreshRate
            }
            (raw ?: 60f).roundToInt().coerceIn(30, 240)
        }.getOrDefault(60)

        val choreographer = Choreographer.getInstance()
        var frameCount = 0
        var windowStartNs = 0L

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (windowStartNs == 0L) {
                    windowStartNs = frameTimeNanos
                }
                frameCount++
                val elapsedNs = frameTimeNanos - windowStartNs
                if (elapsedNs >= 500_000_000L) {
                    val fps = ((frameCount * 1_000_000_000.0) / elapsedNs)
                        .roundToInt()
                        .coerceIn(1, refreshHz)
                    onUpdateLiveFps(fps, refreshHz)
                    frameCount = 0
                    windowStartNs = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)

        onDispose {
            choreographer.removeFrameCallback(callback)
        }
    }

    val primaryGlow by animateColorAsState(
        targetValue = when (uiState.performanceMode) {
            PerformanceMode.ECO -> NeonEmerald
            PerformanceMode.BALANCED -> ElectricCyan
            PerformanceMode.TURBO -> CrimsonAlert
        },
        animationSpec = tween(550),
        label = "home_primary_glow"
    )
    val secondaryGlow by animateColorAsState(
        targetValue = when (uiState.performanceMode) {
            PerformanceMode.ECO -> ElectricCyan
            PerformanceMode.BALANCED -> HyperIndigo
            PerformanceMode.TURBO -> AmberBoost
        },
        animationSpec = tween(550),
        label = "home_secondary_glow"
    )

    val hudWidthDp = 288.dp
    val hudWidthPx = with(density) { hudWidthDp.toPx() }
    var dragShiftPx by remember { mutableStateOf<Float?>(null) }
    val animatedShiftPx by animateFloatAsState(
        targetValue = if (uiState.isHudMenuOpen) hudWidthPx else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "hud_screen_shift"
    )
    val currentShiftPx = (dragShiftPx ?: animatedShiftPx).coerceIn(0f, hudWidthPx)
    val openFraction = (currentShiftPx / hudWidthPx).coerceIn(0f, 1f)

    val gamesList = uiState.gameSpaceApps
    val selectedGame = remember(uiState.installedApps, uiState.selectedGamePackage) {
        uiState.installedApps.find { it.packageName == uiState.selectedGamePackage }
    }
    val carouselState = rememberLazyListState()
    val snapFling = rememberSnapFlingBehavior(lazyListState = carouselState)

    LaunchedEffect(uiState.selectedGamePackage, gamesList.size) {
        val index = gamesList.indexOfFirst { it.packageName == uiState.selectedGamePackage }
        if (index >= 0) {
            carouselState.animateScrollToItem(index)
        }
    }

    val enterScale by animateFloatAsState(
        targetValue = if (uiState.showEntryAnimation) 1.07f else 1f,
        animationSpec = tween(durationMillis = 780, easing = FastOutSlowInEasing),
        label = "home_enter_scale"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (uiState.showEntryAnimation) 0f else 1f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "home_enter_alpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        HyperAmbientMeshBackground(
            primaryGlow = primaryGlow,
            secondaryGlow = secondaryGlow
        )

        // Main Game Space Content — shifts right when user drags/opens the HUD + appin zoom-in
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(hudWidthPx, uiState.isHudMenuOpen) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragShiftPx = if (uiState.isHudMenuOpen) hudWidthPx else 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            val base = dragShiftPx ?: if (uiState.isHudMenuOpen) hudWidthPx else 0f
                            dragShiftPx = (base + dragAmount).coerceIn(0f, hudWidthPx)
                        },
                        onDragEnd = {
                            val endPx = dragShiftPx ?: 0f
                            val threshold = if (uiState.isHudMenuOpen) hudWidthPx * 0.80f else hudWidthPx * 0.16f
                            onSetHudMenuOpen(endPx >= threshold)
                            dragShiftPx = null
                        },
                        onDragCancel = {
                            dragShiftPx = null
                        }
                    )
                }
                .graphicsLayer {
                    translationX = currentShiftPx
                    val hudScale = 1f - (0.035f * openFraction)
                    scaleX = hudScale * enterScale
                    scaleY = hudScale * enterScale
                    alpha = enterAlpha
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top HyperOS / iOS Dynamic Island Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_launcher_emblem_1796545379863),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        if (uiState.showFpsCounter) {
                            LiveFpsHeaderPill(
                                fps = uiState.telemetry.currentFps,
                                refreshHz = uiState.telemetry.displayRefreshHz,
                                tempCelsius = uiState.telemetry.batteryTempCelsius,
                                isSilentMode = uiState.isSilentMode,
                                onClick = { onSetHudMenuOpen(!uiState.isHudMenuOpen) }
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                // Centered Dynamic Island Capsule
                HyperDynamicIsland(
                    state = uiState.shizukuState,
                    isBoosting = uiState.isBoostRunning,
                    onOpenShizukuApp = onOpenShizukuApp,
                    onRequestPermission = onRequestShizukuPermission,
                    onRetryBind = onRetryShizukuBind,
                    onOpenHelper = onOpenShizukuHelper
                )

                // Frosted Glass Action Buttons
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    val overlayReady = uiState.hasOverlayPermission && uiState.isInGameOverlayEnabled
                    HyperGlassSurface(
                        shape = CircleShape,
                        fillColor = if (!uiState.hasOverlayPermission) AmberBoost.copy(alpha = 0.22f) else GlassFill,
                        accentBorder = if (!uiState.hasOverlayPermission) AmberBoost else if (overlayReady) ElectricCyan else null,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .hyperBounceClick(onClick = { onToggleInGameOverlay(!overlayReady) })
                            .testTag("ingame_overlay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = stringResource(R.string.hud_ingame_overlay_toggle),
                            tint = if (!uiState.hasOverlayPermission) AmberBoost else if (overlayReady) ElectricCyan else Color.White,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    HyperGlassSurface(
                        shape = RoundedCornerShape(999.dp),
                        fillColor = GlassFill,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .hyperBounceClick(onClick = onOpenAppsPicker)
                            .testTag("open_library_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = primaryGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.btn_add_game),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HyperGlassSurface(
                        shape = CircleShape,
                        fillColor = GlassFill,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .hyperBounceClick(onClick = onOpenSettings)
                            .testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = Color.White,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }

            // Main Horizontal Game Space Split: Frosted Game Carousel + HyperOS Control Center
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.42f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (uiState.isLoadingApps) {
                        CircularProgressIndicator(
                            color = primaryGlow,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyRow(
                            state = carouselState,
                            flingBehavior = snapFling,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("game_carousel"),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(gamesList, key = { it.packageName }) { game ->
                                val isSelected = game.packageName == uiState.selectedGamePackage
                                HyperGameCard(
                                    game = game,
                                    isSelected = isSelected,
                                    accentColor = primaryGlow,
                                    onClick = { onSelectGame(game.packageName) }
                                )
                            }

                            item(key = "add_game_card") {
                                HyperAddGameCard(
                                    accentColor = primaryGlow,
                                    onClick = onOpenAppsPicker
                                )
                            }
                        }
                    }
                }

                // Right HyperOS Control Center Performance Dock (scrollable tiles + pinned launch CTA)
                HyperGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(26.dp),
                    fillColor = GlassFillStrong,
                    accentBorder = primaryGlow.copy(alpha = 0.7f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.perf_section_title),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = primaryGlow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = primaryGlow.copy(alpha = 0.14f)
                            ) {
                                val freeGb = uiState.deviceSnapshot.availableRamMb / 1024f
                                val totalGb = uiState.deviceSnapshot.totalRamMb / 1024f
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    MiniRamRingGauge(
                                        availableMb = uiState.deviceSnapshot.availableRamMb,
                                        totalMb = uiState.deviceSnapshot.totalRamMb,
                                        accentColor = primaryGlow
                                    )
                                    Text(
                                        text = String.format(Locale.US, "RAM %.1f/%.1f Go", freeGb, totalGb),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = primaryGlow,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Sliding Glowing Selector behind Eco / Balanced / Turbo (.sel in HTML)
                        val modeIndex = when (uiState.performanceMode) {
                            PerformanceMode.ECO -> 0
                            PerformanceMode.BALANCED -> 1
                            PerformanceMode.TURBO -> 2
                        }
                        val tileHeight = 52.dp
                        val tileGap = 6.dp
                        val pitchPx = with(density) { (tileHeight + tileGap).toPx() }
                        val indicatorOffsetPx by animateFloatAsState(
                            targetValue = modeIndex * pitchPx,
                            animationSpec = spring(
                                dampingRatio = 0.68f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "perf_slider_offset"
                        )
                        val indicatorAccent by animateColorAsState(
                            targetValue = when (uiState.performanceMode) {
                                PerformanceMode.ECO -> NeonEmerald
                                PerformanceMode.BALANCED -> ElectricCyan
                                PerformanceMode.TURBO -> CrimsonAlert
                            },
                            animationSpec = tween(280),
                            label = "perf_slider_accent"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            // Sliding glowing selector backdrop
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(tileHeight)
                                    .graphicsLayer {
                                        translationY = indicatorOffsetPx
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = indicatorAccent.copy(alpha = 0.20f),
                                border = BorderStroke(1.5.dp, indicatorAccent.copy(alpha = 0.9f))
                            ) {}

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(tileGap)
                            ) {
                                HyperPerformanceTile(
                                    title = stringResource(R.string.perf_eco_title),
                                    description = stringResource(R.string.perf_eco_desc),
                                    icon = Icons.Rounded.BatteryChargingFull,
                                    accent = NeonEmerald,
                                    selected = uiState.performanceMode == PerformanceMode.ECO,
                                    onClick = { onSelectPerformanceMode(PerformanceMode.ECO) },
                                    tag = "perf_mode_eco"
                                )

                                HyperPerformanceTile(
                                    title = stringResource(R.string.perf_balanced_title),
                                    description = stringResource(R.string.perf_balanced_desc),
                                    icon = Icons.Rounded.Speed,
                                    accent = ElectricCyan,
                                    selected = uiState.performanceMode == PerformanceMode.BALANCED,
                                    onClick = { onSelectPerformanceMode(PerformanceMode.BALANCED) },
                                    tag = "perf_mode_balanced"
                                )

                                HyperPerformanceTile(
                                    title = stringResource(R.string.perf_turbo_title),
                                    description = stringResource(R.string.perf_turbo_desc),
                                    icon = Icons.Rounded.Whatshot,
                                    accent = CrimsonAlert,
                                    selected = uiState.performanceMode == PerformanceMode.TURBO,
                                    onClick = { onSelectPerformanceMode(PerformanceMode.TURBO) },
                                    tag = "perf_mode_turbo"
                                )
                            }
                        }

                        val canLaunch = !uiState.isBoostRunning &&
                            !uiState.isRestoreRunning &&
                            selectedGame != null

                        HyperLaunchButton(
                            text = when {
                                uiState.isBoostRunning -> stringResource(R.string.btn_boosting)
                                uiState.isBoostActive -> stringResource(R.string.btn_boost_active_launch)
                                uiState.performanceMode == PerformanceMode.ECO -> stringResource(R.string.btn_play_eco)
                                else -> stringResource(R.string.btn_play_boost)
                            },
                            isLoading = uiState.isBoostRunning,
                            isBoostActive = uiState.isBoostActive,
                            enabled = canLaunch,
                            primaryColor = primaryGlow,
                            secondaryColor = secondaryGlow,
                            onClick = onLaunchGame
                        )
                    }
                }
            }
            }

            // Dim & tap-to-close overlay when screen is shifted open
            if (openFraction > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f * openFraction))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSetHudMenuOpen(false) }
                        )
                )
            }
        }

        // Left-edge swipe-to-shift zone + glowing Game Booster handle
        if (openFraction < 0.85f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(36.dp)
                    .zIndex(2f)
                    .pointerInput(hudWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragShiftPx = if (uiState.isHudMenuOpen) hudWidthPx else 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                val base = dragShiftPx ?: 0f
                                dragShiftPx = (base + dragAmount).coerceIn(0f, hudWidthPx)
                            },
                            onDragEnd = {
                                val endPx = dragShiftPx ?: 0f
                                onSetHudMenuOpen(endPx >= hudWidthPx * 0.18f)
                                dragShiftPx = null
                            },
                            onDragCancel = {
                                dragShiftPx = null
                            }
                        )
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(
                    shape = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp),
                    color = primaryGlow.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, primaryGlow.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .width(20.dp)
                        .heightIn(min = 76.dp)
                        .clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                        .clickable { onSetHudMenuOpen(true) }
                        .testTag("hud_edge_handle")
                ) {
                    Column(
                        modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.hud_swipe_hint),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Slide-in Game Booster HUD Menu synchronized with the screen shift
        AnimatedVisibility(
            visible = openFraction > 0.01f || uiState.isHudMenuOpen,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .zIndex(3f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = currentShiftPx - hudWidthPx
                    }
            ) {
                GameBoosterHudMenu(
                    uiState = uiState,
                    isOpen = uiState.isHudMenuOpen,
                    accentColor = primaryGlow,
                    onClose = { onSetHudMenuOpen(false) },
                    onSelectPerformanceMode = onSelectPerformanceMode,
                    onToggleSilentMode = onToggleSilentMode,
                    onToggleInGameOverlay = onToggleInGameOverlay,
                    onToggleDnd = onToggleHudDnd,
                    onToggleShowFps = onToggleShowFps,
                    onToggleFastAnimations = onToggleFastAnimations,
                    onToggleMiuiAntiThrottle = onToggleMiuiAntiThrottle,
                    onToggleWifiAntiPing = onToggleWifiAntiPing,
                    onBrightnessChange = onBrightnessChange,
                    onBrightnessChangeFinished = onBrightnessChangeFinished,
                    onClearRam = onHudClearRam,
                    onBoostNow = onHudBoostNow
                )
            }
        }
    }
}

@Composable
private fun LiveFpsHeaderPill(
    fps: Int,
    refreshHz: Int,
    tempCelsius: Float,
    isSilentMode: Boolean,
    onClick: () -> Unit
) {
    val fpsColor = when {
        fps >= 50 -> NeonEmerald
        fps >= 35 -> AmberBoost
        else -> CrimsonAlert
    }
    val tempLabel = if (tempCelsius > 0f) {
        String.format(Locale.US, "%.0f°C", tempCelsius)
    } else {
        "${refreshHz}Hz"
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xD90E1320),
        border = BorderStroke(1.dp, fpsColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(999.dp))
            .hyperBounceClick(onClick = onClick)
            .testTag("live_fps_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fpsColor)
            )
            Text(
                text = "$fps FPS",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = fpsColor,
                maxLines = 1
            )
            Text(
                text = "• $tempLabel",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
            if (isSilentMode) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = stringResource(R.string.hud_silent_mode),
                    tint = CrimsonAlert,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun HyperGameCard(
    game: InstalledAppInfo,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val cardScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "card_scale"
    )
    val cardElevationOffset by animateDpAsState(
        targetValue = if (isSelected) (-2).dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "card_offset"
    )

    // Floating bobbing emblem animation (@keyframes bob 3.4s)
    val bobTransition = rememberInfiniteTransition(label = "card_bob")
    val bobPhase by bobTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_phase"
    )
    val badgeScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.78f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tag_pop_scale"
    )
    val badgeAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(260),
        label = "tag_pop_alpha"
    )

    HyperGlassSurface(
        modifier = Modifier
            .width(236.dp)
            .fillMaxHeight()
            .padding(vertical = 3.dp)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
                translationY = cardElevationOffset.toPx()
            }
            .clip(RoundedCornerShape(26.dp))
            .hyperBounceClick(onClick = onClick)
            .testTag("carousel_game_${game.packageName}"),
        shape = RoundedCornerShape(26.dp),
        fillColor = GlassFill,
        accentBorder = if (isSelected) accentColor else null
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_gaming_hero_1796545380557),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Circuit-board SVG traces + glowing node (@keyframes art in HTML)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = accentColor.copy(alpha = 0.14f),
                    radius = w * 0.22f,
                    center = Offset(w * 0.78f, h * 0.28f)
                )
                for (k in 0 until 7) {
                    val y1 = h * (0.12f + k * 0.10f)
                    val xMid = w * (0.28f + k * 0.055f)
                    val y2 = y1 + h * 0.14f
                    val tracePath = Path().apply {
                        moveTo(-10f, y1)
                        lineTo(xMid, y1)
                        lineTo(xMid + w * 0.16f, y2)
                        lineTo(w + 10f, y2)
                    }
                    drawPath(
                        path = tracePath,
                        color = (if (k % 3 == 1) CrimsonAlert else accentColor)
                            .copy(alpha = if (isSelected) 0.34f else 0.16f),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.14f),
                                ObsidianBg.copy(alpha = 0.62f),
                                ObsidianBg.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            // Popping "Jeu actif" pill on top-left
            Surface(
                color = accentColor.copy(alpha = 0.28f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.78f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                        alpha = badgeAlpha
                    }
            ) {
                Text(
                    text = stringResource(R.string.badge_active_game),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // Gently bobbing tilted floating game emblem on top-right
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xCC111624),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .graphicsLayer {
                        rotationZ = 12f - 4.5f * bobPhase
                        translationY = (-4.dp.toPx()) * bobPhase
                    }
            ) {
                Box(modifier = Modifier.padding(6.dp)) {
                    AppDrawableIcon(
                        drawable = game.icon,
                        contentDescription = game.label,
                        size = 34.dp
                    )
                }
            }

            HyperGlassSurface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(10.dp),
                shape = RoundedCornerShape(18.dp),
                fillColor = Color(0xCC0D111C),
                accentBorder = if (isSelected) accentColor.copy(alpha = 0.5f) else null
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppDrawableIcon(
                        drawable = game.icon,
                        contentDescription = game.label,
                        size = 46.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = game.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HyperAddGameCard(
    accentColor: Color,
    onClick: () -> Unit
) {
    HyperGlassSurface(
        modifier = Modifier
            .width(172.dp)
            .fillMaxHeight(0.88f)
            .clip(RoundedCornerShape(26.dp))
            .hyperBounceClick(onClick = onClick)
            .testTag("carousel_add_game_card"),
        shape = RoundedCornerShape(26.dp),
        fillColor = GlassFill
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = stringResource(R.string.carousel_add_game_title),
                    tint = accentColor,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.carousel_add_game_title),
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.carousel_add_game_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HyperPerformanceTile(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .hyperBounceClick(pressedScale = 0.97f, onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color.Transparent else Color.White.copy(alpha = 0.05f),
        border = if (selected) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) accent else Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HyperLaunchButton(
    text: String,
    isLoading: Boolean,
    isBoostActive: Boolean,
    enabled: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit
) {
    val shimmerTransition = rememberInfiniteTransition(label = "launch_shimmer")
    val shimmerX by shimmerTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val startColor by animateColorAsState(
        targetValue = if (isBoostActive) Color(0xFF14C78B) else primaryColor,
        animationSpec = tween(380),
        label = "cta_start"
    )
    val endColor by animateColorAsState(
        targetValue = if (isBoostActive) Color(0xFF19E6C1) else secondaryColor,
        animationSpec = tween(380),
        label = "cta_end"
    )

    val backgroundBrush = if (enabled) {
        Brush.linearGradient(
            colors = listOf(startColor, endColor),
            start = Offset.Zero,
            end = Offset(600f, 120f)
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.09f),
                Color.White.copy(alpha = 0.09f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(backgroundBrush)
            .then(
                if (enabled) {
                    Modifier.background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            startX = shimmerX * 600f - 180f,
                            endX = shimmerX * 600f + 180f
                        )
                    )
                } else {
                    Modifier
                }
            )
            .hyperBounceClick(enabled = enabled, onClick = onClick)
            .testTag("boost_launch_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.5.dp,
                    color = Color.White
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.RocketLaunch,
                    contentDescription = null,
                    tint = if (enabled) Color.White else Color.White.copy(alpha = 0.42f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.42f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
