package com.example.shizuku

import android.os.ParcelFileDescriptor
import com.example.IGameBoostService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import moe.shizuku.server.IRemoteProcess
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku

/**
 * Direct Shizuku shell engine via IShizukuService.newProcess(cmd, env, dir).
 * Bypasses UserService app_process startup, avoiding MIUI Android 11 LoadedApk.makeApplicationInner() NPEs.
 */
object ShizukuDirectShell {

    @Volatile
    var lastErrorMessage: String? = null
        private set

    fun testAvailable(): Boolean {
        val output = executeRaw("id") ?: return false
        return output.contains("uid=") || output.startsWith("OK")
    }

    fun createServiceAdapter(): IGameBoostService {
        return object : IGameBoostService.Stub() {
            override fun destroy() {
                // No dedicated remote UserService process to tear down in direct mode.
            }

            override fun runShell(command: String?): String = executeShell(command)
        }
    }

    internal fun executeShell(command: String?): String {
        val cmd = command?.trim().orEmpty()
        if (cmd.isEmpty()) return ""
        return executeRaw(cmd)
            ?: "[erreur] ${lastErrorMessage ?: "Shizuku direct shell indisponible"}"
    }

    internal fun buildExitOutput(stdout: String, stderr: String, finished: Boolean, exitCode: Int): String {
        val out = stdout.trimEnd()
        val err = stderr.trimEnd()
        return buildString {
            if (out.isNotEmpty()) append(out)
            if (err.isNotEmpty()) {
                if (isNotEmpty()) append("\n")
                append("[stderr] ").append(err)
            }
            if (!finished) {
                if (isNotEmpty()) append("\n")
                append("[erreur] Timeout commande (>15s)")
            } else if (exitCode != 0) {
                if (isNotEmpty()) append("\n")
                append("[exit=").append(exitCode).append(']')
            }
            if (isEmpty()) append("OK (exit=0)")
        }
    }

    private fun executeRaw(command: String): String? {
        lastErrorMessage = null
        var remoteProcess: IRemoteProcess? = null
        return try {
            val binder = Shizuku.getBinder()
            if (binder == null || !binder.pingBinder()) {
                lastErrorMessage = "Shizuku.getBinder() inactif."
                return null
            }

            val shizukuService = IShizukuService.Stub.asInterface(binder)
            if (shizukuService == null) {
                lastErrorMessage = "Interface IShizukuService indisponible."
                return null
            }

            remoteProcess = shizukuService.newProcess(
                arrayOf("sh", "-c", command),
                null,
                null
            )
            if (remoteProcess == null) {
                lastErrorMessage = "IShizukuService.newProcess() a retourné null."
                return null
            }

            runCatching { remoteProcess.outputStream?.close() }

            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()
            val latch = CountDownLatch(1)
            var exitCode = -1

            val outThread = Thread {
                runCatching {
                    remoteProcess.inputStream?.let { pfd ->
                        ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().useLines { lines ->
                            lines.forEach { stdoutBuilder.appendLine(it) }
                        }
                    }
                }
            }
            val errThread = Thread {
                runCatching {
                    remoteProcess.errorStream?.let { pfd ->
                        ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().useLines { lines ->
                            lines.forEach { stderrBuilder.appendLine(it) }
                        }
                    }
                }
            }
            val waitThread = Thread {
                runCatching {
                    exitCode = remoteProcess.waitFor()
                }
                latch.countDown()
            }

            outThread.start()
            errThread.start()
            waitThread.start()

            val finished = latch.await(15, TimeUnit.SECONDS)
            if (!finished) {
                runCatching { remoteProcess.destroy() }
            }
            outThread.join(1500)
            errThread.join(1500)
            runCatching { remoteProcess.destroy() }

            buildExitOutput(
                stdout = stdoutBuilder.toString(),
                stderr = stderrBuilder.toString(),
                finished = finished,
                exitCode = exitCode
            )
        } catch (t: Throwable) {
            lastErrorMessage = "${t.javaClass.simpleName}: ${t.message ?: "Erreur Shizuku"}"
            runCatching { remoteProcess?.destroy() }
            null
        }
    }
}
