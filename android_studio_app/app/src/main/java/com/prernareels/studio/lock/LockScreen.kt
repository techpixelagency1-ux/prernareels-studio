package com.prernareels.studio.lock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.prernareels.studio.data.LockConfig
import com.prernareels.studio.data.StudioRepository
import com.prernareels.studio.ui.*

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
        onError("Switch to PIN tab to unlock")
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
        .setSubtitle("Verify to unlock your creator space")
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
    var mode by remember { mutableIntStateOf(if (lockConfig.biometric) 0 else 1) } // 0=Fingerprint, 1=PIN
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (lockConfig.biometric) {
            showBiometricPrompt(activity, onUnlocked) { error = it }
        }
    }

    Neo3DBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Iconic Floating 3D Soft-UI Card matching reference design
            Neo3DCard(
                cornerRadius = 36.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 390.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Top recessed segmented toggle: Biometric | PIN
                    if (lockConfig.biometric) {
                        NeoSegmentedToggle(
                            leftLabel = "Biometric",
                            rightLabel = "PIN",
                            selectedIndex = mode,
                            onSelect = {
                                mode = it
                                error = ""
                                if (it == 0) showBiometricPrompt(activity, onUnlocked) { err -> error = err }
                            },
                        )
                        Spacer(Modifier.height(28.dp))
                    }

                    // Centerpiece 3D Concave Ring + Floating Orb Medallion
                    val arcProgress = if (mode == 0) 0.28f else (0.12f + pin.length * 0.22f)
                    NeoOrbMedallion(
                        progressSweep = arcProgress,
                        size = 148.dp,
                        onClick = {
                            if (mode == 0 && lockConfig.biometric) {
                                error = ""
                                showBiometricPrompt(activity, onUnlocked) { error = it }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (mode == 0) Icons.Default.Fingerprint else Icons.Default.Lock,
                            contentDescription = "Unlock",
                            tint = NeoColors.Yellow,
                            modifier = Modifier.size(48.dp),
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    Text(
                        text = "Welcome back",
                        color = NeoColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (mode == 0) "Tap the orb to unlock your space" else "Enter your 4-digit studio PIN",
                        color = NeoColors.TextMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(22.dp))

                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                        label = "lockModeBody",
                    ) { m ->
                        if (m == 0) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                // Sunken 3D status pill mirroring the reference email input box
                                NeoSunkenBox(
                                    cornerRadius = 26.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp)
                                        .clickable {
                                            if (lockConfig.biometric) {
                                                error = ""
                                                showBiometricPrompt(activity, onUnlocked) { error = it }
                                            }
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Default.Fingerprint,
                                            null,
                                            tint = NeoColors.Purple,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("Studio Security", color = NeoColors.TextMuted, fontSize = 10.5.sp)
                                            Text(
                                                "PrernaReels · Biometric",
                                                color = NeoColors.TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }

                                if (error.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(error, color = Color(0xFFF3887B), fontSize = 12.sp, textAlign = TextAlign.Center)
                                }

                                Spacer(Modifier.height(22.dp))
                                NeoStepDots(total = 3, activeIndex = 0)
                                Spacer(Modifier.height(22.dp))

                                // Iconic Floating 3D Circular Arrow Button
                                NeoCircleArrowButton(
                                    onClick = {
                                        if (lockConfig.biometric) {
                                            error = ""
                                            showBiometricPrompt(activity, onUnlocked) { error = it }
                                        } else {
                                            mode = 1
                                        }
                                    },
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                // Sunken 3D PIN Pill
                                NeoSunkenBox(
                                    cornerRadius = 26.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        repeat(4) { i ->
                                            val filled = i < pin.length
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (filled) Brush.linearGradient(listOf(NeoColors.Yellow, NeoColors.Purple))
                                                        else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                                    )
                                                    .border(
                                                        2.dp,
                                                        if (filled) NeoColors.Yellow else Color(0x558B5CF6),
                                                        CircleShape,
                                                    )
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Text(
                                    error.ifBlank { " " },
                                    color = Color(0xFFF3887B),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                )
                                Spacer(Modifier.height(8.dp))

                                // 3D Soft-UI Keypad
                                val rows = listOf(
                                    listOf("1", "2", "3"),
                                    listOf("4", "5", "6"),
                                    listOf("7", "8", "9"),
                                    listOf("bio", "0", "del"),
                                )
                                rows.forEach { row ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.padding(vertical = 6.dp),
                                    ) {
                                        row.forEach { key ->
                                            val isAction = key == "bio" || key == "del"
                                            Box(
                                                modifier = Modifier
                                                    .size(62.dp)
                                                    .then(
                                                        if (!isAction) Modifier.neoRaised(
                                                            cornerRadius = 31.dp,
                                                            shadowBlur = 10.dp,
                                                            offset = 4.dp,
                                                        ) else Modifier
                                                    )
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isAction) Color.Transparent
                                                        else Color(0xFF1A112C)
                                                    )
                                                    .border(
                                                        if (isAction) 0.dp else 1.dp,
                                                        if (isAction) Color.Transparent else Color(0x338B5CF6),
                                                        CircleShape,
                                                    )
                                                    .clickable {
                                                        when (key) {
                                                            "bio" -> if (lockConfig.biometric) {
                                                                mode = 0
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
                                                    "bio" -> if (lockConfig.biometric) {
                                                        Icon(Icons.Default.Fingerprint, "Biometric", tint = NeoColors.Yellow, modifier = Modifier.size(26.dp))
                                                    }
                                                    "del" -> Icon(Icons.AutoMirrored.Filled.Backspace, "Delete", tint = NeoColors.Yellow, modifier = Modifier.size(20.dp))
                                                    else -> Text(key, color = NeoColors.TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                NeoStepDots(total = 3, activeIndex = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
