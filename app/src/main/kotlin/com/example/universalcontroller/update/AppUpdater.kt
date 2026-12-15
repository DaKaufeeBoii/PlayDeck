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

object AppUpdater {
    private const val RELEASES_API = "https://api.github.com/repos/DaKaufeeBoii/mobile-controller/releases/latest"
    private const val PREFS_NAME = "playdeck_updater"
    private const val KEY_DISMISSED_STAMP = "dismissed_stamp"

    suspend fun checkForUpdate(context: Context, force: Boolean = false): UpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val url = URL(RELEASES_API)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PlayDeck-Controller/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "latest")
            val title = json.optString("name", tag).ifBlank { tag }
            val notes = json.optString("body", "").trim()
            val assets = json.optJSONArray("assets") ?: return@withContext null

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
            if (apkUrl.isBlank()) return@withContext null

            val stamp = "$tag|$assetUpdatedAt"
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!force && prefs.getString(KEY_DISMISSED_STAMP, null) == stamp) {
                return@withContext null
            }

            // If tag is a semantic version (e.g. v1.2.0), compare with BuildConfig.VERSION_NAME
            val cleanTag = tag.removePrefix("v").trim()
            val currentVer = BuildConfig.VERSION_NAME.removePrefix("v").trim()
            if (tag != "latest" && cleanTag == currentVer && !force) {
                return@withContext null
            }

            UpdateInfo(
                versionTag = tag,
                title = title,
                releaseNotes = notes,
                apkUrl = apkUrl,
                assetUpdatedAt = stamp,
                sizeBytes = sizeBytes
            )
        } catch (_: Exception) {
            null
        }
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
