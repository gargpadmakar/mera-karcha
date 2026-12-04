package com.padmakar.merakarcha.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.ui.components.GradientPrimaryButton
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.theme.MotionTokens
import kotlinx.coroutines.launch

private enum class ForgotPinStep {
    NONE,
    OPTIONS,
    SET_NEW_PIN,
    CONFIRM_CLEAR_LOCK
}

@Composable
fun AppLockOverlay(
    recoveryQuestion: String?,
    onVerifyPin: (String) -> Boolean,
    onVerifyRecoveryAnswer: (String) -> Boolean,
    onBiometricSuccess: () -> Unit,
    onResetPinWithNewPin: (String) -> Unit,
    onResetForgotPinAndUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var enteredPin by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }
    var forgotStep by remember { mutableStateOf(ForgotPinStep.NONE) }
    val shakeOffset = remember { Animatable(0f) }

    val biometricAvailable = remember(context) {
        val manager = BiometricManager.from(context)
        manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    val promptTitle = stringResource(R.string.biometric_prompt_title)
    val promptSubtitle = stringResource(R.string.biometric_prompt_subtitle)
    val promptNegative = stringResource(R.string.biometric_prompt_negative)

    fun launchBiometricPrompt(onAuthenticated: () -> Unit = onBiometricSuccess) {
        val activity = context as? FragmentActivity ?: return
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onAuthenticated()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(promptTitle)
            .setSubtitle(promptSubtitle)
            .setNegativeButtonText(promptNegative)
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(info)
    }

    LaunchedEffect(biometricAvailable) {
        if (biometricAvailable) {
            launchBiometricPrompt()
        }
    }

    fun onDigitTap(digit: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        wrongPin = false
        if (enteredPin.length < 4) {
            val next = enteredPin + digit
            enteredPin = next
            if (next.length == 4) {
                val ok = onVerifyPin(next)
                if (!ok) {
                    wrongPin = true
                    enteredPin = ""
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch {
                        listOf(-18f, 18f, -12f, 12f, 0f).forEach {
                            shakeOffset.animateTo(it, MotionTokens.SnappySpring)
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(colors.accentGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.lock_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (wrongPin) {
                        stringResource(R.string.lock_wrong_pin)
                    } else {
                        stringResource(R.string.lock_subtitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (wrongPin) colors.danger else colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.graphicsLayer { translationX = shakeOffset.value }
                ) {
                    repeat(4) { idx ->
                        val filled = idx < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) colors.accentEnd else colors.surfaceElevated
                                )
                                .border(
                                    1.5.dp,
                                    if (filled) colors.accentStart else colors.borderSubtle,
                                    CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val padRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("BIO", "0", "DEL")
                )
                padRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { token ->
                            when (token) {
                                "BIO" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = biometricAvailable) {
                                                launchBiometricPrompt()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (biometricAvailable) {
                                            Icon(
                                                imageVector = Icons.Rounded.Fingerprint,
                                                contentDescription = stringResource(R.string.lock_use_biometric),
                                                tint = colors.accentEnd,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                }
                                "DEL" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (enteredPin.isNotEmpty()) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = stringResource(R.string.cd_backspace),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(colors.surfaceCard)
                                            .border(1.dp, colors.borderSubtle, CircleShape)
                                            .clickable { onDigitTap(token) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = token,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                TextButton(
                    onClick = { forgotStep = ForgotPinStep.OPTIONS },
                    modifier = Modifier.testTag("btn_forgot_pin")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockReset,
                        contentDescription = null,
                        tint = colors.accentEnd,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.lock_forgot_pin),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentEnd
                    )
                }
            }
        }
    }

    when (forgotStep) {
        ForgotPinStep.NONE -> Unit
        ForgotPinStep.OPTIONS -> {
            ForgotPinOptionsDialog(
                biometricAvailable = biometricAvailable,
                recoveryQuestion = recoveryQuestion,
                onDismiss = { forgotStep = ForgotPinStep.NONE },
                onVerifyBiometricForReset = {
                    launchBiometricPrompt {
                        forgotStep = ForgotPinStep.SET_NEW_PIN
                    }
                },
                onVerifyRecoveryAnswer = { answer ->
                    val ok = onVerifyRecoveryAnswer(answer)
                    if (ok) {
                        forgotStep = ForgotPinStep.SET_NEW_PIN
                    }
                    ok
                },
                onRequestClearLock = {
                    forgotStep = ForgotPinStep.CONFIRM_CLEAR_LOCK
                }
            )
        }
        ForgotPinStep.SET_NEW_PIN -> {
            SetNewPinDialog(
                onDismiss = { forgotStep = ForgotPinStep.NONE },
                onConfirmNewPin = { newPin ->
                    forgotStep = ForgotPinStep.NONE
                    onResetPinWithNewPin(newPin)
                }
            )
        }
        ForgotPinStep.CONFIRM_CLEAR_LOCK -> {
            AlertDialog(
                onDismissRequest = { forgotStep = ForgotPinStep.OPTIONS },
                containerColor = colors.surfaceCard,
                title = {
                    Text(
                        text = stringResource(R.string.lock_reset_confirm_title),
                        color = colors.textPrimary
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.lock_reset_confirm_body),
                        color = colors.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            forgotStep = ForgotPinStep.NONE
                            onResetForgotPinAndUnlock()
                        },
                        modifier = Modifier.testTag("btn_confirm_reset_lock")
                    ) {
                        Text(
                            text = stringResource(R.string.lock_reset_clear_btn),
                            color = colors.danger
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { forgotStep = ForgotPinStep.OPTIONS }) {
                        Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun ForgotPinOptionsDialog(
    biometricAvailable: Boolean,
    recoveryQuestion: String?,
    onDismiss: () -> Unit,
    onVerifyBiometricForReset: () -> Unit,
    onVerifyRecoveryAnswer: (String) -> Boolean,
    onRequestClearLock: () -> Unit
) {
    val colors = MeraTheme.colors
    var answer by remember { mutableStateOf("") }
    var wrongAnswer by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .imePadding()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.cardBorderBrush, RoundedCornerShape(28.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp)
        ) {
            Text(
                text = stringResource(R.string.lock_reset_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.lock_reset_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            if (biometricAvailable) {
                Spacer(modifier = Modifier.height(16.dp))
                GradientPrimaryButton(
                    text = stringResource(R.string.lock_reset_via_biometric),
                    onClick = onVerifyBiometricForReset,
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!recoveryQuestion.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = recoveryQuestion,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = answer,
                    onValueChange = {
                        answer = it
                        wrongAnswer = false
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.lock_recovery_answer_hint),
                            color = colors.textMuted
                        )
                    },
                    isError = wrongAnswer,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentStart,
                        unfocusedBorderColor = colors.borderSubtle,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (wrongAnswer) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.lock_reset_wrong_answer),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.danger
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val valid = onVerifyRecoveryAnswer(answer)
                        if (!valid) wrongAnswer = true
                    },
                    enabled = answer.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.lock_reset_via_answer),
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onRequestClearLock,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_reset_clear_lock")
            ) {
                Text(
                    text = stringResource(R.string.lock_reset_clear_btn),
                    color = colors.danger
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun SetNewPinDialog(
    onDismiss: () -> Unit,
    onConfirmNewPin: (String) -> Unit
) {
    val colors = MeraTheme.colors
    var pin by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .imePadding()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.cardBorderBrush, RoundedCornerShape(28.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp)
        ) {
            Text(
                text = stringResource(R.string.lock_reset_new_pin_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { input -> pin = input.filter { it.isDigit() }.take(4) },
                placeholder = { Text("4 digits", color = colors.textMuted) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStart,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = stringResource(R.string.action_save),
                    enabled = pin.length == 4,
                    onClick = { onConfirmNewPin(pin) }
                )
            }
        }
    }
}
