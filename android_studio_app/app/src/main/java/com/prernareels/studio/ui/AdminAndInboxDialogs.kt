package com.prernareels.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prernareels.studio.data.AdminMessagingService
import com.prernareels.studio.data.DirectMessage
import com.prernareels.studio.data.TrackedDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AdminPasswordDialog(
    onDismiss: () -> Unit,
    onUnlocked: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF140B24),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AdminPanelSettings, null, tint = GlassPalette.Gold)
                Spacer(Modifier.width(8.dp))
                Text("Owner Admin Access", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                Text(
                    "Enter your hidden admin password to unlock PrernaReels & Admin Panel.",
                    color = GlassPalette.TextMuted,
                    fontSize = 12.5.sp,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = "" },
                    label = { Text("Admin Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GlassPalette.Gold,
                        unfocusedBorderColor = Color(0x44FFFFFF),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(error, color = Color(0xFFFF6B6B), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !checking && password.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color.Black),
                onClick = {
                    checking = true
                    error = ""
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            AdminMessagingService.verifyAdminPassword(password.trim())
                        }
                        checking = false
                        if (ok) {
                            onUnlocked(password.trim())
                        } else {
                            error = "Incorrect admin password"
                        }
                    }
                },
            ) {
                Text(if (checking) "Verifying..." else "Unlock", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = GlassPalette.TextMuted)
            }
        },
    )
}

@Composable
fun UserInboxDialog(
    deviceId: String,
    language: String,
    onDismiss: () -> Unit,
    onReadAll: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf<List<DirectMessage>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val isHi = language.lowercase().startsWith("hi")

    fun load() {
        loading = true
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                AdminMessagingService.fetchMessages(deviceId, markRead = "user")
            }
            messages = list
            loading = false
            onReadAll()
        }
    }

    LaunchedEffect(deviceId) { load() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF140B24),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (isHi) "आपका इनबॉक्स" else "Your Inbox",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { load() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Refresh, "Refresh", tint = GlassPalette.Gold)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                if (loading) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GlassPalette.Gold, modifier = Modifier.size(28.dp))
                    }
                } else if (messages.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            if (isHi) "अभी कोई संदेश नहीं है।" else "No messages yet. Any message sent to your device appears here.",
                            color = GlassPalette.TextMuted,
                            fontSize = 12.5.sp,
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(messages) { msg ->
                            val isMe = msg.sender == "user"
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isMe) GlassPalette.Gold else Color(0x28FFFFFF))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .widthIn(max = 220.dp),
                                ) {
                                    Text(
                                        msg.text,
                                        color = if (isMe) Color.Black else Color.White,
                                        fontSize = 13.sp,
                                    )
                                    Text(
                                        if (isMe) (if (isHi) "आप" else "You") else (if (isHi) "एडमिन" else "Admin"),
                                        color = if (isMe) Color(0x99000000) else GlassPalette.TextMuted,
                                        fontSize = 10.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text(if (isHi) "संदेश लिखें..." else "Write a message...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = GlassPalette.Gold,
                            unfocusedBorderColor = Color(0x44FFFFFF),
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        enabled = !sending && input.isNotBlank(),
                        onClick = {
                            val txt = input.trim()
                            sending = true
                            scope.launch {
                                val next = withContext(Dispatchers.IO) {
                                    AdminMessagingService.sendMessage("user", deviceId, deviceId, txt)
                                }
                                sending = false
                                if (next != null) {
                                    input = ""
                                    messages = next
                                }
                            }
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = GlassPalette.Gold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = GlassPalette.Gold)
            }
        },
    )
}

@Composable
fun AdminPanelDialog(
    adminPassword: String,
    onPasswordUpdated: (String) -> Unit,
    onLockAdmin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf<List<TrackedDevice>>(emptyList()) }
    var loadingDevices by remember { mutableStateOf(true) }
    var selectedDevice by remember { mutableStateOf<TrackedDevice?>(null) }
    var thread by remember { mutableStateOf<List<DirectMessage>>(emptyList()) }
    var replyText by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    var showPwdTab by remember { mutableStateOf(false) }
    var newPwd by remember { mutableStateOf("") }
    var pwdStatus by remember { mutableStateOf("") }

    fun loadDevices() {
        loadingDevices = true
        scope.launch {
            devices = withContext(Dispatchers.IO) { AdminMessagingService.fetchAdminDevices(adminPassword) }
            loadingDevices = false
        }
    }

    LaunchedEffect(adminPassword) { loadDevices() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF140B24),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.AdminPanelSettings, null, tint = GlassPalette.Gold)
                Spacer(Modifier.width(8.dp))
                Text("Admin Panel", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { onLockAdmin(); onDismiss() }) {
                    Icon(Icons.Default.Lock, null, tint = GlassPalette.Rose, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lock", color = GlassPalette.Rose, fontSize = 12.sp)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(380.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showPwdTab,
                        onClick = { showPwdTab = false },
                        label = { Text("Devices (${devices.size})") },
                    )
                    FilterChip(
                        selected = showPwdTab,
                        onClick = { showPwdTab = true },
                        label = { Text("Password") },
                    )
                }
                Spacer(Modifier.height(8.dp))

                if (showPwdTab) {
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it; pwdStatus = "" },
                        label = { Text("New Admin Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = GlassPalette.Gold,
                            unfocusedBorderColor = Color(0x44FFFFFF),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        enabled = newPwd.trim().length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.Gold, contentColor = Color.Black),
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    AdminMessagingService.changeAdminPassword(adminPassword, newPwd.trim())
                                }
                                if (ok) {
                                    onPasswordUpdated(newPwd.trim())
                                    newPwd = ""
                                    pwdStatus = "Admin password updated ✓"
                                } else {
                                    pwdStatus = "Failed to update password"
                                }
                            }
                        },
                    ) {
                        Text("Update Password", fontWeight = FontWeight.Bold)
                    }
                    if (pwdStatus.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(pwdStatus, color = GlassPalette.Gold, fontSize = 12.sp)
                    }
                } else if (selectedDevice == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Tap a device/IP to message:", color = GlassPalette.TextMuted, fontSize = 12.sp)
                        IconButton(onClick = { loadDevices() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Refresh, "Refresh", tint = GlassPalette.Gold)
                        }
                    }
                    if (loadingDevices) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = GlassPalette.Gold, modifier = Modifier.size(28.dp))
                        }
                    } else if (devices.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("No devices tracked yet.", color = GlassPalette.TextMuted, fontSize = 12.5.sp)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(devices) { dev ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x1EFFFFFF))
                                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedDevice = dev
                                            scope.launch {
                                                thread = withContext(Dispatchers.IO) {
                                                    AdminMessagingService.fetchMessages(dev.deviceId, "admin", adminPassword)
                                                }
                                            }
                                        }
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        "${dev.displayName.ifBlank { "User" }} ${if (dev.handle.isNotBlank()) "(${dev.handle})" else ""}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                    Text(
                                        "IP: ${dev.ip} · ${dev.platform} · ${if (dev.isLoggedIn) "Logged in" else "Guest"}",
                                        color = GlassPalette.TextMuted,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val dev = selectedDevice!!
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { selectedDevice = null }) {
                            Text("← Back", color = GlassPalette.Gold, fontSize = 12.sp)
                        }
                        Text(
                            "${dev.displayName} (${dev.ip})",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                        )
                    }
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(thread) { m ->
                            val isAdmin = m.sender == "admin"
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (isAdmin) Alignment.CenterEnd else Alignment.CenterStart,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isAdmin) GlassPalette.Gold else Color(0x28FFFFFF))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(m.text, color = if (isAdmin) Color.Black else Color.White, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            placeholder = { Text("Message this user...") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = GlassPalette.Gold,
                                unfocusedBorderColor = Color(0x44FFFFFF),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            enabled = !sending && replyText.isNotBlank(),
                            onClick = {
                                val txt = replyText.trim()
                                sending = true
                                scope.launch {
                                    val next = withContext(Dispatchers.IO) {
                                        AdminMessagingService.sendMessage("admin", dev.deviceId, dev.deviceId, txt, adminPassword)
                                    }
                                    sending = false
                                    if (next != null) {
                                        replyText = ""
                                        thread = next
                                    }
                                }
                            },
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = GlassPalette.Gold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = GlassPalette.Gold)
            }
        },
    )
}
