package com.example.universalcontroller.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.universalcontroller.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionTag: String,
    val title: String,
    val releaseNotes: String,
    val apkUrl: String,
    val assetUpdatedAt: String,
    val sizeBytes: Long
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestTag: String?) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdater {
    private val RELEASES_URLS = listOf(
        "https://api.github.com/repos/DaKaufeeBoii/PlayDeck/releases/latest",
        "https://api.github.com/repos/DaKaufeeBoii/mobile-controller/releases/latest"
    )
    private const val PREFS_NAME = "playdeck_updater"
    private const val KEY_DISMISSED_STAMP = "dismissed_stamp"

    suspend fun checkForUpdateDetailed(context: Context, force: Boolean = false): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            var lastError = "Could not reach GitHub Releases"
            var latestSeenTag: String? = null

            for (endpoint in RELEASES_URLS) {
                when (val result = fetchFromEndpoint(context, endpoint, force)) {
                    is UpdateCheckResult.UpdateAvailable -> return@withContext result
                    is UpdateCheckResult.UpToDate -> {
                        latestSeenTag = result.latestTag
                        return@withContext result
                    }
                    is UpdateCheckResult.Error -> lastError = result.message
                }
            }
            if (latestSeenTag != null) {
                UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME, latestSeenTag)
            } else {
                UpdateCheckResult.Error(lastError)
            }
        }

    suspend fun checkForUpdate(context: Context, force: Boolean = false): UpdateInfo? =
        (checkForUpdateDetailed(context, force) as? UpdateCheckResult.UpdateAvailable)?.info

    private fun fetchFromEndpoint(context: Context, endpoint: String, force: Boolean): UpdateCheckResult {
        return try {
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PlayDeck/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return UpdateCheckResult.Error("GitHub returned HTTP ${conn.responseCode}")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "latest")
            val title = json.optString("name", tag).ifBlank { tag }
            val notes = json.optString("body", "").trim()
            val assets = json.optJSONArray("assets")
                ?: return UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME, tag)

            var apkUrl = ""
            var assetUpdatedAt = json.optString("published_at", "")
            var sizeBytes = 0L

            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    assetUpdatedAt = asset.optString("updated_at", assetUpdatedAt)
                    sizeBytes = asset.optLong("size", 0L)
                    if (name.equals("PlayDeck-Controller.apk", ignoreCase = true)) break
                }
            }
            if (apkUrl.isBlank()) {
                return UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME, tag)
            }

            val stamp = "$tag|$assetUpdatedAt"
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!force && prefs.getString(KEY_DISMISSED_STAMP, null) == stamp) {
                return UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME, tag)
            }

            if (tag != "latest" && !isNewerVersion(tag, BuildConfig.VERSION_NAME)) {
                return UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME, tag)
            }

            UpdateCheckResult.UpdateAvailable(
                UpdateInfo(
                    versionTag = tag,
                    title = title,
                    releaseNotes = notes,
                    apkUrl = apkUrl,
                    assetUpdatedAt = stamp,
                    sizeBytes = sizeBytes
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Network error")
        }
    }

    internal fun isNewerVersion(remoteTag: String, localVersion: String): Boolean {
        val remoteParts = remoteTag.removePrefix("v").trim().split(".").mapNotNull { it.toIntOrNull() }
        val localParts = localVersion.removePrefix("v").trim().split(".").mapNotNull { it.toIntOrNull() }
        if (remoteParts.isEmpty() || localParts.isEmpty()) return remoteTag.removePrefix("v") != localVersion.removePrefix("v")
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    fun markDismissed(context: Context, stamp: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISMISSED_STAMP, stamp)
            .apply()
    }

    suspend fun downloadAndInstall(
        context: Context,
        apkUrl: String,
        onProgress: (Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "PlayDeck-Controller.apk")
            if (apkFile.exists()) apkFile.delete()

            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 30000
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext false

            val totalBytes = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            val buffer = ByteArray(16 * 1024)

            conn.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
