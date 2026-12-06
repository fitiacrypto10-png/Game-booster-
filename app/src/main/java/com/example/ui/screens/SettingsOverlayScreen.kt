package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppFilter
import com.example.model.SettingsTab
import com.example.model.ShizukuConnectionState
import com.example.ui.GamingUiState
import com.example.ui.components.HyperAmbientMeshBackground
import com.example.ui.components.HyperGlassSurface
import com.example.ui.components.ShizukuStatusBanner
import com.example.ui.components.hyperBounceClick
import com.example.ui.theme.AmberBoost
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.HyperIndigo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.OnNeonEmerald

@Composable
fun SettingsOverlayScreen(
    uiState: GamingUiState,
    onClose: () -> Unit,
    onSelectSettingsTab: (SettingsTab) -> Unit,
    onOpenShizukuApp: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onRetryShizukuBind: () -> Unit,
    onOpenShizukuHelper: () -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onToggleDeepFreeze: (Boolean) -> Unit,
    onToggleDownscale80: (Boolean) -> Unit,
    onToggleMiuiAntiThrottle: (Boolean) -> Unit,
    onToggleWifiAntiPing: (Boolean) -> Unit,
    onToggleTrimCaches: (Boolean) -> Unit,
    onFreeRamNow: () -> Unit,
    onCompileGameAot: () -> Unit,
    onAddMiuiBloatware: () -> Unit,
    onRestoreNormal: () -> Unit,
    onReplayIntro: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (AppFilter) -> Unit,
    onSelectGame: (String) -> Unit,
    onToggleHeavyApp: (String) -> Unit,
    onAddCustomHeavyApp: (String, String?) -> Unit,
    onRemoveCustomHeavyApp: (String) -> Unit,
    onRunTerminalCommand: (String) -> Unit,
    onClearTerminalLogs: () -> Unit,
    onGithubRepoChange: (String) -> Unit,
    onCheckGithubUpdates: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    Box(modifier = modifier.fillMaxSize()) {
        HyperAmbientMeshBackground(
            primaryGlow = ElectricCyan,
            secondaryGlow = HyperIndigo
        )

        Row(modifier = Modifier.fillMaxSize()) {
            // Compact HyperOS Glass Sidebar — fits all 5 tabs cleanly on 360dp+ landscape screens
            Surface(
                color = GlassFillStrong,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier
                    .width(94.dp)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HyperGlassSurface(
                        shape = CircleShape,
                        fillColor = GlassFill,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .hyperBounceClick(onClick = onClose)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
                            tint = Color.White,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    SettingsTab.entries.forEach { tab ->
                        val selected = uiState.activeSettingsTab == tab
                        HyperSidebarTab(
                            icon = settingsTabIcon(tab),
                            label = settingsTabLabel(tab),
                            selected = selected,
                            onClick = { onSelectSettingsTab(tab) },
                            tag = "settings_tab_${tab.name.lowercase()}"
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stringResource(R.string.settings_title)} • ${settingsTabLabel(uiState.activeSettingsTab)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = GlassFill,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Text(
                            text = "${uiState.deviceSnapshot.device} • Android ${uiState.deviceSnapshot.androidVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = ElectricCyan,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = uiState.activeSettingsTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "settings_tab_content"
                ) { tab ->
                    when (tab) {
                        SettingsTab.OPTIONS -> SettingsOptionsContent(
                            uiState = uiState,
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
                            onReplayIntro = onReplayIntro
                        )

                        SettingsTab.HEAVY_APPS, SettingsTab.ALL_APPS -> AppsAndHeavyScreen(
                            uiState = uiState,
                            onSearchQueryChange = onSearchQueryChange,
                            onFilterChange = onFilterChange,
                            onSelectGame = { pkg ->
                                onSelectGame(pkg)
                                onClose()
                            },
                            onToggleHeavyApp = onToggleHeavyApp,
                            onAddCustomHeavyApp = onAddCustomHeavyApp,
                            onRemoveCustomHeavyApp = onRemoveCustomHeavyApp
                        )

                        SettingsTab.TERMINAL -> TerminalScreen(
                            uiState = uiState,
                            onRunCommand = onRunTerminalCommand,
                            onClearLogs = onClearTerminalLogs
                        )

                        SettingsTab.UPDATES -> GitHubUpdateScreen(
                            uiState = uiState,
                            onRepoSlugChange = onGithubRepoChange,
                            onCheckUpdates = onCheckGithubUpdates,
                            onOpenUrl = onOpenUrl
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HyperSidebarTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .hyperBounceClick(pressedScale = 0.94f, onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ElectricCyan.copy(alpha = 0.22f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsOptionsContent(
    uiState: GamingUiState,
    onOpenShizukuApp: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onRetryShizukuBind: () -> Unit,
    onOpenShizukuHelper: () -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onToggleDeepFreeze: (Boolean) -> Unit,
    onToggleDownscale80: (Boolean) -> Unit,
    onToggleMiuiAntiThrottle: (Boolean) -> Unit,
    onToggleWifiAntiPing: (Boolean) -> Unit,
    onToggleTrimCaches: (Boolean) -> Unit,
    onFreeRamNow: () -> Unit,
    onCompileGameAot: () -> Unit,
    onAddMiuiBloatware: () -> Unit,
    onRestoreNormal: () -> Unit,
    onReplayIntro: () -> Unit
) {
    val isShizukuReady = uiState.shizukuState is ShizukuConnectionState.Ready
    val dev = uiState.deviceSnapshot
    val usedRatio = ((dev.totalRamMb - dev.availableRamMb).toFloat() / dev.totalRamMb.toFloat())
        .coerceIn(0.05f, 1f)

    val darkDisabledText = Color.White.copy(alpha = 0.40f)
    val darkDisabledBg = Color.White.copy(alpha = 0.08f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShizukuStatusBanner(
            state = uiState.shizukuState,
            onOpenShizukuApp = onOpenShizukuApp,
            onRequestPermission = onRequestShizukuPermission,
            onRetryBind = onRetryShizukuBind,
            onOpenHelper = onOpenShizukuHelper
        )

        HyperGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            fillColor = GlassFillStrong,
            accentBorder = ElectricCyan.copy(alpha = 0.6f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = ElectricCyan
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.redmi_kit_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(
                                R.string.redmi_kit_device_ram,
                                dev.model,
                                dev.device,
                                dev.androidVersion,
                                dev.availableRamMb,
                                dev.totalRamMb
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NeonEmerald
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { usedRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = ElectricCyan,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onFreeRamNow,
                        enabled = isShizukuReady && !uiState.isToolRunning && !uiState.isBoostRunning,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_free_ram_now"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnElectricCyan,
                            disabledContainerColor = darkDisabledBg,
                            disabledContentColor = darkDisabledText
                        )
                    ) {
                        if (uiState.isToolRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = OnElectricCyan
                            )
                        } else {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_free_ram_now), maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onCompileGameAot,
                        enabled = isShizukuReady && !uiState.isToolRunning && uiState.selectedGamePackage != null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_compile_game_aot"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isShizukuReady) AmberBoost.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                            disabledContentColor = darkDisabledText
                        )
                    ) {
                        Icon(
                            Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = if (isShizukuReady) AmberBoost else darkDisabledText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_compile_game_aot), maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onAddMiuiBloatware,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_add_miui_bloat"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_add_miui_bloat), maxLines = 1)
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                SettingsSwitchRow(
                    icon = Icons.Rounded.Memory,
                    iconTint = ElectricCyan,
                    title = stringResource(R.string.option_miui_antithrottle_title),
                    description = stringResource(R.string.option_miui_antithrottle_desc),
                    checked = uiState.boostOptions.miuiAntiThrottle,
                    onCheckedChange = onToggleMiuiAntiThrottle,
                    tag = "switch_miui_antithrottle"
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                SettingsSwitchRow(
                    icon = Icons.Rounded.NetworkCheck,
                    iconTint = NeonEmerald,
                    title = stringResource(R.string.option_wifi_antiping_title),
                    description = stringResource(R.string.option_wifi_antiping_desc),
                    checked = uiState.boostOptions.wifiAntiPing,
                    onCheckedChange = onToggleWifiAntiPing,
                    tag = "switch_wifi_antiping"
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                SettingsSwitchRow(
                    icon = Icons.Rounded.CleaningServices,
                    iconTint = AmberBoost,
                    title = stringResource(R.string.option_trim_caches_title),
                    description = stringResource(R.string.option_trim_caches_desc),
                    checked = uiState.boostOptions.trimCachesBeforePlay,
                    onCheckedChange = onToggleTrimCaches,
                    tag = "switch_trim_caches"
                )
            }
        }

        HyperGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            fillColor = GlassFillStrong
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.boost_options_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )

                SettingsSwitchRow(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    iconTint = ElectricCyan,
                    title = stringResource(R.string.option_dnd_title),
                    description = stringResource(R.string.option_dnd_desc),
                    checked = uiState.boostOptions.enableDnd,
                    onCheckedChange = onToggleDnd,
                    tag = "switch_dnd"
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                SettingsSwitchRow(
                    icon = Icons.Rounded.AcUnit,
                    iconTint = AmberBoost,
                    title = stringResource(R.string.option_deep_freeze_title),
                    description = stringResource(R.string.option_deep_freeze_desc),
                    checked = uiState.boostOptions.deepFreeze,
                    onCheckedChange = onToggleDeepFreeze,
                    tag = "switch_deep_freeze"
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                SettingsSwitchRow(
                    icon = Icons.Rounded.Speed,
                    iconTint = NeonEmerald,
                    title = stringResource(R.string.option_downscale_title),
                    description = stringResource(R.string.option_downscale_desc),
                    checked = uiState.boostOptions.downscale80,
                    onCheckedChange = onToggleDownscale80,
                    tag = "switch_downscale"
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onRestoreNormal,
                enabled = !uiState.isBoostRunning && !uiState.isRestoreRunning && isShizukuReady,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("restore_normal_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonEmerald,
                    contentColor = OnNeonEmerald,
                    disabledContainerColor = darkDisabledBg,
                    disabledContentColor = darkDisabledText
                )
            ) {
                if (uiState.isRestoreRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = OnNeonEmerald
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_restoring), maxLines = 1)
                } else {
                    Icon(Icons.Rounded.Restore, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_restore_normal), maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onReplayIntro,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("replay_intro_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Icon(Icons.Rounded.Animation, contentDescription = null, tint = ElectricCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.btn_replay_intro), maxLines = 1)
            }
        }

        val summary = uiState.lastExecutionSummary
        if (!summary.isNullOrBlank()) {
            HyperGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                fillColor = GlassFill
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.last_execution_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricCyan
            )
        )
    }
}

@Composable
private fun settingsTabLabel(tab: SettingsTab): String = when (tab) {
    SettingsTab.OPTIONS -> stringResource(R.string.settings_tab_options)
    SettingsTab.HEAVY_APPS -> stringResource(R.string.settings_tab_heavy)
    SettingsTab.ALL_APPS -> stringResource(R.string.settings_tab_apps)
    SettingsTab.TERMINAL -> stringResource(R.string.settings_tab_terminal)
    SettingsTab.UPDATES -> stringResource(R.string.settings_tab_updates)
}

private fun settingsTabIcon(tab: SettingsTab): ImageVector = when (tab) {
    SettingsTab.OPTIONS -> Icons.Rounded.Tune
    SettingsTab.HEAVY_APPS -> Icons.Rounded.Block
    SettingsTab.ALL_APPS -> Icons.Rounded.Apps
    SettingsTab.TERMINAL -> Icons.Rounded.Terminal
    SettingsTab.UPDATES -> Icons.Rounded.SystemUpdate
}
