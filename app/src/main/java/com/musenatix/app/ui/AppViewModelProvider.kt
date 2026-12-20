package com.musenatix.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.musenatix.app.AppContainer
import com.musenatix.app.MusenatixApplication
import com.musenatix.app.ui.screens.accounts.AccountsViewModel
import com.musenatix.app.ui.screens.dashboard.DashboardViewModel
import com.musenatix.app.ui.screens.detail.DetailViewModel
import com.musenatix.app.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MusenatixApplication).container

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            DashboardViewModel(container().accountManager)
        }
        initializer {
            val c = container()
            AccountsViewModel(
                manager = c.accountManager,
                defaultSort = c.settingsRepository.settings.map { it.defaultSort }.distinctUntilChanged(),
            )
        }
        initializer {
            val c = container()
            DetailViewModel(
                savedStateHandle = createSavedStateHandle(),
                manager = c.accountManager,
                integration = c.museIntegration,
                launchConfig = c.settingsRepository.settings.map { it.launchConfig },
            )
        }
        initializer {
            val c = container()
            SettingsViewModel(
                settingsRepository = c.settingsRepository,
                backupService = c.backupService,
                integration = c.museIntegration,
                clearAllData = { c.clearAllData() },
            )
        }
    }
}
