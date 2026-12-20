package com.musenatix.app

import com.musenatix.app.data.local.AccountDao
import com.musenatix.app.data.local.AccountEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory DAO so repository and ViewModel logic can be tested on the JVM. */
class FakeAccountDao : AccountDao {
    private val items = MutableStateFlow<List<AccountEntity>>(emptyList())
    private var nextId = 1L
    var failOnInsert = false

    private fun sorted(list: List<AccountEntity>) = list.sortedBy { it.accountName.lowercase() }

    override fun observeAll(): Flow<List<AccountEntity>> = items.map { sorted(it) }
    override fun observeFavorites(): Flow<List<AccountEntity>> = items.map { l -> sorted(l.filter { it.isFavorite }) }
    override fun search(query: String): Flow<List<AccountEntity>> = items.map { l ->
        sorted(l.filter { it.accountName.contains(query, true) || it.email.contains(query, true) })
    }
    override fun observeById(id: Long): Flow<AccountEntity?> = items.map { l -> l.firstOrNull { it.id == id } }
    override suspend fun getById(id: Long): AccountEntity? = items.value.firstOrNull { it.id == id }
    override suspend fun count(): Int = items.value.size
    override suspend fun countByName(name: String, excludeId: Long): Int =
        items.value.count { it.accountName.equals(name, true) && it.id != excludeId }
    override suspend fun countByEmail(email: String, excludeId: Long): Int =
        items.value.count { it.email.isNotEmpty() && it.email.equals(email, true) && it.id != excludeId }

    override suspend fun insert(account: AccountEntity): Long {
        if (failOnInsert) throw IllegalStateException("simulated database failure")
        val id = nextId++
        items.value = items.value + account.copy(id = id)
        return id
    }

    override suspend fun update(account: AccountEntity): Int {
        val exists = items.value.any { it.id == account.id }
        if (exists) items.value = items.value.map { if (it.id == account.id) account else it }
        return if (exists) 1 else 0
    }

    override suspend fun deleteById(id: Long): Int {
        val before = items.value.size
        items.value = items.value.filterNot { it.id == id }
        return before - items.value.size
    }

    override suspend fun deleteAll() {
        items.value = emptyList()
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long): Int =
        mutate(id) { it.copy(isFavorite = favorite, updatedAt = updatedAt) }

    override suspend fun setLastUsed(id: Long, lastUsedAt: Long): Int =
        mutate(id) { it.copy(lastUsedAt = lastUsedAt) }

    private fun mutate(id: Long, change: (AccountEntity) -> AccountEntity): Int {
        val exists = items.value.any { it.id == id }
        if (exists) items.value = items.value.map { if (it.id == id) change(it) else it }
        return if (exists) 1 else 0
    }
}
