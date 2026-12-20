package com.musenatix.app.data.backup

import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.AccountValidator
import com.musenatix.app.data.model.AvatarColors
import com.musenatix.app.data.model.ImportCandidate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Profile data only. No credentials, cookies or tokens are ever written to a backup. */
@Serializable
data class BackupFile(
    val app: String = "",
    val version: Int = 0,
    val exportedAt: Long = 0,
    val accounts: List<BackupAccount> = emptyList(),
)

@Serializable
data class BackupAccount(
    val accountName: String = "",
    val email: String = "",
    val notes: String? = null,
    val avatarColor: String = AvatarColors.default,
    val isFavorite: Boolean = false,
    val lastUsedAt: Long? = null,
    val createdAt: Long? = null,
) {
    fun toCandidate() = ImportCandidate(
        draft = AccountDraft(accountName, email, notes, avatarColor, isFavorite),
        lastUsedAt = lastUsedAt,
        createdAt = createdAt,
    )
}

enum class BackupError { IO, UNREADABLE, NOT_MUSENATIX, UNSUPPORTED_VERSION, TOO_LARGE, DATABASE }

sealed interface DecodeResult {
    data class Success(val candidates: List<ImportCandidate>, val skippedInvalid: Int) : DecodeResult
    data class Failure(val error: BackupError) : DecodeResult
}

object BackupCodec {
    const val APP_ID = "MUSENATIX"
    const val FORMAT_VERSION = 1
    const val MAX_BYTES = 1_000_000

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(accounts: List<AccountEntity>, exportedAt: Long): String {
        val file = BackupFile(
            app = APP_ID,
            version = FORMAT_VERSION,
            exportedAt = exportedAt,
            accounts = accounts.map {
                BackupAccount(it.accountName, it.email, it.notes, it.avatarColor, it.isFavorite, it.lastUsedAt, it.createdAt)
            },
        )
        return json.encodeToString(BackupFile.serializer(), file)
    }

    fun decode(text: String): DecodeResult {
        if (text.length > MAX_BYTES) return DecodeResult.Failure(BackupError.TOO_LARGE)
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: IllegalArgumentException) {
            // SerializationException is a subclass of IllegalArgumentException.
            return DecodeResult.Failure(BackupError.UNREADABLE)
        }
        if (file.app != APP_ID) return DecodeResult.Failure(BackupError.NOT_MUSENATIX)
        if (file.version !in 1..FORMAT_VERSION) return DecodeResult.Failure(BackupError.UNSUPPORTED_VERSION)

        val valid = file.accounts
            .map { it.toCandidate() }
            .filter { AccountValidator.validate(AccountValidator.normalize(it.draft)) == null }
        return DecodeResult.Success(valid, file.accounts.size - valid.size)
    }
}
