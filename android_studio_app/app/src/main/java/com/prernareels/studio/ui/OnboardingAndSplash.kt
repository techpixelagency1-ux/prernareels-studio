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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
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
    var started by remember { mutableStateOf(false) }
    val scale = remember { androidx.compose.animation.core.Animatable(0.65f) }
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ringScale",
    )

    LaunchedEffect(Unit) {
        started = true
        scale.animateTo(1f, animationSpec = spring(dampingRatio = 0.62f, stiffness = 260f))
        alpha.animateTo(1f, animationSpec = tween(550))
        delay(950)
        onFinished()
    }

    GlassBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    // Ambient glowing halo behind logo
                    Box(
                        modifier = Modifier
                            .size(146.dp)
                            .scale(ringScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0x66FFD60A), Color(0x4A8B5CF6), Color.Transparent)
                                )
                            )
                    )
                    // Glass emblem container
                    Box(
                        modifier = Modifier
                            .size(108.dp)
                            .scale(scale.value)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(GlassPalette.Gold, GlassPalette.Rose)
                                )
                            )
                            .padding(3.5.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.brand_logo),
                            contentDescription = "PrernaReels Studio Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))

                Text(
                    text = "PrernaReels",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.alpha(alpha.value.coerceAtLeast(if (started) 0.35f else 0f)),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "DAILY INSTAGRAM POST STUDIO",
                    color = GlassPalette.Gold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.2.sp,
                    modifier = Modifier.alpha(alpha.value),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Create · Brand · Schedule · Grow",
                    color = GlassPalette.TextMuted,
                    fontSize = 13.5.sp,
                    modifier = Modifier.alpha(alpha.value),
                )

                Spacer(Modifier.height(40.dp))
                LinearProgressIndicator(
                    color = GlassPalette.Gold,
                    trackColor = Color(0x286D28D9),
                    modifier = Modifier
                        .width(128.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .alpha(alpha.value),
                )
            }

            Text(
                text = "v$APP_VERSION · Native Android Studio",
                color = Color(0x66FFFFFF),
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp)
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

    var step by remember { mutableIntStateOf(0) } // 0=IG Link, 1=Logo & Corner, 2=Style & Goal
    var rawLink by remember { mutableStateOf(existingAccount?.handle ?: "") }
    var displayName by remember { mutableStateOf(existingAccount?.displayName ?: "") }
    var nicheId by remember { mutableStateOf("shayari") }
    var customLogoPath by remember { mutableStateOf(existingAccount?.customLogoPath ?: "") }
    var logoPos by remember { mutableStateOf(existingAccount?.defaultLogoPos ?: LogoPosition.TOP_RIGHT) }
    var templateId by remember { mutableStateOf(existingAccount?.lockedTemplateId ?: "torn_blush") }
    var dailyCount by remember { mutableIntStateOf(existingAccount?.dailyCount ?: 4) }

    val parsedHandle = remember(rawLink) { StudioRepository.parseInstagramHandle(rawLink) }
    val cleanDisplayName = remember(displayName, parsedHandle) {
        when {
            displayName.isNotBlank() -> displayName.trim()
            parsedHandle.equals("@prernareels", ignoreCase = true) -> "प्रेरणा रील्स"
            parsedHandle.isNotBlank() -> parsedHandle.removePrefix("@")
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

    // Proper Back Press inside Onboarding!
    BackHandler {
        when {
            step > 0 -> step -= 1
            canCancel -> onCancel()
            else -> Toast.makeText(ctx, "Finish setup or tap Skip to continue", Toast.LENGTH_SHORT).show()
        }
    }

    fun finishWithAccount(handle: String, name: String, skipDemo: Boolean = false) {
        val niche = kNiches.firstOrNull { it.id == nicheId } ?: kNiches.first()
        val finalHandle = handle.ifBlank { "@prernareels" }
        val finalName = if (skipDemo) "प्रेरणा रील्स" else name.ifBlank { finalHandle.removePrefix("@") }
        val isPrerna = finalHandle.equals("@prernareels", ignoreCase = true)
        val newAcc = IgAccount(
            id = existingAccount?.takeIf { it.handle.equals(finalHandle, ignoreCase = true) }?.id
                ?: if (isPrerna) "prernareels-main" else "acc-${System.currentTimeMillis()}",
            displayName = finalName,
            handle = finalHandle,
            bio = if (isPrerna) {
                "हर एहसास, हर सफ़र के लिए सच्चे हिंदी अल्फ़ाज़ ✍️\nदैनिक प्रेरणा • शायरी • जीवन की बातें"
            } else {
                niche.sampleBio
            },
            avatarColor = if (isPrerna) 0xFFFFD60A.toInt() else 0xFF7C3AED.toInt(),
            followers = if (isPrerna) (existingAccount?.followers ?: 44) else 0,
            following = if (isPrerna) (existingAccount?.following ?: 1) else 0,
            basePosts = if (isPrerna) (existingAccount?.basePosts ?: 50) else 0,
            lockDesign = true,
            lockedTemplateId = templateId,
            defaultLogoPos = logoPos,
            customLogoPath = customLogoPath,
            dailyCount = dailyCount,
            lastAutoDate = "",
        )
        onComplete(newAcc)
    }

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            // Top bar with Back / Step indicator / Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (step > 0 || canCancel) {
                    IconButton(
                        onClick = { if (step > 0) step -= 1 else onCancel() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x1CFFFFFF))
                            .border(1.dp, GlassPalette.GlassBorder, CircleShape)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "Back",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.size(40.dp))
                }

                // Step progress dots
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { i ->
                        val active = i == step
                        val done = i < step
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 28.dp else 10.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    when {
                                        active -> GlassPalette.Gold
                                        done -> Color(0xAA34C78A)
                                        else -> Color(0x33FFFFFF)
                                    }
                                )
                        )
                    }
                }

                TextButton(
                    onClick = {
                        if (canCancel) onCancel()
                        else finishWithAccount("@prernareels", "प्रेरणा रील्स", skipDemo = true)
                    }
                ) {
                    Text(
                        if (canCancel) "Close" else "Skip",
                        color = GlassPalette.TextMuted,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Animated Step Body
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
                label = "onboardingStep",
                modifier = Modifier.weight(1f),
            ) { s ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    when (s) {
                        0 -> { // STEP 1 — INSTAGRAM PAGE LINK & NICHE
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(listOf(Color(0x4DFFCD00), Color(0x448B5CF6)))
                                    )
                                    .border(1.dp, GlassPalette.GlassBorder, RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Link, null, tint = GlassPalette.Gold, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "Connect your\nInstagram Page",
                                color = Color.White,
                                fontSize = 28.sp,
                                lineHeight = 33.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Paste your Instagram profile link or @username. Every generated post, watermark & hashtag will match your page.",
                                color = GlassPalette.TextMuted,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                            )
                            Spacer(Modifier.height(20.dp))

                            GlassCard(strong = true, radius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    OutlinedTextField(
                                        value = rawLink,
                                        onValueChange = { rawLink = it },
                                        label = { Text("Instagram Link or @handle") },
                                        placeholder = { Text("instagram.com/yourpage") },
                                        leadingIcon = { Icon(Icons.Default.AlternateEmail, null, tint = GlassPalette.Gold) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        colors = glassTextFieldColors(),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (parsedHandle.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(Color(0x2834C78A))
                                                .border(1.dp, Color(0x6634C78A), RoundedCornerShape(99.dp))
                                                .padding(horizontal = 12.dp, vertical = 5.dp),
                                        ) {
                                            Icon(Icons.Default.CheckCircle, null, tint = GlassPalette.Emerald, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "Page detected: $parsedHandle",
                                                color = GlassPalette.Emerald,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it },
                                        label = { Text("Page Display Name (Optional)") },
                                        placeholder = { Text("e.g. प्रेरणा रील्स") },
                                        leadingIcon = { Icon(Icons.Default.Badge, null, tint = GlassPalette.TextMuted) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                                        colors = glassTextFieldColors(),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            Text(
                                "SELECT YOUR PAGE NICHE",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                color = GlassPalette.TextMuted,
                                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                kNiches.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEach { n ->
                                            val sel = nicheId == n.id
                                            GlassCard(
                                                strong = sel,
                                                radius = 16.dp,
                                                onClick = { nicheId = n.id },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .then(
                                                        if (sel) Modifier.border(
                                                            1.5.dp,
                                                            GlassPalette.Gold,
                                                            RoundedCornerShape(16.dp)
                                                        ) else Modifier
                                                    ),
                                            ) {
                                                Column(Modifier.padding(12.dp)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Text(
                                                            n.title,
                                                            color = if (sel) GlassPalette.Gold else Color.White,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                        if (sel) {
                                                            Icon(Icons.Default.CheckCircle, null, tint = GlassPalette.Gold, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(n.subtitle, color = GlassPalette.TextMuted, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            TextButton(
                                onClick = {
                                    rawLink = "https://www.instagram.com/prernareels"
                                    displayName = "प्रेरणा रील्स"
                                    nicheId = "shayari"
                                    Toast.makeText(ctx, "@prernareels filled ✓", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Icon(Icons.Default.AutoAwesome, null, tint = GlassPalette.Gold, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Quick fill @prernareels", color = GlassPalette.Gold, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        1 -> { // STEP 2 — LOGO & CORNER PLACEMENT
                            Text(
                                "Brand every post\nwith your Logo",
                                color = Color.White,
                                fontSize = 27.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Upload your page logo or use our starter emblem. Pick which corner it sits on.",
                                color = GlassPalette.TextMuted,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                            )
                            Spacer(Modifier.height(18.dp))

                            // Live miniature corner preview
                            val previewBmp = remember(customLogoPath) {
                                if (customLogoPath.isNotBlank() && File(customLogoPath).exists()) {
                                    runCatching { BitmapFactory.decodeFile(customLogoPath) }.getOrNull()
                                } else null
                            }
                            val logoAlignment = when (logoPos) {
                                LogoPosition.TOP_RIGHT -> Alignment.TopEnd
                                LogoPosition.TOP_LEFT -> Alignment.TopStart
                                LogoPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                                LogoPosition.BOTTOM_LEFT -> Alignment.BottomStart
                            }
                            GlassCard(strong = true, radius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .padding(12.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                ) {
                                    Image(
                                        painter = painterResource(templateById(templateId).drawableRes),
                                        contentDescription = "Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0x28000000))
                                    )
                                    Text(
                                        "“वक्त बदलता है,\nकहानी ज़रूर बनेगी।”",
                                        color = if (templateById(templateId).isDark) Color.White else Color(0xFF2B211E),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.align(Alignment.Center),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(logoAlignment)
                                            .padding(12.dp)
                                            .size(44.dp)
                                            .border(2.dp, GlassPalette.Gold, CircleShape)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFD60A)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (previewBmp != null) {
                                            Image(
                                                previewBmp.asImageBitmap(),
                                                "Logo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Image(
                                                painterResource(R.drawable.brand_logo),
                                                "Logo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                    Text(
                                        parsedHandle.ifBlank { "@yourpage" },
                                        color = if (templateById(templateId).isDark) Color(0xFFEFE7DA) else Color(0xFF3A2C27),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 10.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(if (templateById(templateId).isDark) Color(0x44000000) else Color(0xBBFFFFFF))
                                            .padding(horizontal = 10.dp, vertical = 2.dp),
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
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
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Default.Upload, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text("Upload Logo", fontWeight = FontWeight.Bold)
                                }
                                if (customLogoPath.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { customLogoPath = "" },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("Reset", color = Color.White)
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            Text(
                                "LOGO CORNER POSITION",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                color = GlassPalette.TextMuted,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LogoPosition.entries.forEach { pos ->
                                    val sel = logoPos == pos
                                    FilterChip(
                                        selected = sel,
                                        onClick = { logoPos = pos },
                                        colors = glassChipColors(),
                                        label = { Text(pos.label, fontWeight = FontWeight.Bold, fontSize = 12.5.sp) },
                                    )
                                }
                            }
                        }

                        2 -> { // STEP 3 — THEME STYLE & DAILY GOAL
                            Text(
                                "Pick your look &\ndaily post goal",
                                color = Color.White,
                                fontSize = 27.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Consistent feed design grows followers faster. You can switch anytime inside the app.",
                                color = GlassPalette.TextMuted,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                            )
                            Spacer(Modifier.height(16.dp))

                            Text(
                                "SIGNATURE FEED STYLE",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                color = GlassPalette.TextMuted,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                kTemplates.forEach { tpl ->
                                    val sel = templateId == tpl.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(102.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (sel) Color(0x36FFD60A) else Color(0x18FFFFFF))
                                            .border(
                                                if (sel) 2.dp else 1.dp,
                                                if (sel) GlassPalette.Gold else Color(0x2E8B5CF6),
                                                RoundedCornerShape(16.dp),
                                            )
                                            .clickable { templateId = tpl.id }
                                            .padding(7.dp),
                                    ) {
                                        Box {
                                            Image(
                                                painter = painterResource(tpl.drawableRes),
                                                contentDescription = tpl.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(86.dp)
                                                    .clip(RoundedCornerShape(11.dp)),
                                            )
                                            if (sel) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    null,
                                                    tint = GlassPalette.Gold,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(20.dp)
                                                        .background(Color(0xD90A0710), CircleShape),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            tpl.name,
                                            color = if (sel) GlassPalette.Gold else Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(22.dp))
                            Text(
                                "DAILY AUTO-GENERATED POSTS",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                color = GlassPalette.TextMuted,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                            GlassCard(strong = true, radius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        listOf(1, 2, 4, 6, 10).forEach { c ->
                                            val sel = dailyCount == c
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (sel) GlassPalette.Gold else Color(0x284C1D95)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (sel) GlassPalette.Gold else Color(0x2E8B5CF6),
                                                        RoundedCornerShape(14.dp),
                                                    )
                                                    .clickable { dailyCount = c },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    "$c",
                                                    color = if (sel) Color(0xFF0A0710) else Color.White,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        if (dailyCount == 4) "Recommended: Morning (8:30 AM), Afternoon (1 PM), Evening (6:30 PM) & Night (9:30 PM)"
                                        else "$dailyCount fresh posts ready every day with captions & hashtags.",
                                        color = GlassPalette.TextMuted,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            GlassCard(radius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Verified, null, tint = GlassPalette.Emerald, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Ready for ${parsedHandle.ifBlank { "@prernareels" }} · $cleanDisplayName · $dailyCount/day",
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            // Bottom Primary CTA Button
            Button(
                onClick = {
                    focus.clearFocus()
                    when (step) {
                        0 -> {
                            if (parsedHandle.isBlank()) {
                                Toast.makeText(ctx, "Enter your Instagram link or @handle (or tap Skip)", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            step = 1
                        }
                        1 -> step = 2
                        2 -> finishWithAccount(parsedHandle, cleanDisplayName)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlassPalette.Gold,
                    contentColor = Color(0xFF0A0710),
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    when (step) {
                        0 -> "Continue to Logo Setup"
                        1 -> "Continue to Feed Style"
                        else -> "Launch My Creator Studio"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    if (step < 2) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.AutoAwesome,
                    null,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun glassTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color(0xFFEBE5DC),
    focusedBorderColor = GlassPalette.Gold,
    unfocusedBorderColor = Color(0x36FFFFFF),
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
    containerColor = Color(0x243B1B6E),
    labelColor = Color(0xFFDCD5CC),
    selectedContainerColor = Color(0x40FFD60A),
    selectedLabelColor = GlassPalette.Gold,
    iconColor = GlassPalette.TextMuted,
    selectedLeadingIconColor = GlassPalette.Gold,
)
