package com.example.shizuku

import com.example.IGameBoostService
import java.util.concurrent.TimeUnit
import rikka.shizuku.Shizuku

/**
 * Direct Shizuku shell fallback using Shizuku's process execution when UserService IPC
 * is delayed or restricted by aggressive OEM background policies (e.g. MIUI).
 */
object ShizukuDirectShell {

    fun testAvailable(): Boolean {
        val output = executeRaw("id") ?: return false
        return output.contains("uid=") || output.startsWith("OK")
    }

    fun createServiceAdapter(): IGameBoostService {
        return object : IGameBoostService.Stub() {
            override fun destroy() {
                // No dedicated remote process to tear down in direct mode.
            }

            override fun runShell(command: String?): String {
                val cmd = command?.trim().orEmpty()
                if (cmd.isEmpty()) return ""
                return executeRaw(cmd) ?: "[erreur] Shizuku direct shell indisponible"
            }
        }
    }

    private fun executeRaw(command: String): String? {
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            val process = method.invoke(
                null,
                arrayOf("sh", "-c", command),
                null,
                null
            ) as? Process ?: return null

            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()

            val outThread = Thread {
                runCatching {
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { stdoutBuilder.appendLine(it) }
                    }
                }
            }
            val errThread = Thread {
                runCatching {
                    process.errorStream.bufferedReader().useLines { lines ->
                        lines.forEach { stderrBuilder.appendLine(it) }
                    }
                }
            }

            outThread.start()
            errThread.start()
            val finished = process.waitFor(12, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
            }
            outThread.join(1500)
            errThread.join(1500)

            val out = stdoutBuilder.toString().trimEnd()
            val err = stderrBuilder.toString().trimEnd()
            val exitCode = if (finished) process.exitValue() else -1

            buildString {
                if (out.isNotEmpty()) append(out)
                if (err.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append("[stderr] ").append(err)
                }
                if (!finished) {
                    if (isNotEmpty()) append("\n")
                    append("[erreur] Timeout commande (>12s)")
                } else if (exitCode != 0) {
                    if (isNotEmpty()) append("\n")
                    append("[exit=").append(exitCode).append(']')
                }
                if (isEmpty()) append("OK (exit=0)")
            }
        } catch (_: Throwable) {
            null
        }
    }
}
