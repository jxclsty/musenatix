package com.musenatix.app.ui.screens.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.AccountFilter
import com.musenatix.app.data.model.SortOrder
import com.musenatix.app.data.model.errorOrNull
import com.musenatix.app.data.repository.AccountManager
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AccountsUiState(
    val accounts: List<AccountEntity> = emptyList(),
    val total: Int = 0,
    val query: String = "",
    val sort: SortOrder = SortOrder.ALPHABETICAL,
    val favoritesOnly: Boolean = false,
)

class AccountsViewModel(
    private val manager: AccountManager,
    defaultSort: Flow<SortOrder>,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val chosenSort = MutableStateFlow<SortOrder?>(null)
    private val favoritesOnly = MutableStateFlow(false)

    private val errorChannel = Channel<AccountError>(Channel.BUFFERED)
    val errors: Flow<AccountError> = errorChannel.receiveAsFlow()

    val uiState: StateFlow<AccountsUiState> = combine(
        manager.getAllAccounts(), query, chosenSort, favoritesOnly, defaultSort,
    ) { all, q, chosen, favs, fallbackSort ->
        val sort = chosen ?: fallbackSort
        AccountsUiState(
            accounts = AccountFilter.apply(all, q, sort, favs),
            total = all.size,
            query = q,
            sort = sort,
            favoritesOnly = favs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountsUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onSortChange(sort: SortOrder) {
        chosenSort.value = sort
    }

    fun onFavoritesOnlyChange(value: Boolean) {
        favoritesOnly.value = value
    }

    fun toggleFavorite(account: AccountEntity) {
        viewModelScope.launch {
            manager.updateFavoriteStatus(account.id, !account.isFavorite).errorOrNull()?.let { errorChannel.send(it) }
        }
    }

    suspend fun addAccount(draft: AccountDraft): AccountError? = manager.addAccount(draft).errorOrNull()
}
