package com.prernareels.studio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DoneAll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prernareels.studio.data.AdminMessagingService
import com.prernareels.studio.data.DirectMessage
import com.prernareels.studio.data.TrackedDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
                    "Enter your hidden admin password to unlock PrernaReels & Admin Messenger.",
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
fun UserInboxScreen(
    deviceId: String,
    language: String,
    onBack: () -> Unit,
    onReadAll: () -> Unit,
) {
    BackHandler { onBack() }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var messages by remember { mutableStateOf<List<DirectMessage>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val isHi = language.lowercase().startsWith("hi")

    suspend fun fetchLatest(silent: Boolean) {
        if (!silent) loading = true
        val list = withContext(Dispatchers.IO) {
            AdminMessagingService.fetchMessages(deviceId, markRead = "user")
        }
        messages = list
        if (!silent) loading = false
        onReadAll()
    }

    LaunchedEffect(deviceId) {
        fetchLatest(silent = false)
        while (true) {
            delay(5000L)
            fetchLatest(silent = true)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0612))
            .systemBarsPadding()
            .imePadding(),
    ) {
        // Full-Screen Instagram/Facebook Messenger Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF140D22))
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            Box(modifier = Modifier.size(40.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(GlassPalette.Gold),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("S", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color(0xFF2ECC71))
                        .border(2.dp, Color(0xFF140D22), CircleShape),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isHi) "स्टूडियो सहायता" else "Studio Support",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Text(
                    if (isHi) "ऑनलाइन • लाइव चैट" else "Active now • Direct chat",
                    color = Color(0xFF2ECC71),
                    fontSize = 11.5.sp,
                )
            }
            IconButton(onClick = { scope.launch { fetchLatest(silent = false) } }) {
                Icon(Icons.Default.Refresh, "Refresh", tint = GlassPalette.Gold)
            }
        }

        HorizontalDivider(color = Color(0x22FFFFFF))

        // Full-Height Chat Thread
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = GlassPalette.Gold,
                    modifier = Modifier.size(32.dp).align(Alignment.Center),
                )
            } else if (messages.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("💬", fontSize = 38.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (isHi) "नमस्ते! संदेश भेजें" else "Say hello!",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (isHi) "यहाँ आपकी चैट पूरी तरह निजी और सुरक्षित है।" else "Your messages are private to this device.",
                        color = GlassPalette.TextMuted,
                        fontSize = 12.5.sp,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(messages) { msg ->
                        val isMe = msg.sender == "user"
                        val bubbleShape = if (isMe) {
                            RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                        } else {
                            RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(bubbleShape)
                                    .background(if (isMe) GlassPalette.Gold else Color(0xFF221738))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .widthIn(max = 280.dp),
                            ) {
                                Text(
                                    msg.text,
                                    color = if (isMe) Color.Black else Color.White,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 3.dp, start = 6.dp, end = 6.dp),
                            ) {
                                Text(
                                    if (isMe) (if (isHi) "आप" else "You") else (if (isHi) "एडमिन" else "Support"),
                                    color = GlassPalette.TextMuted,
                                    fontSize = 10.sp,
                                )
                                if (isMe) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Default.DoneAll,
                                        null,
                                        tint = Color(0xFF2ECC71),
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pinned Messenger Composer Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF140D22))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(if (isHi) "संदेश लिखें..." else "Message...") },
                singleLine = true,
                shape = RoundedCornerShape(99.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = GlassPalette.Gold,
                    unfocusedBorderColor = Color(0x33FFFFFF),
                    focusedContainerColor = Color(0xFF0A0612),
                    unfocusedContainerColor = Color(0xFF0A0612),
                ),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (input.isNotBlank() && !sending) GlassPalette.Gold else Color(0x33FFFFFF))
                    .clickable(enabled = !sending && input.isNotBlank()) {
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
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    "Send",
                    tint = if (input.isNotBlank() && !sending) Color.Black else GlassPalette.TextMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun AdminPanelScreen(
    adminPassword: String,
    onPasswordUpdated: (String) -> Unit,
    onLockAdmin: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var devices by remember { mutableStateOf<List<TrackedDevice>>(emptyList()) }
    var loadingDevices by remember { mutableStateOf(true) }
    var selectedDevice by remember { mutableStateOf<TrackedDevice?>(null) }
    var thread by remember { mutableStateOf<List<DirectMessage>>(emptyList()) }
    var replyText by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    var showPwdTab by remember { mutableStateOf(false) }
    var newPwd by remember { mutableStateOf("") }
    var pwdStatus by remember { mutableStateOf("") }

    BackHandler {
        when {
            selectedDevice != null -> selectedDevice = null
            showPwdTab -> showPwdTab = false
            else -> onBack()
        }
    }

    fun loadDevices() {
        loadingDevices = true
        scope.launch {
            devices = withContext(Dispatchers.IO) { AdminMessagingService.fetchAdminDevices(adminPassword) }
            loadingDevices = false
        }
    }

    LaunchedEffect(adminPassword) { loadDevices() }

    LaunchedEffect(selectedDevice?.deviceId) {
        val dev = selectedDevice ?: return@LaunchedEffect
        while (true) {
            delay(5000L)
            thread = withContext(Dispatchers.IO) {
                AdminMessagingService.fetchMessages(dev.deviceId, "admin", adminPassword)
            }
        }
    }

    LaunchedEffect(thread.size) {
        if (thread.isNotEmpty()) {
            listState.animateScrollToItem(thread.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0612))
            .systemBarsPadding()
            .imePadding(),
    ) {
        // Full-Screen Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF140D22))
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            IconButton(
                onClick = {
                    if (selectedDevice != null) selectedDevice = null else onBack()
                },
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            if (selectedDevice != null) {
                val dev = selectedDevice!!
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        dev.displayName.ifBlank { "User" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "IP: ${dev.ip} · ${dev.platform}",
                        color = Color(0xFF2ECC71),
                        fontSize = 11.5.sp,
                    )
                }
            } else {
                Icon(Icons.Default.AdminPanelSettings, null, tint = GlassPalette.Gold)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Admin Messenger",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { loadDevices() }) {
                    Icon(Icons.Default.Refresh, "Refresh", tint = GlassPalette.Gold)
                }
                TextButton(onClick = { onLockAdmin(); onBack() }) {
                    Icon(Icons.Default.Lock, null, tint = GlassPalette.Rose, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lock", color = GlassPalette.Rose, fontSize = 12.sp)
                }
            }
        }

        HorizontalDivider(color = Color(0x22FFFFFF))

        if (selectedDevice == null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                FilterChip(
                    selected = !showPwdTab,
                    onClick = { showPwdTab = false },
                    colors = glassChipColors(),
                    label = { Text("Chats (${devices.size})") },
                )
                FilterChip(
                    selected = showPwdTab,
                    onClick = { showPwdTab = true },
                    colors = glassChipColors(),
                    label = { Text("Admin Password") },
                )
            }

            if (showPwdTab) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it; pwdStatus = "" },
                        label = { Text("New Admin Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = glassTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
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
                        Spacer(Modifier.height(8.dp))
                        Text(pwdStatus, color = GlassPalette.Gold, fontSize = 13.sp)
                    }
                }
            } else if (loadingDevices) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GlassPalette.Gold)
                }
            } else if (devices.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No users tracked yet.", color = GlassPalette.TextMuted, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(devices) { dev ->
                        val initial = dev.displayName.ifBlank { "U" }.take(1).uppercase()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF160E26))
                                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedDevice = dev
                                    scope.launch {
                                        thread = withContext(Dispatchers.IO) {
                                            AdminMessagingService.fetchMessages(dev.deviceId, "admin", adminPassword)
                                        }
                                    }
                                }
                                .padding(12.dp),
                        ) {
                            Box(modifier = Modifier.size(44.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(GlassPalette.Gold),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(initial, color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2ECC71))
                                        .border(1.5.dp, Color(0xFF160E26), CircleShape),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${dev.displayName.ifBlank { "User" }} ${if (dev.handle.isNotBlank()) "(${dev.handle})" else ""}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                )
                                Text(
                                    "IP: ${dev.ip} · ${dev.platform}",
                                    color = GlassPalette.TextMuted,
                                    fontSize = 12.sp,
                                )
                            }
                            if (dev.unreadFromUser > 0) {
                                Badge(containerColor = Color(0xFFFF5252)) {
                                    Text("${dev.unreadFromUser}", color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val dev = selectedDevice!!
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(thread) { m ->
                    val isAdmin = m.sender == "admin"
                    val bubbleShape = if (isAdmin) {
                        RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                    } else {
                        RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isAdmin) Alignment.CenterEnd else Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(bubbleShape)
                                .background(if (isAdmin) GlassPalette.Gold else Color(0xFF221738))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .widthIn(max = 280.dp),
                        ) {
                            Text(
                                m.text,
                                color = if (isAdmin) Color.Black else Color.White,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF140D22))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    placeholder = { Text("Message ${dev.displayName}...") },
                    singleLine = true,
                    shape = RoundedCornerShape(99.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GlassPalette.Gold,
                        unfocusedBorderColor = Color(0x33FFFFFF),
                        focusedContainerColor = Color(0xFF0A0612),
                        unfocusedContainerColor = Color(0xFF0A0612),
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (replyText.isNotBlank() && !sending) GlassPalette.Gold else Color(0x33FFFFFF))
                        .clickable(enabled = !sending && replyText.isNotBlank()) {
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
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        "Send",
                        tint = if (replyText.isNotBlank() && !sending) Color.Black else GlassPalette.TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
