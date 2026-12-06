package com.example

import com.example.model.ShizukuConnectionState
import com.example.shizuku.ShizukuDirectShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuEngineTest {

    @Test
    fun `buildExitOutput formats clean stdout on zero exit`() {
        val out = ShizukuDirectShell.buildExitOutput(
            stdout = "uid=2000(shell) gid=2000(shell)\n",
            stderr = "",
            finished = true,
            exitCode = 0
        )
        assertEquals("uid=2000(shell) gid=2000(shell)", out)
    }

    @Test
    fun `buildExitOutput reports empty output as OK exit=0`() {
        val out = ShizukuDirectShell.buildExitOutput(
            stdout = "",
            stderr = "",
            finished = true,
            exitCode = 0
        )
        assertEquals("OK (exit=0)", out)
    }

    @Test
    fun `buildExitOutput includes stderr and non-zero exit code`() {
        val out = ShizukuDirectShell.buildExitOutput(
            stdout = "partial",
            stderr = "SecurityException: permission denied",
            finished = true,
            exitCode = 1
        )
        assertTrue(out.contains("partial"))
        assertTrue(out.contains("[stderr] SecurityException: permission denied"))
        assertTrue(out.contains("[exit=1]"))
    }

    @Test
    fun `buildExitOutput reports timeout when command does not finish`() {
        val out = ShizukuDirectShell.buildExitOutput(
            stdout = "",
            stderr = "",
            finished = false,
            exitCode = -1
        )
        assertTrue(out.contains("Timeout"))
    }

    @Test
    fun `ShizukuConnectionState Ready distinguishes UserService vs DirectShell`() {
        val ipc = ShizukuConnectionState.Ready(uid = 2000, apiVersion = 13, isFallbackDirectShell = false)
        val direct = ShizukuConnectionState.Ready(uid = 2000, apiVersion = 13, isFallbackDirectShell = true)
        assertFalse(ipc.isFallbackDirectShell)
        assertTrue(direct.isFallbackDirectShell)
        assertEquals(2000, direct.uid)
    }

    @Test
    fun `executeShell handles blank and null commands safely`() {
        assertEquals("", ShizukuDirectShell.executeShell("   "))
        assertEquals("", ShizukuDirectShell.executeShell(null))
    }
}
