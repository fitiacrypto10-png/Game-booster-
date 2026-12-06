package com.example.shizuku

import android.content.Context
import androidx.annotation.Keep
import com.example.IGameBoostService
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

@Keep
class GameBoostUserService : IGameBoostService.Stub {

    @Keep
    constructor() : super()

    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : super()

    @Keep
    override fun destroy() {
        exitProcess(0)
    }

    @Keep
    override fun runShell(command: String?): String {
        val cmd = command?.trim().orEmpty()
        if (cmd.isEmpty()) return ""
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()

            val stdoutThread = Thread {
                runCatching {
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            stdoutBuilder.appendLine(line)
                        }
                    }
                }
            }
            val stderrThread = Thread {
                runCatching {
                    process.errorStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            stderrBuilder.appendLine(line)
                        }
                    }
                }
            }

            stdoutThread.start()
            stderrThread.start()
            val finished = process.waitFor(15, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
            }
            stdoutThread.join(2000)
            stderrThread.join(2000)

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
                    append("[erreur] Timeout commande (>15s)")
                } else if (exitCode != 0) {
                    if (isNotEmpty()) append("\n")
                    append("[exit=$exitCode]")
                }
                if (isEmpty()) {
                    append("OK (exit=0)")
                }
            }
        } catch (t: Throwable) {
            "[erreur] ${t.javaClass.simpleName}: ${t.message ?: "Échec d'exécution"}"
        }
    }
}
