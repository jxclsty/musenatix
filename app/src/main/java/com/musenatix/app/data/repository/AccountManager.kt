package com.musenatix.app.data.repository

import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.AccountResult
import com.musenatix.app.data.model.ImportCandidate
import com.musenatix.app.data.model.ImportSummary
import kotlinx.coroutines.flow.Flow

/** Public contract for account profile management. ViewModels depend on this, not on Room. */
interface AccountManager {
    fun getAllAccounts(): Flow<List<AccountEntity>>
    fun getFavoriteAccounts(): Flow<List<AccountEntity>>
    fun searchAccounts(query: String): Flow<List<AccountEntity>>
    fun observeAccount(id: Long): Flow<AccountEntity?>
    suspend fun getAccountById(id: Long): AccountEntity?

    suspend fun addAccount(draft: AccountDraft): AccountResult<Long>
    suspend fun updateAccount(id: Long, draft: AccountDraft): AccountResult<Unit>
    suspend fun deleteAccount(id: Long): AccountResult<Unit>
    suspend fun updateFavoriteStatus(id: Long, favorite: Boolean): AccountResult<Unit>
    suspend fun updateLastUsed(id: Long): AccountResult<Unit>

    suspend fun importAccounts(candidates: List<ImportCandidate>): AccountResult<ImportSummary>
    suspend fun clearAll(): AccountResult<Unit>
}
