package com.prernareels.studio.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IgProfileStats(
    val followers: Int?,
    val following: Int?,
    val posts: Int?,
    val displayName: String?,
    val bio: String?,
    val profilePicUrl: String?,
    val source: String, // "Meta API" | "Public Sync"
)

sealed class IgSyncResult {
    data class Success(val stats: IgProfileStats) : IgSyncResult()
    data class Failed(val message: String) : IgSyncResult()
}

object IgStatsService {

    /**
     * Decodes ALL HTML entities including hex (&#x92a;), decimal (&#064;), and common named entities.
     */
    fun decodeHtmlEntities(input: String): String {
        var s = input
        // Hex numeric entities e.g. &#x92a; -> प
        s = Regex("""&#x([0-9a-fA-F]+);""").replace(s) { m ->
            val cp = m.groupValues[1].toIntOrNull(16)
            if (cp != null && cp in 1..0x10FFFF) String(Character.toChars(cp)) else m.value
        }
        // Decimal numeric entities e.g. &#064; -> @
        s = Regex("""&#([0-9]+);""").replace(s) { m ->
            val cp = m.groupValues[1].toIntOrNull(10)
            if (cp != null && cp in 1..0x10FFFF) String(Character.toChars(cp)) else m.value
        }
        // Named entities (decode &amp; last to avoid double-unescaping issues)
        s = s.replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
        return s.trim()
    }

    fun cleanOgTitle(rawTitle: String?): String? {
        if (rawTitle.isNullOrBlank()) return null
        val decoded = decodeHtmlEntities(rawTitle)
        val cleaned = decoded
            .substringBefore("(@")
            .substringBefore(" • Instagram")
            .substringBefore(" | Instagram")
            .substringBefore(" on Instagram")
            .trim()
        return cleaned.takeIf { it.isNotBlank() }
    }

    fun cleanOgBio(rawDesc: String?): String? {
        if (rawDesc.isNullOrBlank()) return null
        val decoded = decodeHtmlEntities(rawDesc)
        val bioPart = if (decoded.contains(": \"")) {
            decoded.substringAfter(": \"").substringBeforeLast("\"").trim()
        } else null
        return bioPart?.takeIf { it.isNotBlank() }
    }

    /**
     * Downloads a remote Instagram profile picture into filesDir/logos/ig_dp_{handle}.jpg.
     * Uses a stable filename prefix "ig_dp_" so user-uploaded logos (img_*.jpg) are never overwritten.
     */
    fun downloadProfilePic(ctx: Context, imageUrl: String?, handle: String): String? {
        if (imageUrl.isNullOrBlank()) return null
        val cleanUrl = decodeHtmlEntities(imageUrl)
        if (!cleanUrl.startsWith("http")) return null
        return runCatching {
            val safeHandle = handle.replace(Regex("[^a-zA-Z0-9_]"), "").lowercase(Locale.ROOT).ifBlank { "page" }
            val dir = File(ctx.filesDir, "logos").apply { mkdirs() }
            val out = File(dir, "ig_dp_${safeHandle}_${System.currentTimeMillis()}.jpg")
            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            conn.inputStream.use { input ->
                FileOutputStream(out).use { output -> input.copyTo(output) }
            }
            conn.disconnect()
            if (out.exists() && out.length() > 1_000L) {
                // Clean older ig_dp_ copies for this same handle
                dir.listFiles()?.forEach { old ->
                    if (old.name.startsWith("ig_dp_${safeHandle}_") && old.absolutePath != out.absolutePath) {
                        runCatching { old.delete() }
                    }
                }
                out.absolutePath
            } else {
                out.delete()
                null
            }
        }.getOrNull()
    }

    /**
     * Official Meta Graph API sync for Instagram Business / Creator accounts.
     */
    fun fetchViaMetaGraphApi(igUserId: String, accessToken: String): IgSyncResult {
        val uid = igUserId.trim()
        val tok = accessToken.trim()
        if (uid.isBlank() || tok.isBlank()) {
            return IgSyncResult.Failed("Enter both Instagram Business ID and Access Token.")
        }
        return runCatching {
            val encodedTok = URLEncoder.encode(tok, "UTF-8")
            val url = "https://graph.facebook.com/v21.0/$uid?fields=username,name,biography,followers_count,follows_count,media_count,profile_picture_url&access_token=$encodedTok"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "PrernaReelsStudio/$APP_VERSION (Android)")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            if (code !in 200..299) {
                val errMsg = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                return@runCatching IgSyncResult.Failed(errMsg?.takeIf { it.isNotBlank() } ?: "Meta API error (HTTP $code)")
            }
            val j = JSONObject(body)
            val followers = if (j.has("followers_count")) j.optInt("followers_count") else null
            val following = if (j.has("follows_count")) j.optInt("follows_count") else null
            val posts = if (j.has("media_count")) j.optInt("media_count") else null
            val name = j.optString("name").takeIf { it.isNotBlank() }
            val bio = j.optString("biography").takeIf { it.isNotBlank() }
            val dpUrl = j.optString("profile_picture_url").takeIf { it.isNotBlank() }
            if (followers == null && following == null && posts == null) {
                IgSyncResult.Failed("Account returned empty metrics. Check token permissions.")
            } else {
                IgSyncResult.Success(
                    IgProfileStats(
                        followers = followers,
                        following = following,
                        posts = posts,
                        displayName = name,
                        bio = bio,
                        profilePicUrl = dpUrl,
                        source = "Meta API",
                    )
                )
            }
        }.getOrElse { e ->
            IgSyncResult.Failed(e.localizedMessage ?: "Network error while contacting Meta Graph API.")
        }
    }

    /**
     * Best-effort public OpenGraph lookup (parses og:title, og:description, og:image & decodes ALL HTML entities).
     */
    fun fetchPublicStatsBestEffort(handle: String): IgSyncResult {
        val clean = handle.removePrefix("@").trim()
        if (clean.isBlank()) return IgSyncResult.Failed("Missing Instagram handle.")
        return runCatching {
            val conn = (URL("https://www.instagram.com/$clean/").openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }
            val code = conn.responseCode
            if (code != 200) {
                conn.disconnect()
                return@runCatching IgSyncResult.Failed(
                    "Instagram blocked public sync (HTTP $code). Use Meta API or tap Edit Stats."
                )
            }
            val html = conn.inputStream.bufferedReader().use { it.readText().take(90_000) }
            conn.disconnect()

            val ogTitle = cleanOgTitle(extractMeta(html, "og:title"))
            val ogImage = extractMeta(html, "og:image")?.let { decodeHtmlEntities(it) }?.takeIf { it.startsWith("http") }
            val rawDesc = extractMeta(html, "og:description")
                ?: extractMeta(html, "description")
                ?: return@runCatching IgSyncResult.Failed(
                    "Instagram returned login wall. Connect Meta API or tap Edit Stats."
                )
            val decodedDesc = decodeHtmlEntities(rawDesc)
            val followers = parseMetric(decodedDesc, "Followers")
            val following = parseMetric(decodedDesc, "Following")
            val posts = parseMetric(decodedDesc, "Posts")

            if (followers == null && following == null && posts == null) {
                return@runCatching IgSyncResult.Failed(
                    "Instagram hid counts on public page. Connect Meta API or tap Edit Stats."
                )
            }

            val bioPart = cleanOgBio(decodedDesc)

            IgSyncResult.Success(
                IgProfileStats(
                    followers = followers,
                    following = following,
                    posts = posts,
                    displayName = ogTitle,
                    bio = bioPart,
                    profilePicUrl = ogImage,
                    source = "Public Sync",
                )
            )
        }.getOrElse {
            IgSyncResult.Failed("Could not reach Instagram public profile. Connect Meta API or tap Edit Stats.")
        }
    }

    private fun extractMeta(html: String, prop: String): String? {
        val p1 = Regex("""(?:property|name)=["']$prop["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val p2 = Regex("""content=["']([^"']+)["']\s+(?:property|name)=["']$prop["']""", RegexOption.IGNORE_CASE)
        return p1.find(html)?.groupValues?.getOrNull(1) ?: p2.find(html)?.groupValues?.getOrNull(1)
    }

    private fun parseMetric(text: String, keyword: String): Int? {
        val rx = Regex("""([0-9][0-9.,]*\s*[KkMmBb]?)\s+$keyword\b""", RegexOption.IGNORE_CASE)
        val raw = rx.find(text)?.groupValues?.getOrNull(1)?.trim() ?: return null
        val mult = when {
            raw.endsWith("k", ignoreCase = true) -> 1_000.0
            raw.endsWith("m", ignoreCase = true) -> 1_000_000.0
            raw.endsWith("b", ignoreCase = true) -> 1_000_000_000.0
            else -> 1.0
        }
        val numStr = raw.replace(Regex("[^0-9.]"), "")
        val base = if (mult == 1.0) numStr.replace(".", "").toDoubleOrNull() else numStr.toDoubleOrNull()
        return base?.times(mult)?.toInt()
    }

    fun formatCompact(count: Int): String = when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000f).replace(".0M", "M")
        count >= 10_000 -> String.format(Locale.US, "%.1fK", count / 1_000f).replace(".0K", "K")
        count >= 1_000 -> String.format(Locale.US, "%,d", count)
        else -> count.toString()
    }

    fun nowLabel(): String {
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
        return sdf.format(Date())
    }
}
