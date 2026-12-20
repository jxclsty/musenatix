package com.musenatix.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Profile data only. Passwords, cookies and session tokens are never stored. */
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountName: String,
    val email: String,
    val notes: String?,
    val avatarColor: String,
    val isFavorite: Boolean,
    val lastUsedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)
