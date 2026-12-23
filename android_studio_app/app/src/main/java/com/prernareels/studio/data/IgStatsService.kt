package com.prernareels.studio.data

import org.json.JSONObject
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
    val source: String, // "Meta API" | "Public Sync"
)

sealed class IgSyncResult {
    data class Success(val stats: IgProfileStats) : IgSyncResult()
    data class Failed(val message: String) : IgSyncResult()
}

object IgStatsService {

    /**
     * Official Meta Graph API sync for Instagram Business / Creator accounts.
     * Pulls exact live followers_count, follows_count, media_count, name & biography.
     */
    fun fetchViaMetaGraphApi(igUserId: String, accessToken: String): IgSyncResult {
        val uid = igUserId.trim()
        val tok = accessToken.trim()
        if (uid.isBlank() || tok.isBlank()) {
            return IgSyncResult.Failed("Enter both Instagram Business ID and Access Token.")
        }
        return runCatching {
            val encodedTok = URLEncoder.encode(tok, "UTF-8")
            val url = "https://graph.facebook.com/v21.0/$uid?fields=username,name,biography,followers_count,follows_count,media_count&access_token=$encodedTok"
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
                        source = "Meta API",
                    )
                )
            }
        }.getOrElse { e ->
            IgSyncResult.Failed(e.localizedMessage ?: "Network error while contacting Meta Graph API.")
        }
    }

    /**
     * Best-effort public OpenGraph lookup (parses og:description like "12.4K Followers, 345 Following, 89 Posts").
     * Gracefully fails with an honest message when Instagram blocks automated requests.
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
            val html = conn.inputStream.bufferedReader().use { it.readText().take(80_000) }
            conn.disconnect()

            val ogTitle = extractMeta(html, "og:title")
                ?.substringBefore("(@")
                ?.substringBefore(" • Instagram")
                ?.trim()
                ?.takeIf { it.isNotBlank() }

            val ogDesc = extractMeta(html, "og:description")
                ?: extractMeta(html, "description")
                ?: return@runCatching IgSyncResult.Failed(
                    "Instagram returned login wall. Connect Meta API or tap Edit Stats."
                )

            val followers = parseMetric(ogDesc, "Followers")
            val following = parseMetric(ogDesc, "Following")
            val posts = parseMetric(ogDesc, "Posts")

            if (followers == null && following == null && posts == null) {
                return@runCatching IgSyncResult.Failed(
                    "Instagram hid counts on public page. Connect Meta API or tap Edit Stats."
                )
            }

            val bioPart = if (ogDesc.contains(": \"")) {
                ogDesc.substringAfter(": \"").substringBeforeLast("\"").trim().takeIf { it.isNotBlank() }
            } else null

            IgSyncResult.Success(
                IgProfileStats(
                    followers = followers,
                    following = following,
                    posts = posts,
                    displayName = ogTitle,
                    bio = bioPart,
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
        val raw = p1.find(html)?.groupValues?.getOrNull(1) ?: p2.find(html)?.groupValues?.getOrNull(1) ?: return null
        return raw.replace("&amp;", "&").replace("&#x2022;", "•").replace("&quot;", "\"").replace("&#39;", "'")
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
