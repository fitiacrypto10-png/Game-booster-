package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledAppInfo
import com.example.model.PerformanceMode
import com.example.ui.GamingUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.HyperAmbientMeshBackground
import com.example.ui.components.HyperDynamicIsland
import com.example.ui.components.HyperGlassSurface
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
    modifier: Modifier = Modifier
) {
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

    Box(modifier = modifier.fillMaxSize()) {
        HyperAmbientMeshBackground(
            primaryGlow = primaryGlow,
            secondaryGlow = secondaryGlow
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_launcher_emblem_1796545379863),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                                color = primaryGlow.copy(alpha = 0.16f)
                            ) {
                                val freeGb = uiState.deviceSnapshot.availableRamMb / 1024f
                                val totalGb = uiState.deviceSnapshot.totalRamMb / 1024f
                                Text(
                                    text = String.format(java.util.Locale.US, "RAM %.1f/%.1f Go", freeGb, totalGb),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryGlow,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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

                        val canLaunch = !uiState.isBoostRunning &&
                            !uiState.isRestoreRunning &&
                            selectedGame != null

                        HyperLaunchButton(
                            text = if (uiState.isBoostRunning) {
                                stringResource(R.string.btn_boosting)
                            } else if (uiState.performanceMode == PerformanceMode.ECO) {
                                stringResource(R.string.btn_play_eco)
                            } else {
                                stringResource(R.string.btn_play_boost)
                            },
                            isLoading = uiState.isBoostRunning,
                            enabled = canLaunch,
                            primaryColor = primaryGlow,
                            secondaryColor = secondaryGlow,
                            onClick = onLaunchGame
                        )
                    }
                }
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.20f),
                                ObsidianBg.copy(alpha = 0.88f)
                            )
                        )
                    )
            )

            if (isSelected) {
                Surface(
                    color = accentColor.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.badge_active_game),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
    val containerColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
        animationSpec = tween(250),
        label = "perf_tile_bg"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .hyperBounceClick(pressedScale = 0.97f, onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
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

    val backgroundBrush = if (enabled) {
        Brush.linearGradient(
            colors = listOf(primaryColor, secondaryColor),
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
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundBrush)
            .then(
                if (enabled) {
                    Modifier.background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.22f),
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
