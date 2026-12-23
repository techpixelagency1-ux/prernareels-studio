package com.prernareels.studio.ui

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prernareels.studio.R
import com.prernareels.studio.data.*
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun AnimatedSplashScreen(onFinished: () -> Unit) {
    val scale = remember { androidx.compose.animation.core.Animatable(0.68f) }
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }

    val pulse = rememberInfiniteTransition(label = "splashArc")
    val arc by pulse.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "arc",
    )

    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = spring(dampingRatio = 0.62f, stiffness = 240f))
        alpha.animateTo(1f, animationSpec = tween(520))
        delay(1000)
        onFinished()
    }

    Neo3DBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Neo3DCard(
                cornerRadius = 38.dp,
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(max = 360.dp)
                    .scale(scale.value),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 42.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NeoOrbMedallion(progressSweep = arc, size = 156.dp) {
                        Image(
                            painter = painterResource(R.drawable.brand_logo),
                            contentDescription = "PrernaReels Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .clip(CircleShape)
                        )
                    }
                    Spacer(Modifier.height(26.dp))
                    Text(
                        "PrernaReels",
                        color = NeoColors.TextPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        modifier = Modifier.alpha(alpha.value),
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "CREATOR STUDIO",
                        color = NeoColors.Yellow,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.8.sp,
                        modifier = Modifier.alpha(alpha.value),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Daily Post Studio · Create & Grow",
                        color = NeoColors.TextMuted,
                        fontSize = 12.5.sp,
                        modifier = Modifier.alpha(alpha.value),
                    )
                    Spacer(Modifier.height(26.dp))
                    NeoStepDots(total = 3, activeIndex = 0)
                }
            }

            Text(
                "v$APP_VERSION · Native Android Studio",
                color = Color(0x88A799C2),
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .alpha(alpha.value),
            )
        }
    }
}

private data class NicheOption(val id: String, val title: String, val subtitle: String, val sampleBio: String)

private val kNiches = listOf(
    NicheOption("shayari", "Hindi Shayari", "Dil & Zindagi", "हर एहसास के लिए सच्चे हिंदी अल्फ़ाज़ ✍️\nदैनिक शायरी • ज़िंदगी की बातें"),
    NicheOption("motivation", "Motivation", "Hustle & Growth", "रोज़ नई सोच, नई ऊर्जा 🚀\nDaily Motivation • Success Mindset"),
    NicheOption("dil", "Love & Feelings", "Emotions & Poetry", "जो बात दिल से निकलती है 🤍\nPoetry • Deep Quotes • Love Lines"),
    NicheOption("zindagi", "Life Lessons", "Truth & Wisdom", "वक़्त और तजुर्बे के सच्चे सबक़ 📌\nLife Quotes • Real Talks"),
)

@Composable
fun OnboardingSetupScreen(
    repo: StudioRepository,
    existingAccount: IgAccount?,
    canCancel: Boolean = false,
    onCancel: () -> Unit = {},
    onExternalPickerOpen: (Boolean) -> Unit,
    onComplete: (IgAccount) -> Unit,
) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current

    var topMode by remember { mutableIntStateOf(0) } // 0 = My Page, 1 = Quick Demo
    var step by remember { mutableIntStateOf(0) } // 0 = IG Link, 1 = Logo & Corner, 2 = Style & Goal
    var rawLink by remember { mutableStateOf(existingAccount?.handle ?: "") }
    var displayName by remember { mutableStateOf(existingAccount?.displayName ?: "") }
    var nameEdited by remember { mutableStateOf(!existingAccount?.displayName.isNullOrBlank()) }
    var nicheId by remember { mutableStateOf(existingAccount?.niche ?: "") }
    var customLogoPath by remember { mutableStateOf(existingAccount?.customLogoPath ?: "") }
    var logoPos by remember { mutableStateOf(existingAccount?.defaultLogoPos ?: LogoPosition.TOP_RIGHT) }
    var templateId by remember { mutableStateOf(existingAccount?.lockedTemplateId ?: "") }
    var dailyCount by remember { mutableIntStateOf(existingAccount?.dailyCount ?: 4) }

    val detected = remember(rawLink) { NicheEngine.detectFromHandle(rawLink) }
    val parsedHandle = detected.handle
    val activeNiche = remember(nicheId, detected.niche.id) {
        if (nicheId.isNotBlank()) NicheEngine.nicheById(nicheId) else detected.niche
    }
    val resolvedTemplateId = if (templateId.isNotBlank()) templateId else activeNiche.defaultTemplateId
    val cleanDisplayName = remember(displayName, nameEdited, detected.displayName) {
        when {
            nameEdited && displayName.isNotBlank() -> displayName.trim()
            detected.displayName.isNotBlank() -> detected.displayName
            else -> "Your Page"
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onExternalPickerOpen(false)
        if (uri != null) {
            val saved = repo.savePickedImage(uri, "logos")
            if (saved != null) {
                customLogoPath = saved
                Toast.makeText(ctx, "Logo added ✓", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler {
        when {
            step > 0 -> step -= 1
            canCancel -> onCancel()
            else -> Toast.makeText(ctx, "Tap the → arrow or switch to Demo to continue", Toast.LENGTH_SHORT).show()
        }
    }

    fun finishWithAccount(handle: String, name: String, skipDemo: Boolean = false) {
        val spec = activeNiche
        val finalHandle = handle.ifBlank { "@prernareels" }
        val finalName = if (skipDemo) "प्रेरणा रील्स" else name.ifBlank { NicheEngine.prettifyHandle(finalHandle) }
        val isPrerna = finalHandle.equals("@prernareels", ignoreCase = true)
        val finalNiche = if (isPrerna) NicheEngine.nicheById("shayari") else spec
        val newAcc = IgAccount(
            id = existingAccount?.takeIf { it.handle.equals(finalHandle, ignoreCase = true) }?.id
                ?: if (isPrerna) "prernareels-main" else "acc-${System.currentTimeMillis()}",
            displayName = finalName,
            handle = finalHandle,
            bio = if (isPrerna) finalNiche.defaultBio else spec.defaultBio,
            avatarColor = if (isPrerna) 0xFFFFD60A.toInt() else spec.accentColor,
            followers = if (isPrerna) (existingAccount?.followers ?: 44) else 0,
            following = if (isPrerna) (existingAccount?.following ?: 1) else 0,
            basePosts = if (isPrerna) (existingAccount?.basePosts ?: 50) else 0,
            lockDesign = true,
            lockedTemplateId = resolvedTemplateId,
            defaultLogoPos = logoPos,
            customLogoPath = customLogoPath,
            dailyCount = dailyCount,
            lastAutoDate = "",
            niche = finalNiche.id,
            language = finalNiche.language,
            pageUrl = detected.pageUrl,
        )
        onComplete(newAcc)
    }

    val pickedBmp = remember(customLogoPath) {
        if (customLogoPath.isNotBlank() && File(customLogoPath).exists()) {
            runCatching { BitmapFactory.decodeFile(customLogoPath) }.getOrNull()
        } else null
    }

    Neo3DBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // Top Back / Skip strip
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step > 0 || canCancel) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .neoRaised(cornerRadius = 20.dp, shadowBlur = 10.dp, offset = 3.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1A112C))
                                .border(1.dp, Color(0x448B5CF6), CircleShape)
                                .clickable { if (step > 0) step -= 1 else onCancel() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = NeoColors.Yellow, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Spacer(Modifier.size(40.dp))
                    }
                    TextButton(onClick = {
                        if (canCancel) onCancel()
                        else finishWithAccount("@prernareels", "प्रेरणा रील्स", skipDemo = true)
                    }) {
                        Text(if (canCancel) "Close" else "Skip", color = NeoColors.TextMuted, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Iconic Floating 3D Soft-UI Card matching reference design!
                Neo3DCard(
                    cornerRadius = 36.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 400.dp)
                        .weight(1f, fill = false),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Top Recessed Segmented Toggle ("My Page" | "Demo")
                        NeoSegmentedToggle(
                            leftLabel = "My Page",
                            rightLabel = "Demo",
                            selectedIndex = topMode,
                            onSelect = { idx ->
                                topMode = idx
                                if (idx == 1) {
                                    rawLink = "https://www.instagram.com/prernareels"
                                    displayName = "प्रेरणा रील्स"
                                    nicheId = "shayari"
                                    step = 0
                                }
                            },
                        )

                        Spacer(Modifier.height(22.dp))

                        // Centerpiece 3D Concave Ring + Orb Medallion
                        NeoOrbMedallion(
                            progressSweep = (step + 1) / 3f,
                            size = 132.dp,
                            onClick = {
                                if (step == 1) {
                                    onExternalPickerOpen(true)
                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            },
                        ) {
                            when {
                                step == 1 && pickedBmp != null -> Image(
                                    pickedBmp.asImageBitmap(),
                                    "Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().padding(4.dp).clip(CircleShape),
                                )
                                step == 1 -> Image(
                                    painterResource(R.drawable.brand_logo),
                                    "Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().padding(4.dp).clip(CircleShape),
                                )
                                step == 2 -> Icon(Icons.Default.AutoAwesome, null, tint = NeoColors.Yellow, modifier = Modifier.size(40.dp))
                                else -> Icon(Icons.Default.AlternateEmail, null, tint = NeoColors.Yellow, modifier = Modifier.size(42.dp))
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        AnimatedContent(
                            targetState = step,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                                        (slideOutHorizontally { -it / 3 } + fadeOut())
                                } else {
                                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                                        (slideOutHorizontally { it / 3 } + fadeOut())
                                }
                            },
                            label = "neoOnboardStep",
                        ) { s ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                when (s) {
                                    0 -> { // STEP 1 — INSTAGRAM PAGE LINK
                                        Text(
                                            if (topMode == 1) "Ready for Demo" else "Connect your page",
                                            color = NeoColors.TextPrimary,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Paste your Instagram link or @handle",
                                            color = NeoColors.TextMuted,
                                            fontSize = 12.5.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(20.dp))

                                        // Sunken 3D Pill Input mirroring the reference Email field
                                        NeoSunkenTextField(
                                            value = rawLink,
                                            onValueChange = { rawLink = it },
                                            label = "Instagram Link or @handle",
                                            placeholder = "instagram.com/yourpage",
                                            leadingIcon = {
                                                Icon(Icons.Default.Link, null, tint = NeoColors.Purple, modifier = Modifier.size(20.dp))
                                            },
                                            imeAction = ImeAction.Next,
                                        )
                                        if (parsedHandle.isNotBlank()) {
                                            Spacer(Modifier.height(8.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(Color(0x2834C78A))
                                                    .border(1.dp, Color(0x6634C78A), RoundedCornerShape(99.dp))
                                                    .padding(horizontal = 11.dp, vertical = 4.dp),
                                            ) {
                                                Icon(Icons.Default.CheckCircle, null, tint = GlassPalette.Emerald, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text("Detected: $parsedHandle", color = GlassPalette.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        NeoSunkenTextField(
                                            value = if (nameEdited) displayName else detected.displayName,
                                            onValueChange = {
                                                displayName = it
                                                nameEdited = true
                                            },
                                            label = "Display Name (Auto-formatted)",
                                            placeholder = "e.g. Empower Her Fitness Hub",
                                            leadingIcon = {
                                                Icon(Icons.Default.Badge, null, tint = NeoColors.Yellow, modifier = Modifier.size(19.dp))
                                            },
                                            imeAction = ImeAction.Done,
                                            onDone = { focus.clearFocus() },
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            NicheEngine.allNiches.forEach { n ->
                                                FilterChip(
                                                    selected = activeNiche.id == n.id,
                                                    onClick = { nicheId = n.id },
                                                    colors = glassChipColors(),
                                                    label = { Text(n.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                                                )
                                            }
                                        }
                                    }

                                    1 -> { // STEP 2 — LOGO & CORNER PLACEMENT
                                        Text(
                                            "Your Brand Logo",
                                            color = NeoColors.TextPrimary,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Tap the 3D orb or button to upload logo",
                                            color = NeoColors.TextMuted,
                                            fontSize = 12.5.sp,
                                        )
                                        Spacer(Modifier.height(16.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = {
                                                    onExternalPickerOpen(true)
                                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = NeoColors.Purple, contentColor = Color.White),
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier.weight(1f).height(46.dp),
                                            ) {
                                                Icon(Icons.Default.Upload, null, modifier = Modifier.size(17.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Upload Logo", fontWeight = FontWeight.Bold)
                                            }
                                            if (customLogoPath.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = { customLogoPath = "" },
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier.height(46.dp),
                                                ) {
                                                    Text("Reset", color = NeoColors.Yellow)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            "CORNER POSITION",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.6.sp,
                                            color = NeoColors.TextMuted,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            LogoPosition.entries.forEach { pos ->
                                                FilterChip(
                                                    selected = logoPos == pos,
                                                    onClick = { logoPos = pos },
                                                    colors = glassChipColors(),
                                                    label = { Text(pos.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                                )
                                            }
                                        }
                                    }

                                    2 -> { // STEP 3 — FEED STYLE & DAILY GOAL
                                        Text(
                                            "Pick Your Look",
                                            color = NeoColors.TextPrimary,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Consistent posts grow ${parsedHandle.ifBlank { "@yourpage" }} faster",
                                            color = NeoColors.TextMuted,
                                            fontSize = 12.5.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            kTemplates.forEach { tpl ->
                                                val sel = resolvedTemplateId == tpl.id
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .width(86.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(if (sel) Color(0x33FFD60A) else Color(0x284C1D95))
                                                        .border(if (sel) 2.dp else 1.dp, if (sel) NeoColors.Yellow else Color(0x338B5CF6), RoundedCornerShape(14.dp))
                                                        .clickable { templateId = tpl.id }
                                                        .padding(6.dp),
                                                ) {
                                                    Image(
                                                        painter = painterResource(tpl.drawableRes),
                                                        contentDescription = tpl.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(68.dp).clip(RoundedCornerShape(9.dp)),
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        tpl.name,
                                                        color = if (sel) NeoColors.Yellow else Color.White,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            "DAILY POST GOAL",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.6.sp,
                                            color = NeoColors.TextMuted,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                        ) {
                                            listOf(1, 2, 4, 6, 10).forEach { c ->
                                                val sel = dailyCount == c
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .then(if (sel) Modifier.neoRaised(14.dp, 8.dp, 3.dp, Color(0x44FFD60A)) else Modifier)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(if (sel) NeoColors.Yellow else Color(0x224C1D95))
                                                        .border(1.dp, if (sel) NeoColors.Yellow else Color(0x448B5CF6), RoundedCornerShape(14.dp))
                                                        .clickable { dailyCount = c },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        "$c",
                                                        color = if (sel) Color(0xFF0A0612) else Color.White,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(22.dp))
                        NeoStepDots(total = 3, activeIndex = step)
                        Spacer(Modifier.height(20.dp))

                        // Iconic Floating 3D Circular Arrow Button at bottom center!
                        NeoCircleArrowButton(
                            icon = if (step < 2) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Check,
                            contentDescription = if (step < 2) "Next" else "Finish Setup",
                            onClick = {
                                focus.clearFocus()
                                when (step) {
                                    0 -> {
                                        if (parsedHandle.isBlank()) {
                                            Toast.makeText(ctx, "Enter your Instagram link or tap Demo", Toast.LENGTH_SHORT).show()
                                            return@NeoCircleArrowButton
                                        }
                                        step = 1
                                    }
                                    1 -> step = 2
                                    2 -> finishWithAccount(parsedHandle, cleanDisplayName)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeoSunkenTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: @Composable () -> Unit,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) {
    NeoSunkenBox(
        cornerRadius = 26.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leadingIcon()
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = NeoColors.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(1.dp))
                Box {
                    if (value.isEmpty()) {
                        Text(placeholder, color = Color(0x66A799C2), fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = NeoColors.TextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        cursorBrush = SolidColor(NeoColors.Yellow),
                        keyboardOptions = KeyboardOptions(imeAction = imeAction),
                        keyboardActions = KeyboardActions(onDone = { onDone() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun glassTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color(0xFFEBE5DC),
    focusedBorderColor = GlassPalette.Gold,
    unfocusedBorderColor = Color(0x368B5CF6),
    focusedLabelColor = GlassPalette.Gold,
    unfocusedLabelColor = GlassPalette.TextMuted,
    cursorColor = GlassPalette.Gold,
    focusedContainerColor = Color(0x286D28D9),
    unfocusedContainerColor = Color(0x2A0B0714),
    focusedPlaceholderColor = Color(0x66FFFFFF),
    unfocusedPlaceholderColor = Color(0x55FFFFFF),
)

@Composable
fun glassChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = Color(0x283B1B6E),
    labelColor = Color(0xFFE6DFF2),
    selectedContainerColor = Color(0x40FFD60A),
    selectedLabelColor = GlassPalette.Gold,
    iconColor = GlassPalette.TextMuted,
    selectedLeadingIconColor = GlassPalette.Gold,
)
