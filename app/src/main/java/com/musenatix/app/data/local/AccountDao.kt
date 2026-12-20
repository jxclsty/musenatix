package com.musenatix.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY accountName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE isFavorite = 1 ORDER BY accountName COLLATE NOCASE ASC")
    fun observeFavorites(): Flow<List<AccountEntity>>

    @Query(
        "SELECT * FROM accounts WHERE accountName LIKE '%' || :query || '%' " +
            "OR email LIKE '%' || :query || '%' ORDER BY accountName COLLATE NOCASE ASC"
    )
    fun search(query: String): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    fun observeById(id: Long): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Long): AccountEntity?

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM accounts WHERE LOWER(accountName) = LOWER(:name) AND id != :excludeId")
    suspend fun countByName(name: String, excludeId: Long): Int

    @Query("SELECT COUNT(*) FROM accounts WHERE email != '' AND LOWER(email) = LOWER(:email) AND id != :excludeId")
    suspend fun countByEmail(email: String, excludeId: Long): Int

    @Insert
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity): Int

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()

    @Query("UPDATE accounts SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long): Int

    @Query("UPDATE accounts SET lastUsedAt = :lastUsedAt WHERE id = :id")
    suspend fun setLastUsed(id: Long, lastUsedAt: Long): Int
}
