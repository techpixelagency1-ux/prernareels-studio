package com.prernareels.studio.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material.icons.filled.*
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
import com.prernareels.studio.data.*
import com.prernareels.studio.render.CardRenderer

private val TEXT_COLORS = listOf(
    0 to "Auto",
    0xFF2B211E.toInt() to "Ink",
    0xFF000000.toInt() to "Black",
    0xFFF6F0E6.toInt() to "Cream",
    0xFFFFD60A.toInt() to "Gold",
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
    // Handle Android Back press cleanly: return to Home studio instead of closing app!
    BackHandler { onBack() }

    val ctx = LocalContext.current
    var draft by remember { mutableStateOf(initialPost) }
    var activeTool by remember { mutableIntStateOf(0) } // 0=Quote, 1=Design, 2=Logo, 3=Text, 4=Caption
    var currentAccount by remember(account) { mutableStateOf(account) }

    fun update(next: PostItem) {
        draft = next
        onPostChanged(next)
    }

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

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            // Floating Glass Editor Top Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0x2E8B5CF6), Color(0x2A0B0714))))
                    .border(1.dp, GlassPalette.GlassBorder, RoundedCornerShape(20.dp))
                    .height(50.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                }
                Text(
                    "Post Editor",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val nextQ = repo.pickReplacementFor(currentAccount, draft.quoteId)
                    if (nextQ != null) {
                        val s = draft.captionStyleIdx + 1
                        val seed = draft.hashtagSeed + 1
                        update(
                            draft.copy(
                                quoteId = nextQ.id,
                                category = nextQ.category,
                                text = nextQ.text,
                                caption = repo.generateCaptionFor(currentAccount, nextQ.text, nextQ.category, s),
                                hashtags = repo.rotateTagsFor(currentAccount, nextQ.category, seed),
                                captionStyleIdx = s,
                                hashtagSeed = seed,
                            )
                        )
                        Toast.makeText(ctx, "New post for ${currentAccount.handle} ✓", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Default.Refresh, "Regenerate", tint = GlassPalette.Gold)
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
                        if (ok) "Saved HD PNG to Gallery ✓" else "Could not save image",
                        Toast.LENGTH_SHORT
                    ).show()
                }) {
                    Icon(Icons.Default.SaveAlt, "Save to Gallery", tint = Color.White)
                }
                Button(
                    onClick = {
                        copyCaption()
                        onExternalPickerOpen(true)
                        val hd = CardRenderer.render(ctx, draft, currentAccount, maxSize = 1080)
                        val full = "${draft.caption.trim()}\n\n${draft.hashtags.trim()}".trim()
                        CardRenderer.sharePost(ctx, hd, full, "prernareels_${System.currentTimeMillis()}")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassPalette.Gold,
                        contentColor = Color(0xFF0A0710),
                    ),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(Icons.Default.Share, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Post", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                }
                Spacer(Modifier.width(6.dp))
            }

            // Upper Live Canvas Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.49f)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, GlassPalette.GlassBorder, RoundedCornerShape(16.dp))
                        .background(Color(0x33000000))
                        .padding(4.dp)
                ) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = "Live Post Preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }

            // Lower Dark Frosted Glass Tool Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.51f)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xEE140C24), Color(0xF708050E))
                        )
                    )
                    .border(
                        1.dp,
                        GlassPalette.GlassBorder,
                        RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    )
            ) {
                val tabs = listOf(
                    Triple("Quote", Icons.Default.FormatQuote, 0),
                    Triple("Design", Icons.Default.Wallpaper, 1),
                    Triple("Logo", Icons.Default.Badge, 2),
                    Triple("Text", Icons.Default.TextFields, 3),
                    Triple("Caption", Icons.AutoMirrored.Filled.Subject, 4),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x224C1D95))
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    tabs.forEach { (label, icon, idx) ->
                        val sel = activeTool == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (sel) Brush.linearGradient(
                                        listOf(Color(0x4DFFCD00), Color(0x388B5CF6))
                                    ) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .border(
                                    if (sel) 1.dp else 0.dp,
                                    if (sel) Color(0x80FFD60A) else Color.Transparent,
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable { activeTool = idx }
                                .padding(horizontal = 13.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                icon,
                                label,
                                tint = if (sel) GlassPalette.Gold else Color(0xAAFFFFFF),
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                label,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) GlassPalette.Gold else Color(0xAAFFFFFF),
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
                                colors = glassTextFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = draft.author,
                                onValueChange = { update(draft.copy(author = it)) },
                                label = { Text("Author / Signature (Optional)") },
                                singleLine = true,
                                colors = glassTextFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("CANVAS RATIO", fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CardFormat.entries.forEach { f ->
                                    FilterChip(
                                        selected = draft.formatId == f.id,
                                        onClick = { update(draft.copy(formatId = f.id)) },
                                        colors = glassChipColors(),
                                        label = { Text(f.label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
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
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GlassPalette.Gold,
                                        contentColor = Color(0xFF0A0710),
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Upload Photo", fontWeight = FontWeight.Bold)
                                }
                                if (draft.customBgPath.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { update(draft.copy(customBgPath = "", bgDim = 0f)) },
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Text("Remove", color = Color.White)
                                    }
                                }
                            }
                            Text("SIGNATURE TEMPLATES", fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                kTemplates.forEach { tpl ->
                                    val sel = draft.customBgPath.isBlank() && draft.templateId == tpl.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(78.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (sel) Color(0x36FFD60A) else Color(0x224C1D95))
                                            .border(
                                                if (sel) 2.dp else 1.dp,
                                                if (sel) GlassPalette.Gold else Color(0x24FFFFFF),
                                                RoundedCornerShape(12.dp),
                                            )
                                            .clickable { update(draft.copy(templateId = tpl.id, customBgPath = "")) }
                                            .padding(5.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(tpl.drawableRes),
                                            contentDescription = tpl.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            tpl.name,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (sel) GlassPalette.Gold else Color.White,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            Text("Background Brightness / Overlay", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GlassPalette.TextPrimary)
                            Slider(
                                value = draft.bgDim,
                                onValueChange = { update(draft.copy(bgDim = it)) },
                                valueRange = -0.55f..0.45f,
                                colors = SliderDefaults.colors(
                                    thumbColor = GlassPalette.Gold,
                                    activeTrackColor = GlassPalette.Gold,
                                    inactiveTrackColor = Color(0x33FFFFFF),
                                ),
                            )
                        }

                        2 -> { // LOGO (Corner position + Upload custom logo!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Show Logo on Post", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                                Switch(
                                    checked = draft.showLogo,
                                    onCheckedChange = { update(draft.copy(showLogo = it)) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF0A0710),
                                        checkedTrackColor = GlassPalette.Gold,
                                    ),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        onExternalPickerOpen(true)
                                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GlassPalette.Gold,
                                        contentColor = Color(0xFF0A0710),
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.Upload, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Upload New Logo", fontWeight = FontWeight.Bold)
                                }
                                if (currentAccount.customLogoPath.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            currentAccount = currentAccount.copy(customLogoPath = "")
                                            onAccountLogoChanged("")
                                            Toast.makeText(ctx, "Reset to default logo", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Text("Reset", color = Color.White)
                                    }
                                }
                            }
                            Text("LOGO CORNER POSITION", fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LogoPosition.entries.forEach { pos ->
                                    FilterChip(
                                        selected = draft.logoPos == pos,
                                        onClick = { update(draft.copy(logoPos = pos)) },
                                        colors = glassChipColors(),
                                        label = { Text(pos.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Shape:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                                LogoShape.entries.forEach { sh ->
                                    FilterChip(
                                        selected = draft.logoShape == sh,
                                        onClick = { update(draft.copy(logoShape = sh)) },
                                        colors = glassChipColors(),
                                        label = { Text(sh.label, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Text("Logo Size (${(draft.logoSize * 100).toInt()}%)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Slider(
                                value = draft.logoSize,
                                onValueChange = { update(draft.copy(logoSize = it)) },
                                valueRange = 0.6f..1.55f,
                                colors = SliderDefaults.colors(
                                    thumbColor = GlassPalette.Gold,
                                    activeTrackColor = GlassPalette.Gold,
                                    inactiveTrackColor = Color(0x33FFFFFF),
                                ),
                            )
                        }

                        3 -> { // TEXT
                            Text("FONT STYLE", fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(
                                    "tiro" to "Tiro Hindi",
                                    "kalam" to "Kalam",
                                    "poppins" to "Poppins",
                                    "serif_bold" to "Serif Bold",
                                    "italic" to "Italic",
                                ).forEach { (id, label) ->
                                    FilterChip(
                                        selected = draft.fontId == id,
                                        onClick = { update(draft.copy(fontId = id)) },
                                        colors = glassChipColors(),
                                        label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    )
                                }
                            }
                            Text("TEXT COLOR", fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TEXT_COLORS.forEach { (colorInt, label) ->
                                    val sel = draft.textColorInt == colorInt
                                    FilterChip(
                                        selected = sel,
                                        onClick = { update(draft.copy(textColorInt = colorInt)) },
                                        colors = glassChipColors(),
                                        label = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (colorInt != 0) {
                                                    Box(
                                                        Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(colorInt))
                                                            .border(1.dp, Color(0x88FFFFFF), CircleShape)
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                }
                                                Text(label, fontSize = 12.sp)
                                            }
                                        },
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            ) {
                                Text("Align:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                                IconToggleButton(checked = draft.align == "left", onCheckedChange = { update(draft.copy(align = "left")) }) {
                                    Icon(Icons.AutoMirrored.Filled.FormatAlignLeft, "Left", tint = if (draft.align == "left") GlassPalette.Gold else Color.White)
                                }
                                IconToggleButton(checked = draft.align == "center", onCheckedChange = { update(draft.copy(align = "center")) }) {
                                    Icon(Icons.Default.FormatAlignCenter, "Center", tint = if (draft.align == "center") GlassPalette.Gold else Color.White)
                                }
                                IconToggleButton(checked = draft.align == "right", onCheckedChange = { update(draft.copy(align = "right")) }) {
                                    Icon(Icons.AutoMirrored.Filled.FormatAlignRight, "Right", tint = if (draft.align == "right") GlassPalette.Gold else Color.White)
                                }
                                Spacer(Modifier.width(6.dp))
                                FilterChip(
                                    selected = draft.showQuoteMark,
                                    onClick = { update(draft.copy(showQuoteMark = !draft.showQuoteMark)) },
                                    colors = glassChipColors(),
                                    label = { Text("“ Quote", fontSize = 11.5.sp) },
                                )
                                FilterChip(
                                    selected = draft.showWatermark,
                                    onClick = { update(draft.copy(showWatermark = !draft.showWatermark)) },
                                    colors = glassChipColors(),
                                    label = { Text("@handle", fontSize = 11.5.sp) },
                                )
                                FilterChip(
                                    selected = draft.showSignature,
                                    onClick = { update(draft.copy(showSignature = !draft.showSignature)) },
                                    colors = glassChipColors(),
                                    label = { Text("Pen Sign", fontSize = 11.5.sp) },
                                )
                            }
                            Text("Text Size (${(draft.textSizeScale * 100).toInt()}%)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Slider(
                                value = draft.textSizeScale,
                                onValueChange = { update(draft.copy(textSizeScale = it)) },
                                valueRange = 0.7f..1.4f,
                                colors = SliderDefaults.colors(
                                    thumbColor = GlassPalette.Gold,
                                    activeTrackColor = GlassPalette.Gold,
                                    inactiveTrackColor = Color(0x33FFFFFF),
                                ),
                            )
                            Text("Line Spacing (${String.format("%.2f", draft.lineSpacing)}x)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Slider(
                                value = draft.lineSpacing,
                                onValueChange = { update(draft.copy(lineSpacing = it)) },
                                valueRange = 1.0f..1.8f,
                                colors = SliderDefaults.colors(
                                    thumbColor = GlassPalette.Gold,
                                    activeTrackColor = GlassPalette.Gold,
                                    inactiveTrackColor = Color(0x33FFFFFF),
                                ),
                            )
                        }

                        4 -> { // CAPTION & HASHTAGS
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Instagram Caption", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                Row {
                                    TextButton(onClick = {
                                        val s = (draft.captionStyleIdx + 1) % 4
                                        update(draft.copy(caption = repo.generateCaptionFor(currentAccount, draft.text, draft.category, s), captionStyleIdx = s))
                                    }) {
                                        Icon(Icons.Default.Refresh, null, tint = GlassPalette.Gold, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("New Caption", color = GlassPalette.Gold, fontSize = 12.sp)
                                    }
                                    TextButton(onClick = { copyCaption() }) {
                                        Text("Copy All", color = GlassPalette.Emerald, fontSize = 12.sp)
                                    }
                                }
                            }
                            val isEng = currentAccount.language.equals("english", ignoreCase = true) ||
                                currentAccount.niche in setOf("fitness", "business", "motivation_en", "quotes_en")
                            val hooks = if (isEng) kViralHooksEnglish else kViralHooksHindi
                            Text("1-TAP VIRAL HOOKS", fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.2.sp, color = GlassPalette.TextMuted)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                hooks.forEach { hk ->
                                    FilterChip(
                                        selected = draft.caption.startsWith(hk),
                                        onClick = {
                                            if (!draft.caption.startsWith(hk)) {
                                                update(draft.copy(caption = "$hk\n\n${draft.caption.trim()}".trim()))
                                                Toast.makeText(ctx, "Viral hook added ✓", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = glassChipColors(),
                                        label = { Text(hk.take(26) + if (hk.length > 26) "…" else "", fontSize = 11.sp) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draft.caption,
                                onValueChange = { update(draft.copy(caption = it)) },
                                minLines = 3,
                                colors = glassTextFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Hashtags", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                Row {
                                    TextButton(onClick = {
                                        val seed = draft.hashtagSeed + 1
                                        update(draft.copy(hashtags = repo.rotateTagsFor(currentAccount, draft.category, seed), hashtagSeed = seed))
                                    }) { Text("New Tags", color = GlassPalette.Gold, fontSize = 12.sp) }
                                    TextButton(onClick = {
                                        update(draft.copy(hashtags = repo.optimizeTags(draft.hashtags, draft.category, currentAccount.handle)))
                                    }) { Text("Optimize", color = GlassPalette.Emerald, fontSize = 12.sp) }
                                }
                            }
                            OutlinedTextField(
                                value = draft.hashtags,
                                onValueChange = { update(draft.copy(hashtags = it)) },
                                minLines = 2,
                                colors = glassTextFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
