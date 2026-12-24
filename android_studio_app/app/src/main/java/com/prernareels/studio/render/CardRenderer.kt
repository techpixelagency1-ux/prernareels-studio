package com.prernareels.studio.render

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.prernareels.studio.R
import com.prernareels.studio.data.CardFormat
import com.prernareels.studio.data.IgAccount
import com.prernareels.studio.data.LogoPosition
import com.prernareels.studio.data.LogoShape
import com.prernareels.studio.data.PostItem
import com.prernareels.studio.data.templateById
import java.io.File
import java.io.FileOutputStream

object CardRenderer {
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

    fun render(ctx: Context, post: PostItem, account: IgAccount, maxSize: Int = 1080): Bitmap {
        val fmt = CardFormat.entries.firstOrNull { it.id == post.formatId } ?: CardFormat.SQUARE
        val scale = maxSize.toFloat() / fmt.width.toFloat()
        val w = (fmt.width * scale).toInt().coerceAtLeast(240)
        val h = (fmt.height * scale).toInt().coerceAtLeast(240)
        val tpl = templateById(post.templateId)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(tpl.outerColor)

        val customBg = getFileBitmap(post.customBgPath)
        val bgBitmap = customBg ?: getDrawableBitmap(ctx, tpl.drawableRes)
        val cardSize = w.toFloat()
        val cardTop = if (h > w) {
            if (fmt == CardFormat.STORY) (h - cardSize) * 0.44f else (h - cardSize) / 2f
        } else 0f

        // Draw Background
        bgBitmap?.let { src ->
            if (customBg != null) {
                drawCenterCrop(canvas, src, RectF(0f, 0f, w.toFloat(), h.toFloat()))
            } else {
                if (h > w) {
                    val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 85 }
                    drawCenterCrop(canvas, src, RectF(0f, 0f, w.toFloat(), h.toFloat()), blurPaint)
                }
                drawCenterCrop(canvas, src, RectF(0f, cardTop, cardSize, cardTop + cardSize))
            }
        }

        // Brightness / Dim Overlay
        if (post.bgDim != 0f || customBg != null) {
            val dim = if (customBg != null && post.bgDim == 0f) -0.28f else post.bgDim
            val overlayColor = if (dim < 0f) {
                Color.argb(((-dim).coerceAtMost(0.65f) * 255).toInt(), 12, 10, 8)
            } else {
                Color.argb((dim.coerceAtMost(0.65f) * 255).toInt(), 255, 250, 242)
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { color = overlayColor })
        }

        // Typography inside safe zone
        val hasCustomBg = customBg != null
        val safeLeft = if (hasCustomBg) w * 0.12f else tpl.safeLeft * cardSize
        val safeTop = if (hasCustomBg) h * 0.18f else cardTop + tpl.safeTop * cardSize
        val safeW = if (hasCustomBg) w * 0.76f else tpl.safeWidth * cardSize
        val safeH = if (hasCustomBg) h * 0.64f else tpl.safeHeight * cardSize
        val cx = safeLeft + safeW / 2f
        val cy = safeTop + safeH / 2f

        val textColor = when {
            post.textColorInt != 0 -> post.textColorInt
            hasCustomBg -> Color.WHITE
            else -> tpl.textColor
        }
        val mutedColor = when {
            post.textColorInt != 0 -> Color.argb(200, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
            hasCustomBg -> 0xFFE8DFD2.toInt()
            else -> tpl.mutedColor
        }

        val isEnglishPage = account.language.equals("english", ignoreCase = true) ||
            account.niche in setOf("fitness", "business", "motivation_en", "quotes_en")

        val typeface = when (post.fontId) {
            "tiro" -> getFont(ctx, R.font.font_tiro_hindi, Typeface.SERIF)
            "kalam" -> getFont(ctx, R.font.font_kalam, Typeface.SERIF)
            "poppins" -> getFont(ctx, R.font.font_poppins_bold, Typeface.DEFAULT_BOLD)
            "serif_bold" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            "italic" -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            "sans" -> getFont(ctx, R.font.font_poppins_bold, Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD))
            else -> if (isEnglishPage) {
                getFont(ctx, R.font.font_poppins_bold, Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD))
            } else {
                getFont(ctx, R.font.font_tiro_hindi, Typeface.SERIF)
            }
        }

        val alignment = when (post.align) {
            "left" -> Layout.Alignment.ALIGN_NORMAL
            "right" -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }

        canvas.save()
        canvas.translate(cx, cy)
        if (!hasCustomBg && tpl.rotationDeg != 0f) {
            canvas.rotate(tpl.rotationDeg)
        }

        val innerW = (safeW * 0.94f).toInt().coerceAtLeast(80)
        val basePx = (if (tpl.isDark || hasCustomBg) 58f else 56f) * scale * post.textSizeScale
        var fontSize = basePx
        var layout: StaticLayout? = null
        val signatureText = post.author.trim().ifBlank { account.displayName.trim() }
        val showSig = post.showSignature && signatureText.isNotBlank()
        val quoteReserve = if (post.showQuoteMark) 56f * scale else 0f
        val authorReserve = if (showSig) 66f * scale else 0f
        val maxTextH = (safeH * 0.94f - quoteReserve - authorReserve).coerceAtLeast(60f * scale)

        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.typeface = typeface
            if (tpl.isDark || hasCustomBg) setShadowLayer(8f * scale, 0f, 2f * scale, 0x88000000.toInt())
        }

        while (fontSize >= 20f * scale) {
            tp.textSize = fontSize
            layout = StaticLayout.Builder.obtain(post.text, 0, post.text.length, tp, innerW)
                .setAlignment(alignment)
                .setLineSpacing(0f, post.lineSpacing)
                .setIncludePad(false)
                .build()
            if (layout.height <= maxTextH) break
            fontSize -= 2f * scale
        }

        val textH = layout?.height?.toFloat() ?: 0f
        val totalH = textH + quoteReserve + authorReserve
        var cursorY = -totalH / 2f

        if (post.showQuoteMark) {
            val qPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    tpl.id == "royal_purple" || tpl.id == "moody_twilight" -> 0xAAFFD60A.toInt()
                    tpl.isDark || hasCustomBg -> 0x77FFFFFF
                    else -> 0x48412B26
                }
                this.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textSize = 90f * scale
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("“", 0f, cursorY + 46f * scale, qPaint)
            cursorY += quoteReserve
        }

        layout?.let {
            canvas.save()
            canvas.translate(-innerW / 2f, cursorY)
            it.draw(canvas)
            canvas.restore()
            cursorY += textH
        }

        if (showSig) {
            val aPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                textSize = 34f * scale
                this.typeface = Typeface.create("cursive", Typeface.BOLD_ITALIC)
                textAlign = Paint.Align.CENTER
            }
            val label = if (signatureText.startsWith("—") || signatureText.startsWith("~")) signatureText else "~ $signatureText"
            canvas.drawText(label, 0f, cursorY + 46f * scale, aPaint)
            val sigW = aPaint.measureText(label).coerceAtMost(innerW * 0.7f)
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(120, Color.red(mutedColor), Color.green(mutedColor), Color.blue(mutedColor))
                strokeWidth = 2f * scale
            }
            canvas.drawLine(-sigW / 2f, cursorY + 56f * scale, sigW / 2f, cursorY + 54f * scale, linePaint)
        }

        canvas.restore()

        // CORNER LOGO BADGE — 100% dynamic per page!
        // 1. Custom uploaded logo for THIS page
        // 2. Official PrernaReels badge ONLY for @prernareels
        // 3. Crisp monogram emblem using account.avatarColor + initial for any other page
        if (post.showLogo) {
            val logoBmp = getFileBitmap(account.customLogoPath)
                ?: if (account.isPrimaryPrerna) getDrawableBitmap(ctx, R.drawable.brand_logo) else null

            val sz = 104f * scale * post.logoSize
            val marginX = 48f * scale
            val marginY = if (!hasCustomBg && tpl.id == "vintage_scroll" && h == w) {
                132f * scale
            } else {
                44f * scale
            }

            val left = when (post.logoPos) {
                LogoPosition.TOP_LEFT, LogoPosition.BOTTOM_LEFT -> marginX
                LogoPosition.TOP_RIGHT, LogoPosition.BOTTOM_RIGHT -> w - marginX - sz
            }
            val top = when (post.logoPos) {
                LogoPosition.TOP_LEFT, LogoPosition.TOP_RIGHT -> marginY
                LogoPosition.BOTTOM_LEFT, LogoPosition.BOTTOM_RIGHT -> h - marginY - sz
            }
            val rect = RectF(left, top, left + sz, top + sz)

            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33000000
                setShadowLayer(12f * scale, 0f, 3f * scale, 0x44000000)
            }
            val clipPath = Path()
            if (post.logoShape == LogoShape.CIRCLE) {
                clipPath.addOval(rect, Path.Direction.CW)
            } else {
                clipPath.addRoundRect(rect, 22f * scale, 22f * scale, Path.Direction.CW)
            }
            canvas.drawPath(clipPath, shadowPaint)

            canvas.save()
            canvas.clipPath(clipPath)
            if (logoBmp != null) {
                drawCenterCrop(canvas, logoBmp, rect)
            } else {
                // Dynamic monogram emblem for newly added Instagram pages
                canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = account.avatarColor })
                val mono = account.displayName.trim()
                    .split(Regex("\\s+"))
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.take(1).uppercase() }
                    .ifBlank { account.handle.removePrefix("@").take(1).uppercase().ifBlank { "P" } }
                val mPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    this.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textSize = (if (mono.length > 1) 40f else 50f) * scale * post.logoSize
                    textAlign = Paint.Align.CENTER
                }
                val fm = mPaint.fontMetrics
                val textY = rect.centerY() - (fm.ascent + fm.descent) / 2f
                canvas.drawText(mono, rect.centerX(), textY, mPaint)
            }
            canvas.restore()

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = 0xFFFFD60A.toInt()
                strokeWidth = 3.5f * scale
            }
            canvas.drawPath(clipPath, ringPaint)
        }

        // Optional Bottom @handle Watermark (clean pill across all luxury paper styles)
        if (post.showWatermark && account.handle.isNotBlank()) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 25f * scale
                this.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                color = if (hasCustomBg) 0xF0FFFFFF.toInt() else tpl.pillText
                textAlign = Paint.Align.CENTER
            }
            val wmY = if (!hasCustomBg && tpl.id == "vintage_scroll" && h == w) {
                h - 146f * scale
            } else {
                h - 52f * scale
            }
            val handle = account.handle.trim()
            val tw = wmPaint.measureText(handle)
            if (!hasCustomBg) {
                val pill = RectF(w / 2f - tw / 2f - 24f * scale, wmY - 26f * scale, w / 2f + tw / 2f + 24f * scale, wmY + 14f * scale)
                canvas.drawRoundRect(pill, 24f * scale, 24f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tpl.pillBg })
            }
            canvas.drawText(handle, w / 2f, wmY + 1f * scale, wmPaint)
        }

        return bmp
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dst: RectF, paint: Paint? = null) {
        val scale = maxOf(dst.width() / src.width, dst.height() / src.height)
        val dx = (dst.width() - src.width * scale) / 2f
        val dy = (dst.height() - src.height * scale) / 2f
        val target = RectF(dst.left + dx, dst.top + dy, dst.left + dx + src.width * scale, dst.top + dy + src.height * scale)
        canvas.save()
        canvas.clipRect(dst)
        canvas.drawBitmap(src, null, target, paint)
        canvas.restore()
    }

    fun saveToGallery(ctx: Context, bmp: Bitmap, fileName: String): Boolean = runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PrernaReels")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        ctx.contentResolver.openOutputStream(uri)?.use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            ctx.contentResolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)

    fun sharePost(ctx: Context, bmp: Bitmap, caption: String, fileName: String) {
        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "$fileName.png")
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, "Share Post to Instagram"))
    }
}
