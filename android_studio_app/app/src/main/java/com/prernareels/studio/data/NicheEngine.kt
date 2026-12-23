package com.prernareels.studio.data

import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.random.Random

data class NicheSpec(
    val id: String,
    val label: String,
    val subtitle: String,
    val language: String, // "hindi" | "english"
    val defaultBio: String,
    val defaultTemplateId: String,
    val accentColor: Int,
    val hashtags: List<String>,
)

data class DetectedPage(
    val handle: String,
    val pageUrl: String,
    val displayName: String,
    val niche: NicheSpec,
)

data class PublicProfileHint(
    val displayName: String?,
    val bio: String?,
)

object NicheEngine {

    val allNiches: List<NicheSpec> = listOf(
        NicheSpec(
            id = "fitness",
            label = "Fitness & Wellness",
            subtitle = "Gym · Strength · Glow",
            language = "english",
            defaultBio = "Strong mind. Strong body. Daily workouts, discipline & confidence.\nTrain hard · Fuel well · Stay consistent.",
            defaultTemplateId = "royal_purple",
            accentColor = 0xFF7C3AED.toInt(),
            hashtags = listOf(
                "#fitnessmotivation", "#strongwomen", "#womenwholift", "#fitlife",
                "#workoutmotivation", "#healthyhabits", "#gymmindset", "#wellnessjourney",
                "#discipline", "#selfgrowth", "#empowerment", "#dailyfitness",
                "#fitgirls", "#mindsetmatters", "#healthylifestyle", "#fitnessgoals"
            ),
        ),
        NicheSpec(
            id = "business",
            label = "Business & Hustle",
            subtitle = "Growth · Brands · Focus",
            language = "english",
            defaultBio = "Daily lessons on building brands, systems & smart income.\nExecution over excuses · Think bigger.",
            defaultTemplateId = "moody_twilight",
            accentColor = 0xFFF5B700.toInt(),
            hashtags = listOf(
                "#entrepreneurship", "#businessmindset", "#digitalmarketing", "#growthmindset",
                "#startupgrind", "#brandbuilding", "#successhabits", "#focus",
                "#financialfreedom", "#productivity", "#leadership", "#hustle"
            ),
        ),
        NicheSpec(
            id = "motivation_en",
            label = "Mindset & Growth",
            subtitle = "Daily English Quotes",
            language = "english",
            defaultBio = "Daily reminders to stay disciplined, calm & unstoppable.\nSave your favorites · Share with a friend.",
            defaultTemplateId = "moody_twilight",
            accentColor = 0xFF6D28D9.toInt(),
            hashtags = listOf(
                "#dailyquotes", "#mindset", "#selfimprovement", "#motivationdaily",
                "#discipline", "#successquotes", "#innerpeace", "#positivevibes",
                "#personaldevelopment", "#consistency", "#lifequotes", "#growth"
            ),
        ),
        NicheSpec(
            id = "quotes_en",
            label = "Lifestyle & Quotes",
            subtitle = "Aesthetic English Lines",
            language = "english",
            defaultBio = "Honest words for modern life, self-worth & calm mornings.\nSave · Share · Grow together.",
            defaultTemplateId = "minimal_ivory",
            accentColor = 0xFF9C7A3C.toInt(),
            hashtags = listOf(
                "#aestheticquotes", "#selflove", "#reminders", "#calm",
                "#healing", "#deepquotes", "#dailyinspiration", "#worth",
                "#mindfulness", "#quotesoftheday", "#softlife", "#clarity"
            ),
        ),
        NicheSpec(
            id = "shayari",
            label = "Hindi Shayari",
            subtitle = "दिल · ज़िंदगी · अल्फ़ाज़",
            language = "hindi",
            defaultBio = "हर एहसास, हर सफ़र के लिए सच्चे हिंदी अल्फ़ाज़ ✍️\nदैनिक प्रेरणा • शायरी • जीवन की बातें",
            defaultTemplateId = "rose_petal",
            accentColor = 0xFFA6412F.toInt(),
            hashtags = listOf(
                "#shayari", "#hindiquotes", "#hindishayari", "#poetry",
                "#alfaaz", "#zindagi", "#feelings", "#reelsindia",
                "#hindithoughts", "#suvichar", "#hearttouching", "#explorepage"
            ),
        ),
        NicheSpec(
            id = "motivation",
            label = "Hindi Motivation",
            subtitle = "मेहनत · हौसला · जीत",
            language = "hindi",
            defaultBio = "रोज़ नई सोच, नई ऊर्जा और सच्ची प्रेरणा 🚀\nसफ़र जारी है • मेहनत खामोशी से करो",
            defaultTemplateId = "royal_purple",
            accentColor = 0xFFDCA236.toInt(),
            hashtags = listOf(
                "#hindimotivation", "#motivation", "#safalta", "#mehnat",
                "#hindiquotes", "#suvichar", "#zindagi", "#reelsindia",
                "#positivevibes", "#focus", "#growth", "#inspiration"
            ),
        ),
        NicheSpec(
            id = "dil",
            label = "Love & Dil",
            subtitle = "एहसास · इश्क़ · ख़ामोशी",
            language = "hindi",
            defaultBio = "जो बात दिल से निकलती है, वो सीधे दिल तक पहुँचती है 🤍\nएहसास • ख़ामोशी • शायरी",
            defaultTemplateId = "rose_petal",
            accentColor = 0xFFC25C68.toInt(),
            hashtags = listOf(
                "#dil", "#lovequotes", "#shayari", "#feelings",
                "#hindiquotes", "#ehsaas", "#poetry", "#ishq",
                "#hearttouching", "#instashayari", "#mohabbat", "#deepthoughts"
            ),
        ),
        NicheSpec(
            id = "zindagi",
            label = "Life Lessons",
            subtitle = "वक़्त · तजुर्बा · सच",
            language = "hindi",
            defaultBio = "वक़्त और तजुर्बे के सच्चे सबक़ 📌\nसाफ बातें • जीवन की सीख • हिंदी विचार",
            defaultTemplateId = "kraft_note",
            accentColor = 0xFF8B5A3C.toInt(),
            hashtags = listOf(
                "#zindagi", "#lifequotes", "#hindiquotes", "#suvichar",
                "#sach", "#tajurba", "#hindithoughts", "#deepthoughts",
                "#truelines", "#wisdom", "#reelsindia", "#explorepage"
            ),
        ),
    )

    fun nicheById(id: String): NicheSpec = allNiches.firstOrNull { it.id == id } ?: allNiches.first { it.id == "shayari" }

    private val dictionaryWords = listOf(
        "empower", "women", "woman", "girls", "girl", "fitness", "health", "wellness",
        "workout", "strong", "muscle", "cardio", "pilates", "studio", "agency", "digital",
        "media", "brand", "brands", "growth", "wealth", "money", "crypto", "finance",
        "business", "startup", "founder", "hustle", "mindset", "success", "daily",
        "quotes", "quote", "reels", "prerna", "hindi", "shayari", "poetry", "words",
        "alpha", "coach", "mentor", "travel", "foodie", "recipe", "beauty", "glow",
        "style", "fashion", "store", "market", "pixel", "design", "music", "vibes",
        "life", "love", "soul", "calm", "mind", "body", "club", "hub", "her", "him",
        "gym", "fit", "pro", "ai", "tech", "art", "ink", "dil", "lab", "hq"
    ).sortedByDescending { it.length }

    fun prettifyHandle(handle: String): String {
        val raw = handle.removePrefix("@").trim()
        if (raw.lowercase(Locale.ROOT) == "prernareels") return "प्रेरणा रील्स"
        if (raw.contains("_") || raw.contains(".")) {
            return raw.split(Regex("[_.]+"))
                .filter { it.isNotBlank() }
                .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
        }
        // Greedy dictionary word split for concatenated IG handles (e.g. empowerherfitnesshub -> Empower Her Fitness Hub)
        val lower = raw.lowercase(Locale.ROOT)
        val parts = mutableListOf<String>()
        var idx = 0
        val unknown = StringBuilder()
        while (idx < lower.length) {
            val match = dictionaryWords.firstOrNull { lower.startsWith(it, idx) }
            if (match != null) {
                if (unknown.isNotEmpty()) {
                    parts.add(unknown.toString())
                    unknown.clear()
                }
                parts.add(match)
                idx += match.length
            } else {
                unknown.append(lower[idx])
                idx++
            }
        }
        if (unknown.isNotEmpty()) parts.add(unknown.toString())
        return if (parts.size >= 2) {
            parts.joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
        } else {
            raw.replaceFirstChar { it.uppercaseChar() }
        }
    }

    fun detectFromHandle(rawInput: String): DetectedPage {
        val handle = StudioRepository.parseInstagramHandle(rawInput)
        val clean = handle.removePrefix("@").lowercase(Locale.ROOT)
        val pageUrl = if (clean.isNotBlank()) "https://www.instagram.com/$clean/" else ""

        val nicheId = when {
            clean.isBlank() || clean.contains("prerna") || clean.contains("shayari") || clean.contains("alfaaz") ||
                clean.contains("gazal") || clean.contains("kavita") || clean.contains("hindi") -> "shayari"
            clean.contains("fit") || clean.contains("gym") || clean.contains("workout") || clean.contains("yoga") ||
                clean.contains("health") || clean.contains("wellness") || clean.contains("pilates") || clean.contains("strong") ||
                clean.contains("muscle") || clean.contains("diet") || clean.contains("empower") -> "fitness"
            clean.contains("biz") || clean.contains("business") || clean.contains("startup") || clean.contains("market") ||
                clean.contains("agency") || clean.contains("finance") || clean.contains("money") || clean.contains("wealth") ||
                clean.contains("brand") || clean.contains("pixel") || clean.contains("tech") -> "business"
            clean.contains("dil") || clean.contains("ishq") || clean.contains("pyaar") || clean.contains("mohabbat") ||
                clean.contains("ehsaas") || clean.contains("heart") -> "dil"
            clean.contains("zindagi") || clean.contains("suvichar") || clean.contains("vichar") || clean.contains("truth") -> "zindagi"
            clean.contains("mindset") || clean.contains("success") || clean.contains("hustle") || clean.contains("grow") ||
                clean.contains("motivat") || clean.contains("goal") -> "motivation_en"
            clean.contains("quote") || clean.contains("daily") || clean.contains("glow") || clean.contains("calm") ||
                clean.contains("soul") || clean.contains("style") || clean.contains("vibe") -> "quotes_en"
            else -> "quotes_en" // Global dynamic default: crisp English quotes instead of hardcoding Hindi shayari!
        }
        val spec = nicheById(nicheId)
        val niceName = if (clean.isNotBlank()) prettifyHandle(handle) else ""
        return DetectedPage(
            handle = handle,
            pageUrl = pageUrl,
            displayName = niceName,
            niche = spec,
        )
    }

    private val fitnessQuotes = listOf(
        QuoteItem("fit-1", "fitness", "royal_purple", "She didn't wait for motivation.\nShe built a routine and kept showing up.", "Consistency beats intensity every single time.\n\nSave this reminder for your next workout day.", ""),
        QuoteItem("fit-2", "fitness", "moody_twilight", "Strong isn't just how much you lift.\nIt's refusing to quit on the days you feel tired.", "Real strength is built quietly — one rep, one morning at a time.", ""),
        QuoteItem("fit-3", "fitness", "royal_purple", "One hour of training won't change your life.\nRepeating it for 100 days will.", "Stop chasing overnight results. Fall in love with the daily habit.", ""),
        QuoteItem("fit-4", "fitness", "minimal_ivory", "Fuel your body like someone you love.\nMove your body like you're proud of it.", "Fitness is never punishment — it's self-respect in motion.", ""),
        QuoteItem("fit-5", "fitness", "rose_petal", "Confidence is earned in the moments\nyou chose discipline over comfort.", "Keep promises to yourself today. Watch how your energy shifts.", ""),
        QuoteItem("fit-6", "fitness", "moody_twilight", "Rest if you must.\nStretch, hydrate, breathe — then rise stronger.", "Recovery is part of the blueprint. Burnout isn't strength.", ""),
        QuoteItem("fit-7", "fitness", "royal_purple", "You are one workout away\nfrom a completely different mood.", "Move for 20 minutes today. Your future self will thank you.", ""),
        QuoteItem("fit-8", "fitness", "kraft_note", "Small daily wins:\nWater. Steps. Protein. Sleep. Repeat.", "Basics done consistently beat complicated plans every time.", ""),
        QuoteItem("fit-9", "fitness", "moody_twilight", "Stop comparing chapter 1 of your journey\nto someone else's year 5.", "Run your own race. Celebrate every inch of progress.", ""),
        QuoteItem("fit-10", "fitness", "royal_purple", "A strong woman builds her body,\nprotects her peace, and sets her own pace.", "Tag a woman who inspires you to keep growing.", ""),
        QuoteItem("fit-11", "fitness", "minimal_ivory", "Sore today.\nStronger, calmer, and unstoppable tomorrow.", "Trust the process even when the mirror moves slowly.", ""),
        QuoteItem("fit-12", "fitness", "rose_petal", "Your energy introduces you\nbefore you even say a word.", "Take care of the vessel that carries all your dreams.", ""),
    )

    private val businessQuotes = listOf(
        QuoteItem("biz-1", "business", "moody_twilight", "Build systems that work on quiet days,\nnot just hype that lasts a weekend.", "Long-term brands win with consistency, clarity & trust.", ""),
        QuoteItem("biz-2", "business", "royal_purple", "Clarity beats hustle.\nOne focused hour moves more than ten busy ones.", "Audit your priorities before starting tomorrow.", ""),
        QuoteItem("biz-3", "business", "moody_twilight", "Done and shipped today\nbeats perfected and stuck in drafts forever.", "Momentum rewards action takers.", ""),
        QuoteItem("biz-4", "business", "minimal_ivory", "Don't sell features.\nSolve the exact pain your audience feels daily.", "Great marketing starts with genuinely listening.", ""),
        QuoteItem("biz-5", "business", "kraft_note", "Your brand is what people remember\nwhen your post leaves their screen.", "Show up with value every single day.", ""),
        QuoteItem("biz-6", "business", "moody_twilight", "Learn in public.\nDocument the process.\nLet consistency become your edge.", "Audiences connect with real growth stories.", ""),
        QuoteItem("biz-7", "business", "royal_purple", "Small daily improvements compound\nfaster than lucky breaks ever will.", "1% better content, systems & outreach every day.", ""),
        QuoteItem("biz-8", "business", "moody_twilight", "Attention is rented.\nTrust is owned.", "Protect your reputation more than your follower count.", ""),
    )

    private val motivationEnQuotes = listOf(
        QuoteItem("men-1", "motivation_en", "moody_twilight", "You don't need a new year.\nYou need a decided Monday morning.", "Start with one promise to yourself today.", ""),
        QuoteItem("men-2", "motivation_en", "royal_purple", "Discipline is choosing what you want most\nover what you want right now.", "Every tough choice today buys peace tomorrow.", ""),
        QuoteItem("men-3", "motivation_en", "minimal_ivory", "Stay patient and trust your work.\nRoots grow silently before fruit appears.", "Keep planting seeds even when nobody claps.", ""),
        QuoteItem("men-4", "motivation_en", "moody_twilight", "Outgrow your excuses before\nthey outgrow your dreams.", "Action cures overthinking faster than anything else.", ""),
        QuoteItem("men-5", "motivation_en", "kraft_note", "Protect your morning hour.\nIt decides the tone of your entire day.", "No doomscrolling first thing — create before you consume.", ""),
        QuoteItem("men-6", "motivation_en", "royal_purple", "Nobody is coming to fix it for you.\nThat's the scariest truth — and your greatest power.", "Take full ownership and watch everything shift.", ""),
        QuoteItem("men-7", "motivation_en", "rose_petal", "Be proud of how quietly you handled\nthe things you never talked about.", "Silent resilience is still resilience.", ""),
        QuoteItem("men-8", "motivation_en", "moody_twilight", "Work so consistently that doubt\nloses the right to speak.", "Show up again tomorrow.", ""),
    )

    private val lifestyleEnQuotes = listOf(
        QuoteItem("qen-1", "quotes_en", "minimal_ivory", "Peace begins the moment you stop\nexplaining yourself to people committed to misunderstanding.", "Save this if you needed the reminder today.", ""),
        QuoteItem("qen-2", "quotes_en", "rose_petal", "Soft heart.\nClear boundaries.\nUnapologetic standards.", "You can be kind and still protect your energy.", ""),
        QuoteItem("qen-3", "quotes_en", "kraft_note", "Note to self:\nYou have survived 100% of your hardest days.", "Breathe. You're doing better than you think.", ""),
        QuoteItem("qen-4", "quotes_en", "royal_purple", "Keep your circle small,\nyour habits strong, and your plans private.", "Let results make the announcement.", ""),
        QuoteItem("qen-5", "quotes_en", "torn_blush", "Sometimes growth looks like\nchoosing rest over proving a point.", "Not every message deserves your energy.", ""),
        QuoteItem("qen-6", "quotes_en", "minimal_ivory", "romanticize the small things:\nwarm coffee, clean sheets, calm mornings.", "Joy lives in the quiet corners of ordinary days.", ""),
        QuoteItem("qen-7", "quotes_en", "rose_petal", "The right people won't make you shrink\nto keep them comfortable.", "Grow at full volume.", ""),
        QuoteItem("qen-8", "quotes_en", "kraft_note", "Unfollow noise.\nFollow clarity.\nBuild a life that feels good inside.", "Your feed shapes your focus.", ""),
    )

    fun quotePoolFor(account: IgAccount, bundledHindi: List<QuoteItem>): List<QuoteItem> {
        val isEnglish = account.language.equals("english", ignoreCase = true) ||
            account.niche in setOf("fitness", "business", "motivation_en", "quotes_en")
        return when {
            account.niche == "fitness" -> fitnessQuotes
            account.niche == "business" -> businessQuotes
            account.niche == "motivation_en" -> motivationEnQuotes
            account.niche == "quotes_en" -> lifestyleEnQuotes
            isEnglish -> fitnessQuotes + motivationEnQuotes + lifestyleEnQuotes
            account.niche == "motivation" -> bundledHindi.filter { it.category == "motivation" }.ifEmpty { bundledHindi }
            account.niche == "dil" -> bundledHindi.filter { it.category == "dil" }.ifEmpty { bundledHindi }
            account.niche == "zindagi" -> bundledHindi.filter { it.category == "zindagi" }.ifEmpty { bundledHindi }
            else -> bundledHindi
        }
    }

    fun pickReplacement(account: IgAccount, currentId: String, bundledHindi: List<QuoteItem>): QuoteItem? {
        val pool = quotePoolFor(account, bundledHindi)
        val fresh = pool.filter { it.id != currentId }
        return if (fresh.isNotEmpty()) fresh.random(Random) else pool.randomOrNull(Random)
    }

    fun generateCaption(account: IgAccount, text: String, styleIdx: Int): String {
        val first = text.lineSequence().firstOrNull()?.trim().orEmpty()
        val brand = account.handle.ifBlank { "@yourpage" }
        val isEnglish = account.language.equals("english", ignoreCase = true) ||
            account.niche in setOf("fitness", "business", "motivation_en", "quotes_en")
        if (isEnglish) {
            val pool = when (account.niche) {
                "fitness" -> listOf(
                    "$first\n\nShowing up today matters more than being perfect. Save this for your next training session & follow $brand.",
                    "Daily reminder 💪\n\nStrong habits build strong confidence. Drop a \"🔥\" if you're training today!",
                    "$first\n\nTag your workout partner who needs to hear this right now.",
                    "Discipline > mood. Bookmark this note and stay consistent with $brand.",
                )
                "business" -> listOf(
                    "$first\n\nSave this to revisit during your weekly planning & follow $brand for daily growth insights.",
                    "Real talk for builders:\n\nExecution creates clarity. What's one move you're making today?",
                    "$first\n\nShare this with a founder or creator who's building right now.",
                    "Keep compounding quietly. Follow $brand for daily systems & strategy.",
                )
                else -> listOf(
                    "$first\n\nSave this reminder & come back whenever you need calm clarity. Follow $brand.",
                    "Read that twice.\n\nIf this hit home today, comment \"YES\" or share it on your story.",
                    "$first\n\nSend this to someone who deserves this gentle reminder today.",
                    "Small shifts create big peace. Daily words on $brand.",
                )
            }
            return pool[Math.abs(styleIdx) % pool.size]
        }
        return ""
    }

    fun generateHashtags(account: IgAccount, seed: Int): String {
        val spec = nicheById(account.niche)
        val brand = "#${account.handle.replace(Regex("[^a-zA-Z0-9_]"), "").lowercase(Locale.ROOT).ifBlank { "prernareels" }}"
        val result = linkedSetOf(brand)
        val src = spec.hashtags
        for (i in src.indices) {
            result.add(src[(i + seed * 2) % src.size])
            if (result.size >= 11) break
        }
        return result.joinToString(" ")
    }

    /**
     * Best-effort OpenGraph lookup for public Instagram profile metadata.
     * Gracefully returns null if Instagram blocks/rate-limits the request.
     */
    fun fetchPublicProfileHint(handle: String): PublicProfileHint? = runCatching {
        val clean = handle.removePrefix("@").trim()
        if (clean.isBlank()) return null
        val conn = (URL("https://www.instagram.com/$clean/").openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("User-Agent", "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)")
        }
        if (conn.responseCode != 200) {
            conn.disconnect()
            return null
        }
        val html = conn.inputStream.bufferedReader().use { it.readText().take(40_000) }
        conn.disconnect()
        val ogTitle = Regex("""property=["']og:title["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?.substringBefore("(@")
            ?.substringBefore(" • Instagram")
            ?.trim()
        val ogDesc = Regex("""property=["']og:description["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?.substringAfter(": \"")
            ?.substringBeforeLast("\"")
            ?.trim()
        if (ogTitle.isNullOrBlank() && ogDesc.isNullOrBlank()) null
        else PublicProfileHint(displayName = ogTitle?.takeIf { it.isNotBlank() }, bio = ogDesc?.takeIf { it.isNotBlank() })
    }.getOrNull()
}
