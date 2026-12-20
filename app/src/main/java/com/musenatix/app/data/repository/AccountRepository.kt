package com.musenatix.app.data.repository

import com.musenatix.app.data.local.AccountDao
import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.AccountResult
import com.musenatix.app.data.model.AccountValidator
import com.musenatix.app.data.model.ImportCandidate
import com.musenatix.app.data.model.ImportSummary
import com.musenatix.app.data.model.MAX_ACCOUNTS
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Room-backed [AccountManager]. All DAO calls are suspend/Flow (Room runs them off the main thread).
 * Writes are serialized with a mutex so the 20-account cap and duplicate checks cannot race.
 */
class AccountRepository(
    private val dao: AccountDao,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : AccountManager {

    private val writeLock = Mutex()

    override fun getAllAccounts(): Flow<List<AccountEntity>> = dao.observeAll()

    override fun getFavoriteAccounts(): Flow<List<AccountEntity>> = dao.observeFavorites()

    override fun searchAccounts(query: String): Flow<List<AccountEntity>> {
        val q = query.trim()
        return if (q.isEmpty()) dao.observeAll() else dao.search(q)
    }

    override fun observeAccount(id: Long): Flow<AccountEntity?> = dao.observeById(id)

    override suspend fun getAccountById(id: Long): AccountEntity? =
        try {
            dao.getById(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    override suspend fun addAccount(draft: AccountDraft): AccountResult<Long> = writeLock.withLock {
        val d = AccountValidator.normalize(draft)
        val invalid = AccountValidator.validate(d)
        if (invalid != null) return@withLock AccountResult.Failure(invalid)
        guarded<Long> {
            if (dao.count() >= MAX_ACCOUNTS) return@guarded AccountResult.Failure(AccountError.CAPACITY_REACHED)
            if (isDuplicate(d, 0L)) return@guarded AccountResult.Failure(AccountError.DUPLICATE)
            val now = clock()
            val id = dao.insert(
                AccountEntity(
                    accountName = d.accountName,
                    email = d.email,
                    notes = d.notes,
                    avatarColor = d.avatarColor,
                    isFavorite = d.isFavorite,
                    lastUsedAt = null,
                    createdAt = now,
                    updatedAt = now,
                )
            )
            AccountResult.Success(id)
        }
    }

    override suspend fun updateAccount(id: Long, draft: AccountDraft): AccountResult<Unit> = writeLock.withLock {
        val d = AccountValidator.normalize(draft)
        val invalid = AccountValidator.validate(d)
        if (invalid != null) return@withLock AccountResult.Failure(invalid)
        guarded<Unit> {
            val existing = dao.getById(id) ?: return@guarded AccountResult.Failure(AccountError.NOT_FOUND)
            if (isDuplicate(d, id)) return@guarded AccountResult.Failure(AccountError.DUPLICATE)
            dao.update(
                existing.copy(
                    accountName = d.accountName,
                    email = d.email,
                    notes = d.notes,
                    avatarColor = d.avatarColor,
                    isFavorite = d.isFavorite,
                    updatedAt = clock(),
                )
            )
            AccountResult.Success(Unit)
        }
    }

    override suspend fun deleteAccount(id: Long): AccountResult<Unit> = writeLock.withLock {
        guarded<Unit> {
            if (dao.deleteById(id) == 0) AccountResult.Failure(AccountError.NOT_FOUND) else AccountResult.Success(Unit)
        }
    }

    override suspend fun updateFavoriteStatus(id: Long, favorite: Boolean): AccountResult<Unit> = writeLock.withLock {
        guarded<Unit> {
            if (dao.setFavorite(id, favorite, clock()) == 0) AccountResult.Failure(AccountError.NOT_FOUND)
            else AccountResult.Success(Unit)
        }
    }

    override suspend fun updateLastUsed(id: Long): AccountResult<Unit> = writeLock.withLock {
        guarded<Unit> {
            if (dao.setLastUsed(id, clock()) == 0) AccountResult.Failure(AccountError.NOT_FOUND)
            else AccountResult.Success(Unit)
        }
    }

    override suspend fun importAccounts(candidates: List<ImportCandidate>): AccountResult<ImportSummary> =
        writeLock.withLock {
            guarded<ImportSummary> {
                var added = 0
                var duplicates = 0
                var invalid = 0
                var overCapacity = 0
                var count = dao.count()
                for (candidate in candidates) {
                    val d = AccountValidator.normalize(candidate.draft)
                    if (AccountValidator.validate(d) != null) {
                        invalid++
                        continue
                    }
                    if (count >= MAX_ACCOUNTS) {
                        overCapacity++
                        continue
                    }
                    if (isDuplicate(d, 0L)) {
                        duplicates++
                        continue
                    }
                    val now = clock()
                    dao.insert(
                        AccountEntity(
                            accountName = d.accountName,
                            email = d.email,
                            notes = d.notes,
                            avatarColor = d.avatarColor,
                            isFavorite = d.isFavorite,
                            lastUsedAt = candidate.lastUsedAt,
                            createdAt = candidate.createdAt ?: now,
                            updatedAt = now,
                        )
                    )
                    count++
                    added++
                }
                AccountResult.Success(ImportSummary(added, duplicates, invalid, overCapacity))
            }
        }

    override suspend fun clearAll(): AccountResult<Unit> = writeLock.withLock {
        guarded<Unit> {
            dao.deleteAll()
            AccountResult.Success(Unit)
        }
    }

    private suspend fun isDuplicate(d: AccountDraft, excludeId: Long): Boolean =
        dao.countByName(d.accountName, excludeId) > 0 ||
            (d.email.isNotEmpty() && dao.countByEmail(d.email, excludeId) > 0)

    private inline fun <T> guarded(block: () -> AccountResult<T>): AccountResult<T> =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AccountResult.Failure(AccountError.DATABASE)
        }
}
