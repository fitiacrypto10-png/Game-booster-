package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.BoostOptions
import com.example.model.DeviceHardwareSnapshot
import com.example.model.HeavyAppEntry
import com.example.model.InstalledAppInfo
import com.example.model.PerformanceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class GamingPreferencesRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    fun getSelectedGamePackage(): String? {
        return prefs.getString(KEY_SELECTED_GAME, null)?.takeIf { it.isNotBlank() }
    }

    fun setSelectedGamePackage(packageName: String) {
        prefs.edit().putString(KEY_SELECTED_GAME, packageName).apply()
    }

    fun getPinnedGamePackages(): Set<String> {
        return prefs.getStringSet(KEY_PINNED_GAMES, emptySet())?.toSet() ?: emptySet()
    }

    fun addPinnedGamePackage(packageName: String) {
        val updated = getPinnedGamePackages().toMutableSet().apply { add(packageName) }
        prefs.edit().putStringSet(KEY_PINNED_GAMES, updated).apply()
    }

    fun getPerformanceMode(): PerformanceMode {
        val raw = prefs.getString(KEY_PERF_MODE, PerformanceMode.BALANCED.name)
        return runCatching { PerformanceMode.valueOf(raw ?: PerformanceMode.BALANCED.name) }
            .getOrDefault(PerformanceMode.BALANCED)
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        prefs.edit().putString(KEY_PERF_MODE, mode.name).apply()
    }

    fun getGithubRepoSlug(): String {
        return prefs.getString(KEY_GITHUB_REPO, "").orEmpty()
    }

    fun setGithubRepoSlug(repoSlug: String) {
        prefs.edit().putString(KEY_GITHUB_REPO, repoSlug.trim()).apply()
    }

    fun getBoostOptions(): BoostOptions {
        return BoostOptions(
            enableDnd = prefs.getBoolean(KEY_OPT_DND, false),
            deepFreeze = prefs.getBoolean(KEY_OPT_DEEP_FREEZE, false),
            downscale80 = prefs.getBoolean(KEY_OPT_DOWNSCALE_80, false),
            miuiAntiThrottle = prefs.getBoolean(KEY_OPT_MIUI_ANTI_THROTTLE, true),
            wifiAntiPing = prefs.getBoolean(KEY_OPT_WIFI_ANTI_PING, true),
            trimCachesBeforePlay = prefs.getBoolean(KEY_OPT_TRIM_CACHES, true)
        )
    }

    fun saveBoostOptions(options: BoostOptions) {
        prefs.edit()
            .putBoolean(KEY_OPT_DND, options.enableDnd)
            .putBoolean(KEY_OPT_DEEP_FREEZE, options.deepFreeze)
            .putBoolean(KEY_OPT_DOWNSCALE_80, options.downscale80)
            .putBoolean(KEY_OPT_MIUI_ANTI_THROTTLE, options.miuiAntiThrottle)
            .putBoolean(KEY_OPT_WIFI_ANTI_PING, options.wifiAntiPing)
            .putBoolean(KEY_OPT_TRIM_CACHES, options.trimCachesBeforePlay)
            .apply()
    }

    fun getHeavyApps(): List<HeavyAppEntry> {
        val raw = prefs.getString(KEY_HEAVY_APPS, null) ?: return defaultHeavyApps()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<HeavyAppEntry>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list += HeavyAppEntry(
                    packageName = obj.getString("packageName"),
                    label = obj.optString("label", obj.getString("packageName")),
                    isEnabled = obj.optBoolean("isEnabled", true),
                    isCustom = obj.optBoolean("isCustom", false)
                )
            }
            if (list.isEmpty()) defaultHeavyApps() else list
        } catch (_: Exception) {
            defaultHeavyApps()
        }
    }

    fun saveHeavyApps(entries: List<HeavyAppEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("packageName", entry.packageName)
                    put("label", entry.label)
                    put("isEnabled", entry.isEnabled)
                    put("isCustom", entry.isCustom)
                }
            )
        }
        prefs.edit().putString(KEY_HEAVY_APPS, array.toString()).apply()
    }

    fun getFrozenPackages(): Set<String> {
        return prefs.getStringSet(KEY_FROZEN_PACKAGES, emptySet())?.toSet() ?: emptySet()
    }

    fun addFrozenPackages(packages: Collection<String>) {
        if (packages.isEmpty()) return
        val updated = getFrozenPackages().toMutableSet().apply { addAll(packages) }
        prefs.edit().putStringSet(KEY_FROZEN_PACKAGES, updated).apply()
    }

    fun clearFrozenPackages() {
        prefs.edit().remove(KEY_FROZEN_PACKAGES).apply()
    }

    fun readDeviceHardwareSnapshot(): DeviceHardwareSnapshot {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val availMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val model = Build.MODEL.orEmpty()
        val device = Build.DEVICE.orEmpty()
        val isXiaomi = manufacturer.contains("xiaomi", ignoreCase = true) ||
            manufacturer.contains("redmi", ignoreCase = true) ||
            manufacturer.contains("poco", ignoreCase = true) ||
            model.contains("redmi", ignoreCase = true) ||
            device.equals("begonia", ignoreCase = true)

        return DeviceHardwareSnapshot(
            model = model.ifBlank { "Android" },
            device = device.ifBlank { "unknown" },
            manufacturer = manufacturer.ifBlank { "Unknown" },
            androidVersion = Build.VERSION.RELEASE ?: "10+",
            sdkInt = Build.VERSION.SDK_INT,
            availableRamMb = availMb,
            totalRamMb = totalMb,
            isXiaomiOrRedmi = isXiaomi
        )
    }

    suspend fun loadInstalledLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val selfPkg = appContext.packageName
        val seenPackages = HashSet<String>()
        val results = mutableListOf<InstalledAppInfo>()

        for (info in resolved) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == selfPkg || !seenPackages.add(pkg)) continue

            val appInfo = activityInfo.applicationInfo
            val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            val isGame = isGameApplication(appInfo, pkg)

            results += InstalledAppInfo(
                packageName = pkg,
                label = label,
                isGame = isGame,
                icon = icon
            )
        }

        results.sortedWith(
            compareByDescending<InstalledAppInfo> { it.isGame }
                .thenBy { it.label.lowercase() }
        )
    }

    private fun isGameApplication(appInfo: ApplicationInfo?, packageName: String): Boolean {
        if (appInfo == null) return false
        if (appInfo.category == ApplicationInfo.CATEGORY_GAME) return true
        @Suppress("DEPRECATION")
        if ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0) return true

        val lower = packageName.lowercase()
        return KNOWN_GAME_PREFIXES.any { lower.contains(it) }
    }

    companion object {
        private const val PREFS_NAME = "espace_gaming_pro_prefs"
        private const val KEY_SELECTED_GAME = "selected_game_package"
        private const val KEY_PINNED_GAMES = "pinned_game_packages"
        private const val KEY_PERF_MODE = "performance_mode"
        private const val KEY_GITHUB_REPO = "github_repo_slug"
        private const val KEY_HEAVY_APPS = "heavy_apps_json"
        private const val KEY_OPT_DND = "opt_dnd"
        private const val KEY_OPT_DEEP_FREEZE = "opt_deep_freeze"
        private const val KEY_OPT_DOWNSCALE_80 = "opt_downscale_80"
        private const val KEY_OPT_MIUI_ANTI_THROTTLE = "opt_miui_anti_throttle"
        private const val KEY_OPT_WIFI_ANTI_PING = "opt_wifi_anti_ping"
        private const val KEY_OPT_TRIM_CACHES = "opt_trim_caches"
        private const val KEY_FROZEN_PACKAGES = "frozen_packages"

        private val KNOWN_GAME_PREFIXES = listOf(
            "com.tencent.ig",
            "com.pubg.",
            "com.dts.freefire",
            "com.activision.callofduty",
            "com.mihoyo.",
            "com.hoyoverse.",
            "com.supercell.",
            "com.riotgames.",
            "com.mobile.legends",
            "com.garena.game",
            "com.roblox.client",
            "com.mojang.minecraft",
            "com.epicgames.",
            "com.gameloft."
        )

        fun defaultHeavyApps(): List<HeavyAppEntry> = listOf(
            HeavyAppEntry("com.facebook.katana", "Facebook", isEnabled = true, isCustom = false),
            HeavyAppEntry("com.facebook.orca", "Messenger", isEnabled = true, isCustom = false),
            HeavyAppEntry("com.instagram.android", "Instagram", isEnabled = true, isCustom = false),
            HeavyAppEntry("com.zhiliaoapp.musically", "TikTok", isEnabled = true, isCustom = false),
            HeavyAppEntry("com.android.chrome", "Chrome", isEnabled = true, isCustom = false),
            HeavyAppEntry("com.google.android.youtube", "YouTube", isEnabled = true, isCustom = false),
            HeavyAppEntry("com.spotify.music", "Spotify", isEnabled = true, isCustom = false)
        )

        fun miuiBloatHeavyApps(): List<HeavyAppEntry> = listOf(
            HeavyAppEntry("com.miui.analytics", "MIUI Analytics", isEnabled = true, isCustom = true),
            HeavyAppEntry("com.miui.msa.global", "MIUI System Ads (MSA)", isEnabled = true, isCustom = true),
            HeavyAppEntry("com.xiaomi.mipicks", "GetApps Xiaomi", isEnabled = true, isCustom = true),
            HeavyAppEntry("com.xiaomi.joyose", "Xiaomi Joyose", isEnabled = true, isCustom = true)
        )
    }
}
