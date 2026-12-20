package com.musenatix.app.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.errorOrNull
import com.musenatix.app.data.repository.AccountManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val total: Int = 0,
    val favoriteCount: Int = 0,
    val recent: AccountEntity? = null,
    val quickAccess: List<AccountEntity> = emptyList(),
)

class DashboardViewModel(private val manager: AccountManager) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = manager.getAllAccounts()
        .map { list ->
            DashboardUiState(
                total = list.size,
                favoriteCount = list.count { it.isFavorite },
                recent = list.filter { it.lastUsedAt != null }.maxByOrNull { it.lastUsedAt ?: 0L },
                quickAccess = list
                    .sortedWith(
                        compareByDescending<AccountEntity> { it.isFavorite }
                            .thenByDescending { it.lastUsedAt ?: 0L }
                            .thenBy { it.accountName.lowercase() }
                    )
                    .take(QUICK_ACCESS_COUNT),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    suspend fun addAccount(draft: AccountDraft): AccountError? = manager.addAccount(draft).errorOrNull()

    private companion object {
        const val QUICK_ACCESS_COUNT = 6
    }
}
