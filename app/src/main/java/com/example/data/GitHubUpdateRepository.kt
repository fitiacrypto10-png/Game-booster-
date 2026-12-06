package com.example.data

import com.example.model.GitHubReleaseInfo
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object GitHubUpdateRepository {

    private val REPO_SLUG_REGEX = Regex("^[a-zA-Z0-9_.-]+/[a-zA-Z0-9_.-]+$")

    fun isValidRepoSlug(repoSlug: String): Boolean {
        return REPO_SLUG_REGEX.matches(repoSlug.trim())
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val currentParts = parseVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) {
            return remoteTag.trim().removePrefix("v").removePrefix("V") !=
                currentVersion.trim().removePrefix("v").removePrefix("V")
        }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    internal fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').mapNotNull { segment ->
            segment.filter { it.isDigit() }.toIntOrNull()
        }
    }

    suspend fun fetchLatestRelease(repoSlug: String): Result<GitHubReleaseInfo> = withContext(Dispatchers.IO) {
        val trimmed = repoSlug.trim()
        if (!isValidRepoSlug(trimmed)) {
            return@withContext Result.failure(IllegalArgumentException("Dépôt GitHub invalide : $trimmed"))
        }

        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/$trimmed/releases/latest")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "EspaceGamingPro-Android")
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext Result.failure(
                    IllegalStateException("Dépôt introuvable ou aucune release publiée sur GitHub (404).")
                )
            }
            if (code == HttpURLConnection.HTTP_FORBIDDEN) {
                return@withContext Result.failure(
                    IllegalStateException("Limite API GitHub atteinte. Réessayez plus tard (403).")
                )
            }
            if (code !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Erreur serveur GitHub (HTTP $code).")
                )
            }

            val bodyText = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            val json = JSONObject(bodyText)

            val tagName = json.optString("tag_name", "").ifBlank { json.optString("name", "") }
            val releaseName = json.optString("name", tagName).ifBlank { tagName }
            val changelog = json.optString("body", "").trim()
            val htmlUrl = json.optString("html_url", "https://github.com/$trimmed/releases/latest")

            var apkName: String? = null
            var apkUrl: String? = null
            var apkSize: Long? = null

            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.startsWith("https://")) {
                        apkName = name
                        apkUrl = downloadUrl
                        apkSize = asset.optLong("size", 0L).takeIf { it > 0L }
                        break
                    }
                }
            }

            Result.success(
                GitHubReleaseInfo(
                    tagName = tagName,
                    releaseName = releaseName,
                    changelog = changelog,
                    htmlUrl = htmlUrl,
                    apkName = apkName,
                    apkDownloadUrl = apkUrl,
                    apkSizeBytes = apkSize
                )
            )
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(
                    "Impossible de contacter GitHub : ${t.localizedMessage ?: t.javaClass.simpleName}"
                )
            )
        } finally {
            connection?.disconnect()
        }
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "APK"
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f Mo", mb)
    }
}
