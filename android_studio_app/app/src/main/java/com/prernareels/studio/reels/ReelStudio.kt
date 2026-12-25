package com.prernareels.studio.reels

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.prernareels.studio.R
import com.prernareels.studio.data.IgAccount
import com.prernareels.studio.data.LogoPosition
import com.prernareels.studio.data.templateById
import java.io.File
import kotlin.math.min
import kotlin.math.sin

enum class ReelAnimation(val id: String, val label: String) {
    TYPEWRITER("typewriter", "Typewriter"),
    WORD_POP("word_pop", "Word Pop"),
    LINE_SLIDE("line_slide", "Line Slide"),
    FADE_GLOW("fade_glow", "Fade Glow"),
    HIGHLIGHT("highlight", "Highlight"),
}

enum class ReelFilter(val id: String, val label: String) {
    NONE("none", "Original"),
    WARM_GOLD("warm_gold", "Warm Gold"),
    MOODY("moody", "Moody"),
    VINTAGE("vintage", "Vintage"),
    NOIR("noir", "B&W Noir"),
    VIVID("vivid", "Vivid"),
}

enum class ReelTransition(val id: String, val label: String) {
    CROSSFADE("crossfade", "Crossfade"),
    SLIDE_LEFT("slide", "Slide"),
    ZOOM_IN("zoom", "Zoom Cut"),
}

data class ReelConfig(
    val text: String,
    val caption: String,
    val hashtags: String,
    val templateId: String,
    val fontId: String = "tiro",
    val animation: ReelAnimation = ReelAnimation.TYPEWRITER,
    val durationSec: Int = 7,
    val showLogo: Boolean = true,
    val showWatermark: Boolean = true,
    val showProgressBar: Boolean = true,
    val showEndingCta: Boolean = true,
    val showSignature: Boolean = true,
    val logoPos: LogoPosition = LogoPosition.TOP_RIGHT,
    val customBgPath: String = "",
    val clipPaths: List<String> = emptyList(),
    val transition: ReelTransition = ReelTransition.CROSSFADE,
    val filter: ReelFilter = ReelFilter.NONE,
    val speed: Float = 1.0f,
    val textYOffset: Float = 0f, // -0.18f .. 0.18f
    val audioUriString: String = "",
    val audioName: String = "",
)

object ReelFrameRenderer {
    private val drawableCache = mutableMapOf<Int, Bitmap>()
    private val fileCache = mutableMapOf<String, Bitmap>()
    private val fontCache = mutableMapOf<Int, Typeface>()

    private fun getFont(ctx: Context, resId: Int, fallback: Typeface): Typeface {
        fontCache[resId]?.let { return it }
        return runCatching {
            ResourcesCompat.getFont(ctx, resId)?.also { fontCache[resId] = it } ?: fallback
        }.getOrDefault(fallback)
    }

    private fun getDrawableBitmap(ctx: Context, resId: Int): Bitmap? {
        drawableCache[resId]?.let { if (!it.isRecycled) return it }
        return runCatching {
            BitmapFactory.decodeResource(ctx.resources, resId)?.also { drawableCache[resId] = it }
        }.getOrNull()
    }

    private fun getFileBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        fileCache[path]?.let { if (!it.isRecycled) return it }
        val f = File(path)
        if (!f.exists()) return null
        return runCatching {
            BitmapFactory.decodeFile(path)?.also { fileCache[path] = it }
        }.getOrNull()
    }

    /**
     * Renders one crisp 9:16 animated Reel frame.
     * Used identically by both the live Compose preview and the H.264 MP4 video exporter.
     */
    fun drawFrame(
        ctx: Context,
        canvas: Canvas,
        w: Int,
        h: Int,
        progress: Float, // 0f..1f
        config: ReelConfig,
        account: IgAccount,
    ) {
        val p = progress.coerceIn(0f, 1f)
        val scale = w.toFloat() / 720f
        val tpl = templateById(config.templateId)
        val validClips = config.clipPaths.filter { it.isNotBlank() && File(it).exists() }
        val hasCustomBg = validClips.isNotEmpty() || (config.customBgPath.isNotBlank() && File(config.customBgPath).exists())
        val fallbackBmp = (if (config.customBgPath.isNotBlank()) getFileBitmap(config.customBgPath) else null)
            ?: getDrawableBitmap(ctx, tpl.drawableRes)

        val filterPaint = buildFilterPaint(config.filter)

        // Base backdrop color
        canvas.drawColor(tpl.outerColor)

        // Multi-clip timeline background with CapCut-style transitions + Ken Burns zoom
        if (validClips.size > 1) {
            val n = validClips.size
            val segLen = 1f / n
            val idx = (p / segLen).toInt().coerceIn(0, n - 1)
            val localP = ((p - idx * segLen) / segLen).coerceIn(0f, 1f)
            val curBmp = getFileBitmap(validClips[idx]) ?: fallbackBmp
            val nextBmp = if (idx + 1 < n) getFileBitmap(validClips[idx + 1]) ?: fallbackBmp else curBmp

            val transStart = 0.78f
            if (curBmp != null) {
                val zoom = 1f + localP * 0.08f
                drawCenterCrop(canvas, curBmp, RectF(0f, 0f, w.toFloat(), h.toFloat()), zoom, filterPaint)
            }
            if (idx + 1 < n && localP > transStart && nextBmp != null) {
                val t = ((localP - transStart) / (1f - transStart)).coerceIn(0f, 1f)
                val eased = easeOutCubic(t)
                when (config.transition) {
                    ReelTransition.CROSSFADE -> {
                        val tp = (filterPaint ?: Paint()).apply { alpha = (eased * 255).toInt() }
                        drawCenterCrop(canvas, nextBmp, RectF(0f, 0f, w.toFloat(), h.toFloat()), 1f, tp)
                    }
                    ReelTransition.SLIDE_LEFT -> {
                        val offsetX = w * (1f - eased)
                        drawCenterCrop(canvas, nextBmp, RectF(offsetX, 0f, offsetX + w.toFloat(), h.toFloat()), 1f, filterPaint)
                    }
                    ReelTransition.ZOOM_IN -> {
                        val tp = (filterPaint ?: Paint()).apply { alpha = (eased * 255).toInt() }
                        drawCenterCrop(canvas, nextBmp, RectF(0f, 0f, w.toFloat(), h.toFloat()), 1.18f - eased * 0.18f, tp)
                    }
                }
            }
            val scrimColorTop = Color.argb(120, 6, 4, 12)
            val scrimColorMid = Color.argb(90, 8, 5, 16)
            val scrimColorBot = Color.argb(150, 6, 4, 12)
            val grad = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(scrimColorTop, scrimColorMid, scrimColorBot),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = grad })
        } else {
            val bgBmp = validClips.firstOrNull()?.let { getFileBitmap(it) } ?: fallbackBmp
            if (bgBmp != null) {
                val zoom = 1f + p * 0.07f
                drawCenterCrop(canvas, bgBmp, RectF(0f, 0f, w.toFloat(), h.toFloat()), zoom, filterPaint)
                val scrimColorTop = if (tpl.isDark || hasCustomBg) Color.argb(120, 6, 4, 12) else Color.argb(55, 18, 12, 10)
                val scrimColorMid = if (tpl.isDark || hasCustomBg) Color.argb(90, 8, 5, 16) else Color.argb(20, 255, 250, 245)
                val scrimColorBot = if (tpl.isDark || hasCustomBg) Color.argb(150, 6, 4, 12) else Color.argb(90, 24, 16, 12)
                val grad = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(scrimColorTop, scrimColorMid, scrimColorBot),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = grad })
            }
        }

        // Paper safe card frame for non-dark templates so text always sits on clean space
        val isDark = tpl.isDark || hasCustomBg
        val textColor = if (isDark) Color.parseColor("#FFF9EC") else tpl.textColor
        val accentYellow = Color.parseColor("#FFD60A")
        val accentPurple = Color.parseColor("#8B5CF6")

        // Subtle glass backdrop plate behind text for non-full-bleed readability on light/dark papers
        val yShift = h * config.textYOffset.coerceIn(-0.18f, 0.18f)
        val cardLeft = w * 0.09f
        val cardRight = w * 0.91f
        val cardTop = h * 0.25f + yShift
        val cardBot = h * 0.72f + yShift
        if (!isDark) {
            val plateRect = RectF(cardLeft, cardTop, cardRight, cardBot)
            val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(170, 255, 251, 244)
            }
            canvas.drawRoundRect(plateRect, 28f * scale, 28f * scale, platePaint)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * scale
                color = Color.argb(80, 130, 100, 75)
            }
            canvas.drawRoundRect(plateRect, 28f * scale, 28f * scale, borderPaint)
        } else {
            val plateRect = RectF(cardLeft, cardTop, cardRight, cardBot)
            val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(120, 10, 6, 18)
            }
            canvas.drawRoundRect(plateRect, 28f * scale, 28f * scale, platePaint)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * scale
                color = Color.argb(95, 255, 214, 10)
            }
            canvas.drawRoundRect(plateRect, 28f * scale, 28f * scale, borderPaint)
        }

        // Top Handle Pill (keeps branding visible on Reels)
        if (config.showWatermark && account.handle.isNotBlank()) {
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) Color.argb(160, 18, 11, 32) else Color.argb(215, 255, 252, 246)
            }
            val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) accentYellow else Color.parseColor("#2B211E")
                textSize = 22f * scale
                typeface = getFont(ctx, R.font.font_poppins_bold, Typeface.DEFAULT_BOLD)
                textAlign = Paint.Align.CENTER
            }
            val label = account.handle.trim()
            val tw = txtPaint.measureText(label)
            val pillY = h * 0.145f
            val pillRect = RectF(w / 2f - tw / 2f - 28f * scale, pillY - 26f * scale, w / 2f + tw / 2f + 28f * scale, pillY + 18f * scale)
            canvas.drawRoundRect(pillRect, 99f * scale, 99f * scale, pillPaint)
            canvas.drawText(label, w / 2f, pillY + 4f * scale, txtPaint)
        }

        // Corner Logo Badge
        if (config.showLogo) {
            val logoBmp = getFileBitmap(account.customLogoPath)
                ?: if (account.isPrimaryPrerna) getDrawableBitmap(ctx, R.drawable.brand_logo) else null
            val sz = 78f * scale
            val mx = 42f * scale
            val my = 74f * scale
            val left = when (config.logoPos) {
                LogoPosition.TOP_LEFT, LogoPosition.BOTTOM_LEFT -> mx
                LogoPosition.TOP_RIGHT, LogoPosition.BOTTOM_RIGHT -> w - mx - sz
            }
            val rect = RectF(left, my, left + sz, my + sz)
            val path = Path().apply { addOval(rect, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(path)
            if (logoBmp != null) {
                drawCenterCrop(canvas, logoBmp, rect, 1f, null)
            } else {
                canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = account.avatarColor })
                val mono = account.displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                    .take(2).joinToString("") { it.take(1).uppercase() }
                    .ifBlank { account.handle.removePrefix("@").take(1).uppercase().ifBlank { "P" } }
                val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    typeface = getFont(ctx, R.font.font_poppins_bold, Typeface.DEFAULT_BOLD)
                    textSize = (if (mono.length > 1) 30f else 36f) * scale
                    textAlign = Paint.Align.CENTER
                }
                val fm = mp.fontMetrics
                canvas.drawText(mono, rect.centerX(), rect.centerY() - (fm.ascent + fm.descent) / 2f, mp)
            }
            canvas.restore()
            canvas.drawPath(
                path,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentYellow
                    strokeWidth = 3f * scale
                },
            )
        }

        // Resolve font
        val isEnglishPage = account.language.equals("english", ignoreCase = true) ||
            account.niche in setOf("fitness", "business", "motivation_en", "quotes_en")
        val tf = when (config.fontId) {
            "tiro" -> getFont(ctx, R.font.font_tiro_hindi, Typeface.SERIF)
            "kalam" -> getFont(ctx, R.font.font_kalam, Typeface.SERIF)
            "poppins" -> getFont(ctx, R.font.font_poppins_bold, Typeface.DEFAULT_BOLD)
            "serif_bold" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            else -> if (isEnglishPage) getFont(ctx, R.font.font_poppins_bold, Typeface.DEFAULT_BOLD)
            else getFont(ctx, R.font.font_tiro_hindi, Typeface.SERIF)
        }

        // Quote opening mark
        val quoteMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.argb(180, 255, 214, 10) else Color.argb(95, 90, 56, 40)
            textSize = 72f * scale
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val quoteMarkAlpha = (p / 0.18f).coerceIn(0f, 1f)
        quoteMarkPaint.alpha = (quoteMarkPaint.alpha * quoteMarkAlpha).toInt()
        canvas.drawText("“", w / 2f, cardTop + 82f * scale, quoteMarkPaint)

        // Prepare text layout area
        val textContent = config.text.trim().ifBlank { "अपनी पंक्तियाँ यहाँ लिखें..." }
        val innerW = (w * 0.72f).toInt().coerceAtLeast(160)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            typeface = tf
            if (isDark) setShadowLayer(10f * scale, 0f, 3f * scale, Color.argb(160, 0, 0, 0))
        }
        val maxTextH = (cardBot - cardTop) * 0.64f
        var fontSize = (if (isEnglishPage) 44f else 46f) * scale
        var fullLayout: StaticLayout? = null
        while (fontSize >= 22f * scale) {
            tp.textSize = fontSize
            fullLayout = StaticLayout.Builder.obtain(textContent, 0, textContent.length, tp, innerW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.32f)
                .setIncludePad(false)
                .build()
            if (fullLayout.height <= maxTextH) break
            fontSize -= 2f * scale
        }
        val layout = fullLayout ?: return
        val centerY = (cardTop + cardBot) / 2f + 16f * scale
        val topY = centerY - layout.height / 2f

        // Animation timeline: reveal runs across 0.04..0.78, holds cleanly 0.78..1.00
        val revealP = ((p - 0.04f) / 0.72f).coerceIn(0f, 1f)

        when (config.animation) {
            ReelAnimation.TYPEWRITER -> {
                val chars = (revealP * textContent.length).toInt().coerceIn(0, textContent.length)
                val showCursor = p < 0.90f && ((p * 14f).toInt() % 2 == 0)
                val visible = if (showCursor && chars > 0) textContent.substring(0, chars) + "|"
                else textContent.substring(0, chars)
                val sub = StaticLayout.Builder.obtain(visible, 0, visible.length, tp, innerW)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0f, 1.32f)
                    .setIncludePad(false)
                    .build()
                canvas.save()
                canvas.translate(w / 2f - innerW / 2f, topY)
                sub.draw(canvas)
                canvas.restore()
            }

            ReelAnimation.WORD_POP -> {
                val words = textContent.split(Regex("(\\s+)")).filter { it.isNotEmpty() }
                val total = words.size.coerceAtLeast(1)
                val visibleCount = (revealP * total).toInt().coerceIn(0, total)
                val joined = words.take(visibleCount).joinToString(" ").replace("  ", " ")
                val frac = (revealP * total) - visibleCount
                val popLift = (1f - frac.coerceIn(0f, 1f)) * 12f * scale
                val sub = StaticLayout.Builder.obtain(joined, 0, joined.length, tp, innerW)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0f, 1.32f)
                    .setIncludePad(false)
                    .build()
                canvas.save()
                canvas.translate(w / 2f - innerW / 2f, topY + popLift * 0.35f)
                sub.draw(canvas)
                canvas.restore()
            }

            ReelAnimation.LINE_SLIDE -> {
                val lineCount = layout.lineCount.coerceAtLeast(1)
                val seg = 1f / lineCount
                for (i in 0 until lineCount) {
                    val lineP = ((revealP - i * seg * 0.72f) / (seg * 0.85f)).coerceIn(0f, 1f)
                    val eased = easeOutCubic(lineP)
                    if (eased <= 0.01f) continue
                    val start = layout.getLineStart(i)
                    val end = layout.getLineEnd(i)
                    val lineStr = textContent.substring(start, end).trim()
                    val lp = TextPaint(tp).apply { alpha = (eased * 255).toInt() }
                    val offsetY = (1f - eased) * 28f * scale
                    val baseline = topY + layout.getLineBaseline(i) + offsetY
                    lp.textAlign = Paint.Align.CENTER
                    canvas.drawText(lineStr, w / 2f, baseline, lp)
                }
            }

            ReelAnimation.FADE_GLOW -> {
                val eased = easeOutCubic((revealP / 0.65f).coerceIn(0f, 1f))
                val breathe = 1f + sin(p * Math.PI * 2.0).toFloat() * 0.018f
                val fp = TextPaint(tp).apply {
                    alpha = (eased * 255).toInt()
                    if (isDark) setShadowLayer(18f * scale, 0f, 0f, Color.argb((eased * 160).toInt(), 255, 214, 10))
                }
                val fl = StaticLayout.Builder.obtain(textContent, 0, textContent.length, fp, innerW)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0f, 1.32f)
                    .setIncludePad(false)
                    .build()
                canvas.save()
                canvas.translate(w / 2f, centerY)
                canvas.scale(breathe, breathe)
                canvas.translate(-innerW / 2f, -fl.height / 2f)
                fl.draw(canvas)
                canvas.restore()
            }

            ReelAnimation.HIGHLIGHT -> {
                val eased = easeOutCubic(revealP)
                val clipRight = (w / 2f - innerW / 2f) + innerW * eased
                val clipTop = topY - 12f * scale
                val clipBot = topY + layout.height + 12f * scale
                canvas.save()
                canvas.clipRect(w / 2f - innerW / 2f, clipTop, clipRight, clipBot)
                canvas.translate(w / 2f - innerW / 2f, topY)
                layout.draw(canvas)
                canvas.restore()
                // Leading glowing accent sweep bar
                if (eased in 0.02f..0.98f) {
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentYellow
                        strokeWidth = 5f * scale
                        setShadowLayer(12f * scale, 0f, 0f, accentPurple)
                    }
                    canvas.drawLine(clipRight, clipTop + 8f * scale, clipRight, clipBot - 8f * scale, barPaint)
                }
            }
        }

        // Cursive Pen Signature
        if (config.showSignature && account.displayName.isNotBlank() && p > 0.25f) {
            val sigAlpha = easeOutCubic(((p - 0.25f) / 0.2f).coerceIn(0f, 1f))
            val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) accentYellow else tpl.mutedColor
                textSize = 30f * scale
                typeface = Typeface.create("cursive", Typeface.BOLD_ITALIC)
                textAlign = Paint.Align.CENTER
                alpha = (sigAlpha * 235).toInt()
            }
            val sigLabel = "~ ${account.displayName.trim()}"
            canvas.drawText(sigLabel, w / 2f, cardBot - 82f * scale, sigPaint)
        }

        // Ending CTA ("Save & Follow @handle") smoothly fades in during final 22%
        if (config.showEndingCta && p > 0.72f) {
            val ctaAlpha = easeOutCubic(((p - 0.72f) / 0.16f).coerceIn(0f, 1f))
            val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) accentYellow else Color.parseColor("#3E2C22")
                textSize = 23f * scale
                typeface = getFont(ctx, R.font.font_poppins_bold, Typeface.DEFAULT_BOLD)
                textAlign = Paint.Align.CENTER
                alpha = (ctaAlpha * 255).toInt()
            }
            val msg = if (isEnglishPage) "Save & Follow ${account.handle}" else "सेव करें & फ़ॉलो करें ${account.handle}"
            canvas.drawText(msg, w / 2f, cardBot - 44f * scale, ctaPaint)
        }

        // Animated Bottom Gradient Progress Bar (Yellow -> Purple)
        if (config.showProgressBar) {
            val barY = h - 92f * scale
            val barLeft = w * 0.14f
            val barRight = w * 0.86f
            val barW = barRight - barLeft
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) Color.argb(90, 255, 255, 255) else Color.argb(70, 40, 30, 22)
            }
            canvas.drawRoundRect(RectF(barLeft, barY, barRight, barY + 7f * scale), 8f, 8f, trackPaint)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    barLeft, barY, barRight, barY,
                    intArrayOf(accentYellow, accentPurple),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRoundRect(
                RectF(barLeft, barY, barLeft + barW * p, barY + 7f * scale),
                8f, 8f, fillPaint
            )
        }
    }

    private fun buildFilterPaint(filter: ReelFilter): Paint? {
        if (filter == ReelFilter.NONE) return null
        val cm = ColorMatrix()
        when (filter) {
            ReelFilter.WARM_GOLD -> cm.set(
                floatArrayOf(
                    1.12f, 0.05f, 0f, 0f, 8f,
                    0f, 1.03f, 0f, 0f, 2f,
                    0f, 0f, 0.86f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            ReelFilter.MOODY -> cm.set(
                floatArrayOf(
                    0.85f, 0f, 0f, 0f, -12f,
                    0f, 0.88f, 0f, 0f, -10f,
                    0f, 0f, 0.98f, 0f, -2f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            ReelFilter.VINTAGE -> cm.set(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0f, 0f,
                    0.349f, 0.686f, 0.168f, 0f, 0f,
                    0.272f, 0.534f, 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            ReelFilter.NOIR -> cm.setSaturation(0f)
            ReelFilter.VIVID -> cm.setSaturation(1.38f)
            ReelFilter.NONE -> Unit
        }
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
    }

    private fun easeOutCubic(t: Float): Float {
        val inv = 1f - t.coerceIn(0f, 1f)
        return 1f - inv * inv * inv
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dst: RectF, zoom: Float, paint: Paint?) {
        val baseScale = maxOf(dst.width() / src.width, dst.height() / src.height) * zoom
        val dx = (dst.width() - src.width * baseScale) / 2f
        val dy = (dst.height() - src.height * baseScale) / 2f
        val target = RectF(
            dst.left + dx,
            dst.top + dy,
            dst.left + dx + src.width * baseScale,
            dst.top + dy + src.height * baseScale,
        )
        canvas.save()
        canvas.clipRect(dst)
        canvas.drawBitmap(src, null, target, paint)
        canvas.restore()
    }
}
