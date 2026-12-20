package com.musenatix.app.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.AccountValidator
import com.musenatix.app.data.model.AvatarColors
import com.musenatix.app.ui.util.message
import com.musenatix.app.ui.util.toComposeColor
import kotlinx.coroutines.launch

/** Shared form used by both the add and edit dialogs. Shows validation errors inline. */
@Composable
fun AccountFormDialog(
    title: String,
    confirmLabel: String,
    initial: AccountDraft,
    onSubmit: suspend (AccountDraft) -> AccountError?,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial.accountName) }
    var email by rememberSaveable { mutableStateOf(initial.email) }
    var notes by rememberSaveable { mutableStateOf(initial.notes.orEmpty()) }
    var color by rememberSaveable { mutableStateOf(initial.avatarColor) }
    var error by remember { mutableStateOf<AccountError?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val currentError = error
    val nameError = currentError == AccountError.EMPTY_NAME ||
        currentError == AccountError.NAME_TOO_LONG ||
        currentError == AccountError.DUPLICATE
    val emailError = currentError == AccountError.INVALID_EMAIL
    val errorText = currentError?.message().orEmpty()

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= AccountValidator.MAX_NAME) {
                            name = it
                            error = null
                        }
                    },
                    label = { Text("Account name") },
                    singleLine = true,
                    isError = nameError,
                    supportingText = { if (nameError) Text(errorText) },
                    modifier = Modifier.fillMaxWidth().testTag("field_name"),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        error = null
                    },
                    label = { Text("Email (optional)") },
                    singleLine = true,
                    isError = emailError,
                    supportingText = { if (emailError) Text(errorText) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("field_email"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= AccountValidator.MAX_NOTES) notes = it },
                    label = { Text("Notes (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("field_notes"),
                )
                Text("Avatar color", style = MaterialTheme.typography.labelLarge)
                ColorSwatches(selectedHex = color, onSelect = { color = it })
                if (currentError != null && !nameError && !emailError) {
                    Text(errorText, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                modifier = Modifier.testTag("dialog_confirm"),
                onClick = {
                    saving = true
                    scope.launch {
                        val result = onSubmit(AccountDraft(name, email, notes.ifBlank { null }, color, initial.isFavorite))
                        saving = false
                        if (result == null) onDismiss() else error = result
                    }
                },
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
        },
    )
}

@Composable
private fun ColorSwatches(selectedHex: String, onSelect: (String) -> Unit) {
    Column {
        AvatarColors.palette.chunked(4).forEach { rowColors ->
            Row {
                rowColors.forEach { hex ->
                    val isSelected = hex == selectedHex
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).clickable { onSelect(hex) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(hex.toComposeColor())
                                .then(
                                    if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddAccountDialog(
    initialColor: String,
    onSubmit: suspend (AccountDraft) -> AccountError?,
    onDismiss: () -> Unit,
) {
    AccountFormDialog(
        title = "Add account",
        confirmLabel = "Add",
        initial = AccountDraft(accountName = "", avatarColor = initialColor),
        onSubmit = onSubmit,
        onDismiss = onDismiss,
    )
}

@Composable
fun EditAccountDialog(
    account: AccountEntity,
    onSubmit: suspend (AccountDraft) -> AccountError?,
    onDismiss: () -> Unit,
) {
    AccountFormDialog(
        title = "Edit account",
        confirmLabel = "Save",
        initial = AccountDraft(account.accountName, account.email, account.notes, account.avatarColor, account.isFavorite),
        onSubmit = onSubmit,
        onDismiss = onDismiss,
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("confirm_destructive")) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun DeleteConfirmationDialog(accountName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = "Delete account?",
        message = "\"$accountName\" will be removed from MUSENATIX. This only deletes the profile saved here; " +
            "your real Muse AI account is not affected.",
        confirmLabel = "Delete",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
