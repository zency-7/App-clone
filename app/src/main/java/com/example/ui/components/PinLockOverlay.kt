package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PinVerifyResult
import com.example.ui.PinModalMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PinLockOverlay(
    mode: PinModalMode,
    currentPinLength: Int,
    initialLockoutUntilMs: Long,
    onVerifyPin: suspend (String) -> PinVerifyResult,
    onVerified: (PinModalMode) -> Unit,
    onPinCreated: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var digits by remember(mode) { mutableStateOf("") }
    var firstEntryForConfirm by remember(mode) { mutableStateOf<String?>(null) }
    var selectedCreateLength by remember(mode) {
        mutableIntStateOf(if (mode is PinModalMode.CreatePin) mode.pinLength else currentPinLength)
    }
    var errorText by remember(mode) { mutableStateOf<String?>(null) }
    var lockoutUntilMs by remember(mode) { mutableLongStateOf(initialLockoutUntilMs) }
    var remainingSeconds by remember { mutableIntStateOf(0) }
    var isBusy by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }

    val requiredLength = when (mode) {
        is PinModalMode.CreatePin -> selectedCreateLength
        else -> currentPinLength
    }

    val canDismiss = mode !is PinModalMode.UnlockVault

    BackHandler(enabled = canDismiss) {
        onDismiss()
    }

    LaunchedEffect(lockoutUntilMs) {
        while (true) {
            val left = ((lockoutUntilMs - System.currentTimeMillis()) / 1000L).toInt()
            if (left > 0) {
                remainingSeconds = left
                delay(500)
            } else {
                remainingSeconds = 0
                break
            }
        }
    }

    suspend fun triggerShake() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        for (offset in listOf(-22f, 22f, -14f, 14f, -6f, 0f)) {
            shakeOffset.animateTo(offset, tween(45))
        }
    }

    fun submitCompletePin(entered: String) {
        if (isBusy || remainingSeconds > 0) return
        scope.launch {
            isBusy = true
            when (mode) {
                is PinModalMode.CreatePin -> {
                    val savedFirst = firstEntryForConfirm
                    if (savedFirst == null) {
                        firstEntryForConfirm = entered
                        digits = ""
                        errorText = null
                    } else if (savedFirst == entered) {
                        onPinCreated(entered)
                    } else {
                        errorText = "PINs did not match. Start again."
                        firstEntryForConfirm = null
                        digits = ""
                        triggerShake()
                    }
                }
                else -> {
                    when (val result = onVerifyPin(entered)) {
                        PinVerifyResult.Success -> {
                            onVerified(mode)
                        }
                        is PinVerifyResult.Wrong -> {
                            errorText = "Incorrect PIN (${result.remainingBeforeLockout} attempts left)"
                            digits = ""
                            triggerShake()
                        }
                        is PinVerifyResult.LockedOut -> {
                            lockoutUntilMs = result.unlockAtMs
                            errorText = "Too many attempts. Vault temporarily locked."
                            digits = ""
                            triggerShake()
                        }
                    }
                }
            }
            isBusy = false
        }
    }

    val title = when (mode) {
        is PinModalMode.UnlockVault -> stringResource(R.string.pin_unlock_title)
        is PinModalMode.UnlockSpace -> mode.space.name
        is PinModalMode.CreatePin -> if (firstEntryForConfirm == null) stringResource(R.string.pin_create_title) else stringResource(R.string.pin_confirm_title)
        is PinModalMode.VerifyToChangePin -> stringResource(R.string.pin_verify_title)
        is PinModalMode.VerifyToDisablePin -> "Disable Vault PIN"
    }

    val subtitle = when (mode) {
        is PinModalMode.UnlockVault -> "Enter your $requiredLength-digit passcode to enter"
        is PinModalMode.UnlockSpace -> "Slot S${mode.space.slotIndex} requires your passcode"
        is PinModalMode.CreatePin -> if (firstEntryForConfirm == null) "Choose a $requiredLength-digit PIN stored securely with salted hash" else "Re-enter your PIN to confirm"
        is PinModalMode.VerifyToChangePin -> "Enter your current PIN before setting a new one"
        is PinModalMode.VerifyToDisablePin -> "Confirm your current PIN to turn off lock"
    }

    val primary = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.22f),
                        radius = size.maxDimension * 0.55f
                    )
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("pin_lock_overlay")
    ) {
        if (canDismiss) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .testTag("pin_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 420.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Header badge + titles
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (mode is PinModalMode.UnlockSpace) {
                    SpaceIconBadge(
                        iconKey = mode.space.disguiseIconKey,
                        customIconPath = mode.space.customIconPath,
                        accentColor = Color(mode.space.accentHex),
                        contentDescription = mode.space.name,
                        size = 68.dp,
                        cornerRadius = 20.dp
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(68.dp)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                RoundedCornerShape(22.dp)
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (mode is PinModalMode.CreatePin) Icons.Rounded.Shield else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (mode is PinModalMode.CreatePin && firstEntryForConfirm == null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(4, 6).forEach { len ->
                            FilterChip(
                                selected = selectedCreateLength == len,
                                onClick = {
                                    selectedCreateLength = len
                                    digits = ""
                                    errorText = null
                                },
                                label = { Text("$len digits") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Dot indicators
                Row(
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(requiredLength) { index ->
                        val filled = index < digits.length
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                remainingSeconds > 0 -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                filled -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outline
                            },
                            label = "pinDot"
                        )
                        Box(
                            modifier = Modifier
                                .size(if (filled) 16.dp else 14.dp)
                                .clip(CircleShape)
                                .background(if (filled) dotColor else Color.Transparent)
                                .border(2.dp, dotColor, CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = when {
                        remainingSeconds > 0 -> "Try again in ${remainingSeconds}s"
                        errorText != null -> errorText.orEmpty()
                        else -> " "
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (remainingSeconds > 0 || errorText != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        Color.Transparent
                    },
                    textAlign = TextAlign.Center
                )
            }

            // Keypad
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "DEL")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "" -> Spacer(modifier = Modifier.size(72.dp))
                                "DEL" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = digits.isNotEmpty() && !isBusy) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                digits = digits.dropLast(1)
                                            }
                                            .testTag("pin_key_backspace"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = stringResource(R.string.cd_backspace),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                                        modifier = Modifier
                                            .size(72.dp)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant,
                                                CircleShape
                                            )
                                            .clip(CircleShape)
                                            .clickable(enabled = remainingSeconds == 0 && !isBusy) {
                                                if (digits.length < requiredLength) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val updated = digits + key
                                                    digits = updated
                                                    errorText = null
                                                    if (updated.length == requiredLength) {
                                                        submitCompletePin(updated)
                                                    }
                                                }
                                            }
                                            .testTag("pin_key_$key")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.headlineLarge.copy(
                                                    fontSize = 26.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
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
    }
}
