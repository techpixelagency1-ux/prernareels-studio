package com.prernareels.studio

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.prernareels.studio.data.*
import com.prernareels.studio.lock.NativeBiometricLockScreen
import com.prernareels.studio.notify.ReminderScheduler
import com.prernareels.studio.render.CardRenderer
import com.prernareels.studio.ui.*
import com.prernareels.studio.update.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.concurrent.thread

class MainActivity : FragmentActivity() {
    private lateinit var repo: StudioRepository
    private var lockState by mutableStateOf(LockConfig())
    private var isLocked by mutableStateOf(false)
    private var showSplash by mutableStateOf(true)
    private var backgroundTimestamp = 0L
    private var lastUnlockTimestamp = 0L
    private var suppressAutoLock = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        repo = StudioRepository(applicationContext)
        lockState = repo.loadLock()
        isLocked = lockState.enabled

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = GlassPalette.Gold,
                    onPrimary = Color(0xFF0A0710),
                    secondary = GlassPalette.Rose,
                    onSecondary = Color.White,
                    background = GlassPalette.BgDeep,
                    onBackground = GlassPalette.TextPrimary,
                    surface = Color(0xFF120B1F),
                    onSurface = GlassPalette.TextPrimary,
                    surfaceVariant = Color(0xFF1C1130),
                    onSurfaceVariant = GlassPalette.TextMuted,
                )
            ) {
                val screenKey = when {
                    showSplash -> "splash"
                    isLocked && lockState.enabled -> "lock"
                    else -> "app"
                }

                Crossfade(
                    targetState = screenKey,
                    animationSpec = tween(420),
                    label = "rootCrossfade",
                ) { key ->
                    when (key) {
                        "splash" -> AnimatedSplashScreen(
                            onFinished = { showSplash = false }
                        )
                        "lock" -> NativeBiometricLockScreen(
                            activity = this,
                            lockConfig = lockState,
                            onUnlocked = {
                                isLocked = false
                                backgroundTimestamp = 0L
                                lastUnlockTimestamp = System.currentTimeMillis()
                            }
                        )
                        else -> PrernaReelsNativeApp(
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
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var onboardingDone by remember { mutableStateOf(repo.isOnboardingDone()) }
    var showSetupWizard by remember { mutableStateOf(false) }

    var isAdminMode by remember { mutableStateOf(false) }
    var adminPassword by remember { mutableStateOf("") }
    var showAdminGate by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var showInbox by remember { mutableStateOf(false) }
    var unreadMessages by remember { mutableIntStateOf(0) }
    var secretTapCount by remember { mutableIntStateOf(0) }
    var secretTapLastMs by remember { mutableLongStateOf(0L) }
    val deviceId = remember { repo.getOrCreateDeviceId() }

    var tab by remember { mutableIntStateOf(0) } // 0=Home, 1=Styles, 2=IG Grid, 3=Pages
    var accounts by remember {
        val loaded = repo.loadAccounts(isAdminMode = false)
        // Auto-upgrade any previously added non-Prerna page stuck with hardcoded Hindi bio/niche
        var migrated = false
        val fixed = loaded.map { acc ->
            var cur = acc
            // Decode any saved HTML entities (e.g. &#x92a;&#x94d;... -> प्रेरणा रील्स)
            if (cur.displayName.contains("&#") || cur.displayName.contains("(@") || cur.bio.contains("&#")) {
                val cleanedName = IgStatsService.cleanOgTitle(cur.displayName) ?: cur.displayName
                val cleanedBio = IgStatsService.decodeHtmlEntities(cur.bio)
                cur = cur.copy(displayName = cleanedName, bio = cleanedBio)
                migrated = true
            }
            if (!cur.isPrimaryPrerna && cur.niche == "shayari" && cur.bio.trim() == "सच्चे हिंदी अल्फ़ाज़ ✍️") {
                val det = NicheEngine.detectFromHandle(cur.handle)
                if (det.niche.id != "shayari") {
                    migrated = true
                    cur = cur.copy(
                        displayName = if (cur.displayName.equals(cur.handle.removePrefix("@"), ignoreCase = true)) det.displayName else cur.displayName,
                        bio = det.niche.defaultBio,
                        niche = det.niche.id,
                        language = det.niche.language,
                        pageUrl = cur.pageUrl.ifBlank { det.pageUrl },
                        lockedTemplateId = det.niche.defaultTemplateId,
                        avatarColor = det.niche.accentColor,
                        lastAutoDate = "",
                    )
                }
            }
            cur
        }
        if (migrated) repo.saveAccounts(fixed)
        mutableStateOf(fixed)
    }
    var activeId by remember { mutableStateOf(repo.loadActiveAccountId(accounts)) }
    val active = accounts.firstOrNull { it.id == activeId } ?: accounts.first()

    var batch by remember(activeId, active.dailyCount, active.niche, active.language) {
        val today = StudioRepository.todayIST()
        val saved = repo.loadPosts(activeId, "batch")
        val initial = if (saved.isNotEmpty() && active.lastAutoDate == today) {
            saved
        } else {
            val fresh = repo.buildDailyBatch(active, active.dailyCount)
            repo.savePosts(activeId, "batch", fresh)
            val upd = active.copy(lastAutoDate = today)
            accounts = accounts.map { if (it.id == activeId) upd else it }
            repo.saveAccounts(accounts, isAdminMode)
            fresh
        }
        mutableStateOf(initial)
    }

    LaunchedEffect(active.displayName, active.handle, active.language, active.pageUrl, active.apiConnected, isAdminMode, onboardingDone) {
        val unread = withContext(Dispatchers.IO) {
            AdminMessagingService.registerDevice(
                deviceId = deviceId,
                displayName = active.displayName,
                handle = active.handle,
                pageUrl = active.pageUrl,
                language = active.language,
                isLoggedIn = active.apiConnected || onboardingDone,
                isAdmin = isAdminMode,
            )
        }
        unreadMessages = unread
    }
    var library by remember(activeId) { mutableStateOf(repo.loadPosts(activeId, "library")) }
    var streak by remember(activeId) { mutableIntStateOf(repo.loadStreak(activeId)) }
    var editingPost by remember { mutableStateOf<PostItem?>(null) }
    var editingAccount by remember { mutableStateOf<IgAccount?>(null) }
    var filterSlot by remember { mutableStateOf("All") }
    var showArchiveSheet by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showAddPageDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var showEditStatsDialog by remember { mutableStateOf(false) }
    var showMetaApiDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showTrustDialog by remember { mutableStateOf(false) }
    var remindersEnabled by remember { mutableStateOf(repo.isRemindersEnabled()) }
    var statsSyncing by remember { mutableStateOf(false) }
    var metaApiError by remember { mutableStateOf("") }
    var exportingBatch by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    // In-App Updater state
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var downloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadLabel by remember { mutableStateOf("") }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var updateError by remember { mutableStateOf("") }

    // Silently check for updates on launch (once onboarding is finished)
    LaunchedEffect(onboardingDone) {
        if (!onboardingDone) return@LaunchedEffect
        thread {
            val res = InAppUpdater.checkForUpdate()
            if (res is UpdateCheckResult.Available) {
                (ctx as? FragmentActivity)?.runOnUiThread {
                    availableUpdate = res.info
                    updateError = ""
                }
            }
        }
    }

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

    fun regenerateDay() {
        val today = StudioRepository.todayIST()
        val upd = active.copy(lastAutoDate = today)
        updateActive(upd)
        saveBatch(repo.buildDailyBatch(upd, upd.dailyCount))
        Toast.makeText(ctx, "Generated ${upd.dailyCount} fresh posts ✓", Toast.LENGTH_SHORT).show()
    }

    fun syncQuotesAndUpdates() {
        if (syncing) return
        syncing = true
        thread {
            val added = repo.syncRemoteQuotes()
            val updRes = InAppUpdater.checkForUpdate()
            (ctx as? FragmentActivity)?.runOnUiThread {
                syncing = false
                when (updRes) {
                    is UpdateCheckResult.Available -> {
                        availableUpdate = updRes.info
                        downloadedApk = null
                        downloadProgress = 0f
                        downloadLabel = ""
                        updateError = ""
                    }
                    is UpdateCheckResult.UpToDate -> {
                        Toast.makeText(
                            ctx,
                            if (added > 0) "Synced $added new quotes · Up to date (v$APP_VERSION)"
                            else "Already on latest version (v$APP_VERSION) ✓",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    is UpdateCheckResult.Failed -> {
                        Toast.makeText(
                            ctx,
                            "Update check failed: ${updRes.reason}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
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

    // First-launch Instagram Page Setup Wizard (or re-opened from Menu/Pages)
    if (!onboardingDone || showSetupWizard) {
        OnboardingSetupScreen(
            repo = repo,
            existingAccount = if (showSetupWizard) active else null,
            canCancel = onboardingDone && showSetupWizard,
            onCancel = { showSetupWizard = false },
            onExternalPickerOpen = onExternalAction,
            onComplete = { setupAcc ->
                val today = StudioRepository.todayIST()
                val readyAcc = setupAcc.copy(lastAutoDate = today)
                val isFirstOnboarding = !onboardingDone
                val exists = accounts.any { it.id == readyAcc.id }
                accounts = when {
                    isFirstOnboarding -> {
                        val nonPlaceholder = accounts.filterNot { it.id == "customer-main" || it.id == readyAcc.id }
                        listOf(readyAcc) + nonPlaceholder
                    }
                    exists -> accounts.map { if (it.id == readyAcc.id) readyAcc else it }
                    else -> accounts + readyAcc
                }
                repo.saveAccounts(accounts, isAdminMode)
                activeId = readyAcc.id
                repo.saveActiveAccountId(readyAcc.id)
                val freshBatch = repo.buildDailyBatch(readyAcc, readyAcc.dailyCount)
                repo.savePosts(readyAcc.id, "batch", freshBatch)
                batch = freshBatch
                repo.setOnboardingDone(true)
                onboardingDone = true
                showSetupWizard = false
                tab = 0
                Toast.makeText(ctx, "Studio ready for ${readyAcc.handle} ✨", Toast.LENGTH_SHORT).show()
            },
        )
        return
    }

    // Full-screen Glassmorphism Native Editor (has its own BackHandler!)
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

    if (showAdminPanel && isAdminMode) {
        AdminPanelScreen(
            adminPassword = adminPassword,
            onPasswordUpdated = { adminPassword = it },
            onLockAdmin = {
                isAdminMode = false
                adminPassword = ""
                val custAccs = repo.loadAccounts(isAdminMode = false)
                accounts = custAccs
                activeId = custAccs.first().id
                repo.saveActiveAccountId(activeId)
                batch = repo.loadPosts(activeId, "batch").ifEmpty { repo.buildDailyBatch(custAccs.first(), custAccs.first().dailyCount) }
                library = repo.loadPosts(activeId, "library")
                Toast.makeText(ctx, "Admin locked", Toast.LENGTH_SHORT).show()
            },
            onBack = { showAdminPanel = false },
        )
        return
    }

    if (showInbox) {
        UserInboxScreen(
            deviceId = deviceId,
            language = active.language,
            onBack = { showInbox = false },
            onReadAll = { unreadMessages = 0 },
        )
        return
    }

    // Smart Android Back Press Navigation — NEVER accidentally closes the app!
    BackHandler {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            showArchiveSheet -> showArchiveSheet = false
            showCustomDialog -> showCustomDialog = false
            showAddPageDialog -> showAddPageDialog = false
            editingAccount != null -> editingAccount = null
            showEditStatsDialog -> showEditStatsDialog = false
            showMetaApiDialog -> showMetaApiDialog = false
            showBackupDialog -> showBackupDialog = false
            showTrustDialog -> showTrustDialog = false
            showLockDialog -> showLockDialog = false
            availableUpdate != null && !downloadingUpdate -> availableUpdate = null
            tab == 0 && filterSlot != "All" -> filterSlot = "All"
            tab != 0 -> tab = 0
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2000L) {
                    (ctx as? Activity)?.finish()
                } else {
                    lastBackPressMs = now
                    Toast.makeText(ctx, "Press back again to exit", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onExternalAction(false)
        if (granted) {
            remindersEnabled = true
            repo.setRemindersEnabled(true)
            ReminderScheduler.setRemindersEnabled(ctx, true)
            Toast.makeText(ctx, "Daily Reminders ON (8:30 AM, 1 PM, 6:30 PM, 9:30 PM) ✓", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(ctx, "Allow notifications to get daily post reminders", Toast.LENGTH_SHORT).show()
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        onExternalAction(false)
        if (uri != null) {
            runCatching {
                val json = repo.exportBackupJson()
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(ctx, "Backup saved safely ✓", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(ctx, "Backup failed: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        onExternalAction(false)
        if (uri != null) {
            runCatching {
                val raw = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val count = repo.importBackupJson(raw)
                if (count > 0) {
                    val reloaded = repo.loadAccounts()
                    accounts = reloaded
                    activeId = repo.loadActiveAccountId(reloaded)
                    remindersEnabled = repo.isRemindersEnabled()
                    ReminderScheduler.setRemindersEnabled(ctx, remindersEnabled)
                    batch = repo.loadPosts(activeId, "batch")
                    library = repo.loadPosts(activeId, "library")
                    showBackupDialog = false
                    Toast.makeText(ctx, "Restored $count Instagram page(s) ✓", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(ctx, "No valid pages found in backup file", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                Toast.makeText(ctx, "Invalid backup file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun toggleDailyReminders() {
        if (remindersEnabled) {
            remindersEnabled = false
            repo.setRemindersEnabled(false)
            ReminderScheduler.setRemindersEnabled(ctx, false)
            Toast.makeText(ctx, "Daily reminders turned OFF", Toast.LENGTH_SHORT).show()
        } else {
            val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (needsPerm) {
                onExternalAction(true)
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                remindersEnabled = true
                repo.setRemindersEnabled(true)
                ReminderScheduler.setRemindersEnabled(ctx, true)
                Toast.makeText(ctx, "Daily Reminders ON (8:30 AM, 1 PM, 6:30 PM, 9:30 PM) ✓", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun exportAllTodayHd() {
        if (exportingBatch || batch.isEmpty()) return
        exportingBatch = true
        Toast.makeText(ctx, "Exporting ${batch.size} HD posts to Gallery...", Toast.LENGTH_SHORT).show()
        val snapBatch = batch.toList()
        val snapAcc = active
        thread {
            var okCount = 0
            val captionsSb = StringBuilder()
            snapBatch.forEachIndexed { idx, post ->
                val hd = CardRenderer.render(ctx, post, snapAcc, maxSize = 1080)
                if (CardRenderer.saveToGallery(ctx, hd, "prernareels_${idx + 1}_${System.currentTimeMillis()}")) {
                    okCount++
                }
                captionsSb.append("=== POST ${idx + 1} (${post.slotLabel.ifBlank { post.slotTime }}) ===\n")
                captionsSb.append(post.caption.trim()).append("\n\n").append(post.hashtags.trim()).append("\n\n")
            }
            (ctx as? FragmentActivity)?.runOnUiThread {
                exportingBatch = false
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("batch_captions", captionsSb.toString().trim()))
                Toast.makeText(
                    ctx,
                    "Saved $okCount/${snapBatch.size} HD PNGs + copied all captions ✓",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun syncLiveIgStats() {
        if (statsSyncing) return
        statsSyncing = true
        val acc = active
        thread {
            val res = if (acc.apiConnected && acc.igUserId.isNotBlank() && acc.igToken.isNotBlank()) {
                IgStatsService.fetchViaMetaGraphApi(acc.igUserId, acc.igToken)
            } else {
                IgStatsService.fetchPublicStatsBestEffort(acc.handle)
            }
            val downloadedDp = if (res is IgSyncResult.Success) {
                val hasManualUpload = acc.customLogoPath.isNotBlank() && !File(acc.customLogoPath).name.startsWith("ig_dp_")
                if (!hasManualUpload) IgStatsService.downloadProfilePic(ctx, res.stats.profilePicUrl, acc.handle) else null
            } else null
            (ctx as? FragmentActivity)?.runOnUiThread {
                statsSyncing = false
                when (res) {
                    is IgSyncResult.Success -> {
                        val s = res.stats
                        val upd = acc.copy(
                            basePosts = s.posts ?: acc.basePosts,
                            followers = s.followers ?: acc.followers,
                            following = s.following ?: acc.following,
                            displayName = s.displayName ?: acc.displayName,
                            bio = s.bio ?: acc.bio,
                            customLogoPath = downloadedDp ?: acc.customLogoPath,
                            statsSource = s.source,
                            statsSyncedAt = IgStatsService.nowLabel(),
                        )
                        updateActive(upd)
                        val dpNote = if (downloadedDp != null) " + DP" else ""
                        Toast.makeText(ctx, "Synced real stats$dpNote via ${s.source} ✓", Toast.LENGTH_SHORT).show()
                    }
                    is IgSyncResult.Failed -> {
                        Toast.makeText(ctx, res.message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    fun shareAppWithCreators() {
        val shareText = "Check out PrernaReels Studio — a native Android Studio Instagram Post Creator with 8 luxury paper styles, multi-page niche automation, bundled Hindi/English fonts & Biometric Lock!\n\nDownload: $LIVE_BASE_URL"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        onExternalAction(true)
        ctx.startActivity(Intent.createChooser(intent, "Share PrernaReels Studio"))
    }

    val postedCount = batch.count { it.isPosted }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color(0x99000000),
        drawerContent = {
            GlassDrawerContent(
                active = active,
                batchCount = batch.size,
                postedCount = postedCount,
                streak = streak,
                archiveCount = library.size,
                lockConfig = lockConfig,
                remindersEnabled = remindersEnabled,
                currentTab = tab,
                onNavigate = { target ->
                    tab = target
                    scope.launch { drawerState.close() }
                },
                onOpenArchive = {
                    scope.launch { drawerState.close() }
                    showArchiveSheet = true
                },
                onUploadLogo = {
                    scope.launch { drawerState.close() }
                    onExternalAction(true)
                    logoPickerGlobal.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onOpenLock = {
                    scope.launch { drawerState.close() }
                    showLockDialog = true
                },
                onSync = {
                    scope.launch { drawerState.close() }
                    syncQuotesAndUpdates()
                },
                onRegenDay = {
                    scope.launch { drawerState.close() }
                    regenerateDay()
                },
                onAddPage = {
                    scope.launch { drawerState.close() }
                    showAddPageDialog = true
                },
                onOpenSetup = {
                    scope.launch { drawerState.close() }
                    showSetupWizard = true
                },
                onToggleReminders = {
                    scope.launch { drawerState.close() }
                    toggleDailyReminders()
                },
                onExportBatch = {
                    scope.launch { drawerState.close() }
                    exportAllTodayHd()
                },
                onOpenBackup = {
                    scope.launch { drawerState.close() }
                    showBackupDialog = true
                },
                onOpenTrust = {
                    scope.launch { drawerState.close() }
                    showTrustDialog = true
                },
                onLockNow = {
                    scope.launch { drawerState.close() }
                    onLockNow()
                },
                unreadMessages = unreadMessages,
                onOpenInbox = {
                    scope.launch { drawerState.close() }
                    showInbox = true
                },
            )
        },
    ) {
        GlassBackdrop {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Floating Glass Top App Bar with Hamburger Menu (☰)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0x336D28D9), Color(0x440D0914))
                                )
                            )
                            .border(1.dp, GlassPalette.GlassBorder, RoundedCornerShape(22.dp))
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(Icons.Default.Menu, "Open Menu", tint = Color.White, modifier = Modifier.size(24.dp))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    val now = System.currentTimeMillis()
                                    if (now - secretTapLastMs < 2500L) {
                                        secretTapCount += 1
                                    } else {
                                        secretTapCount = 1
                                    }
                                    secretTapLastMs = now
                                    if (secretTapCount >= 5) {
                                        secretTapCount = 0
                                        if (isAdminMode) showAdminPanel = true else showAdminGate = true
                                    } else {
                                        tab = 3
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            GlassAvatar(active, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    active.displayName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 16.sp,
                                )
                                Text(
                                    "${active.handle} · $postedCount/${batch.size} posted",
                                    fontSize = 11.sp,
                                    color = GlassPalette.Gold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 13.sp,
                                )
                            }
                        }

                        IconButton(
                            onClick = { showInbox = true },
                            modifier = Modifier.size(38.dp),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadMessages > 0) {
                                        Badge(containerColor = Color(0xFFFF5252)) {
                                            Text("$unreadMessages", color = Color.White, fontSize = 9.sp)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.MailOutline,
                                    "Inbox",
                                    tint = Color(0xDDFFFFFF),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (isAdminMode) {
                            IconButton(
                                onClick = { showAdminPanel = true },
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    Icons.Default.AdminPanelSettings,
                                    "Admin Panel",
                                    tint = GlassPalette.Gold,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                if (lockConfig.enabled) onLockNow() else showLockDialog = true
                            },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                if (lockConfig.enabled) Icons.Default.VerifiedUser else Icons.Outlined.Shield,
                                "App Lock",
                                tint = if (lockConfig.enabled) GlassPalette.Emerald else Color(0xDDFFFFFF),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { regenerateDay() },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                "Regenerate Day",
                                tint = GlassPalette.Gold,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Active Tab Body
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (tab) {
                            0 -> { // HOME — Glassmorphic Daily Studio Grid
                                val slots = listOf("All", "Morning", "Afternoon", "Evening", "Night", "Posted")
                                val shown = when (filterSlot) {
                                    "All" -> batch
                                    "Posted" -> batch.filter { it.isPosted }
                                    else -> batch.filter { it.slotLabel.equals(filterSlot, ignoreCase = true) }
                                }
                                Column(Modifier.fillMaxSize()) {
                                    // Glass Daily Progress Hero Card
                                    GlassCard(
                                        strong = true,
                                        radius = 20.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        "Today's Auto-Plan · $postedCount/${batch.size}",
                                                        color = Color.White,
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                    )
                                                    Text(
                                                        "${streak}d streak · ${templateById(active.lockedTemplateId).name} locked",
                                                        color = GlassPalette.TextMuted,
                                                        fontSize = 11.5.sp,
                                                    )
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(GlassPalette.Gold)
                                                            .clickable { regenerateDay() }
                                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    ) {
                                                        Text(
                                                            "New ${active.dailyCount}",
                                                            color = Color(0xFF0A0710),
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0x2E8B5CF6))
                                                            .border(1.dp, GlassPalette.GlassBorder, CircleShape)
                                                            .clickable { showCustomDialog = true },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(Icons.Default.Add, "Custom Quote", tint = Color.White, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(9.dp))
                                            val progress = if (batch.isEmpty()) 0f else postedCount.toFloat() / batch.size.toFloat()
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                color = GlassPalette.Gold,
                                                trackColor = Color(0x26FFFFFF),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(99.dp)),
                                            )
                                        }
                                    }

                                    // Glass Filter Chips
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        slots.forEach { s ->
                                            FilterChip(
                                                selected = filterSlot == s,
                                                onClick = { filterSlot = s },
                                                colors = glassChipColors(),
                                                label = { Text(s, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                            )
                                        }
                                    }

                                    if (shown.isEmpty()) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().padding(bottom = 96.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(Icons.Outlined.AutoAwesome, null, tint = GlassPalette.Gold, modifier = Modifier.size(36.dp))
                                                Spacer(Modifier.height(8.dp))
                                                Text("No posts in \"$filterSlot\"", color = Color.White, fontWeight = FontWeight.Bold)
                                                TextButton(onClick = { filterSlot = "All" }) {
                                                    Text("Show All Posts", color = GlassPalette.Gold)
                                                }
                                            }
                                        }
                                    } else {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 96.dp, top = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            itemsIndexed(shown, key = { _, p -> p.id }) { idx, post ->
                                                val thumb = remember(post, active.customLogoPath, active.handle) {
                                                    CardRenderer.render(ctx, post, active, maxSize = 460)
                                                }
                                                GlassCard(
                                                    radius = 18.dp,
                                                    onClick = { editingPost = post },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Box {
                                                        Image(
                                                            bitmap = thumb.asImageBitmap(),
                                                            contentDescription = post.text,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .aspectRatio(1f)
                                                                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                                                        )
                                                        if (post.slotTime.isNotBlank()) {
                                                            Text(
                                                                post.slotTime,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color.White,
                                                                modifier = Modifier
                                                                    .align(Alignment.TopStart)
                                                                    .padding(6.dp)
                                                                    .clip(RoundedCornerShape(99.dp))
                                                                    .background(Color(0xC80D0816))
                                                                    .border(0.75.dp, Color(0x44FFFFFF), RoundedCornerShape(99.dp))
                                                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                        if (post.isPosted) {
                                                            Icon(
                                                                Icons.Default.CheckCircle,
                                                                "Posted",
                                                                tint = GlassPalette.Emerald,
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomEnd)
                                                                    .padding(6.dp)
                                                                    .background(Color(0xE00A0710), CircleShape)
                                                                    .size(20.dp),
                                                            )
                                                        }
                                                    }
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 7.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        Text(
                                                            post.slotLabel.ifBlank { "#${idx + 1}" },
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            maxLines = 1,
                                                        )
                                                        Row {
                                                            IconButton(
                                                                modifier = Modifier.size(29.dp),
                                                                onClick = {
                                                                    val nq = repo.pickReplacementFor(active, post.quoteId) ?: return@IconButton
                                                                    val s = post.captionStyleIdx + 1
                                                                    val sd = post.hashtagSeed + 1
                                                                    updatePost(
                                                                        post.copy(
                                                                            quoteId = nq.id,
                                                                            category = nq.category,
                                                                            text = nq.text,
                                                                            caption = repo.generateCaptionFor(active, nq.text, nq.category, s),
                                                                            hashtags = repo.rotateTagsFor(active, nq.category, sd),
                                                                            captionStyleIdx = s,
                                                                            hashtagSeed = sd,
                                                                        )
                                                                    )
                                                                    Toast.makeText(ctx, "Regenerated for ${active.handle} ✓", Toast.LENGTH_SHORT).show()
                                                                },
                                                            ) {
                                                                Icon(Icons.Default.Refresh, "Regenerate", modifier = Modifier.size(16.dp), tint = GlassPalette.Gold)
                                                            }
                                                            IconButton(
                                                                modifier = Modifier.size(29.dp),
                                                                onClick = {
                                                                    val full = "${post.caption.trim()}\n\n${post.hashtags.trim()}".trim()
                                                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                                    cm.setPrimaryClip(ClipData.newPlainText("caption", full))
                                                                    onExternalAction(true)
                                                                    val hd = CardRenderer.render(ctx, post, active, maxSize = 1080)
                                                                    CardRenderer.sharePost(ctx, hd, full, "prernareels_${System.currentTimeMillis()}")
                                                                },
                                                            ) {
                                                                Icon(Icons.Default.Share, "Share", modifier = Modifier.size(15.5.dp), tint = Color.White)
                                                            }
                                                            IconButton(
                                                                modifier = Modifier.size(29.dp),
                                                                onClick = { togglePosted(post) },
                                                            ) {
                                                                Icon(
                                                                    if (post.isPosted) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                                                                    "Posted",
                                                                    modifier = Modifier.size(16.dp),
                                                                    tint = if (post.isPosted) GlassPalette.Emerald else Color(0xAAFFFFFF),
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

                            1 -> { // STYLES & CUSTOM PHOTO
                                Column(
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 124.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            onExternalAction(true)
                                            customPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GlassPalette.Gold,
                                            contentColor = Color(0xFF0A0710),
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(50.dp),
                                        shape = RoundedCornerShape(16.dp),
                                    ) {
                                        Icon(Icons.Default.AddPhotoAlternate, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Create Post from Gallery Photo", fontWeight = FontWeight.ExtraBold)
                                    }

                                    GlassCard(radius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column {
                                                Text("Lock Fixed Feed Style", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                                                Text("Keeps your Instagram grid cohesive", fontSize = 11.5.sp, color = GlassPalette.TextMuted)
                                            }
                                            Switch(
                                                checked = active.lockDesign,
                                                onCheckedChange = { updateActive(active.copy(lockDesign = it)) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color(0xFF0A0710),
                                                    checkedTrackColor = GlassPalette.Gold,
                                                ),
                                            )
                                        }
                                    }

                                    kTemplates.forEach { tpl ->
                                        val sel = active.lockedTemplateId == tpl.id
                                        GlassCard(
                                            strong = sel,
                                            radius = 18.dp,
                                            onClick = {
                                                val nextAcc = active.copy(lockedTemplateId = tpl.id, lockDesign = true)
                                                updateActive(nextAcc)
                                                saveBatch(batch.map { it.copy(templateId = tpl.id, customBgPath = "") })
                                                Toast.makeText(ctx, "${tpl.name} locked across all posts ✓", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (sel) Modifier.border(1.5.dp, GlassPalette.Gold, RoundedCornerShape(18.dp)) else Modifier),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Image(
                                                    painter = painterResource(tpl.drawableRes),
                                                    contentDescription = tpl.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(66.dp).clip(RoundedCornerShape(12.dp)),
                                                )
                                                Spacer(Modifier.width(14.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(tpl.name, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = if (sel) GlassPalette.Gold else Color.White)
                                                    Text(
                                                        if (sel) "Active signature style for daily posts" else "Tap to lock as your feed identity",
                                                        fontSize = 12.sp,
                                                        color = if (sel) GlassPalette.Emerald else GlassPalette.TextMuted,
                                                    )
                                                }
                                                if (sel) Icon(Icons.Default.CheckCircle, null, tint = GlassPalette.Gold)
                                            }
                                        }
                                    }
                                }
                            }

                            2 -> { // IG GRID PREVIEW + REAL INSTAGRAM STATS SYNC
                                val combined = (batch + library.filter { l -> batch.none { it.id == l.id } }).take(9)
                                val displayPosts = if (active.statsSource.isNotBlank()) active.basePosts else active.basePosts + library.count { it.isPosted }
                                Column(
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 124.dp),
                                ) {
                                    GlassCard(strong = true, radius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(16.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                GlassAvatar(active, size = 72.dp)
                                                Spacer(Modifier.width(16.dp))
                                                Row(
                                                    Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable { showEditStatsDialog = true }
                                                        .padding(vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceAround,
                                                ) {
                                                    IgStat(IgStatsService.formatCompact(displayPosts), "posts")
                                                    IgStat(IgStatsService.formatCompact(active.followers), "followers")
                                                    IgStat(IgStatsService.formatCompact(active.following), "following")
                                                }
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(active.displayName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                                    Text(active.handle, color = GlassPalette.Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                                Text(
                                                    when {
                                                        active.apiConnected -> "Live · Meta API ✓"
                                                        active.statsSource == "Public Sync" -> "Public Sync"
                                                        active.statsSource == "Manual" -> "Manual"
                                                        else -> "Tap to Edit"
                                                    },
                                                    color = if (active.apiConnected) GlassPalette.Emerald else GlassPalette.Gold,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(99.dp))
                                                        .background(if (active.apiConnected) Color(0x2834C78A) else Color(0x26FFD60A))
                                                        .border(0.75.dp, if (active.apiConnected) Color(0x6634C78A) else Color(0x55FFD60A), RoundedCornerShape(99.dp))
                                                        .clickable { showMetaApiDialog = true }
                                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                                )
                                            }
                                            Spacer(Modifier.height(5.dp))
                                            Text(active.bio, color = Color(0xFFD6CFC6), fontSize = 12.5.sp, lineHeight = 18.sp)
                                            if (active.statsSyncedAt.isNotBlank()) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    "Stats updated: ${active.statsSyncedAt} (${active.statsSource})",
                                                    color = GlassPalette.TextMuted,
                                                    fontSize = 10.5.sp,
                                                )
                                            }
                                            Spacer(Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Button(
                                                    enabled = !statsSyncing,
                                                    onClick = { syncLiveIgStats() },
                                                    colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f).height(36.dp),
                                                ) {
                                                    if (statsSyncing) {
                                                        CircularProgressIndicator(color = Color(0xFF0A0710), strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                                    } else {
                                                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Sync Stats", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = { showEditStatsDialog = true },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(0.95f).height(36.dp),
                                                ) {
                                                    Icon(Icons.Outlined.Edit, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Edit Stats", fontSize = 11.5.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        val url = active.pageUrl.ifBlank {
                                                            "https://www.instagram.com/${active.handle.removePrefix("@")}/"
                                                        }
                                                        onExternalAction(true)
                                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.height(36.dp),
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, "Open Instagram", tint = GlassPalette.Gold, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                            if (!active.apiConnected) {
                                                Spacer(Modifier.height(6.dp))
                                                TextButton(
                                                    onClick = {
                                                        metaApiError = ""
                                                        showMetaApiDialog = true
                                                    },
                                                    contentPadding = PaddingValues(0.dp),
                                                    modifier = Modifier.align(Alignment.CenterHorizontally).height(28.dp),
                                                ) {
                                                    Icon(Icons.Default.Verified, null, tint = GlassPalette.Emerald, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        "Connect Official Meta Graph API for Real Auto-Sync",
                                                        color = GlassPalette.Emerald,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        "UPCOMING FEED PREVIEW · ${combined.size} DRAFTS",
                                        color = GlassPalette.TextMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.4.sp,
                                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                                    )
                                    val chunked = combined.chunked(3)
                                    chunked.forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            rowItems.forEach { p ->
                                                val bm = remember(p, active.customLogoPath, active.displayName, active.avatarColor) {
                                                    CardRenderer.render(ctx, p.copy(formatId = "1:1"), active, maxSize = 320)
                                                }
                                                Image(
                                                    bitmap = bm.asImageBitmap(),
                                                    contentDescription = p.text,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { editingPost = p },
                                                )
                                            }
                                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }

                            3 -> { // PAGES, LOGO, SETUP & SECURITY
                                Column(
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 124.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text("INSTAGRAM PAGES (${accounts.size})", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted, modifier = Modifier.padding(start = 4.dp))
                                    accounts.forEach { acc ->
                                        val isCur = acc.id == activeId
                                        val nicheLabel = NicheEngine.nicheById(acc.niche).label
                                        GlassCard(
                                            strong = isCur,
                                            radius = 18.dp,
                                            onClick = {
                                                activeId = acc.id
                                                repo.saveActiveAccountId(acc.id)
                                                Toast.makeText(ctx, "Switched to ${acc.handle} ($nicheLabel)", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (isCur) Modifier.border(1.5.dp, GlassPalette.Gold, RoundedCornerShape(18.dp)) else Modifier),
                                        ) {
                                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                GlassAvatar(acc, size = 44.dp)
                                                Spacer(Modifier.width(12.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(acc.displayName, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${acc.handle} · ${acc.dailyCount}/day", fontSize = 11.5.sp, color = GlassPalette.Gold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(nicheLabel, fontSize = 11.sp, color = GlassPalette.TextMuted, maxLines = 1)
                                                }
                                                if (isCur) {
                                                    Text(
                                                        "Active",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = GlassPalette.Emerald,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(99.dp))
                                                            .background(Color(0x2234C78A))
                                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                                    )
                                                }
                                                IconButton(
                                                    modifier = Modifier.size(34.dp),
                                                    onClick = { editingAccount = acc },
                                                ) {
                                                    Icon(Icons.Outlined.Edit, "Edit Page", tint = Color(0xCCFFFFFF), modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { showAddPageDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Add Page", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { showSetupWizard = true },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Default.Tune, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Setup Wizard", color = Color.White)
                                        }
                                    }

                                    Spacer(Modifier.height(4.dp))
                                    Text("LOGO & DAILY PLAN", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.4.sp, color = GlassPalette.TextMuted, modifier = Modifier.padding(start = 4.dp))
                                    GlassCard(radius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = {
                                                        onExternalAction(true)
                                                        logoPickerGlobal.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x2EFFFFFF), contentColor = Color.White),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Icon(Icons.Default.Upload, null, modifier = Modifier.size(16.dp), tint = GlassPalette.Gold)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Upload New Logo", fontWeight = FontWeight.Bold)
                                                }
                                                if (active.customLogoPath.isNotBlank()) {
                                                    OutlinedButton(onClick = { updateActive(active.copy(customLogoPath = "")) }, shape = RoundedCornerShape(12.dp)) {
                                                        Text("Reset", color = Color.White)
                                                    }
                                                }
                                            }
                                            Text("Default Logo Corner", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                LogoPosition.entries.forEach { pos ->
                                                    FilterChip(
                                                        selected = active.defaultLogoPos == pos,
                                                        onClick = {
                                                            updateActive(active.copy(defaultLogoPos = pos))
                                                            saveBatch(batch.map { it.copy(logoPos = pos) })
                                                        },
                                                        colors = glassChipColors(),
                                                        label = { Text(pos.label, fontSize = 12.sp) },
                                                    )
                                                }
                                            }
                                            Text("Posts per Day", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlassPalette.TextMuted)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                listOf(1, 2, 4, 6, 10).forEach { c ->
                                                    FilterChip(
                                                        selected = active.dailyCount == c,
                                                        onClick = { updateActive(active.copy(dailyCount = c)) },
                                                        colors = glassChipColors(),
                                                        label = { Text("$c", fontWeight = FontWeight.Bold) },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    GlassCard(radius = 18.dp, onClick = { showLockDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Fingerprint,
                                                null,
                                                tint = if (lockConfig.enabled) GlassPalette.Emerald else GlassPalette.Gold,
                                                modifier = Modifier.size(28.dp),
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text("Biometric App Lock", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Color.White)
                                                Text(
                                                    if (lockConfig.enabled) "Fingerprint + 4-digit PIN ON" else "Tap to protect your studio",
                                                    fontSize = 12.sp,
                                                    color = GlassPalette.TextMuted,
                                                )
                                            }
                                            Icon(Icons.Default.ChevronRight, null, tint = GlassPalette.TextMuted)
                                        }
                                    }

                                    GlassCard(radius = 18.dp, onClick = { syncQuotesAndUpdates() }, modifier = Modifier.fillMaxWidth()) {
                                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Sync, null, tint = GlassPalette.Gold, modifier = Modifier.size(24.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text("Sync Quotes & App Updates", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                                                Text("Current version v$APP_VERSION", fontSize = 12.sp, color = GlassPalette.TextMuted)
                                            }
                                            if (syncing) CircularProgressIndicator(color = GlassPalette.Gold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            4 -> { // ANIMATED TEXT REELS STUDIO (9:16 MP4)
                                ReelsScreen(
                                    active = active,
                                    batch = batch,
                                    repo = repo,
                                    onExternalAction = onExternalAction,
                                )
                            }
                        }
                    }
                }

                // Floating Glass Bottom Navigation Bar
                Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                    FloatingGlassBottomBar(
                        currentTab = tab,
                        onSelect = { tab = it },
                        onMenuClick = { scope.launch { drawerState.open() } },
                    )
                }
            }
        }
    }

    // Archive Modal Bottom Sheet (from Hamburger Drawer)
    if (showArchiveSheet) {
        ModalBottomSheet(
            onDismissRequest = { showArchiveSheet = false },
            containerColor = Color(0xF50E081A),
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text("Saved & Posted Archive (${library.size})", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Spacer(Modifier.height(10.dp))
                if (library.isEmpty()) {
                    Text(
                        "Posts you mark as Posted ✓ will appear here automatically.",
                        color = GlassPalette.TextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        library.forEach { p ->
                            GlassCard(
                                radius = 14.dp,
                                onClick = {
                                    showArchiveSheet = false
                                    editingPost = p
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val bm = remember(p, active.customLogoPath) {
                                        CardRenderer.render(ctx, p.copy(formatId = "1:1"), active, maxSize = 140)
                                    }
                                    Image(bm.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)))
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(p.text.replace("\n", " "), maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 12.5.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text(p.slotLabel.ifBlank { p.category }, fontSize = 11.sp, color = GlassPalette.Gold)
                                    }
                                    IconButton(onClick = {
                                        library = library.filterNot { it.id == p.id }
                                        repo.savePosts(active.id, "library", library)
                                    }) {
                                        Icon(Icons.Default.DeleteOutline, "Remove", tint = Color(0xFFF0998D), modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showCustomDialog) {
        var qText by remember { mutableStateOf("") }
        var qCap by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = Color(0xF7110A1E),
            title = { Text("New Custom Quote", fontWeight = FontWeight.Bold, color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(qText, { qText = it }, label = { Text("Hindi / English Quote") }, minLines = 3, colors = glassTextFieldColors())
                    OutlinedTextField(qCap, { qCap = it }, label = { Text("Caption (Optional)") }, minLines = 2, colors = glassTextFieldColors())
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                    onClick = {
                        if (qText.isNotBlank()) {
                            val np = PostItem(
                                id = "custom-${System.nanoTime()}",
                                quoteId = "custom",
                                category = active.niche,
                                text = qText.trim(),
                                caption = qCap.trim().ifBlank { repo.generateCaptionFor(active, qText.trim(), active.niche, 0) },
                                hashtags = repo.rotateTagsFor(active, active.niche, 0),
                                topLabel = active.displayName,
                                templateId = active.lockedTemplateId,
                                logoPos = active.defaultLogoPos,
                            )
                            saveBatch(listOf(np) + batch)
                            showCustomDialog = false
                            editingPost = np
                        }
                    },
                ) { Text("Create & Edit", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel", color = GlassPalette.TextMuted) } }
        )
    }

    if (showAddPageDialog) {
        var pLink by remember { mutableStateOf("") }
        var pName by remember { mutableStateOf("") }
        var nameEdited by remember { mutableStateOf(false) }
        var selectedNicheId by remember { mutableStateOf("") }
        var fetching by remember { mutableStateOf(false) }

        val detected = remember(pLink) { NicheEngine.detectFromHandle(pLink) }
        val activeNiche = remember(selectedNicheId, detected.niche.id) {
            if (selectedNicheId.isNotBlank()) NicheEngine.nicheById(selectedNicheId) else detected.niche
        }
        val effectiveName = if (nameEdited) pName else detected.displayName

        AlertDialog(
            onDismissRequest = { if (!fetching) showAddPageDialog = false },
            containerColor = Color(0xF7110A1E),
            title = {
                Column {
                    Text("Connect Instagram Page", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 18.sp)
                    Text(
                        "Paste your link or @handle — we'll set up your studio automatically.",
                        color = GlassPalette.TextMuted,
                        fontSize = 11.5.sp,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = pLink,
                        onValueChange = { pLink = it },
                        label = { Text("Instagram Link or @handle") },
                        placeholder = { Text("instagram.com/yourpage") },
                        singleLine = true,
                        colors = glassTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (detected.handle.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x2234C78A))
                                .border(1.dp, Color(0x5534C78A), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                "Detected: ${detected.handle} ✓",
                                color = GlassPalette.Emerald,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Auto-matched: ${activeNiche.label} (${activeNiche.language.replaceFirstChar { it.uppercase() }})",
                                color = Color(0xFFE6DFF2),
                                fontSize = 11.sp,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = effectiveName,
                        onValueChange = {
                            pName = it
                            nameEdited = true
                        },
                        label = { Text("Display Name (Auto-formatted)") },
                        singleLine = true,
                        colors = glassTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "PAGE NICHE & CONTENT LANGUAGE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = GlassPalette.TextMuted,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NicheEngine.allNiches.forEach { n ->
                            FilterChip(
                                selected = activeNiche.id == n.id,
                                onClick = { selectedNicheId = n.id },
                                colors = glassChipColors(),
                                label = { Text(n.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                            )
                        }
                    }
                    if (fetching) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = GlassPalette.Gold, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Text("Fetching page details & building daily posts...", color = GlassPalette.Gold, fontSize = 11.5.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !fetching && detected.handle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                    onClick = {
                        fetching = true
                        val spec = activeNiche
                        val fallbackName = effectiveName.trim().ifBlank { detected.displayName }
                        val handle = detected.handle
                        val url = detected.pageUrl
                        thread {
                            val pubRes = IgStatsService.fetchPublicStatsBestEffort(handle)
                            val pubStats = (pubRes as? IgSyncResult.Success)?.stats
                            val hint = if (pubStats == null) NicheEngine.fetchPublicProfileHint(handle) else null
                            val downloadedDp = IgStatsService.downloadProfilePic(ctx, pubStats?.profilePicUrl, handle)
                            val finalName = when {
                                nameEdited -> fallbackName
                                !pubStats?.displayName.isNullOrBlank() -> pubStats!!.displayName!!
                                !hint?.displayName.isNullOrBlank() -> hint!!.displayName!!
                                else -> fallbackName
                            }
                            val finalBio = pubStats?.bio ?: hint?.bio ?: spec.defaultBio
                            val today = StudioRepository.todayIST()
                            val acc = IgAccount(
                                id = "acc-${System.currentTimeMillis()}",
                                displayName = finalName,
                                handle = handle,
                                bio = finalBio,
                                avatarColor = spec.accentColor,
                                followers = pubStats?.followers ?: 0,
                                following = pubStats?.following ?: 0,
                                basePosts = pubStats?.posts ?: 0,
                                lockDesign = true,
                                lockedTemplateId = spec.defaultTemplateId,
                                defaultLogoPos = LogoPosition.TOP_RIGHT,
                                customLogoPath = downloadedDp.orEmpty(),
                                dailyCount = 4,
                                lastAutoDate = today,
                                niche = spec.id,
                                language = spec.language,
                                pageUrl = url,
                                statsSource = if (pubStats != null) pubStats.source else "",
                                statsSyncedAt = if (pubStats != null) IgStatsService.nowLabel() else "",
                            )
                            val freshBatch = repo.buildDailyBatch(acc, acc.dailyCount)
                            repo.savePosts(acc.id, "batch", freshBatch)
                            (ctx as? FragmentActivity)?.runOnUiThread {
                                fetching = false
                                val nonPlaceholder = accounts.filterNot {
                                    it.id == "customer-main" || it.handle.equals("@mystudio", ignoreCase = true)
                                }
                                accounts = nonPlaceholder + acc
                                repo.saveAccounts(accounts, isAdminMode)
                                activeId = acc.id
                                repo.saveActiveAccountId(acc.id)
                                batch = freshBatch
                                filterSlot = "All"
                                showAddPageDialog = false
                                tab = 0 // Jump straight to Home so user sees custom posts immediately!
                                Toast.makeText(
                                    ctx,
                                    "Ready for ${acc.handle} · ${spec.label} (${freshBatch.size} posts) ✨",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                ) { Text(if (fetching) "Setting up..." else "Add & Create Posts", fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = {
                if (!fetching) {
                    TextButton(onClick = { showAddPageDialog = false }) { Text("Cancel", color = GlassPalette.TextMuted) }
                }
            }
        )
    }

    editingAccount?.let { target ->
        var eName by remember(target.id) { mutableStateOf(target.displayName) }
        var eBio by remember(target.id) { mutableStateOf(target.bio) }
        var eNiche by remember(target.id) { mutableStateOf(target.niche) }
        AlertDialog(
            onDismissRequest = { editingAccount = null },
            containerColor = Color(0xF7110A1E),
            title = { Text("Edit ${target.handle}", fontWeight = FontWeight.ExtraBold, color = Color.White) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(eName, { eName = it }, label = { Text("Display Name") }, singleLine = true, colors = glassTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(eBio, { eBio = it }, label = { Text("Bio") }, minLines = 2, colors = glassTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Text(
                        "PAGE NICHE & LANGUAGE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = GlassPalette.TextMuted,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NicheEngine.allNiches.forEach { n ->
                            FilterChip(
                                selected = eNiche == n.id,
                                onClick = { eNiche = n.id },
                                colors = glassChipColors(),
                                label = { Text(n.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                            )
                        }
                    }
                    if (!target.isPrimaryPrerna && accounts.size > 1) {
                        TextButton(
                            onClick = {
                                val nextList = accounts.filterNot { it.id == target.id }
                                accounts = nextList
                                repo.saveAccounts(nextList)
                                if (activeId == target.id) {
                                    activeId = nextList.first().id
                                    repo.saveActiveAccountId(activeId)
                                }
                                editingAccount = null
                                Toast.makeText(ctx, "Removed ${target.handle}", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Icon(Icons.Default.DeleteOutline, null, tint = Color(0xFFF3887B), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Remove Page", color = Color(0xFFF3887B), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                    onClick = {
                        val spec = NicheEngine.nicheById(eNiche)
                        val nicheChanged = eNiche != target.niche
                        val upd = target.copy(
                            displayName = eName.trim().ifBlank { target.displayName },
                            bio = eBio.trim().ifBlank { spec.defaultBio },
                            niche = spec.id,
                            language = spec.language,
                            lastAutoDate = if (nicheChanged) "" else target.lastAutoDate,
                        )
                        accounts = accounts.map { if (it.id == upd.id) upd else it }
                        repo.saveAccounts(accounts)
                        if (activeId == upd.id && nicheChanged) {
                            val fresh = repo.buildDailyBatch(upd, upd.dailyCount)
                            repo.savePosts(upd.id, "batch", fresh)
                            batch = fresh
                        }
                        editingAccount = null
                        Toast.makeText(ctx, "Saved ${upd.handle} (${spec.label}) ✓", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { editingAccount = null }) { Text("Cancel", color = GlassPalette.TextMuted) } }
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
            containerColor = Color(0xF7110A1E),
            title = { Text("Biometric App Lock", fontWeight = FontWeight.Bold, color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable Lock", fontWeight = FontWeight.SemiBold, color = Color.White)
                        Switch(
                            checked = enabled,
                            onCheckedChange = { enabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0A0710), checkedTrackColor = GlassPalette.Gold),
                        )
                    }
                    if (enabled) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Fingerprint / Face Unlock", color = Color(0xFFEBE5DC))
                            Switch(
                                checked = bio,
                                onCheckedChange = { bio = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0A0710), checkedTrackColor = GlassPalette.Gold),
                            )
                        }
                        OutlinedTextField(
                            pin,
                            { pin = it.filter(Char::isDigit).take(4) },
                            label = { Text(if (lockConfig.pinHash.isEmpty()) "Set 4-Digit PIN" else "New PIN (optional)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            colors = glassTextFieldColors(),
                        )
                        OutlinedTextField(
                            confirm,
                            { confirm = it.filter(Char::isDigit).take(4) },
                            label = { Text("Confirm PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            colors = glassTextFieldColors(),
                        )
                        if (err.isNotBlank()) Text(err, color = Color(0xFFF3887B), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                    onClick = {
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
                    },
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showLockDialog = false }) { Text("Cancel", color = GlassPalette.TextMuted) } }
        )
    }

    if (showAdminGate) {
        AdminPasswordDialog(
            onDismiss = { showAdminGate = false },
            onUnlocked = { pwd ->
                isAdminMode = true
                adminPassword = pwd
                showAdminGate = false
                val adminAccs = repo.loadAccounts(isAdminMode = true)
                accounts = adminAccs
                val prerna = adminAccs.firstOrNull { it.isPrimaryPrerna } ?: adminAccs.first()
                activeId = prerna.id
                repo.saveActiveAccountId(prerna.id)
                batch = repo.loadPosts(prerna.id, "batch").ifEmpty { repo.buildDailyBatch(prerna, prerna.dailyCount) }
                library = repo.loadPosts(prerna.id, "library")
                showAdminPanel = true
                Toast.makeText(ctx, "Admin unlocked · PrernaReels active", Toast.LENGTH_SHORT).show()
            },
        )
    }

    // Native In-App Update Dialog (downloads APK internally & launches Android PackageInstaller!)
    availableUpdate?.let { info ->
        val needsPerm = downloadedApk != null && !InAppUpdater.canInstallPackages(ctx)
        AlertDialog(
            onDismissRequest = { if (!downloadingUpdate) availableUpdate = null },
            containerColor = Color(0xF7110A1E),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SystemUpdate, null, tint = GlassPalette.Gold, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Update Available", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 17.sp)
                        Text("v$APP_VERSION → v${info.version}", color = GlassPalette.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(info.notes, color = Color(0xFFE6DFF2), fontSize = 13.sp, lineHeight = 18.sp)
                    if (downloadingUpdate) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (downloadProgress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress },
                                    color = GlassPalette.Gold,
                                    trackColor = Color(0x338B5CF6),
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = GlassPalette.Gold,
                                    trackColor = Color(0x338B5CF6),
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
                                )
                            }
                            Text(downloadLabel.ifBlank { "Downloading inside app..." }, color = GlassPalette.Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else if (downloadedApk != null) {
                        Text(
                            if (needsPerm) "Tap \"Allow Install\" once, then tap Install Update."
                            else "Download complete ✓ Ready to install in-place!",
                            color = if (needsPerm) GlassPalette.Gold else GlassPalette.Emerald,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (updateError.isNotBlank()) {
                        Text(updateError, color = Color(0xFFF3887B), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !downloadingUpdate,
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                    onClick = {
                        val readyFile = downloadedApk
                        if (readyFile != null && readyFile.exists()) {
                            if (!InAppUpdater.canInstallPackages(ctx)) {
                                onExternalAction(true)
                                InAppUpdater.openInstallPermissionSettings(ctx)
                            } else {
                                onExternalAction(true)
                                val ok = InAppUpdater.launchInstaller(ctx, readyFile)
                                if (!ok) {
                                    updateError = "Could not open installer. Try Browser link."
                                }
                            }
                            return@Button
                        }

                        downloadingUpdate = true
                        downloadProgress = 0f
                        downloadLabel = "Connecting..."
                        updateError = ""
                        thread {
                            val res = InAppUpdater.downloadApk(ctx, info) { frac, dl, total ->
                                (ctx as? FragmentActivity)?.runOnUiThread {
                                    downloadProgress = frac
                                    val dlMb = String.format("%.1f", dl / 1_048_576f)
                                    downloadLabel = if (total > 0) {
                                        val totMb = String.format("%.1f", total / 1_048_576f)
                                        "Downloading ${(frac * 100).toInt()}% ($dlMb / $totMb MB)"
                                    } else {
                                        "Downloading $dlMb MB..."
                                    }
                                }
                            }
                            (ctx as? FragmentActivity)?.runOnUiThread {
                                downloadingUpdate = false
                                res.onSuccess { file ->
                                    downloadedApk = file
                                    downloadProgress = 1f
                                    if (!InAppUpdater.canInstallPackages(ctx)) {
                                        Toast.makeText(ctx, "Allow 'Install unknown apps' to finish update", Toast.LENGTH_LONG).show()
                                        onExternalAction(true)
                                        InAppUpdater.openInstallPermissionSettings(ctx)
                                    } else {
                                        onExternalAction(true)
                                        InAppUpdater.launchInstaller(ctx, file)
                                    }
                                }.onFailure { err ->
                                    updateError = err.localizedMessage ?: "Download failed"
                                }
                            }
                        }
                    },
                ) {
                    Text(
                        when {
                            downloadingUpdate -> "Downloading..."
                            needsPerm -> "Allow Install"
                            downloadedApk != null -> "Install Update"
                            else -> "Update Now"
                        },
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            },
            dismissButton = {
                Row {
                    if (updateError.isNotBlank()) {
                        TextButton(onClick = {
                            onExternalAction(true)
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.apkUrl)))
                        }) { Text("Browser", color = GlassPalette.Gold) }
                    }
                    if (!downloadingUpdate) {
                        TextButton(onClick = { availableUpdate = null }) {
                            Text("Later", color = GlassPalette.TextMuted)
                        }
                    }
                }
            },
        )
    }

    if (showEditStatsDialog) {
        EditStatsDialog(
            account = active,
            onDismiss = { showEditStatsDialog = false },
            onSave = { posts, followers, following, bio ->
                updateActive(
                    active.copy(
                        basePosts = posts,
                        followers = followers,
                        following = following,
                        bio = bio,
                        statsSource = "Manual",
                        statsSyncedAt = IgStatsService.nowLabel(),
                    )
                )
                showEditStatsDialog = false
                Toast.makeText(ctx, "Profile stats updated ✓", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showMetaApiDialog) {
        MetaApiDialog(
            account = active,
            syncing = statsSyncing,
            errorMsg = metaApiError,
            onDismiss = { showMetaApiDialog = false },
            onDisconnect = {
                updateActive(active.copy(igUserId = "", igToken = "", apiConnected = false))
                metaApiError = ""
                showMetaApiDialog = false
                Toast.makeText(ctx, "Meta API disconnected", Toast.LENGTH_SHORT).show()
            },
            onConnectAndSync = { igId, token ->
                statsSyncing = true
                metaApiError = ""
                thread {
                    val res = IgStatsService.fetchViaMetaGraphApi(igId, token)
                    (ctx as? FragmentActivity)?.runOnUiThread {
                        statsSyncing = false
                        when (res) {
                            is IgSyncResult.Success -> {
                                val s = res.stats
                                updateActive(
                                    active.copy(
                                        igUserId = igId,
                                        igToken = token,
                                        apiConnected = true,
                                        basePosts = s.posts ?: active.basePosts,
                                        followers = s.followers ?: active.followers,
                                        following = s.following ?: active.following,
                                        displayName = s.displayName ?: active.displayName,
                                        bio = s.bio ?: active.bio,
                                        statsSource = "Meta API",
                                        statsSyncedAt = IgStatsService.nowLabel(),
                                    )
                                )
                                showMetaApiDialog = false
                                Toast.makeText(ctx, "Connected! Live Instagram stats synced ✓", Toast.LENGTH_LONG).show()
                            }
                            is IgSyncResult.Failed -> {
                                metaApiError = res.message
                            }
                        }
                    }
                }
            },
        )
    }

    if (showBackupDialog) {
        BackupRestoreDialog(
            accountCount = accounts.size,
            archiveCount = library.size,
            onDismiss = { showBackupDialog = false },
            onExport = {
                onExternalAction(true)
                backupExportLauncher.launch("prernareels_backup_${StudioRepository.todayIST()}.json")
            },
            onRestore = {
                onExternalAction(true)
                backupRestoreLauncher.launch(arrayOf("application/json", "*/*"))
            },
        )
    }

    if (showTrustDialog) {
        TrustAndShareDialog(
            onDismiss = { showTrustDialog = false },
            onCheckUpdates = { syncQuotesAndUpdates() },
            onOpenShareApp = { shareAppWithCreators() },
        )
    }
}

@Composable
private fun IgStat(num: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(num, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Text(label, color = GlassPalette.TextMuted, fontSize = 11.5.sp)
    }
}
