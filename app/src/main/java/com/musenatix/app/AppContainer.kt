package com.musenatix.app

import android.content.Context
import com.musenatix.app.data.backup.BackupService
import com.musenatix.app.data.local.AppDatabase
import com.musenatix.app.data.repository.AccountManager
import com.musenatix.app.data.repository.AccountRepository
import com.musenatix.app.data.settings.SettingsRepository
import com.musenatix.app.data.settings.settingsDataStore
import com.musenatix.app.integration.MuseIntegration
import com.musenatix.app.integration.MuseLauncher

/** Manual dependency container (small app, no DI framework needed). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database by lazy { AppDatabase.create(appContext) }

    val accountManager: AccountManager by lazy { AccountRepository(database.accountDao()) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext.settingsDataStore) }
    val museIntegration: MuseIntegration by lazy { MuseLauncher(appContext) }
    val backupService: BackupService by lazy { BackupService(appContext, accountManager) }

    /** Wipes every account and all preferences. Always confirmed in the UI first. */
    suspend fun clearAllData() {
        accountManager.clearAll()
        settingsRepository.reset()
    }
}
