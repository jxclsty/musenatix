package com.musenatix.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.musenatix.app.data.model.SortOrder
import com.musenatix.app.integration.LaunchConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "musenatix_settings")

enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val targetPackage: String = "",
    val fallbackUrl: String = "",
    val defaultSort: SortOrder = SortOrder.ALPHABETICAL,
) {
    val launchConfig: LaunchConfig get() = LaunchConfig(targetPackage, fallbackUrl)
}

class SettingsRepository(private val store: DataStore<Preferences>) {

    val settings: Flow<AppSettings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            AppSettings(
                themeMode = p[THEME].toEnum(ThemeMode.DARK),
                targetPackage = p[PACKAGE].orEmpty(),
                fallbackUrl = p[URL].orEmpty(),
                defaultSort = p[SORT].toEnum(SortOrder.ALPHABETICAL),
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[THEME] = mode.name }
    }

    suspend fun setDefaultSort(sort: SortOrder) {
        store.edit { it[SORT] = sort.name }
    }

    suspend fun setTarget(packageName: String, fallbackUrl: String) {
        store.edit {
            it[PACKAGE] = packageName.trim()
            it[URL] = fallbackUrl.trim()
        }
    }

    suspend fun reset() {
        store.edit { it.clear() }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme_mode")
        val PACKAGE = stringPreferencesKey("target_package")
        val URL = stringPreferencesKey("fallback_url")
        val SORT = stringPreferencesKey("default_sort")
    }
}

private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
    enumValues<E>().firstOrNull { it.name == this } ?: default
