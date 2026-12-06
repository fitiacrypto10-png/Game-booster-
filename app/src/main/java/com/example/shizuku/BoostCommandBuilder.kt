package com.example.shizuku

import android.os.Build
import com.example.model.BoostOptions
import com.example.model.PerformanceMode

data class ShellStep(
    val label: String,
    val command: String
)

object BoostCommandBuilder {

    private val PACKAGE_REGEX = Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$")
    const val MIUI_JOYOSE_PKG = "com.xiaomi.joyose"
    const val MIUI_POWERKEEPER_PKG = "com.miui.powerkeeper"

    fun isValidPackageName(packageName: String): Boolean {
        return PACKAGE_REGEX.matches(packageName.trim())
    }

    fun buildCompileGameSpeedCommand(gamePackage: String): ShellStep {
        val safeGame = gamePackage.trim()
        require(isValidPackageName(safeGame)) { "Nom de paquet de jeu invalide : $gamePackage" }
        return ShellStep(
            label = "Compilation AOT Anti-Lag ($safeGame)",
            command = "cmd package compile -m speed -f $safeGame"
        )
    }

    fun buildFreeRamAndCacheSteps(): List<ShellStep> = listOf(
        ShellStep(
            label = "Libération mémoire arrière-plan",
            command = "am kill-all"
        ),
        ShellStep(
            label = "Purge des caches système (4 Go)",
            command = "pm trim-caches 4G"
        )
    )

    fun buildBoostCommands(
        gamePackage: String,
        heavyPackages: List<String>,
        selfPackage: String,
        performanceMode: PerformanceMode,
        options: BoostOptions,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): List<ShellStep> {
        val safeGame = gamePackage.trim()
        require(isValidPackageName(safeGame)) { "Nom de paquet de jeu invalide : $gamePackage" }

        val steps = mutableListOf<ShellStep>()

        if (performanceMode == PerformanceMode.ECO) {
            steps += ShellStep(
                label = "Animations normales 1.0x",
                command = "settings put global window_animation_scale 1.0"
            )
            steps += ShellStep(
                label = "Transitions normales 1.0x",
                command = "settings put global transition_animation_scale 1.0"
            )
            steps += ShellStep(
                label = "Animateur normal 1.0x",
                command = "settings put global animator_duration_scale 1.0"
            )
            if (sdkInt >= Build.VERSION_CODES.S) {
                steps += ShellStep(
                    label = "Mode Jeu Éco / Standard",
                    command = "cmd game mode standard $safeGame"
                )
            }
            return steps
        }

        val isTurbo = performanceMode == PerformanceMode.TURBO
        val effectiveDnd = options.enableDnd || isTurbo
        val effectiveDeepFreeze = options.deepFreeze
        val effectiveDownscale = options.downscale80 || isTurbo
        val animScale = if (isTurbo) "0.0" else "0.5"

        steps += ShellStep(
            label = "Désactivation économie d'énergie",
            command = "cmd power set-mode 0"
        )

        if (effectiveDnd) {
            steps += ShellStep(
                label = "Activation Ne pas déranger (DND)",
                command = "cmd notification set_dnd on"
            )
        }

        steps += ShellStep(
            label = "Animation fenêtre ${animScale}x",
            command = "settings put global window_animation_scale $animScale"
        )
        steps += ShellStep(
            label = "Animation transition ${animScale}x",
            command = "settings put global transition_animation_scale $animScale"
        )
        steps += ShellStep(
            label = "Durée animateur ${animScale}x",
            command = "settings put global animator_duration_scale $animScale"
        )

        if (options.miuiAntiThrottle) {
            steps += ShellStep(
                label = "Activation Mode Performance MIUI",
                command = "settings put system speed_mode 1"
            )
            steps += ShellStep(
                label = "Ouverture Mode Performance Système",
                command = "settings put system POWER_PERFORMANCE_MODE_OPEN 1"
            )
            steps += ShellStep(
                label = "Arrêt bride thermique Joyose",
                command = "am force-stop $MIUI_JOYOSE_PKG"
            )
            steps += ShellStep(
                label = "Arrêt PowerKeeper MIUI",
                command = "am force-stop $MIUI_POWERKEEPER_PKG"
            )
            if (isTurbo) {
                steps += ShellStep(
                    label = "Blocage arrière-plan Joyose",
                    command = "cmd appops set $MIUI_JOYOSE_PKG RUN_ANY_IN_BACKGROUND ignore"
                )
            }
        }

        if (options.wifiAntiPing) {
            steps += ShellStep(
                label = "Wi-Fi Anti-Ping (scans coupés)",
                command = "settings put global wifi_scan_always_enabled 0"
            )
            steps += ShellStep(
                label = "Maintien Wi-Fi permanent",
                command = "settings put global wifi_sleep_policy 2"
            )
        }

        if (sdkInt >= Build.VERSION_CODES.R) {
            steps += ShellStep(
                label = "Gel des applis en cache (Android 11+)",
                command = "settings put global cached_apps_freezer enabled"
            )
        }

        heavyPackages
            .map { it.trim() }
            .distinct()
            .filter { pkg ->
                isValidPackageName(pkg) && pkg != safeGame && pkg != selfPackage
            }
            .forEach { pkg ->
                steps += ShellStep(
                    label = "Arrêt forcé $pkg",
                    command = "am force-stop $pkg"
                )
                if (effectiveDeepFreeze) {
                    steps += ShellStep(
                        label = "Gel profond $pkg",
                        command = "pm disable-user --user 0 $pkg"
                    )
                }
            }

        steps += ShellStep(
            label = "Nettoyage mémoire arrière-plan",
            command = "am kill-all"
        )

        if (options.trimCachesBeforePlay) {
            steps += ShellStep(
                label = "Purge des caches système (4 Go)",
                command = "pm trim-caches 4G"
            )
        }

        if (sdkInt >= Build.VERSION_CODES.S) {
            steps += ShellStep(
                label = "Mode Jeu Performance (Android 12+)",
                command = "cmd game mode performance $safeGame"
            )
        }

        if (effectiveDownscale && sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            steps += ShellStep(
                label = "Boost FPS Résolution 80% (Android 13+)",
                command = "device_config put game_overlay $safeGame mode=2,downscaleFactor=0.8"
            )
        }

        return steps
    }

    fun buildRestoreCommands(
        gamePackage: String?,
        packagesToEnable: List<String>,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): List<ShellStep> {
        val steps = mutableListOf<ShellStep>()

        packagesToEnable
            .map { it.trim() }
            .distinct()
            .filter { isValidPackageName(it) }
            .forEach { pkg ->
                steps += ShellStep(
                    label = "Réactivation $pkg",
                    command = "pm enable $pkg"
                )
            }

        steps += ShellStep(
            label = "Restauration Joyose MIUI",
            command = "cmd appops set $MIUI_JOYOSE_PKG RUN_ANY_IN_BACKGROUND allow"
        )
        steps += ShellStep(
            label = "Mode Performance MIUI standard",
            command = "settings put system speed_mode 0"
        )
        steps += ShellStep(
            label = "Mode Système standard",
            command = "settings put system POWER_PERFORMANCE_MODE_OPEN 0"
        )
        steps += ShellStep(
            label = "Réactivation scans Wi-Fi",
            command = "settings put global wifi_scan_always_enabled 1"
        )

        steps += ShellStep(
            label = "Désactivation Ne pas déranger",
            command = "cmd notification set_dnd off"
        )

        steps += ShellStep(
            label = "Animation fenêtre 1.0x",
            command = "settings put global window_animation_scale 1.0"
        )
        steps += ShellStep(
            label = "Animation transition 1.0x",
            command = "settings put global transition_animation_scale 1.0"
        )
        steps += ShellStep(
            label = "Durée animateur 1.0x",
            command = "settings put global animator_duration_scale 1.0"
        )

        val safeGame = gamePackage?.trim().orEmpty()
        if (isValidPackageName(safeGame)) {
            if (sdkInt >= Build.VERSION_CODES.S) {
                steps += ShellStep(
                    label = "Mode Jeu Standard",
                    command = "cmd game mode standard $safeGame"
                )
            }
            if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                steps += ShellStep(
                    label = "Suppression game_overlay",
                    command = "device_config delete game_overlay $safeGame"
                )
            }
        }

        return steps
    }
}
