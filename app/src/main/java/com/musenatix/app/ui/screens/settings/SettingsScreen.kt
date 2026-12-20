package com.musenatix.app.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musenatix.app.BuildConfig
import com.musenatix.app.data.model.MAX_ACCOUNTS
import com.musenatix.app.data.model.SortOrder
import com.musenatix.app.data.settings.ThemeMode
import com.musenatix.app.integration.InstalledApp
import com.musenatix.app.integration.TargetValidator
import com.musenatix.app.ui.AppViewModelProvider
import com.musenatix.app.ui.components.ConfirmDialog
import com.musenatix.app.ui.util.message

@Composable
fun SettingsScreen(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    var showTarget by rememberSaveable { mutableStateOf(false) }
    var showClear by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it.text()) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) viewModel.exportBackup(uri) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.importBackup(uri) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_settings")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        Section("Appearance") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
        }

        Section("Muse AI app") {
            val pkg = settings.targetPackage
            val installed = remember(pkg) { viewModel.isInstalled(pkg) }
            Text(
                if (pkg.isEmpty()) "Not configured" else pkg,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                when {
                    pkg.isEmpty() -> "Choose the installed Muse AI app so \"Use Account\" can open it."
                    installed -> "Installed on this phone."
                    else -> "Not installed on this phone."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (settings.fallbackUrl.isNotEmpty()) {
                Text(
                    "Web fallback: ${settings.fallbackUrl}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = { showTarget = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("configure_target"),
            ) { Text("Configure Muse AI app") }
        }

        Section("Account preferences") {
            Text("Default sort order", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.defaultSort == SortOrder.ALPHABETICAL,
                    onClick = { viewModel.setDefaultSort(SortOrder.ALPHABETICAL) },
                    label = { Text("A–Z") },
                )
                FilterChip(
                    selected = settings.defaultSort == SortOrder.RECENT,
                    onClick = { viewModel.setDefaultSort(SortOrder.RECENT) },
                    label = { Text("Recently used") },
                )
            }
        }

        Section("Backup & restore") {
            Text(
                "Backups contain account profiles only (names, emails, notes). No passwords or login data are stored or exported. " +
                    "Importing merges into your list and skips duplicates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { exportLauncher.launch("musenatix-backup.json") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_button"),
            ) { Text("Export backup") }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("import_button"),
            ) { Text("Import backup") }
        }

        Section("Data") {
            OutlinedButton(
                onClick = { showClear = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("clear_data_button"),
            ) { Text("Clear local data", color = MaterialTheme.colorScheme.error) }
        }

        Section("About") {
            Text("MUSENATIX ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Account Switcher (manual). Keeps up to $MAX_ACCOUNTS account profiles on this device. " +
                    "Local-first: no server, no network access, no permissions requested.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showTarget) {
        TargetAppDialog(
            initialPackage = settings.targetPackage,
            initialUrl = settings.fallbackUrl,
            apps = apps,
            onLoadApps = viewModel::loadInstalledApps,
            onSave = { pkg, url ->
                viewModel.saveTarget(pkg, url)
                showTarget = false
            },
            onDismiss = { showTarget = false },
        )
    }

    if (showClear) {
        ConfirmDialog(
            title = "Clear all local data?",
            message = "This permanently deletes every account profile and resets all settings on this device. " +
                "Export a backup first if you may need them again.",
            confirmLabel = "Clear everything",
            onConfirm = {
                showClear = false
                viewModel.clearData()
            },
            onDismiss = { showClear = false },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Card(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun TargetAppDialog(
    initialPackage: String,
    initialUrl: String,
    apps: List<InstalledApp>,
    onLoadApps: () -> Unit,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var pkg by rememberSaveable { mutableStateOf(initialPackage) }
    var url by rememberSaveable { mutableStateOf(initialUrl) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf("") }

    if (picking) {
        val shown = apps.filter {
            filter.isBlank() || it.label.contains(filter, ignoreCase = true) ||
                it.packageName.contains(filter, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text("Choose app") },
            text = {
                Column {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        singleLine = true,
                        placeholder = { Text("Filter apps") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.padding(4.dp))
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(shown, key = { it.packageName }) { app ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pkg = app.packageName
                                        picking = false
                                    }
                                    .padding(vertical = 10.dp),
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Back") } },
        )
        return
    }

    val pkgOk = TargetValidator.isValidPackage(pkg.trim())
    val urlOk = TargetValidator.isValidUrl(url.trim())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Muse AI app") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = pkg,
                    onValueChange = { pkg = it },
                    label = { Text("Package name") },
                    singleLine = true,
                    isError = !pkgOk,
                    supportingText = { if (!pkgOk) Text("Looks invalid. Example: com.example.app") },
                    modifier = Modifier.fillMaxWidth().testTag("field_package"),
                )
                TextButton(onClick = {
                    onLoadApps()
                    picking = true
                }) { Text("Pick from installed apps") }
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Web link fallback (optional)") },
                    singleLine = true,
                    isError = !urlOk,
                    supportingText = { if (!urlOk) Text("Must start with http:// or https://") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth().testTag("field_url"),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = pkgOk && urlOk,
                onClick = { onSave(pkg.trim(), url.trim()) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun SettingsEvent.text(): String = when (this) {
    is SettingsEvent.Exported -> "Exported $count account${if (count == 1) "" else "s"}."
    is SettingsEvent.Imported -> buildString {
        append("Imported ${summary.added} account${if (summary.added == 1) "" else "s"}.")
        if (summary.duplicates > 0) append(" ${summary.duplicates} duplicate(s) skipped.")
        if (summary.overCapacity > 0) append(" ${summary.overCapacity} skipped (limit $MAX_ACCOUNTS).")
        val invalid = summary.invalid + skippedInvalid
        if (invalid > 0) append(" $invalid invalid entr${if (invalid == 1) "y" else "ies"} skipped.")
    }
    is SettingsEvent.BackupFailed -> error.message()
    SettingsEvent.DataCleared -> "All local data cleared."
    SettingsEvent.TargetSaved -> "Muse AI app saved."
}
