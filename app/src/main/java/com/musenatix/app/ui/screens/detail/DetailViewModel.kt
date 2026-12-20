package com.musenatix.app.ui.screens.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.errorOrNull
import com.musenatix.app.data.repository.AccountManager
import com.musenatix.app.integration.LaunchConfig
import com.musenatix.app.integration.LaunchResult
import com.musenatix.app.integration.MuseIntegration
import com.musenatix.app.integration.isSuccess
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Found(val account: AccountEntity) : DetailUiState
    data object Missing : DetailUiState
}

data class LaunchOutcome(val result: LaunchResult, val account: AccountEntity)

class DetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val manager: AccountManager,
    private val integration: MuseIntegration,
    private val launchConfig: Flow<LaunchConfig>,
) : ViewModel() {

    private val accountId: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ACCOUNT_ID))

    val uiState: StateFlow<DetailUiState> = manager.observeAccount(accountId)
        .map { if (it == null) DetailUiState.Missing else DetailUiState.Found(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState.Loading)

    private val _outcome = MutableStateFlow<LaunchOutcome?>(null)
    val outcome: StateFlow<LaunchOutcome?> = _outcome

    private val errorChannel = Channel<AccountError>(Channel.BUFFERED)
    val errors: Flow<AccountError> = errorChannel.receiveAsFlow()

    /** Opens Muse AI. The user still switches accounts manually inside that app. */
    fun useAccount() {
        val account = (uiState.value as? DetailUiState.Found)?.account ?: return
        viewModelScope.launch {
            val result = integration.launch(launchConfig.first())
            if (result.isSuccess) {
                manager.updateLastUsed(account.id).errorOrNull()?.let { errorChannel.send(it) }
            }
            _outcome.value = LaunchOutcome(result, account)
        }
    }

    fun consumeOutcome() {
        _outcome.value = null
    }

    fun toggleFavorite() {
        val account = (uiState.value as? DetailUiState.Found)?.account ?: return
        viewModelScope.launch {
            manager.updateFavoriteStatus(account.id, !account.isFavorite).errorOrNull()?.let { errorChannel.send(it) }
        }
    }

    suspend fun updateAccount(draft: AccountDraft): AccountError? =
        manager.updateAccount(accountId, draft).errorOrNull()

    fun deleteAccount() {
        viewModelScope.launch {
            manager.deleteAccount(accountId).errorOrNull()?.let { errorChannel.send(it) }
        }
    }

    companion object {
        const val ARG_ACCOUNT_ID = "accountId"
    }
}
