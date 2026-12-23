package com.prernareels.studio.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.prernareels.studio.data.APP_VERSION
import com.prernareels.studio.data.GITHUB_RAW_BASE_URL
import com.prernareels.studio.data.LIVE_BASE_URL
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val apkUrl: String,
    val fallbackApkUrl: String,
    val notes: String,
)

sealed class UpdateCheckResult {
    data class Available(val info: UpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Failed(val reason: String) : UpdateCheckResult()
}

object InAppUpdater {

    fun checkForUpdate(): UpdateCheckResult {
        val sources = listOf(
            "$LIVE_BASE_URL/version.json?t=${System.currentTimeMillis()}",
            "$GITHUB_RAW_BASE_URL/version.json?t=${System.currentTimeMillis()}",
        )
        var lastErr = "No internet connection"
        for (src in sources) {
            try {
                val conn = openWithRedirects(src, connectMs = 7000, readMs = 7000, noCache = true)
                val code = conn.responseCode
                if (code == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()
                    val j = JSONObject(body)
                    val latest = j.optString("version", APP_VERSION).trim()
                    val notes = j.optString("notes", "Bug fixes and improvements.").trim()
                    val apkUrl = j.optString("apkUrl", "").trim()
                        .ifBlank { "$LIVE_BASE_URL/PrernaReels-Studio-v${shortVer(latest)}-AndroidStudio.apk" }
                    val fileName = apkUrl.substringAfterLast("/").substringBefore("?")
                        .ifBlank { "PrernaReels-Studio-v${shortVer(latest)}-AndroidStudio.apk" }
                    val fallbackUrl = "$GITHUB_RAW_BASE_URL/$fileName"

                    return if (compareSemver(latest, APP_VERSION) > 0) {
                        UpdateCheckResult.Available(
                            UpdateInfo(
                                version = latest,
                                apkUrl = apkUrl,
                                fallbackApkUrl = fallbackUrl,
                                notes = notes,
                            )
                        )
                    } else {
                        UpdateCheckResult.UpToDate(APP_VERSION)
                    }
                } else {
                    lastErr = "Server returned HTTP $code"
                    conn.disconnect()
                }
            } catch (e: Exception) {
                lastErr = e.localizedMessage ?: "Network error"
            }
        }
        return UpdateCheckResult.Failed(lastErr)
    }

    fun downloadApk(
        ctx: Context,
        info: UpdateInfo,
        onProgress: (fraction: Float, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        // Clean previous cached APKs
        dir.listFiles()?.forEach { old -> runCatching { old.delete() } }

        val target = File(dir, "PrernaReels-v${info.version}.apk")
        val urls = listOf(info.apkUrl, info.fallbackApkUrl).distinct()
        var lastError: Exception = IllegalStateException("Download failed")

        for (rawUrl in urls) {
            try {
                if (target.exists()) target.delete()
                val conn = openWithRedirects(rawUrl, connectMs = 10000, readMs = 20000)
                if (conn.responseCode != 200) {
                    val code = conn.responseCode
                    conn.disconnect()
                    lastError = IllegalStateException("Download server returned HTTP $code")
                    continue
                }
                val total = conn.contentLengthLong.coerceAtLeast(-1L)
                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        val buf = ByteArray(16 * 1024)
                        var read: Int
                        var lastEmit = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            output.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 80L || (total > 0 && downloaded >= total)) {
                                lastEmit = now
                                val frac = if (total > 0) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else -1f
                                onProgress(frac, downloaded, total)
                            }
                        }
                        output.flush()
                    }
                }
                conn.disconnect()

                // Validate real APK (must be > 500 KB and start with PK zip header)
                val validZip = target.exists() && target.length() > 500_000L && isZipHeader(target)
                if (validZip) {
                    onProgress(1f, target.length(), target.length())
                    return Result.success(target)
                } else {
                    target.delete()
                    lastError = IllegalStateException("Downloaded file is invalid or incomplete")
                }
            } catch (e: Exception) {
                runCatching { target.delete() }
                lastError = e
            }
        }
        return Result.failure(lastError)
    }

    fun canInstallPackages(ctx: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.packageManager.canRequestPackageInstalls()
        } else true
    }

    fun openInstallPermissionSettings(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${ctx.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        }
    }

    fun launchInstaller(ctx: Context, apkFile: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
        true
    }.getOrDefault(false)

    private fun openWithRedirects(
        startUrl: String,
        connectMs: Int,
        readMs: Int,
        noCache: Boolean = false,
    ): HttpURLConnection {
        var current = startUrl
        repeat(6) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = connectMs
                readTimeout = readMs
                useCaches = !noCache
                setRequestProperty("User-Agent", "PrernaReelsStudio/$APP_VERSION (Android)")
                if (noCache) {
                    setRequestProperty("Cache-Control", "no-cache, no-store")
                    setRequestProperty("Pragma", "no-cache")
                }
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) return conn
                current = URL(URL(current), loc).toString()
            } else {
                return conn
            }
        }
        return (URL(current).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectMs
            readTimeout = readMs
            useCaches = !noCache
            setRequestProperty("User-Agent", "PrernaReelsStudio/$APP_VERSION (Android)")
            if (noCache) {
                setRequestProperty("Cache-Control", "no-cache, no-store")
                setRequestProperty("Pragma", "no-cache")
            }
        }
    }

    private fun isZipHeader(file: File): Boolean = runCatching {
        file.inputStream().use { ins ->
            val b = ByteArray(2)
            ins.read(b) == 2 && b[0] == 'P'.code.toByte() && b[1] == 'K'.code.toByte()
        }
    }.getOrDefault(false)

    private fun shortVer(v: String): String {
        val parts = v.split(".")
        return if (parts.size >= 2) "${parts[0]}.${parts[1]}" else v
    }

    fun compareSemver(a: String, b: String): Int {
        val pa = a.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0..2) {
            val d = pa.getOrElse(i) { 0 } - pb.getOrElse(i) { 0 }
            if (d != 0) return d
        }
        return 0
    }
}
