package app.olauncher.helper

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import app.olauncher.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionName: String,
    val downloadUrl: String,
)

enum class UpdateCheckStatus {
    UPDATE_AVAILABLE,
    UP_TO_DATE,
    ERROR,
}

data class UpdateCheckResult(
    val status: UpdateCheckStatus,
    val release: ReleaseInfo? = null,
)

object UpdateHelper {
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/mucadoo/olauncher-plus/releases/latest"

    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(LATEST_RELEASE_URL)
            connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "OlauncherPlus/${BuildConfig.VERSION_NAME}")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateCheckResult(UpdateCheckStatus.ERROR)
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tagName = json.optString("tag_name", "").trim()
            if (tagName.isEmpty()) return@withContext UpdateCheckResult(UpdateCheckStatus.ERROR)

            val assets = json.optJSONArray("assets")
                ?: return@withContext UpdateCheckResult(UpdateCheckStatus.ERROR)
            var apkUrl: String? = null
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    break
                }
            }
            if (apkUrl.isNullOrEmpty()) {
                return@withContext UpdateCheckResult(UpdateCheckStatus.ERROR)
            }

            if (isNewerVersion(tagName, BuildConfig.VERSION_NAME)) {
                UpdateCheckResult(
                    status = UpdateCheckStatus.UPDATE_AVAILABLE,
                    release = ReleaseInfo(versionName = tagName, downloadUrl = apkUrl)
                )
            } else {
                UpdateCheckResult(UpdateCheckStatus.UP_TO_DATE)
            }
        } catch (_: Exception) {
            UpdateCheckResult(UpdateCheckStatus.ERROR)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadAndInstall(context: Context, release: ReleaseInfo): Boolean {
        val apkFile = withContext(Dispatchers.IO) {
            downloadApk(context, release)
        } ?: return false

        return withContext(Dispatchers.Main) {
            try {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun downloadApk(context: Context, release: ReleaseInfo): File? {
        var connection: HttpURLConnection? = null
        return try {
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (exists()) listFiles()?.forEach { it.delete() } else mkdirs()
            }
            val safeVersion = release.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val target = File(updatesDir, "OlauncherPlus-$safeVersion.apk")

            val url = URL(release.downloadUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 30000
                setRequestProperty("User-Agent", "OlauncherPlus/${BuildConfig.VERSION_NAME}")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null

            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (target.length() > 0L) target else null
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = parseVersion(remote)
        val currentParts = parseVersion(current)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersion(version: String): List<Int> =
        version.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }
}
