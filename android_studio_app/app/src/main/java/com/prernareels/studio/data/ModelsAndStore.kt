package com.prernareels.studio.data

import android.content.Context
import android.net.Uri
import com.prernareels.studio.R
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

const val APP_VERSION = "7.0.1"
const val LIVE_BASE_URL = "https://prernareels-studio.vercel.app"
const val GITHUB_RAW_BASE_URL = "https://raw.githubusercontent.com/techpixelagency1-ux/prernareels-studio/main/public"

enum class LogoPosition(val label: String) {
    TOP_RIGHT("Top Right"),
    TOP_LEFT("Top Left"),
    BOTTOM_RIGHT("Bot Right"),
    BOTTOM_LEFT("Bot Left"),
}

enum class LogoShape(val label: String) {
    CIRCLE("Circle"),
    ROUNDED("Rounded"),
}

enum class CardFormat(val id: String, val label: String, val width: Int, val height: Int) {
    SQUARE("1:1", "1:1 Post", 1080, 1080),
    PORTRAIT("4:5", "4:5 Feed", 1080, 1350),
    STORY("9:16", "9:16 Reel", 1080, 1920),
}

data class QuoteTemplate(
    val id: String,
    val name: String,
    val drawableRes: Int,
    val outerColor: Int,
    val textColor: Int,
    val mutedColor: Int,
    val isDark: Boolean,
    val safeLeft: Float,
    val safeTop: Float,
    val safeWidth: Float,
    val safeHeight: Float,
    val rotationDeg: Float = 0f,
    val pillBg: Int = 0xCCFFFFFF.toInt(),
    val pillText: Int = 0xFF3A2C27.toInt(),
    val bottomPaddingRatio: Float = 0.055f,
    val topPaddingRatio: Float = 0.055f,
)

val kTemplates = listOf(
    QuoteTemplate(
        id = "royal_purple",
        name = "Royal Velvet",
        drawableRes = R.drawable.tpl_royal_purple,
        outerColor = 0xFF1A1026.toInt(),
        textColor = 0xFFFFF8E7.toInt(),
        mutedColor = 0xFFFFD666.toInt(),
        isDark = true,
        safeLeft = 0.14f, safeTop = 0.18f, safeWidth = 0.72f, safeHeight = 0.64f,
        pillBg = 0x440D0716.toInt(),
        pillText = 0xFFFFD60A.toInt(),
    ),
    QuoteTemplate(
        id = "rose_petal",
        name = "Rose Petal",
        drawableRes = R.drawable.tpl_rose_petal,
        outerColor = 0xFFCBA6A1.toInt(),
        textColor = 0xFF2E1E1D.toInt(),
        mutedColor = 0xFF7B5450.toInt(),
        isDark = false,
        safeLeft = 0.22f, safeTop = 0.16f, safeWidth = 0.56f, safeHeight = 0.68f,
        pillBg = 0xE0FFF9F7.toInt(),
        pillText = 0xFF422726.toInt(),
    ),
    QuoteTemplate(
        id = "kraft_note",
        name = "Kraft Note",
        drawableRes = R.drawable.tpl_kraft_note,
        outerColor = 0xFFD9CDB8.toInt(),
        textColor = 0xFF2A2118.toInt(),
        mutedColor = 0xFF6B5844.toInt(),
        isDark = false,
        safeLeft = 0.17f, safeTop = 0.20f, safeWidth = 0.66f, safeHeight = 0.60f,
        pillBg = 0xE0FAF5EC.toInt(),
        pillText = 0xFF3E3021.toInt(),
    ),
    QuoteTemplate(
        id = "moody_twilight",
        name = "Obsidian Gold",
        drawableRes = R.drawable.tpl_moody_twilight,
        outerColor = 0xFF141414.toInt(),
        textColor = 0xFFFFF8EA.toInt(),
        mutedColor = 0xFFE6C56B.toInt(),
        isDark = true,
        safeLeft = 0.14f, safeTop = 0.18f, safeWidth = 0.72f, safeHeight = 0.64f,
        pillBg = 0x33FFD60A.toInt(),
        pillText = 0xFFFFE594.toInt(),
    ),
    QuoteTemplate(
        id = "minimal_ivory",
        name = "Cream Gold",
        drawableRes = R.drawable.tpl_minimal_ivory,
        outerColor = 0xFFE2D8C8.toInt(),
        textColor = 0xFF2B2219.toInt(),
        mutedColor = 0xFF7A654A.toInt(),
        isDark = false,
        safeLeft = 0.24f, safeTop = 0.20f, safeWidth = 0.52f, safeHeight = 0.60f,
        pillBg = 0xDCFFFDF7.toInt(),
        pillText = 0xFF473726.toInt(),
    ),
    QuoteTemplate(
        id = "torn_blush",
        name = "Torn Blush",
        drawableRes = R.drawable.tpl_torn_blush,
        outerColor = 0xFFD6C4BC.toInt(),
        textColor = 0xFF2B211E.toInt(),
        mutedColor = 0xFF6B564E.toInt(),
        isDark = false,
        safeLeft = 0.16f, safeTop = 0.15f, safeWidth = 0.68f, safeHeight = 0.68f,
        rotationDeg = 0f,
        pillBg = 0xDCFFFFFF.toInt(),
        pillText = 0xFF3A2C27.toInt(),
    ),
    QuoteTemplate(
        id = "scrapbook_floral",
        name = "Scrapbook",
        drawableRes = R.drawable.tpl_scrapbook_floral,
        outerColor = 0xFFCBBFA9.toInt(),
        textColor = 0xFF2F261D.toInt(),
        mutedColor = 0xFF705F4C.toInt(),
        isDark = false,
        safeLeft = 0.22f, safeTop = 0.23f, safeWidth = 0.55f, safeHeight = 0.55f,
        pillBg = 0xDCFCF8F0.toInt(),
        pillText = 0xFF3E3226.toInt(),
    ),
    QuoteTemplate(
        id = "vintage_scroll",
        name = "Parchment",
        drawableRes = R.drawable.tpl_vintage_scroll,
        outerColor = 0xFF5B4028.toInt(),
        textColor = 0xFF2D1C0E.toInt(),
        mutedColor = 0xFF4E331B.toInt(),
        isDark = false,
        safeLeft = 0.19f, safeTop = 0.23f, safeWidth = 0.64f, safeHeight = 0.53f,
        pillBg = 0xCCF4E4C6.toInt(),
        pillText = 0xFF382210.toInt(),
        topPaddingRatio = 0.145f,
        bottomPaddingRatio = 0.135f,
    ),
)

fun templateById(id: String): QuoteTemplate = kTemplates.firstOrNull { it.id == id } ?: kTemplates.first()

data class DailySlot(val time: String, val label: String, val category: String)

val kDailySlots = listOf(
    DailySlot("08:30 AM", "Morning", "motivation"),
    DailySlot("01:00 PM", "Afternoon", "zindagi"),
    DailySlot("06:30 PM", "Evening", "nazm"),
    DailySlot("09:30 PM", "Night", "dil"),
)

val kViralHooksHindi = listOf(
    "थोड़ा रुककर इसे दोबारा पढ़ना ✍️",
    "सच्ची बात है — बुरा लगे तो माफ़ करना।",
    "जो समझ गए, बस वही खामोश रहेंगे।",
    "सेव कर लो, जब हिम्मत कम लगे तब पढ़ना 📌",
)

val kViralHooksEnglish = listOf(
    "Read this twice before scrolling 👇",
    "Unpopular truth nobody tells you:",
    "Save this for the days you feel tired 📌",
    "Reminder for your future self:",
)

data class QuoteItem(
    val id: String,
    val category: String,
    val suggestedTemplate: String,
    val text: String,
    val caption: String,
    val hashtags: String,
)

data class PostItem(
    val id: String,
    val quoteId: String,
    val category: String,
    val text: String,
    val caption: String,
    val hashtags: String,
    val author: String = "",
    val topLabel: String = "",
    val templateId: String = "torn_blush",
    val customBgPath: String = "",
    val formatId: String = "1:1",
    val fontId: String = "serif",
    val textColorInt: Int = 0, // 0 = auto from template
    val textSizeScale: Float = 1.0f,
    val lineSpacing: Float = 1.28f,
    val align: String = "center", // left, center, right
    val bgDim: Float = 0f, // -0.5..0.5
    val showQuoteMark: Boolean = true,
    val showWatermark: Boolean = true,
    val showSignature: Boolean = true,
    val showLogo: Boolean = true,
    val logoPos: LogoPosition = LogoPosition.TOP_RIGHT,
    val logoShape: LogoShape = LogoShape.CIRCLE,
    val logoSize: Float = 1.0f, // 0.65..1.55
    val showHeaderText: Boolean = false,
    val isPosted: Boolean = false,
    val slotTime: String = "",
    val slotLabel: String = "",
    val captionStyleIdx: Int = 0,
    val hashtagSeed: Int = 0,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("quoteId", quoteId); put("category", category)
        put("text", text); put("caption", caption); put("hashtags", hashtags)
        put("author", author); put("topLabel", topLabel); put("templateId", templateId)
        put("customBgPath", customBgPath); put("formatId", formatId); put("fontId", fontId)
        put("textColorInt", textColorInt); put("textSizeScale", textSizeScale.toDouble())
        put("lineSpacing", lineSpacing.toDouble()); put("align", align)
        put("bgDim", bgDim.toDouble()); put("showQuoteMark", showQuoteMark)
        put("showWatermark", showWatermark); put("showSignature", showSignature); put("showLogo", showLogo)
        put("logoPos", logoPos.name); put("logoShape", logoShape.name)
        put("logoSize", logoSize.toDouble()); put("showHeaderText", showHeaderText)
        put("isPosted", isPosted); put("slotTime", slotTime); put("slotLabel", slotLabel)
        put("captionStyleIdx", captionStyleIdx); put("hashtagSeed", hashtagSeed)
    }

    companion object {
        fun fromJson(j: JSONObject): PostItem = PostItem(
            id = j.optString("id"),
            quoteId = j.optString("quoteId"),
            category = j.optString("category", "zindagi"),
            text = j.optString("text"),
            caption = j.optString("caption"),
            hashtags = j.optString("hashtags"),
            author = j.optString("author"),
            topLabel = j.optString("topLabel"),
            templateId = j.optString("templateId", "torn_blush"),
            customBgPath = j.optString("customBgPath"),
            formatId = j.optString("formatId", "1:1"),
            fontId = j.optString("fontId", "serif"),
            textColorInt = j.optInt("textColorInt", 0),
            textSizeScale = j.optDouble("textSizeScale", 1.0).toFloat(),
            lineSpacing = j.optDouble("lineSpacing", 1.28).toFloat(),
            align = j.optString("align", "center"),
            bgDim = j.optDouble("bgDim", 0.0).toFloat(),
            showQuoteMark = j.optBoolean("showQuoteMark", true),
            showWatermark = j.optBoolean("showWatermark", true),
            showSignature = j.optBoolean("showSignature", true),
            showLogo = j.optBoolean("showLogo", true),
            logoPos = runCatching { LogoPosition.valueOf(j.optString("logoPos", "TOP_RIGHT")) }.getOrDefault(LogoPosition.TOP_RIGHT),
            logoShape = runCatching { LogoShape.valueOf(j.optString("logoShape", "CIRCLE")) }.getOrDefault(LogoShape.CIRCLE),
            logoSize = j.optDouble("logoSize", 1.0).toFloat(),
            showHeaderText = j.optBoolean("showHeaderText", false),
            isPosted = j.optBoolean("isPosted", false),
            slotTime = j.optString("slotTime"),
            slotLabel = j.optString("slotLabel"),
            captionStyleIdx = j.optInt("captionStyleIdx", 0),
            hashtagSeed = j.optInt("hashtagSeed", 0),
        )
    }
}

data class IgAccount(
    val id: String,
    val displayName: String,
    val handle: String,
    val bio: String,
    val avatarColor: Int = 0xFFDCA236.toInt(),
    val followers: Int = 44,
    val following: Int = 1,
    val basePosts: Int = 50,
    val lockDesign: Boolean = true,
    val lockedTemplateId: String = "torn_blush",
    val defaultLogoPos: LogoPosition = LogoPosition.TOP_RIGHT,
    val customLogoPath: String = "",
    val dailyCount: Int = 4,
    val lastAutoDate: String = "",
    val igUserId: String = "",
    val igToken: String = "",
    val apiConnected: Boolean = false,
    val niche: String = "shayari",
    val language: String = "hindi",
    val pageUrl: String = "",
    val statsSource: String = "",
    val statsSyncedAt: String = "",
) {
    val isPrimaryPrerna get() = handle.replace("@", "").lowercase(Locale.ROOT).contains("prernareels")

    fun toJson(includeToken: Boolean = true): JSONObject = JSONObject().apply {
        put("id", id); put("displayName", displayName); put("handle", handle)
        put("bio", bio); put("avatarColor", avatarColor); put("followers", followers)
        put("following", following); put("basePosts", basePosts)
        put("lockDesign", lockDesign); put("lockedTemplateId", lockedTemplateId)
        put("defaultLogoPos", defaultLogoPos.name); put("customLogoPath", customLogoPath)
        put("dailyCount", dailyCount); put("lastAutoDate", lastAutoDate)
        put("igUserId", igUserId)
        put("igToken", if (includeToken) igToken else "")
        put("apiConnected", apiConnected && includeToken)
        put("niche", niche); put("language", language); put("pageUrl", pageUrl)
        put("statsSource", statsSource); put("statsSyncedAt", statsSyncedAt)
    }

    companion object {
        fun fromJson(j: JSONObject): IgAccount = IgAccount(
            id = j.optString("id", "prernareels-main"),
            displayName = j.optString("displayName", "प्रेरणा रील्स"),
            handle = j.optString("handle", "@prernareels"),
            bio = j.optString("bio", "हर एहसास, हर सफ़र के लिए सच्चे हिंदी अल्फ़ाज़ ✍️\nदैनिक प्रेरणा • शायरी • जीवन की बातें"),
            avatarColor = j.optInt("avatarColor", 0xFFDCA236.toInt()),
            followers = j.optInt("followers", 44),
            following = j.optInt("following", 1),
            basePosts = j.optInt("basePosts", 50),
            lockDesign = j.optBoolean("lockDesign", true),
            lockedTemplateId = j.optString("lockedTemplateId", "torn_blush"),
            defaultLogoPos = runCatching { LogoPosition.valueOf(j.optString("defaultLogoPos", "TOP_RIGHT")) }.getOrDefault(LogoPosition.TOP_RIGHT),
            customLogoPath = j.optString("customLogoPath"),
            dailyCount = j.optInt("dailyCount", 4),
            lastAutoDate = j.optString("lastAutoDate"),
            igUserId = j.optString("igUserId"),
            igToken = j.optString("igToken"),
            apiConnected = j.optBoolean("apiConnected", false),
            niche = j.optString("niche", "shayari"),
            language = j.optString("language", "hindi"),
            pageUrl = j.optString("pageUrl", ""),
            statsSource = j.optString("statsSource", ""),
            statsSyncedAt = j.optString("statsSyncedAt", ""),
        )
    }
}

data class LockConfig(
    val enabled: Boolean = false,
    val biometric: Boolean = true,
    val pinHash: String = "",
    val timeoutSec: Int = 0,
)

class StudioRepository(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("prernareels_native_v5", Context.MODE_PRIVATE)
    var quotes: List<QuoteItem> = emptyList()
        private set
    private var catTags: Map<String, String> = emptyMap()

    init {
        loadBundledQuotes()
    }

    private fun loadBundledQuotes() {
        runCatching {
            val raw = ctx.assets.open("quotes.json").bufferedReader().use { it.readText() }
            parseQuotes(raw)
        }
    }

    private fun parseQuotes(raw: String): Int {
        val j = JSONObject(raw)
        val arr = j.optJSONArray("quotes") ?: JSONArray()
        val list = mutableListOf<QuoteItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                QuoteItem(
                    id = o.optString("id"),
                    category = o.optString("category", "zindagi"),
                    suggestedTemplate = o.optString("suggestedTemplate", "torn_blush"),
                    text = o.optString("text"),
                    caption = o.optString("caption"),
                    hashtags = o.optString("hashtags"),
                )
            )
        }
        val before = quotes.size
        if (list.isNotEmpty()) quotes = list
        val tagsObj = j.optJSONObject("categoryHashtags")
        if (tagsObj != null) {
            val m = mutableMapOf<String, String>()
            tagsObj.keys().forEach { k -> m[k] = tagsObj.optString(k) }
            catTags = m
        }
        return (quotes.size - before).coerceAtLeast(0)
    }

    fun syncRemoteQuotes(): Int = runCatching {
        val conn = (URL("$LIVE_BASE_URL/quotes.json?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000; readTimeout = 6000
        }
        if (conn.responseCode == 200) {
            val txt = conn.inputStream.bufferedReader().use { it.readText() }
            parseQuotes(txt)
        } else 0
    }.getOrDefault(0)

    fun checkUpdate(): Pair<String, String>? = runCatching {
        val conn = (URL("$LIVE_BASE_URL/version.json?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000; readTimeout = 6000
        }
        if (conn.responseCode == 200) {
            val j = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val latest = j.optString("version", APP_VERSION)
            val url = j.optString("apkUrl", "$LIVE_BASE_URL/PrernaReels-Studio-v6.0-AndroidStudio.apk")
            if (compareSemver(latest, APP_VERSION) > 0) Pair(latest, url) else null
        } else null
    }.getOrNull()

    private fun compareSemver(a: String, b: String): Int {
        val pa = a.split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0..2) {
            val d = pa.getOrElse(i) { 0 } - pb.getOrElse(i) { 0 }
            if (d != 0) return d
        }
        return 0
    }

    fun savePickedImage(uri: Uri, folder: String): String? = runCatching {
        val dir = File(ctx.filesDir, folder).apply { mkdirs() }
        val out = File(dir, "img_${System.currentTimeMillis()}.jpg")
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(out).use { output -> input.copyTo(output) }
        }
        out.absolutePath
    }.getOrNull()

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString("device_id_v1", null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "and-${java.util.UUID.randomUUID()}"
        prefs.edit().putString("device_id_v1", generated).apply()
        return generated
    }

    fun loadAccounts(isAdminMode: Boolean = false): List<IgAccount> {
        val raw = prefs.getString("accounts", null)
        val all = if (!raw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { IgAccount.fromJson(arr.getJSONObject(it)) }
            }.getOrDefault(emptyList())
        } else emptyList()

        if (isAdminMode) {
            val hasPrerna = all.any { it.isPrimaryPrerna || it.id == "prernareels-main" }
            if (hasPrerna) return all
            val prerna = IgAccount(
                id = "prernareels-main",
                displayName = "प्रेरणा रील्स",
                handle = "@prernareels",
                bio = "हर एहसास, हर सफ़र के लिए सच्चे हिंदी अल्फ़ाज़ ✍️\nदैनिक प्रेरणा • शायरी • जीवन की बातें",
                pageUrl = "https://instagram.com/prernareels",
            )
            val merged = listOf(prerna) + all
            saveAccounts(merged, isAdminMode = true)
            return merged
        }

        val customerOnly = all.filterNot { it.isPrimaryPrerna || it.id == "prernareels-main" }
        if (customerOnly.isNotEmpty()) return customerOnly

        val freshCustomer = IgAccount(
            id = "customer-main",
            displayName = "My Studio",
            handle = "@mystudio",
            bio = "Daily quotes, thoughts & stories ✨\nCreate • Save • Share",
            followers = 0,
            following = 0,
            basePosts = 0,
            language = "english",
        )
        saveAccounts(listOf(freshCustomer), isAdminMode = false)
        return listOf(freshCustomer)
    }

    fun saveAccounts(list: List<IgAccount>, isAdminMode: Boolean = false) {
        val finalList = if (isAdminMode) {
            list
        } else {
            val raw = prefs.getString("accounts", null)
            val existingAll = if (!raw.isNullOrBlank()) {
                runCatching {
                    val arr = JSONArray(raw)
                    (0 until arr.length()).map { IgAccount.fromJson(arr.getJSONObject(it)) }
                }.getOrDefault(emptyList())
            } else emptyList()
            val hiddenAdmin = existingAll.filter { it.isPrimaryPrerna || it.id == "prernareels-main" }
            hiddenAdmin + list
        }
        val arr = JSONArray()
        finalList.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("accounts", arr.toString()).apply()
    }

    fun loadActiveAccountId(accounts: List<IgAccount>): String {
        val id = prefs.getString("active_id", null)
        return if (id != null && accounts.any { it.id == id }) id else accounts.first().id
    }

    fun saveActiveAccountId(id: String) = prefs.edit().putString("active_id", id).apply()

    fun loadPosts(accountId: String, slice: String): List<PostItem> {
        val raw = prefs.getString("posts_${accountId}_$slice", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { PostItem.fromJson(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    fun savePosts(accountId: String, slice: String, list: List<PostItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("posts_${accountId}_$slice", arr.toString()).apply()
    }

    fun loadUsedIds(accountId: String): MutableSet<String> {
        return prefs.getStringSet("used_$accountId", emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    fun saveUsedIds(accountId: String, ids: Set<String>) {
        prefs.edit().putStringSet("used_$accountId", ids).apply()
    }

    fun loadStreak(accountId: String): Int = prefs.getInt("streak_$accountId", 0)

    fun recordPosted(accountId: String): Int {
        val today = todayIST()
        val last = prefs.getString("last_post_$accountId", "") ?: ""
        var count = loadStreak(accountId)
        if (last == today) return count.coerceAtLeast(1)
        count += 1
        prefs.edit().putInt("streak_$accountId", count).putString("last_post_$accountId", today).apply()
        return count
    }

    fun loadLock(): LockConfig = LockConfig(
        enabled = prefs.getBoolean("lock_enabled", false),
        biometric = prefs.getBoolean("lock_bio", true),
        pinHash = prefs.getString("lock_pin_hash", "") ?: "",
        timeoutSec = prefs.getInt("lock_timeout", 0),
    )

    fun isOnboardingDone(): Boolean = prefs.getBoolean("onboarding_done_v51", false)

    fun setOnboardingDone(done: Boolean) = prefs.edit().putBoolean("onboarding_done_v51", done).apply()

    fun isRemindersEnabled(): Boolean = prefs.getBoolean("reminders_enabled", false)

    fun setRemindersEnabled(enabled: Boolean) = prefs.edit().putBoolean("reminders_enabled", enabled).apply()

    fun exportBackupJson(): String {
        val accs = loadAccounts()
        val root = JSONObject()
        root.put("app", "PrernaReels Studio")
        root.put("version", APP_VERSION)
        root.put("exportedAt", todayIST())
        root.put("remindersEnabled", isRemindersEnabled())
        val accArr = JSONArray()
        val postsMap = JSONObject()
        accs.forEach { a ->
            // Exclude raw Meta access tokens from exported backups for safety!
            accArr.put(a.toJson(includeToken = false))
            val obj = JSONObject()
            val bArr = JSONArray(); loadPosts(a.id, "batch").forEach { bArr.put(it.toJson()) }
            val lArr = JSONArray(); loadPosts(a.id, "library").forEach { lArr.put(it.toJson()) }
            obj.put("batch", bArr)
            obj.put("library", lArr)
            obj.put("streak", loadStreak(a.id))
            postsMap.put(a.id, obj)
        }
        root.put("accounts", accArr)
        root.put("data", postsMap)
        return root.toString(2)
    }

    fun importBackupJson(raw: String): Int {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("accounts") ?: return 0
        if (arr.length() == 0) return 0
        val imported = (0 until arr.length()).map { IgAccount.fromJson(arr.getJSONObject(it)) }
        saveAccounts(imported)
        saveActiveAccountId(imported.first().id)
        if (root.has("remindersEnabled")) setRemindersEnabled(root.optBoolean("remindersEnabled", false))
        val dataObj = root.optJSONObject("data")
        imported.forEach { a ->
            val pObj = dataObj?.optJSONObject(a.id) ?: return@forEach
            val bArr = pObj.optJSONArray("batch")
            if (bArr != null) {
                val list = (0 until bArr.length()).map { PostItem.fromJson(bArr.getJSONObject(it)) }
                savePosts(a.id, "batch", list)
            }
            val lArr = pObj.optJSONArray("library")
            if (lArr != null) {
                val list = (0 until lArr.length()).map { PostItem.fromJson(lArr.getJSONObject(it)) }
                savePosts(a.id, "library", list)
            }
            if (pObj.has("streak")) {
                prefs.edit().putInt("streak_${a.id}", pObj.optInt("streak", 0)).apply()
            }
        }
        setOnboardingDone(true)
        return imported.size
    }

    fun saveLock(c: LockConfig) {
        prefs.edit()
            .putBoolean("lock_enabled", c.enabled)
            .putBoolean("lock_bio", c.biometric)
            .putString("lock_pin_hash", c.pinHash)
            .putInt("lock_timeout", c.timeoutSec)
            .apply()
    }

    fun buildDailyBatch(acc: IgAccount, count: Int = acc.dailyCount, filterCat: String = "all"): List<PostItem> {
        val used = loadUsedIds(acc.id)
        val inBatch = mutableSetOf<String>()
        val result = mutableListOf<PostItem>()
        val dynamicPool = NicheEngine.quotePoolFor(acc, quotes)
        val isEnglish = acc.language.equals("english", ignoreCase = true) ||
            acc.niche in setOf("fitness", "business", "motivation_en", "quotes_en")

        for (i in 0 until count) {
            val slot = if (count == 4 && i < kDailySlots.size) kDailySlots[i] else null
            val pool = when {
                isEnglish -> dynamicPool
                filterCat != "all" -> dynamicPool.filter { it.category == filterCat }.ifEmpty { dynamicPool }
                slot != null -> dynamicPool.filter { it.category == slot.category }.ifEmpty { dynamicPool }
                else -> dynamicPool
            }
            var candidates = pool.filter { it.id !in used && it.id !in inBatch }
            if (candidates.isEmpty()) candidates = pool.filter { it.id !in inBatch }
            if (candidates.isEmpty()) candidates = dynamicPool.filter { it.id !in inBatch }
            val q = candidates.randomOrNull(Random) ?: dynamicPool[i % dynamicPool.size]
            used.add(q.id)
            inBatch.add(q.id)
            val generatedCap = if (isEnglish) {
                NicheEngine.generateCaption(acc, q.text, i).ifBlank { q.caption }
            } else {
                q.caption.ifBlank { generateCaption(q.text, q.category, i, acc.handle) }
            }
            val generatedTags = if (isEnglish) {
                NicheEngine.generateHashtags(acc, i)
            } else {
                rotateTags(q.category, acc.handle, i)
            }
            result.add(
                PostItem(
                    id = "${q.id}-${System.nanoTime()}-$i",
                    quoteId = q.id,
                    category = q.category,
                    text = q.text,
                    caption = generatedCap,
                    hashtags = generatedTags,
                    topLabel = acc.displayName,
                    templateId = if (acc.lockDesign) acc.lockedTemplateId else q.suggestedTemplate,
                    logoPos = acc.defaultLogoPos,
                    slotTime = slot?.time ?: "",
                    slotLabel = slot?.label ?: "",
                    hashtagSeed = i,
                )
            )
        }
        saveUsedIds(acc.id, used)
        return result
    }

    fun pickReplacement(currentId: String, category: String): QuoteItem? {
        val same = quotes.filter { it.id != currentId && it.category == category }
        if (same.isNotEmpty()) return same.random()
        return quotes.filter { it.id != currentId }.randomOrNull() ?: quotes.firstOrNull()
    }

    fun pickReplacementFor(acc: IgAccount, currentId: String): QuoteItem? {
        return NicheEngine.pickReplacement(acc, currentId, quotes) ?: pickReplacement(currentId, acc.niche)
    }

    fun generateCaptionFor(acc: IgAccount, text: String, category: String, styleIdx: Int): String {
        val eng = NicheEngine.generateCaption(acc, text, styleIdx)
        return eng.ifBlank { generateCaption(text, category, styleIdx, acc.handle) }
    }

    fun rotateTagsFor(acc: IgAccount, category: String, seed: Int): String {
        val isEnglish = acc.language.equals("english", ignoreCase = true) ||
            acc.niche in setOf("fitness", "business", "motivation_en", "quotes_en")
        return if (isEnglish) NicheEngine.generateHashtags(acc, seed) else rotateTags(category, acc.handle, seed)
    }

    fun generateCaption(text: String, category: String, styleIdx: Int, handle: String): String {
        val first = text.lineSequence().firstOrNull()?.trim().orEmpty()
        val brand = handle.ifBlank { "@prernareels" }
        val pool = when (category) {
            "motivation" -> listOf(
                "$first…\n\nबस आज पूरी ईमानदारी से आगे बढ़ो। आपका कल बदल रहा है।\n\nतैयार हैं? कमेंट में \"YES\" लिखें।",
                "थोड़ा रुकिए और इसे दोबारा पढ़िए ✍️\n\nजब हिम्मत कम लगे तो इसे पढ़ें — अभी सेव करें।\nफ़ॉलो करें $brand",
                "Chupchap mehnat karo, ek din waqt sabko jawab dega. Apne dost ko share karo!",
                "$first…\n\nऊर्जा मिली हो तो कमेंट में \"🔥\" छोड़ें।",
            )
            "dil" -> listOf(
                "$first…\n\nकुछ बातें दिल के एक कोने में रह जाती हैं।\n\nआपके साथ भी ऐसा हुआ है? कमेंट करें।",
                "जो बात दिल से निकलती है, वो सीधे दिल तक पहुँचती है 🤍\n\nसेव करें और जुड़ें $brand से।",
                "Sach kaha na? Jo samajhte hain wo bina kahe khamoshi padh lete hain. Share karo!",
                "महसूस हुआ हो तो कमेंट में \"❤️\" लिखें।",
            )
            else -> listOf(
                "$first…\n\nवक़्त के साथ समझ आता है कि ज़िंदगी तजुर्बों से सिखाती है।\n\nआपका सबसे बड़ा सबक़ क्या रहा?",
                "एक सीधा सच — अभी सेव कर लें 📌\n\nरोज़ सच्ची बातों के लिए जुड़ें $brand से।",
                "Jitni kam expectations, utna zyada sukoon. Story par share zaroor karo!",
                "$first…\n\nबात सच लगी हो तो कमेंट में \"💯\" लिखें।",
            )
        }
        return pool[Math.abs(styleIdx) % pool.size]
    }

    private val extraTags = listOf(
        "#hindithoughts", "#instashayari", "#hindiwriters", "#suvichar",
        "#dailyquotes", "#truelines", "#deepthoughts", "#explorepage",
        "#reelsindia", "#shayarioftheday", "#hearttouching", "#zindagikibaatein"
    )

    fun rotateTags(category: String, handle: String, seed: Int): String {
        val brand = "#${handle.replace(Regex("[^a-zA-Z0-9_]"), "").lowercase(Locale.ROOT).ifBlank { "prernareels" }}"
        val cat = (catTags[category] ?: "#zindagi #hindiquotes #shayari #poetry #feelings #motivation")
            .split(Regex("\\s+")).filter { it.startsWith("#") && it != brand && it != "#prernareels" }
        val result = linkedSetOf(brand, "#shayari", "#hindiquotes")
        if (cat.isNotEmpty()) {
            for (i in cat.indices) {
                result.add(cat[(i + seed) % cat.size])
                if (result.size >= 8) break
            }
        }
        for (i in extraTags.indices) {
            result.add(extraTags[(i + seed * 3) % extraTags.size])
            if (result.size >= 11) break
        }
        return result.joinToString(" ")
    }

    fun optimizeTags(raw: String, category: String, handle: String): String {
        val fixed = raw.replace(Regex("#sayari\\b", RegexOption.IGNORE_CASE), "#shayari")
            .replace(Regex("#shayeri\\b", RegexOption.IGNORE_CASE), "#shayari")
        val existing = fixed.split(Regex("\\s+")).map { it.trim().lowercase(Locale.ROOT) }.filter { it.startsWith("#") }
        val pool = rotateTags(category, handle, 0).split(" ")
        return (existing + pool).distinct().take(12).joinToString(" ")
    }

    companion object {
        fun hashPin(pin: String): String {
            val md = MessageDigest.getInstance("SHA-256")
            return md.digest("prernareels::${pin.trim()}::android_v5".toByteArray())
                .joinToString("") { "%02x".format(it) }
        }

        fun todayIST(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            return sdf.format(Date())
        }

        fun parseInstagramHandle(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            var s = trimmed
                .substringBefore("?")
                .substringBefore("#")
                .trimEnd('/')
            if (s.contains("instagram.com/", ignoreCase = true)) {
                s = s.substringAfter("instagram.com/").substringBefore("/")
            } else if (s.contains("instagr.am/", ignoreCase = true)) {
                s = s.substringAfter("instagr.am/").substringBefore("/")
            }
            s = s.replace("@", "").replace(Regex("[^a-zA-Z0-9._]"), "")
            if (s.isBlank()) return ""
            return "@${s.lowercase(Locale.ROOT)}"
        }
    }
}
