package com.prernareels.studio.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prernareels.studio.data.APP_VERSION
import com.prernareels.studio.data.IgAccount
import com.prernareels.studio.data.IgStatsService
import com.prernareels.studio.data.LIVE_BASE_URL

@Composable
fun EditStatsDialog(
    account: IgAccount,
    onDismiss: () -> Unit,
    onSave: (posts: Int, followers: Int, following: Int, bio: String) -> Unit,
) {
    var posts by remember(account.id) { mutableStateOf(account.basePosts.toString()) }
    var followers by remember(account.id) { mutableStateOf(account.followers.toString()) }
    var following by remember(account.id) { mutableStateOf(account.following.toString()) }
    var bio by remember(account.id) { mutableStateOf(account.bio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xF7110A1E),
        title = {
            Column {
                Text("Update Live Profile Stats", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 17.sp)
                Text("${account.handle} · Shown on your IG Grid preview", color = GlassPalette.Gold, fontSize = 11.5.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = posts,
                        onValueChange = { posts = it.filter(Char::isDigit).take(7) },
                        label = { Text("Posts") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = glassTextFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = followers,
                        onValueChange = { followers = it.filter(Char::isDigit).take(9) },
                        label = { Text("Followers") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = glassTextFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = following,
                        onValueChange = { following = it.filter(Char::isDigit).take(7) },
                        label = { Text("Following") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = glassTextFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Instagram Bio") },
                    minLines = 2,
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "For automatic live syncing from Instagram, connect your official Meta Graph API (Business/Creator accounts).",
                    color = GlassPalette.TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                onClick = {
                    onSave(
                        posts.toIntOrNull() ?: account.basePosts,
                        followers.toIntOrNull() ?: account.followers,
                        following.toIntOrNull() ?: account.following,
                        bio.trim().ifBlank { account.bio },
                    )
                },
            ) { Text("Save Stats", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = GlassPalette.TextMuted) } },
    )
}

@Composable
fun MetaApiDialog(
    account: IgAccount,
    syncing: Boolean,
    errorMsg: String,
    onDismiss: () -> Unit,
    onDisconnect: () -> Unit,
    onConnectAndSync: (igUserId: String, token: String) -> Unit,
) {
    var igId by remember(account.id) { mutableStateOf(account.igUserId) }
    var token by remember(account.id) { mutableStateOf(account.igToken) }

    AlertDialog(
        onDismissRequest = { if (!syncing) onDismiss() },
        containerColor = Color(0xF7110A1E),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Verified, null, tint = GlassPalette.Emerald, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Official Meta Graph API", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 16.5.sp)
                    Text("Live posts, followers & following for ${account.handle}", color = GlassPalette.Gold, fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "We never ask for your Instagram password. Connect an official Meta Business/Creator ID & Access Token to pull exact live counts straight from Instagram.",
                    color = Color(0xFFE6DFF2),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
                OutlinedTextField(
                    value = igId,
                    onValueChange = { igId = it.trim() },
                    label = { Text("Instagram Business Account ID") },
                    placeholder = { Text("178414...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it.trim() },
                    label = { Text("Meta Graph Access Token") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMsg.isNotBlank()) {
                    Text(errorMsg, color = Color(0xFFF3887B), fontSize = 11.5.sp)
                }
                if (account.apiConnected) {
                    TextButton(onClick = onDisconnect) {
                        Text("Disconnect Meta API", color = Color(0xFFF3887B), fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !syncing && igId.isNotBlank() && token.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                onClick = { onConnectAndSync(igId, token) },
            ) {
                if (syncing) {
                    CircularProgressIndicator(color = Color(0xFF0A0710), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(if (syncing) "Syncing..." else "Connect & Sync", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            if (!syncing) TextButton(onClick = onDismiss) { Text("Close", color = GlassPalette.TextMuted) }
        },
    )
}

@Composable
fun BackupRestoreDialog(
    accountCount: Int,
    archiveCount: Int,
    onDismiss: () -> Unit,
    onExport: () -> Unit,
    onRestore: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xF7110A1E),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CloudDone, null, tint = GlassPalette.Gold, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Backup & Restore", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Save all your pages ($accountCount), daily batches, streaks & archive ($archiveCount) to a local JSON file so you never lose your work when switching phones.",
                    color = Color(0xFFE6DFF2),
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x2234C78A))
                        .border(1.dp, Color(0x5534C78A), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                ) {
                    Text(
                        "🔒 Safe by design: Meta API tokens are excluded from exported backups.",
                        color = GlassPalette.Emerald,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Button(
                    onClick = onExport,
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Download, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Backup (.json)", fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = onRestore,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.UploadFile, null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore from Backup", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = GlassPalette.TextMuted) } },
    )
}

@Composable
fun TrustAndShareDialog(
    onDismiss: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenShareApp: () -> Unit,
) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xF7110A1E),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, null, tint = GlassPalette.Emerald, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Trust, Privacy & Security", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 16.5.sp)
                    Text("PrernaReels Studio v$APP_VERSION", color = GlassPalette.Gold, fontSize = 11.5.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                TrustBullet(Icons.Outlined.NoEncryptionGmailerrorred, "Zero Passwords Collected", "We never ask for or store your Instagram login password.")
                TrustBullet(Icons.Outlined.Smartphone, "100% On-Device Data", "Your pages, drafts, logos & archives stay private on your phone.")
                TrustBullet(Icons.Outlined.Fingerprint, "Native Biometric + SHA-256 PIN", "Hardware Fingerprint/Face Unlock with encrypted backup PIN.")
                TrustBullet(Icons.Outlined.Api, "Official Meta Graph API Only", "Live stats sync uses Meta's official API — safe for creator accounts.")
                TrustBullet(Icons.Outlined.SystemUpdate, "Direct In-App Updates", "Downloads signed APKs inside the app with live progress & verification.")
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onOpenShareApp,
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color(0xFF0A0710)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Share, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share App with Creators", fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onCheckUpdates()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Sync, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Check for Updates", color = Color.White)
                }
                TextButton(
                    onClick = {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LIVE_BASE_URL)))
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text("Visit Official Web Studio ↗", color = GlassPalette.Gold, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Done", color = GlassPalette.TextMuted) } },
    )
}

@Composable
private fun TrustBullet(icon: ImageVector, title: String, desc: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = GlassPalette.Gold, modifier = Modifier.size(18.dp).padding(top = 2.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = GlassPalette.TextMuted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}
