package com.example.model

import android.graphics.drawable.Drawable

sealed class ShizukuConnectionState {
    data object NotRunning : ShizukuConnectionState()
    data object Unauthorized : ShizukuConnectionState()
    data object Binding : ShizukuConnectionState()
    data class Ready(val uid: Int, val apiVersion: Int) : ShizukuConnectionState()
}

enum class PerformanceMode {
    ECO,
    BALANCED,
    TURBO
}

enum class SettingsTab {
    OPTIONS,
    HEAVY_APPS,
    ALL_APPS,
    TERMINAL,
    UPDATES
}

data class DeviceHardwareSnapshot(
    val model: String,
    val device: String,
    val manufacturer: String,
    val androidVersion: String,
    val sdkInt: Int,
    val availableRamMb: Long,
    val totalRamMb: Long,
    val isXiaomiOrRedmi: Boolean
)

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val changelog: String,
    val htmlUrl: String,
    val apkName: String?,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long?
)

sealed class GitHubUpdateState {
    data object Idle : GitHubUpdateState()
    data object Checking : GitHubUpdateState()
    data class UpToDate(val release: GitHubReleaseInfo) : GitHubUpdateState()
    data class UpdateAvailable(val release: GitHubReleaseInfo) : GitHubUpdateState()
    data class Error(val message: String) : GitHubUpdateState()
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isGame: Boolean,
    val icon: Drawable? = null
)

data class HeavyAppEntry(
    val packageName: String,
    val label: String,
    val isEnabled: Boolean,
    val isCustom: Boolean = false
)

data class BoostOptions(
    val enableDnd: Boolean = false,
    val deepFreeze: Boolean = false,
    val downscale80: Boolean = false,
    val miuiAntiThrottle: Boolean = true,
    val wifiAntiPing: Boolean = true,
    val trimCachesBeforePlay: Boolean = true
)

data class TerminalLogEntry(
    val id: Long,
    val timestamp: String,
    val command: String?,
    val output: String,
    val isError: Boolean = false
)

enum class AppFilter {
    ALL,
    GAMES,
    HEAVY
}
