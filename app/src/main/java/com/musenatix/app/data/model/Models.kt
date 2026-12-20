package com.musenatix.app.data.model

import com.musenatix.app.data.local.AccountEntity

const val MAX_ACCOUNTS = 20

/** User-editable profile fields (no credentials of any kind). */
data class AccountDraft(
    val accountName: String,
    val email: String = "",
    val notes: String? = null,
    val avatarColor: String = AvatarColors.default,
    val isFavorite: Boolean = false,
)

/** A draft plus optional timestamps preserved from a backup file. */
data class ImportCandidate(
    val draft: AccountDraft,
    val lastUsedAt: Long? = null,
    val createdAt: Long? = null,
)

data class ImportSummary(
    val added: Int,
    val duplicates: Int,
    val invalid: Int,
    val overCapacity: Int,
)

enum class AccountError {
    EMPTY_NAME,
    NAME_TOO_LONG,
    INVALID_EMAIL,
    DUPLICATE,
    CAPACITY_REACHED,
    NOT_FOUND,
    DATABASE,
}

sealed interface AccountResult<out T> {
    data class Success<out T>(val value: T) : AccountResult<T>
    data class Failure(val error: AccountError) : AccountResult<Nothing>
}

fun <T> AccountResult<T>.errorOrNull(): AccountError? = (this as? AccountResult.Failure)?.error

enum class SortOrder { ALPHABETICAL, RECENT }

enum class AccountStatus {
    NEVER_USED,
    RECENT,
    IDLE;

    companion object {
        const val RECENT_WINDOW_MS = 7L * 24 * 60 * 60 * 1000

        fun of(lastUsedAt: Long?, now: Long): AccountStatus = when {
            lastUsedAt == null -> NEVER_USED
            now - lastUsedAt <= RECENT_WINDOW_MS -> RECENT
            else -> IDLE
        }
    }
}

object AvatarColors {
    val palette = listOf(
        "#8B5CF6", "#6366F1", "#0EA5E9", "#14B8A6",
        "#16A34A", "#D97706", "#E11D48", "#DB2777",
    )
    val default: String = palette.first()
    private val HEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun isValid(value: String): Boolean = HEX.matches(value)
    fun forIndex(index: Int): String = palette[index.mod(palette.size)]
}

object AccountValidator {
    const val MAX_NAME = 50
    const val MAX_NOTES = 500
    private val EMAIL = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    fun normalize(draft: AccountDraft): AccountDraft = draft.copy(
        accountName = draft.accountName.trim(),
        email = draft.email.trim(),
        notes = draft.notes?.trim()?.take(MAX_NOTES)?.takeIf { it.isNotEmpty() },
        avatarColor = if (AvatarColors.isValid(draft.avatarColor)) draft.avatarColor else AvatarColors.default,
    )

    /** Expects a normalized draft. Email is optional but must be well-formed when present. */
    fun validate(draft: AccountDraft): AccountError? = when {
        draft.accountName.isEmpty() -> AccountError.EMPTY_NAME
        draft.accountName.length > MAX_NAME -> AccountError.NAME_TOO_LONG
        draft.email.isNotEmpty() && !EMAIL.matches(draft.email) -> AccountError.INVALID_EMAIL
        else -> null
    }
}

object AccountFilter {
    fun apply(
        accounts: List<AccountEntity>,
        query: String,
        sort: SortOrder,
        favoritesOnly: Boolean,
    ): List<AccountEntity> {
        val q = query.trim()
        val filtered = accounts.filter { a ->
            (!favoritesOnly || a.isFavorite) &&
                (q.isEmpty() || a.accountName.contains(q, ignoreCase = true) || a.email.contains(q, ignoreCase = true))
        }
        val byName = compareBy<AccountEntity> { it.accountName.lowercase() }
        return when (sort) {
            SortOrder.ALPHABETICAL -> filtered.sortedWith(byName)
            SortOrder.RECENT -> filtered.sortedWith(
                compareByDescending<AccountEntity> { it.lastUsedAt ?: Long.MIN_VALUE }.then(byName)
            )
        }
    }
}
