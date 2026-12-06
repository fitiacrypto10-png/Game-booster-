package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppFilter
import com.example.model.HeavyAppEntry
import com.example.model.InstalledAppInfo
import com.example.ui.GamingUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.theme.AmberBoost
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OnElectricCyan

@Composable
fun AppsAndHeavyScreen(
    uiState: GamingUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (AppFilter) -> Unit,
    onSelectGame: (String) -> Unit,
    onToggleHeavyApp: (String) -> Unit,
    onAddCustomHeavyApp: (String, String?) -> Unit,
    onRemoveCustomHeavyApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var customPackageInput by remember { mutableStateOf("") }

    val heavyPackageSet = remember(uiState.heavyApps) {
        uiState.heavyApps.associateBy { it.packageName }
    }

    val filteredInstalled = remember(
        uiState.installedApps,
        uiState.searchQuery,
        uiState.appFilter,
        heavyPackageSet
    ) {
        val q = uiState.searchQuery.trim().lowercase()
        uiState.installedApps.filter { app ->
            val matchesQuery = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            val matchesFilter = when (uiState.appFilter) {
                AppFilter.ALL -> true
                AppFilter.GAMES -> app.isGame
                AppFilter.HEAVY -> heavyPackageSet.containsKey(app.packageName)
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Search + Filter Chips
        item(key = "search_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.apps_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apps_search_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.appFilter == AppFilter.ALL,
                        onClick = { onFilterChange(AppFilter.ALL) },
                        label = { Text(stringResource(R.string.filter_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                            selectedLabelColor = ElectricCyan
                        )
                    )
                    FilterChip(
                        selected = uiState.appFilter == AppFilter.GAMES,
                        onClick = { onFilterChange(AppFilter.GAMES) },
                        label = { Text(stringResource(R.string.filter_games)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonEmerald.copy(alpha = 0.2f),
                            selectedLabelColor = NeonEmerald
                        )
                    )
                    FilterChip(
                        selected = uiState.appFilter == AppFilter.HEAVY,
                        onClick = { onFilterChange(AppFilter.HEAVY) },
                        label = { Text(stringResource(R.string.filter_heavy)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberBoost.copy(alpha = 0.2f),
                            selectedLabelColor = AmberBoost
                        )
                    )
                }
            }
        }

        // Configurable Heavy Apps Card
        item(key = "heavy_apps_card") {
            HeavyAppsConfigCard(
                heavyApps = uiState.heavyApps,
                customPackageInput = customPackageInput,
                onCustomPackageInputChange = { customPackageInput = it },
                onAddCustomPackage = {
                    val pkg = customPackageInput.trim()
                    if (pkg.isNotEmpty()) {
                        onAddCustomHeavyApp(pkg, null)
                        customPackageInput = ""
                    }
                },
                onToggleHeavyApp = onToggleHeavyApp,
                onRemoveCustomHeavyApp = onRemoveCustomHeavyApp
            )
        }

        // Installed Apps Header
        item(key = "installed_apps_title") {
            Text(
                text = stringResource(R.string.section_installed_apps_title, filteredInstalled.size),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (uiState.isLoadingApps) {
            item(key = "loading_apps") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            }
        } else if (filteredInstalled.isEmpty()) {
            item(key = "empty_apps") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = stringResource(R.string.empty_apps_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredInstalled, key = { it.packageName }) { app ->
                val isSelectedGame = app.packageName == uiState.selectedGamePackage
                val heavyEntry = heavyPackageSet[app.packageName]
                val isHeavyTarget = heavyEntry?.isEnabled == true

                InstalledAppRow(
                    app = app,
                    isSelectedGame = isSelectedGame,
                    isHeavyTarget = isHeavyTarget,
                    onSelectAsGame = { onSelectGame(app.packageName) },
                    onToggleAsHeavy = { onAddCustomHeavyApp(app.packageName, app.label) }
                )
            }
        }
    }
}

@Composable
private fun HeavyAppsConfigCard(
    heavyApps: List<HeavyAppEntry>,
    customPackageInput: String,
    onCustomPackageInputChange: (String) -> Unit,
    onAddCustomPackage: () -> Unit,
    onToggleHeavyApp: (String) -> Unit,
    onRemoveCustomHeavyApp: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = com.example.ui.theme.GlassFillStrong,
        border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.section_heavy_apps_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.section_heavy_apps_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            heavyApps.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleHeavyApp(entry.packageName) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = entry.isEnabled,
                        onCheckedChange = { onToggleHeavyApp(entry.packageName) },
                        modifier = Modifier.testTag("heavy_checkbox_${entry.packageName}"),
                        colors = CheckboxDefaults.colors(
                            checkedColor = AmberBoost,
                            checkmarkColor = OnElectricCyan
                        )
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = entry.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (entry.isCustom) {
                        IconButton(
                            onClick = { onRemoveCustomHeavyApp(entry.packageName) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Supprimer ${entry.label}",
                                tint = CrimsonAlert
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customPackageInput,
                    onValueChange = onCustomPackageInputChange,
                    placeholder = { Text(stringResource(R.string.add_custom_package_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_package_input")
                )
                Button(
                    onClick = onAddCustomPackage,
                    enabled = customPackageInput.isNotBlank(),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("add_custom_package_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OnElectricCyan,
                        disabledContainerColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f),
                        disabledContentColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.38f)
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.add_package_button), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun InstalledAppRow(
    app: InstalledAppInfo,
    isSelectedGame: Boolean,
    isHeavyTarget: Boolean,
    onSelectAsGame: () -> Unit,
    onToggleAsHeavy: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelectedGame) {
            ElectricCyan.copy(alpha = 0.14f)
        } else {
            com.example.ui.theme.GlassFillStrong
        },
        border = BorderStroke(
            1.dp,
            if (isSelectedGame) ElectricCyan else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppDrawableIcon(
                drawable = app.icon,
                contentDescription = app.label,
                size = 44.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isGame) {
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.badge_game_detected),
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonEmerald,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onToggleAsHeavy,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("toggle_heavy_${app.packageName}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = stringResource(R.string.action_toggle_heavy),
                    tint = if (isHeavyTarget) AmberBoost else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onSelectAsGame,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("select_game_${app.packageName}"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSelectedGame) NeonEmerald else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f),
                    contentColor = if (isSelectedGame) com.example.ui.theme.OnNeonEmerald else ElectricCyan
                )
            ) {
                if (isSelectedGame) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.badge_active_game), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                } else {
                    Text(stringResource(R.string.action_select_as_game), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}
