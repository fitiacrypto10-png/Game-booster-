package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PerformanceMode
import com.example.ui.GamingUiState
import com.example.ui.theme.AmberBoost
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.HyperIndigo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonEmerald
import java.util.Locale

@Composable
fun GameBoosterHudMenu(
    uiState: GamingUiState,
    isOpen: Boolean,
    accentColor: Color,
    onClose: () -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleSilentMode: (Boolean) -> Unit,
    onToggleInGameOverlay: (Boolean) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onToggleShowFps: (Boolean) -> Unit,
    onToggleFastAnimations: (Boolean) -> Unit,
    onToggleMiuiAntiThrottle: (Boolean) -> Unit,
    onToggleWifiAntiPing: (Boolean) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onBrightnessChangeFinished: (Float) -> Unit,
    onClearRam: () -> Unit,
    onBoostNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = isOpen) {
        onClose()
    }

    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    HyperGlassSurface(
        modifier = modifier
            .width(288.dp)
            .fillMaxHeight()
            .pointerInput(isOpen) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulated += dragAmount
                    },
                    onDragEnd = {
                        if (dragAccumulated < -42f) {
                            onClose()
                        }
                        dragAccumulated = 0f
                    }
                )
            }
            .testTag("game_booster_hud_drawer"),
        shape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
        fillColor = Color(0xF00B0F1A),
        accentBorder = accentColor.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = stringResource(R.string.hud_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hud_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.settings_back),
                        tint = Color.White
                    )
                }
            }

            // Live Telemetry Strip: FPS / Hz, Free RAM, Battery & Temp
            val telemetry = uiState.telemetry
            val fpsColor = when {
                telemetry.currentFps >= 50 -> NeonEmerald
                telemetry.currentFps >= 35 -> AmberBoost
                else -> CrimsonAlert
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HudMetricTile(
                    icon = Icons.Rounded.Speed,
                    value = "${telemetry.currentFps}",
                    sub = "/${telemetry.displayRefreshHz} Hz",
                    label = stringResource(R.string.hud_fps_label),
                    accent = fpsColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hud_fps_metric")
                )
                HudMetricTile(
                    icon = Icons.Rounded.Memory,
                    value = "${telemetry.availableRamMb}",
                    sub = "Mo",
                    label = stringResource(R.string.hud_ram_label),
                    accent = ElectricCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hud_ram_metric")
                )
                val tempStr = if (telemetry.batteryTempCelsius > 0f) {
                    String.format(Locale.US, "%.0f°C", telemetry.batteryTempCelsius)
                } else {
                    "${telemetry.batteryPercent}%"
                }
                HudMetricTile(
                    icon = Icons.Rounded.Thermostat,
                    value = "${telemetry.batteryPercent}%",
                    sub = tempStr,
                    label = stringResource(R.string.hud_temp_label),
                    accent = if (telemetry.batteryTempCelsius >= 42f) CrimsonAlert else AmberBoost,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hud_battery_metric")
                )
            }

            // Scrollable Controls Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Quick Performance Profile Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HudModeChip(
                        label = stringResource(R.string.perf_eco_title),
                        selected = uiState.performanceMode == PerformanceMode.ECO,
                        accent = NeonEmerald,
                        onClick = { onSelectPerformanceMode(PerformanceMode.ECO) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hud_mode_eco")
                    )
                    HudModeChip(
                        label = stringResource(R.string.perf_balanced_title),
                        selected = uiState.performanceMode == PerformanceMode.BALANCED,
                        accent = ElectricCyan,
                        onClick = { onSelectPerformanceMode(PerformanceMode.BALANCED) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hud_mode_balanced")
                    )
                    HudModeChip(
                        label = stringResource(R.string.perf_turbo_title),
                        selected = uiState.performanceMode == PerformanceMode.TURBO,
                        accent = CrimsonAlert,
                        onClick = { onSelectPerformanceMode(PerformanceMode.TURBO) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hud_mode_turbo")
                    )
                }

                // Prominent Instant Silent Mode Tile
                val silentBg by animateColorAsState(
                    targetValue = if (uiState.isSilentMode) {
                        CrimsonAlert.copy(alpha = 0.22f)
                    } else {
                        GlassFillStrong
                    },
                    animationSpec = tween(220),
                    label = "silent_tile_bg"
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleSilentMode(!uiState.isSilentMode) }
                        .testTag("hud_silent_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = silentBg,
                    border = BorderStroke(
                        width = if (uiState.isSilentMode) 1.4.dp else 1.dp,
                        color = if (uiState.isSilentMode) CrimsonAlert.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (uiState.isSilentMode) CrimsonAlert.copy(alpha = 0.25f)
                                    else Color.White.copy(alpha = 0.08f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (uiState.isSilentMode) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = stringResource(R.string.hud_silent_mode),
                                tint = if (uiState.isSilentMode) CrimsonAlert else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.hud_silent_mode),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (uiState.isSilentMode) {
                                    stringResource(R.string.hud_silent_active_badge)
                                } else {
                                    stringResource(R.string.hud_silent_mode_desc)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 10.5.sp,
                                color = if (uiState.isSilentMode) CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = uiState.isSilentMode,
                            onCheckedChange = onToggleSilentMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CrimsonAlert
                            ),
                            modifier = Modifier.testTag("hud_silent_switch")
                        )
                    }
                }

                // Quick Booster Toggles
                HudToggleRow(
                    icon = Icons.Rounded.Layers,
                    title = if (uiState.hasOverlayPermission) {
                        stringResource(R.string.hud_ingame_overlay_toggle)
                    } else {
                        "${stringResource(R.string.hud_ingame_overlay_toggle)} (Autoriser)"
                    },
                    checked = uiState.isInGameOverlayEnabled && uiState.hasOverlayPermission,
                    accent = ElectricCyan,
                    onCheckedChange = onToggleInGameOverlay,
                    tag = "hud_ingame_overlay_switch"
                )

                HudToggleRow(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    title = stringResource(R.string.hud_dnd_quick),
                    checked = uiState.boostOptions.enableDnd,
                    accent = HyperIndigo,
                    onCheckedChange = onToggleDnd,
                    tag = "hud_dnd_switch"
                )

                HudToggleRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.hud_fps_overlay),
                    checked = uiState.showFpsCounter,
                    accent = NeonEmerald,
                    onCheckedChange = onToggleShowFps,
                    tag = "hud_fps_switch"
                )

                HudToggleRow(
                    icon = Icons.Rounded.Timer,
                    title = stringResource(R.string.hud_fast_anim),
                    checked = uiState.fastAnimationsEnabled,
                    accent = ElectricCyan,
                    onCheckedChange = onToggleFastAnimations,
                    tag = "hud_anim_switch"
                )

                HudToggleRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.hud_miui_antithrottle),
                    checked = uiState.boostOptions.miuiAntiThrottle,
                    accent = AmberBoost,
                    onCheckedChange = onToggleMiuiAntiThrottle,
                    tag = "hud_miui_switch"
                )

                HudToggleRow(
                    icon = Icons.Rounded.Wifi,
                    title = stringResource(R.string.hud_wifi_antiping),
                    checked = uiState.boostOptions.wifiAntiPing,
                    accent = ElectricCyan,
                    onCheckedChange = onToggleWifiAntiPing,
                    tag = "hud_wifi_switch"
                )

                // Screen Brightness Quick Slider
                val currentBrightness = uiState.brightnessOverride ?: 0.72f
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BrightnessHigh,
                                    contentDescription = stringResource(R.string.hud_brightness),
                                    tint = AmberBoost,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.hud_brightness),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "${(currentBrightness * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = AmberBoost
                            )
                        }
                        Slider(
                            value = currentBrightness,
                            onValueChange = onBrightnessChange,
                            onValueChangeFinished = { onBrightnessChangeFinished(currentBrightness) },
                            valueRange = 0.08f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = AmberBoost,
                                activeTrackColor = AmberBoost,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .testTag("hud_brightness_slider")
                        )
                    }
                }
            }

            // Bottom Action Buttons: Free RAM & Instant Boost
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .hyperBounceClick(
                            enabled = !uiState.isToolRunning && !uiState.isBoostRunning,
                            onClick = onClearRam
                        )
                        .testTag("hud_clear_ram_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (uiState.isToolRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = ElectricCyan
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = stringResource(R.string.hud_clear_ram_btn),
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.hud_clear_ram_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(accentColor, ElectricCyan)
                            )
                        )
                        .hyperBounceClick(
                            enabled = !uiState.isBoostRunning && !uiState.isToolRunning,
                            onClick = onBoostNow
                        )
                        .testTag("hud_boost_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (uiState.isBoostRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = stringResource(R.string.hud_boost_now_btn),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.hud_boost_now_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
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
private fun HudMetricTile(
    icon: ImageVector,
    value: String,
    sub: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.36f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = accent,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun HudModeChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(11.dp))
            .hyperBounceClick(pressedScale = 0.96f, onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            width = if (selected) 1.3.dp else 1.dp,
            color = if (selected) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.08f)
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HudToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) },
        shape = RoundedCornerShape(12.dp),
        color = if (checked) accent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (checked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = accent
                ),
                modifier = Modifier.testTag(tag)
            )
        }
    }
}
