package com.prernareels.studio.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prernareels.studio.data.*
import com.prernareels.studio.render.CardRenderer

private val TEXT_COLORS = listOf(
    0 to "Auto",
    0xFF2B211E.toInt() to "Ink",
    0xFF000000.toInt() to "Black",
    0xFFF6F0E6.toInt() to "Cream",
    0xFFE4B653.toInt() to "Gold",
    0xFF8B2E24.toInt() to "Wine",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    initialPost: PostItem,
    account: IgAccount,
    repo: StudioRepository,
    onPostChanged: (PostItem) -> Unit,
    onAccountLogoChanged: (String) -> Unit,
    onDelete: () -> Unit,
    onExternalPickerOpen: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    var draft by remember { mutableStateOf(initialPost) }
    var activeTool by remember { mutableIntStateOf(0) } // 0=Quote, 1=Design, 2=Logo, 3=Text, 4=Caption
    var currentAccount by remember(account) { mutableStateOf(account) }

    fun update(next: PostItem) {
        draft = next
        onPostChanged(next)
    }

    // Native Android Photo Picker for Custom LOGO upload
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onExternalPickerOpen(false)
        if (uri != null) {
            val saved = repo.savePickedImage(uri, "logos")
            if (saved != null) {
                currentAccount = currentAccount.copy(customLogoPath = saved)
                onAccountLogoChanged(saved)
                update(draft.copy(showLogo = true))
                Toast.makeText(ctx, "Custom logo uploaded ✓", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Native Android Photo Picker for Custom BACKGROUND photo
    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onExternalPickerOpen(false)
        if (uri != null) {
            val saved = repo.savePickedImage(uri, "bgs")
            if (saved != null) {
                update(draft.copy(customBgPath = saved))
                Toast.makeText(ctx, "Background photo applied ✓", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val previewBmp: Bitmap = remember(draft, currentAccount.customLogoPath, currentAccount.handle) {
        CardRenderer.render(ctx, draft, currentAccount, maxSize = 680)
    }

    fun copyCaption() {
        val full = "${draft.caption.trim()}\n\n${draft.hashtags.trim()}".trim()
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("caption", full))
        Toast.makeText(ctx, "Caption & hashtags copied ✓", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141210))
            .systemBarsPadding()
    ) {
        // Native Editor Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            Text(
                "Editor",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                val nextQ = repo.pickReplacement(draft.quoteId, draft.category)
                if (nextQ != null) {
                    val s = draft.captionStyleIdx + 1
                    val seed = draft.hashtagSeed + 1
                    update(
                        draft.copy(
                            quoteId = nextQ.id,
                            category = nextQ.category,
                            text = nextQ.text,
                            caption = repo.generateCaption(nextQ.text, nextQ.category, s, currentAccount.handle),
                            hashtags = repo.rotateTags(nextQ.category, currentAccount.handle, seed),
                            captionStyleIdx = s,
                            hashtagSeed = seed,
                        )
                    )
                    Toast.makeText(ctx, "New quote, caption & tags ✓", Toast.LENGTH_SHORT).show()
                }
            }) {
                Icon(Icons.Default.Refresh, "Regenerate", tint = Color(0xFFE4B653))
            }
            IconButton(onClick = {
                onDelete()
                onBack()
            }) {
                Icon(Icons.Default.DeleteOutline, "Delete", tint = Color(0xFFF0998D))
            }
            IconButton(onClick = {
                val hd = CardRenderer.render(ctx, draft, currentAccount, maxSize = 1080)
                val ok = CardRenderer.saveToGallery(ctx, hd, "prernareels_${System.currentTimeMillis()}")
                Toast.makeText(
                    ctx,
                    if (ok) "Saved HD PNG to Gallery (Pictures/PrernaReels) ✓" else "Could not save image",
                    Toast.LENGTH_SHORT
                ).show()
            }) {
                Icon(Icons.Default.SaveAlt, "Save to Gallery", tint = Color.White)
            }
            Spacer(Modifier.width(2.dp))
            Button(
                onClick = {
                    copyCaption()
                    onExternalPickerOpen(true)
                    val hd = CardRenderer.render(ctx, draft, currentAccount, maxSize = 1080)
                    val full = "${draft.caption.trim()}\n\n${draft.hashtags.trim()}".trim()
                    CardRenderer.sharePost(ctx, hd, full, "prernareels_${System.currentTimeMillis()}")
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE4B653), contentColor = Color(0xFF141210)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Post", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Spacer(Modifier.width(6.dp))
        }

        // Upper Live Canvas Stage (50% screen — real Canva/InShot feel!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f)
                .background(Color(0xFF1D1A17))
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = previewBmp.asImageBitmap(),
                contentDescription = "Live Post Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
            )
        }

        // Lower Native Tabbed Tool Panel (50% screen)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f),
            color = Color(0xFFFCFAF6),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(Modifier.fillMaxSize()) {
                val tabs = listOf(
                    Triple("Quote", Icons.Default.FormatQuote, 0),
                    Triple("Design", Icons.Default.Wallpaper, 1),
                    Triple("Logo", Icons.Default.Badge, 2),
                    Triple("Text", Icons.Default.TextFields, 3),
                    Triple("Caption", Icons.Default.Subject, 4),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF3EFE8))
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    tabs.forEach { (label, icon, idx) ->
                        val sel = activeTool == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) Color(0xFF141210) else Color.Transparent)
                                .clickable { activeTool = idx }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(icon, label, tint = if (sel) Color(0xFFE4B653) else Color(0xFF5A5147), modifier = Modifier.size(19.dp))
                            Text(
                                label,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) Color.White else Color(0xFF5A5147)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (activeTool) {
                        0 -> { // QUOTE
                            OutlinedTextField(
                                value = draft.text,
                                onValueChange = { update(draft.copy(text = it)) },
                                label = { Text("Hindi Quote / Shayari") },
                                minLines = 3,
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = draft.author,
                                onValueChange = { update(draft.copy(author = it)) },
                                label = { Text("Author / Signature (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("Canvas Ratio", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF6B6054))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CardFormat.entries.forEach { f ->
                                    FilterChip(
                                        selected = draft.formatId == f.id,
                                        onClick = { update(draft.copy(formatId = f.id)) },
                                        label = { Text(f.label, fontWeight = FontWeight.Bold) },
                                    )
                                }
                            }
                        }

                        1 -> { // DESIGN
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        onExternalPickerOpen(true)
                                        bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF141210)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Upload Photo")
                                }
                                if (draft.customBgPath.isNotBlank()) {
                                    OutlinedButton(onClick = { update(draft.copy(customBgPath = "", bgDim = 0f)) }) {
                                        Text("Remove")
                                    }
                                }
                            }
                            Text("Signature Templates", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF6B6054))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                kTemplates.forEach { tpl ->
                                    val sel = draft.customBgPath.isBlank() && draft.templateId == tpl.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(74.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(if (sel) 2.dp else 1.dp, if (sel) Color(0xFF141210) else Color(0x22000000), RoundedCornerShape(10.dp))
                                            .clickable { update(draft.copy(templateId = tpl.id, customBgPath = "")) }
                                            .padding(4.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(tpl.drawableRes),
                                            contentDescription = tpl.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(62.dp).clip(RoundedCornerShape(7.dp))
                                        )
                                        Text(tpl.name, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                            Text("Background Brightness / Overlay", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Slider(
                                value = draft.bgDim,
                                onValueChange = { update(draft.copy(bgDim = it)) },
                                valueRange = -0.55f..0.45f,
                            )
                        }

                        2 -> { // LOGO (Corner position + Upload custom logo!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Show Logo on Post", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Switch(checked = draft.showLogo, onCheckedChange = { update(draft.copy(showLogo = it)) })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        onExternalPickerOpen(true)
                                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF141210)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.Upload, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Upload New Logo")
                                }
                                if (currentAccount.customLogoPath.isNotBlank()) {
                                    OutlinedButton(onClick = {
                                        currentAccount = currentAccount.copy(customLogoPath = "")
                                        onAccountLogoChanged("")
                                        Toast.makeText(ctx, "Reset to default PrernaReels logo", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Text("Reset")
                                    }
                                }
                            }
                            Text("Logo Corner Position", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF6B6054))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LogoPosition.entries.forEach { pos ->
                                    FilterChip(
                                        selected = draft.logoPos == pos,
                                        onClick = { update(draft.copy(logoPos = pos)) },
                                        label = { Text(pos.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Shape:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B6054))
                                LogoShape.entries.forEach { sh ->
                                    FilterChip(
                                        selected = draft.logoShape == sh,
                                        onClick = { update(draft.copy(logoShape = sh)) },
                                        label = { Text(sh.label, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Text("Logo Size (${(draft.logoSize * 100).toInt()}%)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Slider(
                                value = draft.logoSize,
                                onValueChange = { update(draft.copy(logoSize = it)) },
                                valueRange = 0.6f..1.55f,
                            )
                        }

                        3 -> { // TEXT
                            Text("Font Style", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF6B6054))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("serif" to "Serif", "serif_bold" to "Bold", "italic" to "Italic", "sans" to "Modern").forEach { (id, label) ->
                                    FilterChip(
                                        selected = draft.fontId == id,
                                        onClick = { update(draft.copy(fontId = id)) },
                                        label = { Text(label, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Text("Text Color", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF6B6054))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TEXT_COLORS.forEach { (colorInt, label) ->
                                    val sel = draft.textColorInt == colorInt
                                    FilterChip(
                                        selected = sel,
                                        onClick = { update(draft.copy(textColorInt = colorInt)) },
                                        label = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (colorInt != 0) {
                                                    Box(
                                                        Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(colorInt))
                                                            .border(1.dp, Color.Gray, CircleShape)
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                }
                                                Text(label, fontSize = 12.sp)
                                            }
                                        },
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Align:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B6054))
                                IconToggleButton(checked = draft.align == "left", onCheckedChange = { update(draft.copy(align = "left")) }) {
                                    Icon(Icons.AutoMirrored.Filled.FormatAlignLeft, "Left")
                                }
                                IconToggleButton(checked = draft.align == "center", onCheckedChange = { update(draft.copy(align = "center")) }) {
                                    Icon(Icons.Default.FormatAlignCenter, "Center")
                                }
                                IconToggleButton(checked = draft.align == "right", onCheckedChange = { update(draft.copy(align = "right")) }) {
                                    Icon(Icons.AutoMirrored.Filled.FormatAlignRight, "Right")
                                }
                                Spacer(Modifier.weight(1f))
                                FilterChip(selected = draft.showQuoteMark, onClick = { update(draft.copy(showQuoteMark = !draft.showQuoteMark)) }, label = { Text("“ Quote") })
                                FilterChip(selected = draft.showWatermark, onClick = { update(draft.copy(showWatermark = !draft.showWatermark)) }, label = { Text("@handle") })
                            }
                            Text("Text Size (${(draft.textSizeScale * 100).toInt()}%)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Slider(value = draft.textSizeScale, onValueChange = { update(draft.copy(textSizeScale = it)) }, valueRange = 0.7f..1.4f)
                            Text("Line Spacing (${String.format("%.2f", draft.lineSpacing)}x)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Slider(value = draft.lineSpacing, onValueChange = { update(draft.copy(lineSpacing = it)) }, valueRange = 1.0f..1.8f)
                        }

                        4 -> { // CAPTION & HASHTAGS
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Instagram Caption", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Row {
                                    TextButton(onClick = {
                                        val s = (draft.captionStyleIdx + 1) % 4
                                        update(draft.copy(caption = repo.generateCaption(draft.text, draft.category, s, currentAccount.handle), captionStyleIdx = s))
                                    }) {
                                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("New Caption")
                                    }
                                    TextButton(onClick = { copyCaption() }) {
                                        Text("Copy All")
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = draft.caption,
                                onValueChange = { update(draft.copy(caption = it)) },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Hashtags", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Row {
                                    TextButton(onClick = {
                                        val seed = draft.hashtagSeed + 1
                                        update(draft.copy(hashtags = repo.rotateTags(draft.category, currentAccount.handle, seed), hashtagSeed = seed))
                                    }) { Text("New Tags") }
                                    TextButton(onClick = {
                                        update(draft.copy(hashtags = repo.optimizeTags(draft.hashtags, draft.category, currentAccount.handle)))
                                    }) { Text("Optimize") }
                                }
                            }
                            OutlinedTextField(
                                value = draft.hashtags,
                                onValueChange = { update(draft.copy(hashtags = it)) },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
