package com.musenatix.app.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musenatix.app.data.backup.BackupError
import com.musenatix.app.data.backup.BackupOutcome
import com.musenatix.app.data.backup.BackupService
import com.musenatix.app.data.model.ImportSummary
import com.musenatix.app.data.model.SortOrder
import com.musenatix.app.data.settings.AppSettings
import com.musenatix.app.data.settings.SettingsRepository
import com.musenatix.app.data.settings.ThemeMode
import com.musenatix.app.integration.InstalledApp
import com.musenatix.app.integration.MuseIntegration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface SettingsEvent {
    data class Exported(val count: Int) : SettingsEvent
    data class Imported(val summary: ImportSummary, val skippedInvalid: Int) : SettingsEvent
    data class BackupFailed(val error: BackupError) : SettingsEvent
    data object DataCleared : SettingsEvent
    data object TargetSaved : SettingsEvent
}

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val backupService: BackupService,
    private val integration: MuseIntegration,
    private val clearAllData: suspend () -> Unit,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps

    private val eventChannel = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = eventChannel.receiveAsFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDefaultSort(sort: SortOrder) {
        viewModelScope.launch { settingsRepository.setDefaultSort(sort) }
    }

    fun saveTarget(packageName: String, url: String) {
        viewModelScope.launch {
            settingsRepository.setTarget(packageName, url)
            eventChannel.send(SettingsEvent.TargetSaved)
        }
    }

    fun isInstalled(packageName: String): Boolean = integration.isInstalled(packageName)

    fun loadInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = withContext(Dispatchers.Default) { integration.launchableApps() }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch { eventChannel.send(backupService.exportTo(uri).toEvent()) }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch { eventChannel.send(backupService.importFrom(uri).toEvent()) }
    }

    fun clearData() {
        viewModelScope.launch {
            clearAllData()
            eventChannel.send(SettingsEvent.DataCleared)
        }
    }

    private fun BackupOutcome.toEvent(): SettingsEvent = when (this) {
        is BackupOutcome.Exported -> SettingsEvent.Exported(count)
        is BackupOutcome.Imported -> SettingsEvent.Imported(summary, skippedInvalid)
        is BackupOutcome.Failed -> SettingsEvent.BackupFailed(error)
    }
}
