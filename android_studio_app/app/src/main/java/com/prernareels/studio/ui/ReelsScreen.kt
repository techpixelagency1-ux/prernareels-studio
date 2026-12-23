package com.prernareels.studio.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.prernareels.studio.data.*
import com.prernareels.studio.reels.ReelAnimation
import com.prernareels.studio.reels.ReelConfig
import com.prernareels.studio.reels.ReelFrameRenderer
import com.prernareels.studio.reels.ReelVideoExporter
import kotlinx.coroutines.delay
import kotlin.concurrent.thread

@Composable
fun ReelsScreen(
    active: IgAccount,
    batch: List<PostItem>,
    repo: StudioRepository,
    onExternalAction: (Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    val initialPost = batch.firstOrNull()

    var currentQuoteId by remember(active.id) { mutableStateOf(initialPost?.quoteId ?: "custom") }
    var text by remember(active.id) {
        mutableStateOf(
            initialPost?.text ?: if (active.language == "english") {
                "Consistency builds the life\nmotivation only talks about."
            } else {
                "वक्त बदलता है,\nकहानी ज़रूर बनेगी।"
            }
        )
    }
    var caption by remember(active.id) { mutableStateOf(initialPost?.caption.orEmpty()) }
    var hashtags by remember(active.id) {
        mutableStateOf(initialPost?.hashtags.orEmpty().ifBlank { repo.rotateTagsFor(active, active.niche, 0) })
    }
    var templateId by remember(active.id) { mutableStateOf(active.lockedTemplateId) }
    var customBgPath by remember(active.id) { mutableStateOf("") }
    var fontId by remember(active.id) {
        mutableStateOf(
            if (active.language == "english" || active.niche in setOf("fitness", "business", "motivation_en", "quotes_en")) "poppins"
            else "tiro"
        )
    }
    var animation by remember { mutableStateOf(ReelAnimation.TYPEWRITER) }
    var durationSec by remember { mutableIntStateOf(7) }
    var showLogo by remember { mutableStateOf(true) }
    var showWatermark by remember { mutableStateOf(true) }
    var showProgressBar by remember { mutableStateOf(true) }
    var showEndingCta by remember { mutableStateOf(true) }

    var isPlaying by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0f) }
    var showTextDialog by remember { mutableStateOf(false) }

    var exporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportStatus by remember { mutableStateOf("") }

    val config = remember(
        text, caption, hashtags, templateId, fontId, animation,
        durationSec, showLogo, showWatermark, showProgressBar, showEndingCta, active.defaultLogoPos, customBgPath
    ) {
        ReelConfig(
            text = text,
            caption = caption,
            hashtags = hashtags,
            templateId = templateId,
            fontId = fontId,
            animation = animation,
            durationSec = durationSec,
            showLogo = showLogo,
            showWatermark = showWatermark,
            showProgressBar = showProgressBar,
            showEndingCta = showEndingCta,
            logoPos = active.defaultLogoPos,
            customBgPath = customBgPath,
        )
    }

    // Smooth looping preview ticker (~24fps matching exported MP4 feel)
    LaunchedEffect(isPlaying, durationSec, config) {
        if (!isPlaying) return@LaunchedEffect
        val stepMs = 42L
        val inc = stepMs.toFloat() / (durationSec * 1000f)
        while (isPlaying) {
            delay(stepMs)
            progress = if (progress + inc >= 1f) 0f else progress + inc
        }
    }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onExternalAction(false)
        if (uri != null) {
            val saved = repo.savePickedImage(uri, "bgs")
            if (saved != null) {
                customBgPath = saved
                progress = 0f
                Toast.makeText(ctx, "Reel background updated ✓", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Reusable 360x640 preview bitmap rendered identically to the 720x1280 MP4
    val previewBmp = remember { Bitmap.createBitmap(360, 640, Bitmap.Config.ARGB_8888) }
    val previewCanvas = remember(previewBmp) { Canvas(previewBmp) }
    val frameSnapshot = remember(progress, config, active.customLogoPath, active.displayName, active.avatarColor) {
        ReelFrameRenderer.drawFrame(ctx, previewCanvas, 360, 640, progress, config, active)
        previewBmp.asImageBitmap()
    }

    fun startExport(shareAfter: Boolean) {
        if (exporting) return
        exporting = true
        exportProgress = 0f
        exportStatus = "Preparing 9:16 HD Reel..."
        val snapCfg = config
        val snapAcc = active
        thread {
            val res = ReelVideoExporter.exportMp4(ctx, snapCfg, snapAcc) { frac, cur, total ->
                (ctx as? FragmentActivity)?.runOnUiThread {
                    exportProgress = frac
                    exportStatus = "Encoding ${(frac * 100).toInt()}% · $cur/$total frames"
                }
            }
            (ctx as? FragmentActivity)?.runOnUiThread {
                exporting = false
                res.onSuccess { mp4 ->
                    val fullCap = "${snapCfg.caption.trim()}\n\n${snapCfg.hashtags.trim()}".trim()
                    if (shareAfter) {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("reel_caption", fullCap))
                        onExternalAction(true)
                        ReelVideoExporter.shareReel(ctx, mp4, fullCap)
                        Toast.makeText(ctx, "Caption copied · Share to Instagram Reels ✓", Toast.LENGTH_LONG).show()
                    } else {
                        val ok = ReelVideoExporter.saveVideoToGallery(ctx, mp4, "prernareels_reel_${System.currentTimeMillis()}")
                        Toast.makeText(
                            ctx,
                            if (ok) "Saved MP4 to Gallery (Movies/PrernaReels) ✓" else "Could not save video",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }.onFailure { err ->
                    Toast.makeText(ctx, "Export failed: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 124.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Centered 9:16 Live Animated Reel Stage
        GlassCard(strong = true, radius = 22.dp) {
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .width(214.dp)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, GlassPalette.GlassBorder, RoundedCornerShape(16.dp))
                    .clickable { isPlaying = !isPlaying },
            ) {
                Image(
                    bitmap = frameSnapshot,
                    contentDescription = "Animated Reel Preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Top-left live time chip
                Text(
                    "${String.format("%.1f", progress * durationSec)}s / ${durationSec}s",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xAA0A0612))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                // Play/Pause indicator when paused
                if (!isPlaying) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC0A0612))
                            .border(1.5.dp, GlassPalette.Gold, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.PlayArrow, "Play", tint = GlassPalette.Gold, modifier = Modifier.size(30.dp))
                    }
                }
                // Replay button bottom-right
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA0A0612))
                        .clickable {
                            progress = 0f
                            isPlaying = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Replay, "Replay", tint = GlassPalette.Gold, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Export Buttons + Progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                enabled = !exporting,
                onClick = { startExport(shareAfter = false) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(46.dp),
            ) {
                Icon(Icons.Default.SaveAlt, null, tint = Color.White, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save MP4", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Button(
                enabled = !exporting,
                onClick = { startExport(shareAfter = true) },
                colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.2f).height(46.dp),
            ) {
                Icon(Icons.Default.MovieCreation, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export & Share Reel", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
        }

        if (exporting) {
            Spacer(Modifier.height(8.dp))
            GlassCard(radius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { exportProgress },
                        color = GlassPalette.Gold,
                        trackColor = Color(0x338B5CF6),
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                    )
                    Text(exportStatus, color = GlassPalette.Gold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Controls Panel
        GlassCard(radius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Quote quick actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = {
                            val nq = repo.pickReplacementFor(active, currentQuoteId)
                            if (nq != null) {
                                currentQuoteId = nq.id
                                text = nq.text
                                caption = repo.generateCaptionFor(active, nq.text, nq.category, (0..3).random())
                                hashtags = repo.rotateTagsFor(active, nq.category, (0..5).random())
                                progress = 0f
                                isPlaying = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x2E8B5CF6), contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Refresh, null, tint = GlassPalette.Gold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Next Quote", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showTextDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Edit, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Edit Text", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onExternalAction(true)
                            bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Default.PhotoLibrary, "Photo Bg", tint = GlassPalette.Gold, modifier = Modifier.size(16.dp))
                    }
                }

                // Text Animation Style
                Text("TEXT ANIMATION", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    ReelAnimation.entries.forEach { anim ->
                        FilterChip(
                            selected = animation == anim,
                            onClick = {
                                animation = anim
                                progress = 0f
                                isPlaying = true
                            },
                            colors = glassChipColors(),
                            label = { Text(anim.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        )
                    }
                }

                // Paper Background Styles
                Text("PAPER STYLE", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    kTemplates.forEach { tpl ->
                        val sel = customBgPath.isBlank() && templateId == tpl.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) Color(0x33FFD60A) else Color(0x224C1D95))
                                .border(if (sel) 2.dp else 1.dp, if (sel) GlassPalette.Gold else Color(0x338B5CF6), RoundedCornerShape(12.dp))
                                .clickable {
                                    templateId = tpl.id
                                    customBgPath = ""
                                }
                                .padding(4.dp),
                        ) {
                            Image(
                                painterResource(tpl.drawableRes),
                                tpl.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(58.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                tpl.name,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) GlassPalette.Gold else Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Fonts + Duration
                Text("FONT & DURATION", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("tiro" to "Tiro Hindi", "kalam" to "Kalam", "poppins" to "Poppins", "serif_bold" to "Serif").forEach { (id, label) ->
                        FilterChip(
                            selected = fontId == id,
                            onClick = { fontId = id },
                            colors = glassChipColors(),
                            label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    listOf(5, 7, 10).forEach { sec ->
                        FilterChip(
                            selected = durationSec == sec,
                            onClick = {
                                durationSec = sec
                                progress = 0f
                                isPlaying = true
                            },
                            colors = glassChipColors(),
                            label = { Text("${sec}s", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                        )
                    }
                }

                // Overlay Toggles
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(selected = showLogo, onClick = { showLogo = !showLogo }, colors = glassChipColors(), label = { Text("Logo", fontSize = 11.5.sp) })
                    FilterChip(selected = showWatermark, onClick = { showWatermark = !showWatermark }, colors = glassChipColors(), label = { Text("@handle", fontSize = 11.5.sp) })
                    FilterChip(selected = showEndingCta, onClick = { showEndingCta = !showEndingCta }, colors = glassChipColors(), label = { Text("Follow CTA", fontSize = 11.5.sp) })
                    FilterChip(selected = showProgressBar, onClick = { showProgressBar = !showProgressBar }, colors = glassChipColors(), label = { Text("Bar", fontSize = 11.5.sp) })
                }
            }
        }
    }

    if (showTextDialog) {
        var draftText by remember(text) { mutableStateOf(text) }
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            containerColor = Color(0xF7110A1E),
            title = { Text("Edit Reel Text", fontWeight = FontWeight.Bold, color = Color.White) },
            text = {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = { Text("Hindi / English Shayari or Quote") },
                    minLines = 3,
                    maxLines = 6,
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                    onClick = {
                        if (draftText.isNotBlank()) {
                            text = draftText.trim()
                            progress = 0f
                            isPlaying = true
                        }
                        showTextDialog = false
                    },
                ) { Text("Apply", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showTextDialog = false }) { Text("Cancel", color = GlassPalette.TextMuted) } },
        )
    }
}
