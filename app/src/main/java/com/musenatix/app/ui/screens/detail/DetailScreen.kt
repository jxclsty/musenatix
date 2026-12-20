package com.musenatix.app.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.model.AccountStatus
import com.musenatix.app.integration.LaunchResult
import com.musenatix.app.integration.isSuccess
import com.musenatix.app.ui.AppViewModelProvider
import com.musenatix.app.ui.components.AccountAvatar
import com.musenatix.app.ui.components.AccountStatusIndicator
import com.musenatix.app.ui.components.DeleteConfirmationDialog
import com.musenatix.app.ui.components.EditAccountDialog
import com.musenatix.app.ui.util.formatTimestamp
import com.musenatix.app.ui.util.message
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val outcome by viewModel.outcome.collectAsStateWithLifecycle()
    var showEdit by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state) {
        if (state is DetailUiState.Missing) onBack()
    }
    LaunchedEffect(Unit) {
        viewModel.errors.collect { snackbarHostState.showSnackbar(it.message()) }
    }
    LaunchedEffect(outcome) {
        val o = outcome ?: return@LaunchedEffect
        if (o.result.isSuccess) {
            viewModel.consumeOutcome()
            val hint = switchHint(o.account)
            scope.launch { snackbarHostState.showSnackbar(hint) }
        }
    }

    val current = state
    Box(modifier.fillMaxSize().testTag("screen_detail")) {
        if (current is DetailUiState.Found) {
            DetailContent(
                account = current.account,
                onBack = onBack,
                onToggleFavorite = viewModel::toggleFavorite,
                onUse = viewModel::useAccount,
                onEdit = { showEdit = true },
                onDelete = { showDelete = true },
            )
        }
    }

    if (current is DetailUiState.Found) {
        if (showEdit) {
            EditAccountDialog(
                account = current.account,
                onSubmit = viewModel::updateAccount,
                onDismiss = { showEdit = false },
            )
        }
        if (showDelete) {
            DeleteConfirmationDialog(
                accountName = current.account.accountName,
                onConfirm = {
                    showDelete = false
                    viewModel.deleteAccount()
                },
                onDismiss = { showDelete = false },
            )
        }
    }

    val failed = outcome
    if (failed != null && !failed.result.isSuccess) {
        LaunchFailureDialog(
            outcome = failed,
            onDismiss = viewModel::consumeOutcome,
            onOpenSettings = {
                viewModel.consumeOutcome()
                onOpenSettings()
            },
        )
    }
}

private fun switchHint(account: AccountEntity): String {
    val who = account.email.ifEmpty { account.accountName }
    return "Muse AI opened. Switch to \"${account.accountName}\" ($who) manually inside the app."
}

@Composable
private fun DetailContent(
    account: AccountEntity,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val status = remember(account.lastUsedAt) { AccountStatus.of(account.lastUsedAt, System.currentTimeMillis()) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (account.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (account.isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (account.isFavorite) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AccountAvatar(account.accountName, account.avatarColor, size = 88.dp)
            Spacer(Modifier.height(12.dp))
            Text(account.accountName, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                account.email.ifEmpty { "No email" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            AccountStatusIndicator(status)
        }

        Spacer(Modifier.height(20.dp))
        Card(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                DetailRow("Email", account.email.ifEmpty { "—" })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailRow("Notes", account.notes ?: "—")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailRow("Favorite", if (account.isFavorite) "Yes" else "No")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailRow("Created", formatTimestamp(account.createdAt))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailRow("Last used", account.lastUsedAt?.let(::formatTimestamp) ?: "Never")
            }
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onUse,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("use_account_button"),
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Use Account")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Opens Muse AI. Account switching stays manual: after it opens, switch to this account inside Muse AI.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("edit_button"),
            ) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Edit")
            }
            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("delete_button"),
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun LaunchFailureDialog(
    outcome: LaunchOutcome,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val account = outcome.account
    val manual = "You can still switch manually: open Muse AI yourself, then sign in to " +
        "\"${account.accountName}\"${if (account.email.isNotEmpty()) " (${account.email})" else ""}."
    val (reason, canConfigure) = when (val r = outcome.result) {
        LaunchResult.NotConfigured -> "No Muse AI app is configured yet." to true
        is LaunchResult.NotInstalled -> "The configured app (${r.packageName}) isn't installed on this phone." to true
        else -> "Android couldn't open the app." to false
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Couldn't open Muse AI") },
        text = { Text("$reason\n\n$manual") },
        confirmButton = {
            if (canConfigure) {
                TextButton(onClick = onOpenSettings) { Text("Open Settings") }
            } else {
                TextButton(onClick = onDismiss) { Text("OK") }
            }
        },
        dismissButton = {
            if (canConfigure) TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
