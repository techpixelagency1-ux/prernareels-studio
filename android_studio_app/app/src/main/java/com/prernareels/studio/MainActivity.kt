package com.prernareels.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.prernareels.studio.data.*
import com.prernareels.studio.lock.NativeBiometricLockScreen
import com.prernareels.studio.render.CardRenderer
import com.prernareels.studio.ui.EditorScreen
import java.io.File
import android.graphics.BitmapFactory
import kotlin.concurrent.thread

class MainActivity : FragmentActivity() {
    private lateinit var repo: StudioRepository
    private var lockState by mutableStateOf(LockConfig())
    private var isLocked by mutableStateOf(false)
    private var backgroundTimestamp = 0L
    private var lastUnlockTimestamp = 0L
    private var suppressAutoLock = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        repo = StudioRepository(applicationContext)
        lockState = repo.loadLock()
        isLocked = lockState.enabled

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF141210),
                    secondary = Color(0xFFA6412F),
                    background = Color(0xFFF4F1EB),
                    surface = Color(0xFFFCFAF6),
                )
            ) {
                if (isLocked && lockState.enabled) {
                    NativeBiometricLockScreen(
                        activity = this,
                        lockConfig = lockState,
                        onUnlocked = {
                            isLocked = false
                            backgroundTimestamp = 0L
                            lastUnlockTimestamp = System.currentTimeMillis()
                        }
                    )
                } else {
                    PrernaReelsNativeApp(
                        repo = repo,
                        lockConfig = lockState,
                        onSaveLock = { next ->
                            lockState = next
                            repo.saveLock(next)
                            backgroundTimestamp = 0L
                            lastUnlockTimestamp = System.currentTimeMillis()
                            if (!next.enabled) isLocked = false
                        },
                        onLockNow = { isLocked = true },
                        onExternalAction = { active ->
                            suppressAutoLock = active
                            if (!active) backgroundTimestamp = 0L
                        },
                    )
                }
            }
        }
    }

    // Rock-solid lifecycle: ONLY record background time on true onStop() (never onPause/BiometricPrompt/Share!)
    override fun onStop() {
        super.onStop()
        if (lockState.enabled && !isLocked && !suppressAutoLock) {
            backgroundTimestamp = System.currentTimeMillis()
        }
    }

    override fun onStart() {
        super.onStart()
        if (lockState.enabled && !isLocked && !suppressAutoLock && backgroundTimestamp > 0L) {
            val now = System.currentTimeMillis()
            val sinceUnlock = now - lastUnlockTimestamp
            val elapsed = now - backgroundTimestamp
            val minWaitMs = (if (lockState.timeoutSec <= 0) 3 else lockState.timeoutSec) * 1000L
            backgroundTimestamp = 0L
            if (sinceUnlock > 4000L && elapsed >= minWaitMs) {
                isLocked = true
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrernaReelsNativeApp(
    repo: StudioRepository,
    lockConfig: LockConfig,
    onSaveLock: (LockConfig) -> Unit,
    onLockNow: () -> Unit,
    onExternalAction: (Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0=Home, 1=Templates, 2=Grid, 3=Pages
    var accounts by remember { mutableStateOf(repo.loadAccounts()) }
    var activeId by remember { mutableStateOf(repo.loadActiveAccountId(accounts)) }
    val active = accounts.firstOrNull { it.id == activeId } ?: accounts.first()

    var batch by remember(activeId) {
        val today = StudioRepository.todayIST()
        val saved = repo.loadPosts(activeId, "batch")
        val initial = if (saved.isNotEmpty() && active.lastAutoDate == today) {
            saved
        } else {
            val fresh = repo.buildDailyBatch(active, active.dailyCount)
            repo.savePosts(activeId, "batch", fresh)
            val upd = active.copy(lastAutoDate = today)
            accounts = accounts.map { if (it.id == activeId) upd else it }
            repo.saveAccounts(accounts)
            fresh
        }
        mutableStateOf(initial)
    }
    var library by remember(activeId) { mutableStateOf(repo.loadPosts(activeId, "library")) }
    var streak by remember(activeId) { mutableIntStateOf(repo.loadStreak(activeId)) }
    var editingPost by remember { mutableStateOf<PostItem?>(null) }
    var filterSlot by remember { mutableStateOf("All") }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showAddPageDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }

    fun updateActive(next: IgAccount) {
        accounts = accounts.map { if (it.id == next.id) next else it }
        repo.saveAccounts(accounts)
    }

    fun saveBatch(next: List<PostItem>) {
        batch = next
        repo.savePosts(active.id, "batch", next)
    }

    fun updatePost(updated: PostItem) {
        saveBatch(batch.map { if (it.id == updated.id) updated else it })
        if (library.any { it.id == updated.id }) {
            library = library.map { if (it.id == updated.id) updated else it }
            repo.savePosts(active.id, "library", library)
        }
    }

    fun togglePosted(post: PostItem) {
        val upd = post.copy(isPosted = !post.isPosted)
        updatePost(upd)
        if (upd.isPosted) {
            if (library.none { it.id == upd.id }) {
                library = listOf(upd) + library
                repo.savePosts(active.id, "library", library)
            }
            streak = repo.recordPosted(active.id)
            Toast.makeText(ctx, "Posted ✓ · ${streak}d streak!", Toast.LENGTH_SHORT).show()
        }
    }

    val logoPickerGlobal = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onExternalAction(false)
        if (uri != null) {
            val saved = repo.savePickedImage(uri, "logos")
            if (saved != null) {
                updateActive(active.copy(customLogoPath = saved))
                Toast.makeText(ctx, "Logo updated for ${active.handle} ✓", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val customPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onExternalAction(false)
        if (uri != null) {
            val saved = repo.savePickedImage(uri, "bgs")
            if (saved != null) {
                val q = repo.quotes.randomOrNull()
                val newPost = PostItem(
                    id = "photo-${System.nanoTime()}",
                    quoteId = q?.id ?: "custom",
                    category = q?.category ?: "dil",
                    text = q?.text ?: "अपनी पंक्तियाँ यहाँ लिखें...",
                    caption = q?.caption ?: "",
                    hashtags = repo.rotateTags("dil", active.handle, 0),
                    topLabel = active.displayName,
                    templateId = active.lockedTemplateId,
                    customBgPath = saved,
                    logoPos = active.defaultLogoPos,
                )
                saveBatch(listOf(newPost) + batch)
                editingPost = newPost
            }
        }
    }

    // Full-screen Canva-style Native Editor
    editingPost?.let { post ->
        EditorScreen(
            initialPost = post,
            account = active,
            repo = repo,
            onPostChanged = ::updatePost,
            onAccountLogoChanged = { newLogo -> updateActive(active.copy(customLogoPath = newLogo)) },
            onDelete = {
                saveBatch(batch.filterNot { it.id == post.id })
                Toast.makeText(ctx, "Post deleted", Toast.LENGTH_SHORT).show()
            },
            onExternalPickerOpen = onExternalAction,
            onBack = { editingPost = null },
        )
        return
    }

    Scaffold(
        containerColor = Color(0xFFF4F1EB),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFFCFAF6)),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { tab = 3 }
                    ) {
                        AccountAvatar(active, size = 34)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "PrernaReels",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF141210),
                                lineHeight = 18.sp,
                            )
                            Text(
                                "${active.handle} · ${batch.count { it.isPosted }}/${batch.size} posted",
                                fontSize = 11.sp,
                                color = Color(0xFF756B60),
                                lineHeight = 13.sp,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (lockConfig.enabled) onLockNow() else showLockDialog = true
                    }) {
                        Icon(
                            if (lockConfig.enabled) Icons.Default.VerifiedUser else Icons.Outlined.Shield,
                            "App Lock",
                            tint = if (lockConfig.enabled) Color(0xFF1F7A53) else Color(0xFF4A423A),
                        )
                    }
                    IconButton(
                        enabled = !syncing,
                        onClick = {
                            syncing = true
                            thread {
                                val added = repo.syncRemoteQuotes()
                                val upd = repo.checkUpdate()
                                (ctx as? FragmentActivity)?.runOnUiThread {
                                    syncing = false
                                    if (upd != null) {
                                        Toast.makeText(ctx, "New update v${upd.first} available!", Toast.LENGTH_LONG).show()
                                        onExternalAction(true)
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(upd.second)))
                                    } else {
                                        Toast.makeText(
                                            ctx,
                                            if (added > 0) "Synced $added new quotes ✓" else "Up to date (v$APP_VERSION)",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Sync, "Sync / Update", tint = Color(0xFF4A423A))
                    }
                    IconButton(onClick = {
                        saveBatch(repo.buildDailyBatch(active, active.dailyCount))
                        Toast.makeText(ctx, "Generated ${active.dailyCount} fresh posts ✓", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.AutoAwesome, "Regenerate Day", tint = Color(0xFFA6412F))
                    }
                },
            )
        },
        floatingActionButton = {
            if (tab == 0) {
                FloatingActionButton(
                    onClick = { showCustomDialog = true },
                    containerColor = Color(0xFF141210),
                    contentColor = Color(0xFFE4B653),
                ) {
                    Icon(Icons.Default.Add, "Create Post")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFFFCFAF6)) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(if (tab == 0) Icons.Default.Dashboard else Icons.Outlined.Dashboard, null) },
                    label = { Text("Home") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(if (tab == 1) Icons.Default.Style else Icons.Outlined.Style, null) },
                    label = { Text("Templates") },
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(if (tab == 2) Icons.Default.GridOn else Icons.Outlined.GridOn, null) },
                    label = { Text("IG Grid") },
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(if (tab == 3) Icons.Default.ManageAccounts else Icons.Outlined.ManageAccounts, null) },
                    label = { Text("Pages") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                0 -> { // HOME — Clean Native 2-Column Quote Studio Grid (ALL 4 posts visible at once!)
                    val slots = listOf("All", "Morning", "Afternoon", "Evening", "Night", "Posted")
                    val shown = when (filterSlot) {
                        "All" -> batch
                        "Posted" -> batch.filter { it.isPosted }
                        else -> batch.filter { it.slotLabel.equals(filterSlot, ignoreCase = true) }
                    }
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            slots.forEach { s ->
                                FilterChip(
                                    selected = filterSlot == s,
                                    onClick = { filterSlot = s },
                                    label = { Text(s, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
                                )
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 88.dp, top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(shown, key = { _, p -> p.id }) { idx, post ->
                                val thumb = remember(post, active.customLogoPath, active.handle) {
                                    CardRenderer.render(ctx, post, active, maxSize = 460)
                                }
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(14.dp),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingPost = post },
                                ) {
                                    Column {
                                        Box {
                                            Image(
                                                bitmap = thumb.asImageBitmap(),
                                                contentDescription = post.text,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                                            )
                                            if (post.slotTime.isNotBlank()) {
                                                Text(
                                                    post.slotTime,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(6.dp)
                                                        .background(Color(0xBB141210), RoundedCornerShape(99.dp))
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (post.isPosted) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    "Posted",
                                                    tint = Color(0xFF1F7A53),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(6.dp)
                                                        .background(Color.White, CircleShape)
                                                        .size(20.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                post.slotLabel.ifBlank { "#${idx + 1}" },
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF3E352D),
                                                maxLines = 1,
                                            )
                                            Row {
                                                IconButton(
                                                    modifier = Modifier.size(30.dp),
                                                    onClick = {
                                                        val nq = repo.pickReplacement(post.quoteId, post.category) ?: return@IconButton
                                                        val s = post.captionStyleIdx + 1
                                                        val sd = post.hashtagSeed + 1
                                                        updatePost(
                                                            post.copy(
                                                                quoteId = nq.id,
                                                                category = nq.category,
                                                                text = nq.text,
                                                                caption = repo.generateCaption(nq.text, nq.category, s, active.handle),
                                                                hashtags = repo.rotateTags(nq.category, active.handle, sd),
                                                                captionStyleIdx = s,
                                                                hashtagSeed = sd,
                                                            )
                                                        )
                                                        Toast.makeText(ctx, "Regenerated ✓", Toast.LENGTH_SHORT).show()
                                                    }
                                                ) {
                                                    Icon(Icons.Default.Refresh, "Regenerate", modifier = Modifier.size(16.dp), tint = Color(0xFF5A5147))
                                                }
                                                IconButton(
                                                    modifier = Modifier.size(30.dp),
                                                    onClick = {
                                                        val full = "${post.caption.trim()}\n\n${post.hashtags.trim()}".trim()
                                                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cm.setPrimaryClip(ClipData.newPlainText("caption", full))
                                                        onExternalAction(true)
                                                        val hd = CardRenderer.render(ctx, post, active, maxSize = 1080)
                                                        CardRenderer.sharePost(ctx, hd, full, "prernareels_${System.currentTimeMillis()}")
                                                    }
                                                ) {
                                                    Icon(Icons.Default.Share, "Share", modifier = Modifier.size(16.dp), tint = Color(0xFFA6412F))
                                                }
                                                IconButton(
                                                    modifier = Modifier.size(30.dp),
                                                    onClick = { togglePosted(post) }
                                                ) {
                                                    Icon(
                                                        if (post.isPosted) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                                                        "Posted",
                                                        modifier = Modifier.size(16.dp),
                                                        tint = if (post.isPosted) Color(0xFF1F7A53) else Color(0xFF7A7065)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> { // TEMPLATES & CUSTOM PHOTO
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = {
                                onExternalAction(true)
                                customPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF141210)),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, null, tint = Color(0xFFE4B653))
                            Spacer(Modifier.width(8.dp))
                            Text("Create Post from Gallery Photo", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Lock Fixed Design Across Feed", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Switch(
                                checked = active.lockDesign,
                                onCheckedChange = { updateActive(active.copy(lockDesign = it)) }
                            )
                        }

                        kTemplates.forEach { tpl ->
                            val sel = active.lockedTemplateId == tpl.id
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(if (sel) 2.dp else 1.dp, if (sel) Color(0xFF141210) else Color(0x18000000), RoundedCornerShape(14.dp))
                                    .clickable {
                                        val nextAcc = active.copy(lockedTemplateId = tpl.id, lockDesign = true)
                                        updateActive(nextAcc)
                                        saveBatch(batch.map { it.copy(templateId = tpl.id, customBgPath = "") })
                                        Toast.makeText(ctx, "${tpl.name} locked across all posts ✓", Toast.LENGTH_SHORT).show()
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Image(
                                        painter = painterResource(tpl.drawableRes),
                                        contentDescription = tpl.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(tpl.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(
                                            if (sel) "Currently locked for daily posts" else "Tap to lock as fixed style",
                                            fontSize = 12.sp,
                                            color = if (sel) Color(0xFF1F7A53) else Color(0xFF756B60)
                                        )
                                    }
                                    if (sel) Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF1F7A53))
                                }
                            }
                        }
                    }
                }

                2 -> { // IG GRID PREVIEW (Authentic Dark Instagram Profile)
                    val combined = (batch + library.filter { l -> batch.none { it.id == l.id } }).take(9)
                    Column(
                        Modifier
                            .fillMaxSize()
                            .background(Color(0xFF12100E))
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AccountAvatar(active, size = 72)
                            Spacer(Modifier.width(20.dp))
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceAround) {
                                IgStat("${active.basePosts + library.count { it.isPosted }}", "posts")
                                IgStat("${active.followers}", "followers")
                                IgStat("${active.following}", "following")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(active.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(active.bio, color = Color(0xFFD6CFC6), fontSize = 13.sp, lineHeight = 18.sp)
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = Color(0xFF2B2622))
                        Spacer(Modifier.height(6.dp))
                        val chunked = combined.chunked(3)
                        chunked.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                rowItems.forEach { p ->
                                    val bm = remember(p, active.customLogoPath) {
                                        CardRenderer.render(ctx, p.copy(formatId = "1:1"), active, maxSize = 320)
                                    }
                                    Image(
                                        bitmap = bm.asImageBitmap(),
                                        contentDescription = p.text,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clickable { editingPost = p }
                                    )
                                }
                                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                3 -> { // PAGES, LOGO UPLOAD, SECURITY & SETTINGS
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Instagram Pages (${accounts.size})", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        accounts.forEach { acc ->
                            val isCur = acc.id == activeId
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(if (isCur) 1.5.dp else 1.dp, if (isCur) Color(0xFFA6412F) else Color(0x18000000), RoundedCornerShape(14.dp))
                                    .clickable {
                                        activeId = acc.id
                                        repo.saveActiveAccountId(acc.id)
                                        Toast.makeText(ctx, "Switched to ${acc.handle}", Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AccountAvatar(acc, size = 44)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(acc.displayName, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                        Text("${acc.handle} · ${acc.dailyCount}/day", fontSize = 12.sp, color = Color(0xFF756B60))
                                    }
                                    if (isCur) {
                                        Text("Active", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F7A53))
                                    }
                                }
                            }
                        }
                        OutlinedButton(onClick = { showAddPageDialog = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Another Instagram Page")
                        }

                        Spacer(Modifier.height(6.dp))
                        Text("Logo & Daily Post Settings", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Surface(color = Color.White, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onExternalAction(true)
                                            logoPickerGlobal.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF141210)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Upload, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Upload New Logo")
                                    }
                                    if (active.customLogoPath.isNotBlank()) {
                                        OutlinedButton(onClick = { updateActive(active.copy(customLogoPath = "")) }) {
                                            Text("Reset")
                                        }
                                    }
                                }
                                Text("Default Logo Position", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B6054))
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LogoPosition.entries.forEach { pos ->
                                        FilterChip(
                                            selected = active.defaultLogoPos == pos,
                                            onClick = {
                                                updateActive(active.copy(defaultLogoPos = pos))
                                                saveBatch(batch.map { it.copy(logoPos = pos) })
                                            },
                                            label = { Text(pos.label, fontSize = 12.sp) }
                                        )
                                    }
                                }
                                Text("Posts per Day", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B6054))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(1, 2, 4, 6, 10).forEach { c ->
                                        FilterChip(
                                            selected = active.dailyCount == c,
                                            onClick = { updateActive(active.copy(dailyCount = c)) },
                                            label = { Text("$c") }
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().clickable { showLockDialog = true },
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Fingerprint,
                                    null,
                                    tint = if (lockConfig.enabled) Color(0xFF1F7A53) else Color(0xFF4A423A),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Biometric App Lock", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                    Text(
                                        if (lockConfig.enabled) "Fingerprint + 4-digit PIN ON" else "Tap to enable security",
                                        fontSize = 12.sp,
                                        color = Color(0xFF756B60)
                                    )
                                }
                                Icon(Icons.Default.ChevronRight, null)
                            }
                        }

                        Text(
                            "PrernaReels Studio v$APP_VERSION · Pure Native Android Studio Build",
                            fontSize = 11.5.sp,
                            color = Color(0xFF8C8175),
                            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp).align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        var qText by remember { mutableStateOf("") }
        var qCap by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("New Custom Quote", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(qText, { qText = it }, label = { Text("Hindi Quote") }, minLines = 3)
                    OutlinedTextField(qCap, { qCap = it }, label = { Text("Caption (Optional)") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (qText.isNotBlank()) {
                        val np = PostItem(
                            id = "custom-${System.nanoTime()}",
                            quoteId = "custom",
                            category = "dil",
                            text = qText.trim(),
                            caption = qCap.trim().ifBlank { repo.generateCaption(qText.trim(), "dil", 0, active.handle) },
                            hashtags = repo.rotateTags("dil", active.handle, 0),
                            topLabel = active.displayName,
                            templateId = active.lockedTemplateId,
                            logoPos = active.defaultLogoPos,
                        )
                        saveBatch(listOf(np) + batch)
                        showCustomDialog = false
                        editingPost = np
                    }
                }) { Text("Create & Edit") }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddPageDialog) {
        var pName by remember { mutableStateOf("") }
        var pHandle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPageDialog = false },
            title = { Text("Add Instagram Page", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(pName, { pName = it }, label = { Text("Page Name") }, singleLine = true)
                    OutlinedTextField(pHandle, { pHandle = it }, label = { Text("@handle") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pHandle.isNotBlank()) {
                        val h = if (pHandle.trim().startsWith("@")) pHandle.trim() else "@${pHandle.trim()}"
                        val acc = IgAccount(
                            id = "acc-${System.currentTimeMillis()}",
                            displayName = pName.trim().ifBlank { h.removePrefix("@") },
                            handle = h,
                            bio = "सच्चे हिंदी अल्फ़ाज़ ✍️",
                            avatarColor = 0xFF9E4738.toInt(),
                        )
                        accounts = accounts + acc
                        repo.saveAccounts(accounts)
                        activeId = acc.id
                        repo.saveActiveAccountId(acc.id)
                        showAddPageDialog = false
                    }
                }) { Text("Add Page") }
            },
            dismissButton = { TextButton(onClick = { showAddPageDialog = false }) { Text("Cancel") } }
        )
    }

    if (showLockDialog) {
        var enabled by remember { mutableStateOf(lockConfig.enabled) }
        var bio by remember { mutableStateOf(lockConfig.biometric) }
        var pin by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var err by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showLockDialog = false },
            title = { Text("Biometric App Lock", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable Lock", fontWeight = FontWeight.SemiBold)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    if (enabled) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Fingerprint / Face Unlock")
                            Switch(checked = bio, onCheckedChange = { bio = it })
                        }
                        OutlinedTextField(
                            pin,
                            { pin = it.filter(Char::isDigit).take(4) },
                            label = { Text(if (lockConfig.pinHash.isEmpty()) "Set 4-Digit PIN" else "New PIN (optional)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            confirm,
                            { confirm = it.filter(Char::isDigit).take(4) },
                            label = { Text("Confirm PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                        )
                        if (err.isNotBlank()) Text(err, color = Color(0xFFB23A3A), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    var hash = lockConfig.pinHash
                    if (enabled && (hash.isEmpty() || pin.isNotEmpty() || confirm.isNotEmpty())) {
                        if (pin.length != 4 || pin != confirm) {
                            err = "Enter matching 4-digit PINs"
                            return@Button
                        }
                        hash = StudioRepository.hashPin(pin)
                    }
                    onSaveLock(LockConfig(enabled = enabled, biometric = bio, pinHash = hash, timeoutSec = 0))
                    showLockDialog = false
                    Toast.makeText(ctx, if (enabled) "Biometric Lock enabled ✓" else "Lock disabled", Toast.LENGTH_SHORT).show()
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLockDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AccountAvatar(acc: IgAccount, size: Int) {
    val customBmp = remember(acc.customLogoPath) {
        if (acc.customLogoPath.isNotBlank() && File(acc.customLogoPath).exists()) {
            runCatching { BitmapFactory.decodeFile(acc.customLogoPath) }.getOrNull()
        } else null
    }
    Box(
        modifier = Modifier
            .size(size.dp)
            .border(1.5.dp, Color(0xFFE4B653), CircleShape)
            .padding(1.5.dp)
            .clip(CircleShape)
            .background(Color(acc.avatarColor)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            customBmp != null -> Image(customBmp.asImageBitmap(), acc.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            acc.isPrimaryPrerna -> Image(painterResource(R.drawable.brand_logo), acc.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else -> Text(acc.displayName.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size * 0.42f).sp)
        }
    }
}

@Composable
private fun IgStat(num: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(num, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(label, color = Color(0xFFB8B0A6), fontSize = 11.5.sp)
    }
}
