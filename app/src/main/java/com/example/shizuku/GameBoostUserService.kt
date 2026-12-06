package com.example.shizuku

import android.content.Context
import androidx.annotation.Keep
import com.example.IGameBoostService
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
                process.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        stdoutBuilder.appendLine(line)
                    }
                }
            }
            val stderrThread = Thread {
                process.errorStream.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        stderrBuilder.appendLine(line)
                    }
                }
            }

            stdoutThread.start()
            stderrThread.start()
            val exitCode = process.waitFor()
            stdoutThread.join(3000)
            stderrThread.join(3000)

            val out = stdoutBuilder.toString().trimEnd()
            val err = stderrBuilder.toString().trimEnd()
            buildString {
                if (out.isNotEmpty()) append(out)
                if (err.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append("[stderr] ").append(err)
                }
                if (exitCode != 0) {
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
