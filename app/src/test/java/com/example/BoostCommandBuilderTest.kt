package com.example

import com.example.model.BoostOptions
import com.example.model.PerformanceMode
import com.example.shizuku.BoostCommandBuilder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoostCommandBuilderTest {

    @Test
    fun `buildBoostCommands turbo enables full boost tweaks including MIUI anti-throttle`() {
        val commands = BoostCommandBuilder.buildBoostCommands(
            gamePackage = "com.tencent.ig",
            heavyPackages = listOf("com.facebook.katana", "com.tencent.ig", "com.aistudio.espacegamingpro.kxvmqp"),
            selfPackage = "com.aistudio.espacegamingpro.kxvmqp",
            performanceMode = PerformanceMode.TURBO,
            options = BoostOptions(
                enableDnd = false,
                deepFreeze = true,
                downscale80 = false,
                miuiAntiThrottle = true,
                wifiAntiPing = true,
                trimCachesBeforePlay = true
            ),
            sdkInt = 30
        ).map { it.command }

        assertTrue(commands.contains("cmd power set-mode 0"))
        assertTrue(commands.contains("cmd notification set_dnd on"))
        assertTrue(commands.contains("settings put global window_animation_scale 0.0"))
        assertTrue(commands.contains("settings put system speed_mode 1"))
        assertTrue(commands.contains("settings put system POWER_PERFORMANCE_MODE_OPEN 1"))
        assertTrue(commands.contains("am force-stop com.xiaomi.joyose"))
        assertTrue(commands.contains("cmd appops set com.xiaomi.joyose RUN_ANY_IN_BACKGROUND ignore"))
        assertTrue(commands.contains("settings put global wifi_scan_always_enabled 0"))
        assertTrue(commands.contains("settings put global cached_apps_freezer enabled"))
        assertTrue(commands.contains("am force-stop com.facebook.katana"))
        assertTrue(commands.contains("pm disable-user --user 0 com.facebook.katana"))
        assertFalse(commands.contains("am force-stop com.tencent.ig"))
        assertFalse(commands.contains("am force-stop com.aistudio.espacegamingpro.kxvmqp"))
        assertTrue(commands.contains("am kill-all"))
        assertTrue(commands.contains("pm trim-caches 4G"))
    }

    @Test
    fun `buildBoostCommands eco preserves battery and skips force stops`() {
        val commands = BoostCommandBuilder.buildBoostCommands(
            gamePackage = "com.tencent.ig",
            heavyPackages = listOf("com.facebook.katana"),
            selfPackage = "com.aistudio.espacegamingpro.kxvmqp",
            performanceMode = PerformanceMode.ECO,
            options = BoostOptions(enableDnd = true, deepFreeze = true, downscale80 = true),
            sdkInt = 30
        ).map { it.command }

        assertTrue(commands.contains("settings put global window_animation_scale 1.0"))
        assertFalse(commands.contains("am force-stop com.facebook.katana"))
        assertFalse(commands.contains("cmd notification set_dnd on"))
    }

    @Test
    fun `buildCompileGameSpeedCommand generates ART AOT speed compilation command`() {
        val step = BoostCommandBuilder.buildCompileGameSpeedCommand("com.tencent.ig")
        assertTrue(step.command == "cmd package compile -m speed -f com.tencent.ig")
    }

    @Test
    fun `buildRestoreCommands reenables frozen packages and resets MIUI and system state`() {
        val commands = BoostCommandBuilder.buildRestoreCommands(
            gamePackage = "com.tencent.ig",
            packagesToEnable = listOf("com.facebook.katana", "com.instagram.android"),
            sdkInt = 34
        ).map { it.command }

        assertTrue(commands.contains("pm enable com.facebook.katana"))
        assertTrue(commands.contains("pm enable com.instagram.android"))
        assertTrue(commands.contains("cmd appops set com.xiaomi.joyose RUN_ANY_IN_BACKGROUND allow"))
        assertTrue(commands.contains("settings put system speed_mode 0"))
        assertTrue(commands.contains("settings put global wifi_scan_always_enabled 1"))
        assertTrue(commands.contains("cmd notification set_dnd off"))
        assertTrue(commands.contains("settings put global window_animation_scale 1.0"))
        assertTrue(commands.contains("cmd game mode standard com.tencent.ig"))
        assertTrue(commands.contains("device_config delete game_overlay com.tencent.ig"))
    }
}
