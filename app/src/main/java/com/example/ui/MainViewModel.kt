package com.example.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.IGameBoostService
import com.example.R
import com.example.data.GamingPreferencesRepository
import com.example.data.GitHubUpdateRepository
import com.example.model.AppFilter
import com.example.model.BoostOptions
import com.example.model.DeviceHardwareSnapshot
import com.example.model.GitHubUpdateState
import com.example.model.HeavyAppEntry
import com.example.model.InstalledAppInfo
import com.example.model.PerformanceMode
import com.example.model.SettingsTab
import com.example.model.ShizukuConnectionState
import com.example.model.TerminalLogEntry
import com.example.shizuku.BoostCommandBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GamingUiState(
    val showEntryAnimation: Boolean = true,
    val isSettingsOpen: Boolean = false,
    val activeSettingsTab: SettingsTab = SettingsTab.OPTIONS,
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    val shizukuState: ShizukuConnectionState = ShizukuConnectionState.NotRunning,
    val showShizukuHelperDialog: Boolean = false,
    val isShizukuInstalled: Boolean = true,
    val deviceSnapshot: DeviceHardwareSnapshot,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val pinnedGamePackages: Set<String> = emptySet(),
    val isLoadingApps: Boolean = true,
    val selectedGamePackage: String? = null,
    val heavyApps: List<HeavyAppEntry> = emptyList(),
    val boostOptions: BoostOptions = BoostOptions(),
    val searchQuery: String = "",
    val appFilter: AppFilter = AppFilter.ALL,
    val isBoostRunning: Boolean = false,
    val isRestoreRunning: Boolean = false,
    val isToolRunning: Boolean = false,
    val isCommandRunning: Boolean = false,
    val lastExecutionSummary: String? = null,
    val terminalLogs: List<TerminalLogEntry> = emptyList(),
    val githubRepoSlug: String = "",
    val githubUpdateState: GitHubUpdateState = GitHubUpdateState.Idle,
    val snackbarMessage: String? = null
) {
    val gameSpaceApps: List<InstalledAppInfo>
        get() {
            val detectedOrPinned = installedApps.filter {
                it.isGame || it.packageName in pinnedGamePackages || it.packageName == selectedGamePackage
            }
            return if (detectedOrPinned.isNotEmpty()) detectedOrPinned else installedApps.take(12)
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GamingPreferencesRepository(application)
    private val logIdGenerator = AtomicLong(1L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    @Volatile
    private var gameBoostService: IGameBoostService? = null

    private val _uiState = MutableStateFlow(
        GamingUiState(
            performanceMode = repository.getPerformanceMode(),
            deviceSnapshot = repository.readDeviceHardwareSnapshot(),
            selectedGamePackage = repository.getSelectedGamePackage(),
            pinnedGamePackages = repository.getPinnedGamePackages(),
            heavyApps = repository.getHeavyApps(),
            boostOptions = repository.getBoostOptions(),
            githubRepoSlug = repository.getGithubRepoSlug(),
            terminalLogs = listOf(
                TerminalLogEntry(
                    id = logIdGenerator.getAndIncrement(),
                    timestamp = currentTimestamp(),
                    command = null,
                    output = application.getString(R.string.terminal_welcome)
                )
            )
        )
    )
    val uiState: StateFlow<GamingUiState> = _uiState.asStateFlow()

    init {
        refreshInstalledApps()
    }

    fun finishEntryAnimation() {
        _uiState.update { it.copy(showEntryAnimation = false) }
    }

    fun replayEntryAnimation() {
        _uiState.update { it.copy(isSettingsOpen = false, showEntryAnimation = true) }
    }

    fun openSettings(tab: SettingsTab = SettingsTab.OPTIONS) {
        refreshDeviceSnapshot()
        _uiState.update { it.copy(isSettingsOpen = true, activeSettingsTab = tab) }
    }

    fun closeSettings() {
        refreshDeviceSnapshot()
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun selectSettingsTab(tab: SettingsTab) {
        _uiState.update { it.copy(activeSettingsTab = tab) }
    }

    fun refreshDeviceSnapshot() {
        val snapshot = repository.readDeviceHardwareSnapshot()
        _uiState.update { it.copy(deviceSnapshot = snapshot) }
    }

    fun selectPerformanceMode(mode: PerformanceMode) {
        repository.setPerformanceMode(mode)
        _uiState.update { it.copy(performanceMode = mode) }
    }

    fun updateGithubRepoSlug(slug: String) {
        repository.setGithubRepoSlug(slug)
        _uiState.update { it.copy(githubRepoSlug = slug, githubUpdateState = GitHubUpdateState.Idle) }
    }

    fun checkGitHubUpdates() {
        val app = getApplication<Application>()
        val repoSlug = _uiState.value.githubRepoSlug.trim()
        if (!GitHubUpdateRepository.isValidRepoSlug(repoSlug)) {
            _uiState.update {
                it.copy(
                    githubUpdateState = GitHubUpdateState.Error(app.getString(R.string.github_invalid_repo))
                )
            }
            return
        }
        if (_uiState.value.githubUpdateState is GitHubUpdateState.Checking) return

        viewModelScope.launch {
            _uiState.update { it.copy(githubUpdateState = GitHubUpdateState.Checking) }
            val result = GitHubUpdateRepository.fetchLatestRelease(repoSlug)
            result.fold(
                onSuccess = { release ->
                    val newer = GitHubUpdateRepository.isNewerVersion(
                        remoteTag = release.tagName,
                        currentVersion = BuildConfig.VERSION_NAME
                    )
                    _uiState.update {
                        it.copy(
                            githubUpdateState = if (newer) {
                                GitHubUpdateState.UpdateAvailable(release)
                            } else {
                                GitHubUpdateState.UpToDate(release)
                            }
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            githubUpdateState = GitHubUpdateState.Error(
                                error.message ?: "Erreur lors de la vérification GitHub."
                            )
                        )
                    }
                }
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateAppFilter(filter: AppFilter) {
        _uiState.update { it.copy(appFilter = filter) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun setShowShizukuHelperDialog(visible: Boolean) {
        _uiState.update { it.copy(showShizukuHelperDialog = visible) }
    }

    fun setShizukuInstalled(installed: Boolean) {
        _uiState.update { it.copy(isShizukuInstalled = installed) }
    }

    fun updateShizukuState(state: ShizukuConnectionState) {
        _uiState.update { it.copy(shizukuState = state) }
    }

    fun onUserServiceConnected(
        service: IGameBoostService,
        uid: Int,
        apiVersion: Int,
        isFallbackDirectShell: Boolean = false
    ) {
        gameBoostService = service
        _uiState.update {
            it.copy(
                shizukuState = ShizukuConnectionState.Ready(
                    uid = uid,
                    apiVersion = apiVersion,
                    isFallbackDirectShell = isFallbackDirectShell
                ),
                showShizukuHelperDialog = false
            )
        }
        val modeLabel = if (isFallbackDirectShell) "mode direct shell" else "UserService IPC"
        appendTerminalLog(
            command = null,
            output = "Service Shizuku connecté ($modeLabel, uid=$uid, API v$apiVersion)."
        )
    }

    fun onUserServiceDisconnected(nextState: ShizukuConnectionState) {
        gameBoostService = null
        _uiState.update { it.copy(shizukuState = nextState) }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = repository.loadInstalledLaunchableApps()
            _uiState.update { current ->
                val validSelection = current.selectedGamePackage?.takeIf { pkg ->
                    apps.any { it.packageName == pkg }
                }
                val autoPicked = validSelection
                    ?: apps.firstOrNull { it.isGame }?.packageName
                    ?: apps.firstOrNull()?.packageName

                if (autoPicked != null && autoPicked != current.selectedGamePackage) {
                    repository.setSelectedGamePackage(autoPicked)
                }
                current.copy(
                    installedApps = apps,
                    isLoadingApps = false,
                    selectedGamePackage = autoPicked
                )
            }
        }
    }

    fun selectGame(packageName: String) {
        repository.setSelectedGamePackage(packageName)
        repository.addPinnedGamePackage(packageName)
        _uiState.update {
            it.copy(
                selectedGamePackage = packageName,
                pinnedGamePackages = it.pinnedGamePackages + packageName
            )
        }
    }

    fun setEnableDnd(enabled: Boolean) {
        updateBoostOptions { it.copy(enableDnd = enabled) }
    }

    fun setDeepFreeze(enabled: Boolean) {
        updateBoostOptions { it.copy(deepFreeze = enabled) }
    }

    fun setDownscale80(enabled: Boolean) {
        updateBoostOptions { it.copy(downscale80 = enabled) }
    }

    fun setMiuiAntiThrottle(enabled: Boolean) {
        updateBoostOptions { it.copy(miuiAntiThrottle = enabled) }
    }

    fun setWifiAntiPing(enabled: Boolean) {
        updateBoostOptions { it.copy(wifiAntiPing = enabled) }
    }

    fun setTrimCachesBeforePlay(enabled: Boolean) {
        updateBoostOptions { it.copy(trimCachesBeforePlay = enabled) }
    }

    private fun updateBoostOptions(transform: (BoostOptions) -> BoostOptions) {
        val updated = transform(_uiState.value.boostOptions)
        repository.saveBoostOptions(updated)
        _uiState.update { it.copy(boostOptions = updated) }
    }

    fun toggleHeavyApp(packageName: String) {
        val updated = _uiState.value.heavyApps.map { entry ->
            if (entry.packageName == packageName) entry.copy(isEnabled = !entry.isEnabled) else entry
        }
        repository.saveHeavyApps(updated)
        _uiState.update { it.copy(heavyApps = updated) }
    }

    fun addOrToggleHeavyPackage(packageName: String, customLabel: String? = null) {
        val trimmed = packageName.trim()
        if (!BoostCommandBuilder.isValidPackageName(trimmed)) {
            showMessage("Nom de paquet invalide : $trimmed")
            return
        }
        val current = _uiState.value.heavyApps
        val existing = current.find { it.packageName == trimmed }
        val updated = if (existing != null) {
            current.map {
                if (it.packageName == trimmed) it.copy(isEnabled = !it.isEnabled) else it
            }
        } else {
            val resolvedLabel = customLabel?.takeIf { it.isNotBlank() }
                ?: _uiState.value.installedApps.find { it.packageName == trimmed }?.label
                ?: trimmed
            current + HeavyAppEntry(
                packageName = trimmed,
                label = resolvedLabel,
                isEnabled = true,
                isCustom = true
            )
        }
        repository.saveHeavyApps(updated)
        _uiState.update { it.copy(heavyApps = updated) }
    }

    fun addMiuiBloatwareToHeavyApps() {
        val existingPkgs = _uiState.value.heavyApps.map { it.packageName }.toSet()
        val toAdd = GamingPreferencesRepository.miuiBloatHeavyApps()
            .filter { it.packageName !in existingPkgs }
        if (toAdd.isEmpty()) {
            showMessage("Les paquets MIUI sont déjà dans votre liste d'applis lourdes.")
            return
        }
        val updated = _uiState.value.heavyApps + toAdd
        repository.saveHeavyApps(updated)
        _uiState.update {
            it.copy(
                heavyApps = updated,
                snackbarMessage = "${toAdd.size} paquets MIUI ajoutés aux applis lourdes."
            )
        }
    }

    fun removeCustomHeavyApp(packageName: String) {
        val updated = _uiState.value.heavyApps.filterNot { it.packageName == packageName && it.isCustom }
        repository.saveHeavyApps(updated)
        _uiState.update { it.copy(heavyApps = updated) }
    }

    fun freeRamAndCachesNow() {
        val app = getApplication<Application>()
        val state = _uiState.value
        val service = gameBoostService
        if (service == null || state.shizukuState !is ShizukuConnectionState.Ready) {
            showMessage(app.getString(R.string.shizuku_required_error))
            return
        }
        if (state.isToolRunning || state.isBoostRunning || state.isRestoreRunning) return

        viewModelScope.launch {
            val beforeAvailMb = repository.readDeviceHardwareSnapshot().availableRamMb
            _uiState.update { it.copy(isToolRunning = true) }
            val steps = BoostCommandBuilder.buildFreeRamAndCacheSteps()
            val summaryBuilder = StringBuilder()
            withContext(Dispatchers.IO) {
                for (step in steps) {
                    val result = executeRemoteShell(service, step.command)
                    summaryBuilder.append("• ").append(step.label).append(" : ").append(result).append('\n')
                    appendTerminalLog(command = step.command, output = result)
                }
            }
            val afterSnapshot = repository.readDeviceHardwareSnapshot()
            val gainedMb = (afterSnapshot.availableRamMb - beforeAvailMb).coerceAtLeast(0L)
            _uiState.update {
                it.copy(
                    isToolRunning = false,
                    deviceSnapshot = afterSnapshot,
                    lastExecutionSummary = summaryBuilder.toString().trimEnd(),
                    snackbarMessage = "RAM libre : ${afterSnapshot.availableRamMb} Mo (+${gainedMb} Mo libérés)"
                )
            }
        }
    }

    fun compileSelectedGameSpeed() {
        val app = getApplication<Application>()
        val state = _uiState.value
        val gamePkg = state.selectedGamePackage
        if (gamePkg.isNullOrBlank()) {
            showMessage(app.getString(R.string.select_game_first_error))
            return
        }
        val service = gameBoostService
        if (service == null || state.shizukuState !is ShizukuConnectionState.Ready) {
            showMessage(app.getString(R.string.shizuku_required_error))
            return
        }
        if (state.isToolRunning || state.isBoostRunning || state.isRestoreRunning) return

        viewModelScope.launch {
            _uiState.update { it.copy(isToolRunning = true) }
            val step = BoostCommandBuilder.buildCompileGameSpeedCommand(gamePkg)
            val result = withContext(Dispatchers.IO) {
                val out = executeRemoteShell(service, step.command)
                appendTerminalLog(command = step.command, output = out)
                out
            }
            _uiState.update {
                it.copy(
                    isToolRunning = false,
                    lastExecutionSummary = "• ${step.label} : $result",
                    snackbarMessage = "Compilation AOT Anti-Lag terminée pour $gamePkg"
                )
            }
        }
    }

    fun activateBoostAndLaunchGame(launchApp: (String) -> Boolean) {
        val app = getApplication<Application>()
        val state = _uiState.value
        val gamePkg = state.selectedGamePackage
        if (gamePkg.isNullOrBlank()) {
            showMessage(app.getString(R.string.select_game_first_error))
            return
        }
        if (state.isBoostRunning || state.isRestoreRunning) return

        val service = gameBoostService
        if (service == null || state.shizukuState !is ShizukuConnectionState.Ready) {
            val launched = launchApp(gamePkg)
            if (launched) {
                showMessage("Jeu lancé (moteur ADB Shizuku en attente).")
            } else {
                val gameName = state.installedApps.find { it.packageName == gamePkg }?.label ?: gamePkg
                showMessage(app.getString(R.string.launch_failed_error, gameName))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBoostRunning = true) }
            val heavyPkgs = state.heavyApps.filter { it.isEnabled }.map { it.packageName }
            val steps = BoostCommandBuilder.buildBoostCommands(
                gamePackage = gamePkg,
                heavyPackages = heavyPkgs,
                selfPackage = app.packageName,
                performanceMode = state.performanceMode,
                options = state.boostOptions,
                sdkInt = Build.VERSION.SDK_INT
            )

            val summaryBuilder = StringBuilder()
            val newlyFrozen = mutableListOf<String>()

            withContext(Dispatchers.IO) {
                for (step in steps) {
                    val result = executeRemoteShell(service, step.command)
                    summaryBuilder.append("• ").append(step.label).append(" : ").append(result).append('\n')
                    appendTerminalLog(command = step.command, output = result)
                    if (step.command.startsWith("pm disable-user --user 0 ")) {
                        newlyFrozen += step.command.removePrefix("pm disable-user --user 0 ").trim()
                    }
                }
            }

            if (newlyFrozen.isNotEmpty()) {
                repository.addFrozenPackages(newlyFrozen)
            }

            val summary = summaryBuilder.toString().trimEnd()
            _uiState.update {
                it.copy(
                    isBoostRunning = false,
                    deviceSnapshot = repository.readDeviceHardwareSnapshot(),
                    lastExecutionSummary = summary
                )
            }

            val launched = launchApp(gamePkg)
            if (!launched) {
                val gameName = state.installedApps.find { it.packageName == gamePkg }?.label ?: gamePkg
                showMessage(app.getString(R.string.launch_failed_error, gameName))
            }
        }
    }

    fun restoreNormalMode() {
        val app = getApplication<Application>()
        val state = _uiState.value
        val service = gameBoostService
        if (service == null || state.shizukuState !is ShizukuConnectionState.Ready) {
            showMessage(app.getString(R.string.shizuku_required_error))
            return
        }
        if (state.isBoostRunning || state.isRestoreRunning) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRestoreRunning = true) }

            val configuredHeavy = state.heavyApps.map { it.packageName }
            val frozenPackages = repository.getFrozenPackages()
            val toEnable = (configuredHeavy + frozenPackages + BoostCommandBuilder.MIUI_JOYOSE_PKG).distinct()

            val steps = BoostCommandBuilder.buildRestoreCommands(
                gamePackage = state.selectedGamePackage,
                packagesToEnable = toEnable,
                sdkInt = Build.VERSION.SDK_INT
            )

            val summaryBuilder = StringBuilder()
            withContext(Dispatchers.IO) {
                for (step in steps) {
                    val result = executeRemoteShell(service, step.command)
                    summaryBuilder.append("• ").append(step.label).append(" : ").append(result).append('\n')
                    appendTerminalLog(command = step.command, output = result)
                }
            }

            repository.clearFrozenPackages()
            _uiState.update {
                it.copy(
                    isRestoreRunning = false,
                    deviceSnapshot = repository.readDeviceHardwareSnapshot(),
                    lastExecutionSummary = summaryBuilder.toString().trimEnd(),
                    snackbarMessage = "Mode normal restauré avec succès."
                )
            }
        }
    }

    fun runTerminalCommand(rawCommand: String) {
        val command = rawCommand.trim()
        if (command.isEmpty()) return

        val app = getApplication<Application>()
        val service = gameBoostService
        if (service == null || _uiState.value.shizukuState !is ShizukuConnectionState.Ready) {
            appendTerminalLog(
                command = command,
                output = app.getString(R.string.shizuku_required_error),
                isError = true
            )
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isCommandRunning = true) }
            val output = withContext(Dispatchers.IO) {
                executeRemoteShell(service, command)
            }
            val isError = output.contains("[erreur]") || output.contains("[exit=")
            appendTerminalLog(command = command, output = output, isError = isError)
            _uiState.update { it.copy(isCommandRunning = false) }
        }
    }

    fun clearTerminalLogs() {
        val app = getApplication<Application>()
        _uiState.update {
            it.copy(
                terminalLogs = listOf(
                    TerminalLogEntry(
                        id = logIdGenerator.getAndIncrement(),
                        timestamp = currentTimestamp(),
                        command = null,
                        output = app.getString(R.string.terminal_welcome)
                    )
                )
            )
        }
    }

    private fun executeRemoteShell(service: IGameBoostService, command: String): String {
        return try {
            service.runShell(command) ?: ""
        } catch (t: Throwable) {
            "[erreur] ${t.javaClass.simpleName}: ${t.message ?: "Erreur IPC Shizuku"}"
        }
    }

    private fun appendTerminalLog(command: String?, output: String, isError: Boolean = false) {
        val entry = TerminalLogEntry(
            id = logIdGenerator.getAndIncrement(),
            timestamp = currentTimestamp(),
            command = command,
            output = output.ifBlank { "OK" },
            isError = isError
        )
        _uiState.update { current ->
            val trimmed = (current.terminalLogs + entry).takeLast(200)
            current.copy(terminalLogs = trimmed)
        }
    }

    private fun currentTimestamp(): String = synchronized(timeFormat) {
        timeFormat.format(Date())
    }
}
