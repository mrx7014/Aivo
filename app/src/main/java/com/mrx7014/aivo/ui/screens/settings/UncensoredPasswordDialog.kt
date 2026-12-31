package com.mrx7014.aivo.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.crypto.BiometricAuthHelper
import com.mrx7014.aivo.core.crypto.SecurityQuestion
import com.mrx7014.aivo.ui.components.labelRes
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary

/**
 * Standout crimson-accented Settings card for setting, changing, or removing the Uncensored Password.
 */
@Composable
fun UncensoredPasswordCard(
    hasPassword: Boolean,
    isUncensored: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(if (isUncensored) 8.dp else 24.dp),
        border = BorderStroke(
            width = 1.4.dp,
            color = if (hasPassword) DarkwebCrimson else DarkwebCrimson.copy(alpha = 0.65f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = DarkwebSurface.copy(alpha = 0.94f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DarkwebBlood,
                    border = BorderStroke(1.dp, DarkwebCrimson),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (hasPassword) Icons.Rounded.Lock else Icons.Rounded.VpnKey,
                            contentDescription = null,
                            tint = DarkwebCrimsonBright,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_uncensored_password_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = DarkwebCrimsonBright
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (hasPassword) DarkwebBlood else Color(0xFF1F1618),
                            border = BorderStroke(
                                1.dp,
                                if (hasPassword) DarkwebCrimson else DarkwebTextMuted.copy(alpha = 0.4f)
                            )
                        ) {
                            Text(
                                text = stringResource(
                                    if (hasPassword) R.string.settings_uncensored_password_set
                                    else R.string.settings_uncensored_password_not_set
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (hasPassword) DarkwebCrimsonBright else DarkwebTextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_uncensored_password_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkwebTextPrimary.copy(alpha = 0.85f)
                    )
                }
            }

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(if (isUncensored) 8.dp else 14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkwebCrimson,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VpnKey,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (hasPassword) R.string.settings_uncensored_password_manage_btn
                        else R.string.settings_uncensored_password_setup_btn
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private enum class PasswordDialogStep {
    VERIFY_CURRENT,
    RECOVERY_VERIFY,
    MANAGE_OPTIONS,
    ENTER_NEW_PASSWORD,
    SECURITY_QUESTION
}

@Composable
fun UncensoredPasswordDialog(
    hasExistingPassword: Boolean,
    savedQuestionId: String?,
    biometricEnabled: Boolean = false,
    autoLockOnBackground: Boolean = true,
    onToggleBiometric: (Boolean) -> Unit = {},
    onToggleAutoLock: (Boolean) -> Unit = {},
    onVerifyCurrent: (String, (Boolean) -> Unit) -> Unit,
    onResetWithAnswer: (answer: String, newPassword: String, (Boolean) -> Unit) -> Unit,
    onSavePassword: (password: String, question: SecurityQuestion, answer: String) -> Unit,
    onClearPassword: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val biometricSupported = remember(context) { BiometricAuthHelper.canAuthenticate(context) }

    var step by remember {
        mutableStateOf(
            if (hasExistingPassword) PasswordDialogStep.VERIFY_CURRENT
            else PasswordDialogStep.ENTER_NEW_PASSWORD
        )
    }

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    var chosenQuestion by remember { mutableStateOf(SecurityQuestion.randomExcluding()) }
    var questionAnswer by remember { mutableStateOf("") }

    var recoveryAnswer by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val errWrong = stringResource(R.string.uncensored_pass_wrong)
    val errShort = stringResource(R.string.uncensored_pass_too_short)
    val errMismatch = stringResource(R.string.uncensored_pass_mismatch)
    val errAnswerRequired = stringResource(R.string.uncensored_pass_answer_required)
    val errWrongAnswer = stringResource(R.string.uncensored_pass_wrong_answer)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = DarkwebCrimson)
                Text(stringResource(R.string.settings_uncensored_password_title))
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    PasswordDialogStep.VERIFY_CURRENT -> {
                        OutlinedTextField(
                            value = currentPassword,
                            onValueChange = {
                                currentPassword = it
                                errorText = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_current_label)) },
                            singleLine = true,
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(
                                        imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = stringResource(
                                            if (showPass) R.string.action_hide_secret else R.string.action_show_secret
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        errorText?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                        TextButton(
                            onClick = {
                                errorText = null
                                step = PasswordDialogStep.RECOVERY_VERIFY
                            }
                        ) {
                            Text(stringResource(R.string.uncensored_pass_forgot))
                        }
                    }

                    PasswordDialogStep.RECOVERY_VERIFY -> {
                        val savedQ = SecurityQuestion.fromId(savedQuestionId)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.uncensored_pass_security_q_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(savedQ.labelRes()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        OutlinedTextField(
                            value = recoveryAnswer,
                            onValueChange = {
                                recoveryAnswer = it
                                errorText = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_answer_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = {
                                newPassword = it
                                errorText = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_new_label)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                errorText = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_confirm_label)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        errorText?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    PasswordDialogStep.MANAGE_OPTIONS -> {
                        if (biometricSupported) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.uncensored_biometric_toggle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = biometricEnabled,
                                    onCheckedChange = onToggleBiometric
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.uncensored_autolock_toggle),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = autoLockOnBackground,
                                onCheckedChange = onToggleAutoLock
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                newPassword = ""
                                confirmPassword = ""
                                questionAnswer = ""
                                chosenQuestion = SecurityQuestion.randomExcluding()
                                errorText = null
                                step = PasswordDialogStep.ENTER_NEW_PASSWORD
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.uncensored_pass_change_action))
                        }
                        OutlinedButton(
                            onClick = {
                                onClearPassword()
                                onDismiss()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.uncensored_pass_remove_action))
                        }
                    }

                    PasswordDialogStep.ENTER_NEW_PASSWORD -> {
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = {
                                newPassword = it
                                errorText = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_new_label)) },
                            singleLine = true,
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(
                                        imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = stringResource(
                                            if (showPass) R.string.action_hide_secret else R.string.action_show_secret
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                errorText = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_confirm_label)) },
                            singleLine = true,
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        errorText?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    PasswordDialogStep.SECURITY_QUESTION -> {
                        Text(
                            text = stringResource(R.string.uncensored_pass_step2_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.uncensored_pass_security_q_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = stringResource(chosenQuestion.labelRes()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                chosenQuestion = SecurityQuestion.randomExcluding(chosenQuestion.id)
                                questionAnswer = ""
                                errorText = null
                            }
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.uncensored_pass_shuffle_q))
                        }
                        OutlinedTextField(
                            value = questionAnswer,
                            onValueChange = {
                                questionAnswer = it
                                errorText = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_answer_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        errorText?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (step) {
                PasswordDialogStep.VERIFY_CURRENT -> {
                    Button(
                        onClick = {
                            onVerifyCurrent(currentPassword) { ok ->
                                if (ok) {
                                    errorText = null
                                    step = PasswordDialogStep.MANAGE_OPTIONS
                                } else {
                                    errorText = errWrong
                                }
                            }
                        },
                        enabled = currentPassword.isNotBlank()
                    ) {
                        Text(stringResource(R.string.uncensored_pass_verify_action))
                    }
                }

                PasswordDialogStep.RECOVERY_VERIFY -> {
                    Button(
                        onClick = {
                            val trimmed = newPassword.trim()
                            when {
                                trimmed.length < 4 -> errorText = errShort
                                trimmed != confirmPassword.trim() -> errorText = errMismatch
                                else -> {
                                    onResetWithAnswer(recoveryAnswer, trimmed) { ok ->
                                        if (ok) onDismiss() else errorText = errWrongAnswer
                                    }
                                }
                            }
                        },
                        enabled = recoveryAnswer.isNotBlank() && newPassword.isNotBlank()
                    ) {
                        Text(stringResource(R.string.uncensored_pass_save))
                    }
                }

                PasswordDialogStep.MANAGE_OPTIONS -> Unit

                PasswordDialogStep.ENTER_NEW_PASSWORD -> {
                    Button(
                        onClick = {
                            val trimmed = newPassword.trim()
                            when {
                                trimmed.length < 4 -> errorText = errShort
                                trimmed != confirmPassword.trim() -> errorText = errMismatch
                                else -> {
                                    errorText = null
                                    chosenQuestion = SecurityQuestion.randomExcluding()
                                    step = PasswordDialogStep.SECURITY_QUESTION
                                }
                            }
                        },
                        enabled = newPassword.isNotBlank()
                    ) {
                        Text(stringResource(R.string.uncensored_pass_next))
                    }
                }

                PasswordDialogStep.SECURITY_QUESTION -> {
                    Button(
                        onClick = {
                            if (questionAnswer.trim().isBlank()) {
                                errorText = errAnswerRequired
                            } else {
                                onSavePassword(newPassword.trim(), chosenQuestion, questionAnswer.trim())
                                onDismiss()
                            }
                        },
                        enabled = questionAnswer.isNotBlank()
                    ) {
                        Text(stringResource(R.string.uncensored_pass_save))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
