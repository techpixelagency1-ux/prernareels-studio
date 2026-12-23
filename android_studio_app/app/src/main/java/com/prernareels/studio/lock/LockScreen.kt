package com.prernareels.studio.lock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.prernareels.studio.R
import com.prernareels.studio.data.LockConfig
import com.prernareels.studio.data.StudioRepository
import com.prernareels.studio.ui.GlassBackdrop

fun showBiometricPrompt(
    activity: FragmentActivity,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    val manager = BiometricManager.from(activity)
    val allowed = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL

    if (manager.canAuthenticate(allowed) != BiometricManager.BIOMETRIC_SUCCESS) {
        onError("Use your 4-digit PIN to unlock")
        return
    }

    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errString.toString())
            }
        }
    )

    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("PrernaReels Studio")
        .setSubtitle("Verify to unlock your creator studio")
        .setAllowedAuthenticators(allowed)
        .build()

    prompt.authenticate(info)
}

@Composable
fun NativeBiometricLockScreen(
    activity: FragmentActivity,
    lockConfig: LockConfig,
    onUnlocked: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val gold = Color(0xFFF0C45F)

    LaunchedEffect(Unit) {
        if (lockConfig.biometric) {
            showBiometricPrompt(activity, onUnlocked) { error = it }
        }
    }

    GlassBackdrop {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFFF0CA72), Color(0xFF9E4738))),
                    CircleShape
                )
                .padding(4.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.brand_logo),
                contentDescription = "PrernaReels Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Shield, null, tint = gold, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text("SECURED STUDIO", color = gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text("PrernaReels Studio", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(22.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { i ->
                val filled = i < pin.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) gold else Color.Transparent)
                        .border(2.dp, if (filled) gold else Color.White.copy(0.35f), CircleShape)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            error.ifBlank { " " },
            color = Color(0xFFF3887B),
            fontSize = 12.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(18.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("bio", "0", "del"),
        )
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(vertical = 7.dp),
            ) {
                row.forEach { key ->
                    val isAction = key == "bio" || key == "del"
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(if (isAction) Color.Transparent else Color.White.copy(0.08f))
                            .border(
                                if (isAction) 0.dp else 1.dp,
                                if (isAction) Color.Transparent else Color.White.copy(0.14f),
                                CircleShape
                            )
                            .clickable {
                                when (key) {
                                    "bio" -> if (lockConfig.biometric) {
                                        error = ""
                                        showBiometricPrompt(activity, onUnlocked) { error = it }
                                    }
                                    "del" -> {
                                        if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                        error = ""
                                    }
                                    else -> {
                                        if (pin.length < 4) {
                                            pin += key
                                            error = ""
                                            if (pin.length == 4) {
                                                if (StudioRepository.hashPin(pin) == lockConfig.pinHash) {
                                                    onUnlocked()
                                                } else {
                                                    error = "Incorrect PIN. Try again."
                                                    pin = ""
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (key) {
                            "bio" -> Icon(Icons.Default.Fingerprint, "Biometric", tint = gold, modifier = Modifier.size(30.dp))
                            "del" -> Icon(Icons.AutoMirrored.Filled.Backspace, "Delete", tint = gold, modifier = Modifier.size(22.dp))
                            else -> Text(key, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (lockConfig.biometric) {
            Spacer(Modifier.height(18.dp))
            OutlinedButton(
                onClick = { showBiometricPrompt(activity, onUnlocked) { error = it } },
                shape = RoundedCornerShape(99.dp),
            ) {
                Icon(Icons.Default.Fingerprint, null, tint = gold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Unlock with Fingerprint", color = gold, fontWeight = FontWeight.Bold)
            }
        }
    }
    }
}
