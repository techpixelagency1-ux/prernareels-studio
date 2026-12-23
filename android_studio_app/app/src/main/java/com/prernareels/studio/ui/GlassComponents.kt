package com.prernareels.studio.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prernareels.studio.R
import com.prernareels.studio.data.APP_VERSION
import com.prernareels.studio.data.IgAccount
import com.prernareels.studio.data.LockConfig
import java.io.File

object GlassPalette {
    val BgDeep = Color(0xFF06050A)      // Pure obsidian black with faint violet depth
    val BgMid = Color(0xFF140B24)       // Deep royal purple-black
    val Gold = Color(0xFFFFD60A)        // Electric creator yellow
    val GoldDeep = Color(0xFFF5B700)    // Rich warm yellow-gold
    val Rose = Color(0xFF8B5CF6)        // Vibrant royal purple accent
    val PurpleDeep = Color(0xFF5B21B6)  // Deep glowing purple
    val Emerald = Color(0xFF34C78A)     // Status green
    val TextPrimary = Color(0xFFF9F7FF) // Crisp white
    val TextMuted = Color(0xFFB6ABC9)   // Soft lavender-grey
    val GlassFill = Color(0x1C8B5CF6)
    val GlassFillStrong = Color(0x288B5CF6)
    val GlassBorder = Brush.linearGradient(
        listOf(Color(0x58FFD60A), Color(0x1CFFFFFF), Color(0x668B5CF6))
    )
}

@Composable
fun GlassBackdrop(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF06050A), Color(0xFF130A22), Color(0xFF050408))
                )
            )
    ) {
        // Luminous Yellow & Purple ambient orbs glowing behind frosted black glass cards
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3DFFD60A), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = size.width * 0.65f,
                ),
                center = Offset(size.width * 0.14f, size.height * 0.10f),
                radius = size.width * 0.65f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4A7C3AED), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.34f),
                    radius = size.width * 0.70f,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.34f),
                radius = size.width * 0.70f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3D5B21B6), Color.Transparent),
                    center = Offset(size.width * 0.20f, size.height * 0.80f),
                    radius = size.width * 0.72f,
                ),
                center = Offset(size.width * 0.20f, size.height * 0.80f),
                radius = size.width * 0.72f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x22FFD60A), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.90f),
                    radius = size.width * 0.50f,
                ),
                center = Offset(size.width * 0.85f, size.height * 0.90f),
                radius = size.width * 0.50f,
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val base = modifier
        .clip(shape)
        .background(
            Brush.linearGradient(
                if (strong) listOf(Color(0x336D28D9), Color(0x55120B1F))
                else listOf(Color(0x224C1D95), Color(0x440D0914))
            )
        )
        .border(1.dp, GlassPalette.GlassBorder, shape)
        .let { if (onClick != null) it.clickable { onClick() } else it }
    Column(modifier = base, content = content)
}

@Composable
fun GlassAvatar(acc: IgAccount, size: Dp = 36.dp) {
    val customBmp = remember(acc.customLogoPath) {
        if (acc.customLogoPath.isNotBlank() && File(acc.customLogoPath).exists()) {
            runCatching { BitmapFactory.decodeFile(acc.customLogoPath) }.getOrNull()
        } else null
    }
    Box(
        modifier = Modifier
            .size(size)
            .border(
                1.5.dp,
                Brush.linearGradient(listOf(GlassPalette.Gold, GlassPalette.Rose)),
                CircleShape
            )
            .padding(2.dp)
            .clip(CircleShape)
            .background(Color(acc.avatarColor)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            customBmp != null -> Image(
                customBmp.asImageBitmap(),
                acc.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            acc.isPrimaryPrerna -> Image(
                painterResource(R.drawable.brand_logo),
                acc.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> {
                val mono = acc.displayName.trim()
                    .split(Regex("\\s+"))
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.take(1).uppercase() }
                    .ifBlank { acc.handle.removePrefix("@").take(1).uppercase().ifBlank { "P" } }
                Text(
                    mono,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * (if (mono.length > 1) 0.34f else 0.42f)).sp
                )
            }
        }
    }
}

@Composable
fun FloatingGlassBottomBar(
    currentTab: Int,
    onSelect: (Int) -> Unit,
    onMenuClick: () -> Unit,
) {
    val items = listOf(
        Triple("Home", Icons.Default.Home, 0),
        Triple("Styles", Icons.Default.AutoAwesomeMosaic, 1),
        Triple("IG Grid", Icons.Default.GridView, 2),
        Triple("Pages", Icons.Default.SwitchAccount, 3),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xE8160D28), Color(0xE809060F))
                    )
                )
                .border(1.dp, GlassPalette.GlassBorder, RoundedCornerShape(28.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { (label, icon, idx) ->
                val sel = currentTab == idx
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (sel) Brush.linearGradient(
                                listOf(Color(0x44FFD60A), Color(0x448B5CF6))
                            ) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { onSelect(idx) }
                        .padding(vertical = 7.dp),
                ) {
                    Icon(
                        icon,
                        label,
                        tint = if (sel) GlassPalette.Gold else Color(0xAAFFFFFF),
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        label,
                        fontSize = 10.5.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) GlassPalette.Gold else Color(0x99FFFFFF),
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onMenuClick() }
                    .padding(vertical = 7.dp),
            ) {
                Icon(Icons.Default.Menu, "Menu", tint = Color(0xCCFFFFFF), modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(2.dp))
                Text("Menu", fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = Color(0xAAFFFFFF))
            }
        }
    }
}

@Composable
fun GlassDrawerContent(
    active: IgAccount,
    batchCount: Int,
    postedCount: Int,
    streak: Int,
    archiveCount: Int,
    lockConfig: LockConfig,
    remindersEnabled: Boolean,
    currentTab: Int,
    onNavigate: (Int) -> Unit,
    onOpenArchive: () -> Unit,
    onUploadLogo: () -> Unit,
    onOpenLock: () -> Unit,
    onSync: () -> Unit,
    onRegenDay: () -> Unit,
    onAddPage: () -> Unit,
    onOpenSetup: () -> Unit,
    onToggleReminders: () -> Unit,
    onExportBatch: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenTrust: () -> Unit,
    onLockNow: () -> Unit,
) {
    ModalDrawerSheet(
        drawerContainerColor = Color(0xF50B0714),
        drawerContentColor = GlassPalette.TextPrimary,
        modifier = Modifier.width(304.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            // Drawer Brand Hero Card
            GlassCard(strong = true, radius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassAvatar(active, size = 56.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                active.displayName,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                active.handle,
                                color = GlassPalette.Gold,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x28000000))
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        MiniStat("$postedCount/$batchCount", "Today")
                        MiniStat("${streak}d", "Streak")
                        MiniStat("$archiveCount", "Saved")
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "WORKSPACE",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                color = GlassPalette.TextMuted,
                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
            )
            DrawerRow(Icons.Outlined.Home, "Today's Studio", "$batchCount", currentTab == 0) { onNavigate(0) }
            DrawerRow(Icons.Outlined.AutoAwesomeMosaic, "Signature Templates", null, currentTab == 1) { onNavigate(1) }
            DrawerRow(Icons.Outlined.GridView, "Instagram Grid Preview", null, currentTab == 2) { onNavigate(2) }
            DrawerRow(Icons.Outlined.Bookmarks, "Saved & Posted Archive", "$archiveCount", false) { onOpenArchive() }
            DrawerRow(Icons.Outlined.SwitchAccount, "Manage Instagram Pages", null, currentTab == 3) { onNavigate(3) }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color(0x1EFFFFFF))
            Spacer(Modifier.height(14.dp))

            Text(
                "QUICK ACTIONS",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                color = GlassPalette.TextMuted,
                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
            )
            DrawerRow(Icons.Outlined.AutoAwesome, "Regenerate Today's Posts", null, false, tint = GlassPalette.Gold) { onRegenDay() }
            DrawerRow(Icons.Outlined.Download, "Export All Today's HD", "$batchCount", false, tint = GlassPalette.Emerald) { onExportBatch() }
            DrawerRow(Icons.Outlined.Upload, "Upload Custom Logo", null, false) { onUploadLogo() }
            DrawerRow(Icons.Outlined.PersonAdd, "Add Instagram Page", null, false) { onAddPage() }
            DrawerRow(Icons.Outlined.Tune, "Page Setup Wizard", null, false) { onOpenSetup() }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color(0x1EFFFFFF))
            Spacer(Modifier.height(14.dp))

            Text(
                "SECURITY, BACKUP & TRUST",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                color = GlassPalette.TextMuted,
                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
            )
            DrawerRow(
                Icons.Outlined.NotificationsActive,
                "Daily Slot Reminders",
                if (remindersEnabled) "ON" else "OFF",
                false,
                tint = if (remindersEnabled) GlassPalette.Emerald else GlassPalette.TextPrimary,
            ) { onToggleReminders() }
            DrawerRow(
                Icons.Outlined.Fingerprint,
                "Biometric App Lock",
                if (lockConfig.enabled) "ON" else "OFF",
                false,
                tint = if (lockConfig.enabled) GlassPalette.Emerald else GlassPalette.TextPrimary,
            ) { onOpenLock() }
            if (lockConfig.enabled) {
                DrawerRow(Icons.Outlined.Lock, "Lock App Now", null, false, tint = GlassPalette.Rose) { onLockNow() }
            }
            DrawerRow(Icons.Outlined.CloudDone, "Backup & Restore Data", null, false) { onOpenBackup() }
            DrawerRow(Icons.Outlined.VerifiedUser, "Privacy, Trust & Share App", null, false, tint = GlassPalette.Gold) { onOpenTrust() }
            DrawerRow(Icons.Outlined.Sync, "Sync Quotes & Updates", "v$APP_VERSION", false) { onSync() }

            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(18.dp))
            Text(
                "PrernaReels Studio · Native Android v$APP_VERSION",
                color = Color(0x70FFFFFF),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Text(label, color = GlassPalette.TextMuted, fontSize = 10.5.sp)
    }
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    badge: String?,
    selected: Boolean,
    tint: Color = GlassPalette.TextPrimary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) Color(0x33FFD60A) else Color.Transparent
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            label,
            tint = if (selected) GlassPalette.Gold else tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(13.dp))
        Text(
            label,
            color = if (selected) GlassPalette.Gold else Color(0xFFEBE5DC),
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        if (!badge.isNullOrBlank()) {
            Text(
                badge,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (badge == "ON") GlassPalette.Emerald else GlassPalette.Gold,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0x28FFFFFF))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
