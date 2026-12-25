package com.prernareels.studio.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.prernareels.studio.data.*
import com.prernareels.studio.reels.ReelAnimation
import com.prernareels.studio.reels.ReelConfig
import com.prernareels.studio.reels.ReelFilter
import com.prernareels.studio.reels.ReelFrameRenderer
import com.prernareels.studio.reels.ReelTransition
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
    var clipPaths by remember(active.id) { mutableStateOf<List<String>>(emptyList()) }
    var transition by remember { mutableStateOf(ReelTransition.CROSSFADE) }
    var filter by remember { mutableStateOf(ReelFilter.NONE) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var textYOffset by remember { mutableFloatStateOf(0f) }
    var audioUriString by remember { mutableStateOf("") }
    var audioName by remember { mutableStateOf("") }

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
    var showSignature by remember { mutableStateOf(true) }

    var editorTab by remember { mutableIntStateOf(0) } // 0=Clips, 1=Text, 2=Audio, 3=Filters, 4=Style
    var isPlaying by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0f) }
    var showTextDialog by remember { mutableStateOf(false) }

    var exporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportStatus by remember { mutableStateOf("") }

    val effectiveSec = remember(durationSec, speed) {
        (durationSec.toFloat() / speed).coerceIn(2f, 20f)
    }

    val config = remember(
        text, caption, hashtags, templateId, fontId, animation,
        durationSec, showLogo, showWatermark, showProgressBar, showEndingCta,
        showSignature, active.defaultLogoPos, customBgPath, clipPaths,
        transition, filter, speed, textYOffset, audioUriString, audioName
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
            showSignature = showSignature,
            logoPos = active.defaultLogoPos,
            customBgPath = customBgPath,
            clipPaths = clipPaths,
            transition = transition,
            filter = filter,
            speed = speed,
            textYOffset = textYOffset,
            audioUriString = audioUriString,
            audioName = audioName,
        )
    }

    // Smooth looping preview ticker (~24fps matching exported MP4 feel)
    LaunchedEffect(isPlaying, effectiveSec, config) {
        if (!isPlaying) return@LaunchedEffect
        val stepMs = 42L
        val inc = stepMs.toFloat() / (effectiveSec * 1000f)
        while (isPlaying) {
            delay(stepMs)
            progress = if (progress + inc >= 1f) 0f else progress + inc
        }
    }

    val clipPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        onExternalAction(false)
        if (uris.isNotEmpty()) {
            val saved = uris.mapNotNull { repo.savePickedImage(it, "bgs") }
            if (saved.isNotEmpty()) {
                clipPaths = (clipPaths + saved).take(6)
                customBgPath = clipPaths.first()
                progress = 0f
                isPlaying = true
                Toast.makeText(ctx, "Added ${saved.size} clip(s) to timeline ✓", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        onExternalAction(false)
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            audioUriString = uri.toString()
            audioName = uri.lastPathSegment?.substringAfterLast("/")?.take(28) ?: "Selected Audio Track"
            Toast.makeText(ctx, "Audio track added ✓", Toast.LENGTH_SHORT).show()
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
                        Toast.makeText(ctx, "Caption copied · Share to Reels ✓", Toast.LENGTH_LONG).show()
                    } else {
                        val ok = ReelVideoExporter.saveVideoToGallery(ctx, mp4, "quotecraft_reel_${System.currentTimeMillis()}")
                        Toast.makeText(
                            ctx,
                            if (ok) "Saved MP4 to Gallery ✓" else "Could not save video",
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
        // 1. Live 9:16 Stage
        GlassCard(strong = true, radius = 22.dp) {
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .width(204.dp)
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
                Text(
                    "${String.format("%.1f", progress * effectiveSec)}s / ${String.format("%.1f", effectiveSec)}s",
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
                if (!isPlaying) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC0A0612))
                            .border(1.5.dp, GlassPalette.Gold, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.PlayArrow, "Play", tint = GlassPalette.Gold, modifier = Modifier.size(28.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA0A0612))
                        .clickable {
                            progress = 0f
                            isPlaying = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Replay, "Replay", tint = GlassPalette.Gold, modifier = Modifier.size(15.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 2. CapCut / KineMaster-Style Multi-Track Timeline Card
        GlassCard(radius = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Playhead Scrubber + Play/Pause + Speed
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            "Play/Pause",
                            tint = GlassPalette.Gold,
                        )
                    }
                    Slider(
                        value = progress,
                        onValueChange = {
                            isPlaying = false
                            progress = it
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = GlassPalette.Gold,
                            activeTrackColor = GlassPalette.Gold,
                            inactiveTrackColor = Color(0x33FFFFFF),
                        ),
                        modifier = Modifier.weight(1f).height(26.dp),
                    )
                    Text(
                        "${speed}x",
                        color = GlassPalette.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x28FFD60A))
                            .clickable {
                                speed = when (speed) {
                                    0.5f -> 1.0f
                                    1.0f -> 1.5f
                                    1.5f -> 2.0f
                                    else -> 0.5f
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                // Track 1: Clips / Media
                TimelineTrackRow(
                    icon = Icons.Default.VideoLibrary,
                    label = if (clipPaths.isEmpty()) "Paper: ${templateById(templateId).name}" else "${clipPaths.size} Clip(s) · ${transition.label}",
                    color = Color(0xFF8B5CF6),
                    onClick = { editorTab = 0 },
                )
                // Track 2: Text & Signature
                TimelineTrackRow(
                    icon = Icons.Default.TextFields,
                    label = text.replace("\n", " ").take(32),
                    color = GlassPalette.Gold,
                    onClick = { editorTab = 1 },
                )
                // Track 3: Audio / Music
                TimelineTrackRow(
                    icon = Icons.Default.MusicNote,
                    label = audioName.ifBlank { "Tap to add music / audio track" },
                    color = Color(0xFF34C78A),
                    onClick = { editorTab = 2 },
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 3. Export Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                enabled = !exporting,
                onClick = { startExport(shareAfter = false) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(44.dp),
            ) {
                Icon(Icons.Default.SaveAlt, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save MP4", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
            Button(
                enabled = !exporting,
                onClick = { startExport(shareAfter = true) },
                colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.2f).height(44.dp),
            ) {
                Icon(Icons.Default.MovieCreation, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export & Share", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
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

        Spacer(Modifier.height(10.dp))

        // 4. Tabbed Tool Dock (Clips | Text | Audio | Filters | Style)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("Clips", "Text", "Audio", "Filters", "Style").forEachIndexed { idx, title ->
                FilterChip(
                    selected = editorTab == idx,
                    onClick = { editorTab = idx },
                    colors = glassChipColors(),
                    label = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        GlassCard(radius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (editorTab) {
                    0 -> { // CLIPS & TRANSITIONS
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onExternalAction(true)
                                    clipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color.Black),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Add Clips (${clipPaths.size}/6)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            if (clipPaths.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        clipPaths = emptyList()
                                        customBgPath = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Clear", color = GlassPalette.Rose, fontSize = 12.sp)
                                }
                            }
                        }

                        if (clipPaths.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                clipPaths.forEachIndexed { idx, path ->
                                    val bmp = remember(path) { runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, GlassPalette.Gold, RoundedCornerShape(10.dp)),
                                    ) {
                                        if (bmp != null) {
                                            Image(bmp.asImageBitmap(), "Clip ${idx + 1}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(20.dp)
                                                .background(Color(0xBB000000))
                                                .clickable {
                                                    clipPaths = clipPaths.filterIndexed { i, _ -> i != idx }
                                                    customBgPath = clipPaths.firstOrNull().orEmpty()
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Default.Close, "Remove", tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                            Text("TRANSITION", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReelTransition.entries.forEach { tr ->
                                    FilterChip(
                                        selected = transition == tr,
                                        onClick = { transition = tr; progress = 0f; isPlaying = true },
                                        colors = glassChipColors(),
                                        label = { Text(tr.label, fontSize = 11.5.sp) },
                                    )
                                }
                            }
                        }

                        Text("PAPER BACKGROUNDS", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            kTemplates.forEach { tpl ->
                                val sel = clipPaths.isEmpty() && customBgPath.isBlank() && templateId == tpl.id
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(70.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) Color(0x33FFD60A) else Color(0x224C1D95))
                                        .border(if (sel) 2.dp else 1.dp, if (sel) GlassPalette.Gold else Color(0x338B5CF6), RoundedCornerShape(12.dp))
                                        .clickable {
                                            templateId = tpl.id
                                            customBgPath = ""
                                            clipPaths = emptyList()
                                        }
                                        .padding(4.dp),
                                ) {
                                    Image(painterResource(tpl.drawableRes), tpl.name, contentScale = ContentScale.Crop, modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)))
                                    Text(tpl.name, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (sel) GlassPalette.Gold else Color.White, maxLines = 1)
                                }
                            }
                        }
                    }

                    1 -> { // TEXT & ANIMATION
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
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
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.Refresh, null, tint = GlassPalette.Gold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Next Quote", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showTextDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Edit, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Edit Text", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text("TEXT ANIMATION", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            ReelAnimation.entries.forEach { anim ->
                                FilterChip(
                                    selected = animation == anim,
                                    onClick = { animation = anim; progress = 0f; isPlaying = true },
                                    colors = glassChipColors(),
                                    label = { Text(anim.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                )
                            }
                        }

                        Text("TEXT VERTICAL POSITION", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                        Slider(
                            value = textYOffset,
                            onValueChange = { textYOffset = it },
                            valueRange = -0.16f..0.16f,
                            colors = SliderDefaults.colors(thumbColor = GlassPalette.Gold, activeTrackColor = GlassPalette.Gold),
                        )

                        Text("FONT", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("tiro" to "Tiro Hindi", "kalam" to "Kalam", "poppins" to "Poppins", "serif_bold" to "Serif").forEach { (id, label) ->
                                FilterChip(
                                    selected = fontId == id,
                                    onClick = { fontId = id },
                                    colors = glassChipColors(),
                                    label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                                )
                            }
                        }
                    }

                    2 -> { // AUDIO / MUSIC
                        Text("BACKGROUND MUSIC / AUDIO (.m4a / .aac / .mp4)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = {
                                    onExternalAction(true)
                                    audioPicker.launch(arrayOf("audio/*"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color.Black),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.LibraryMusic, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (audioUriString.isBlank()) "Pick Audio File" else "Change Audio", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            if (audioUriString.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { audioUriString = ""; audioName = "" },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Remove", color = GlassPalette.Rose, fontSize = 12.sp)
                                }
                            }
                        }
                        if (audioName.isNotBlank()) {
                            Text("Selected: $audioName ✓", color = GlassPalette.Emerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            Text("Audio is muxed directly into the exported 9:16 MP4.", color = GlassPalette.TextMuted, fontSize = 11.5.sp)
                        }
                    }

                    3 -> { // FILTERS
                        Text("COLOR GRADING & FILTERS", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            ReelFilter.entries.forEach { flt ->
                                FilterChip(
                                    selected = filter == flt,
                                    onClick = { filter = flt },
                                    colors = glassChipColors(),
                                    label = { Text(flt.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                )
                            }
                        }
                    }

                    else -> { // DURATION & OVERLAYS
                        Text("DURATION", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 7, 10, 12).forEach { sec ->
                                FilterChip(
                                    selected = durationSec == sec,
                                    onClick = { durationSec = sec; progress = 0f; isPlaying = true },
                                    colors = glassChipColors(),
                                    label = { Text("${sec}s", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                )
                            }
                        }
                        Text("OVERLAYS & SIGNATURE", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = showLogo, onClick = { showLogo = !showLogo }, colors = glassChipColors(), label = { Text("Logo", fontSize = 11.5.sp) })
                            FilterChip(selected = showWatermark, onClick = { showWatermark = !showWatermark }, colors = glassChipColors(), label = { Text("@handle", fontSize = 11.5.sp) })
                            FilterChip(selected = showSignature, onClick = { showSignature = !showSignature }, colors = glassChipColors(), label = { Text("Pen Sign", fontSize = 11.5.sp) })
                            FilterChip(selected = showEndingCta, onClick = { showEndingCta = !showEndingCta }, colors = glassChipColors(), label = { Text("Follow CTA", fontSize = 11.5.sp) })
                            FilterChip(selected = showProgressBar, onClick = { showProgressBar = !showProgressBar }, colors = glassChipColors(), label = { Text("Bar", fontSize = 11.5.sp) })
                        }
                    }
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
                    label = { Text("Quote / Shayari Text") },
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

@Composable
private fun TimelineTrackRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.Default.ChevronRight, null, tint = Color(0x88FFFFFF), modifier = Modifier.size(16.dp))
    }
}
