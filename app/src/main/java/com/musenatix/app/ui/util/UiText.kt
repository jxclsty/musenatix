package com.musenatix.app.ui.util

import androidx.compose.ui.graphics.Color
import com.musenatix.app.data.backup.BackupError
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.AccountValidator
import com.musenatix.app.data.model.MAX_ACCOUNTS
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun formatTimestamp(timestamp: Long): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(timestamp))

fun String.toComposeColor(): Color =
    runCatching { Color(("FF" + removePrefix("#")).toLong(16)) }.getOrDefault(Color(0xFF8B5CF6))

fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "?" }

fun AccountError.message(): String = when (this) {
    AccountError.EMPTY_NAME -> "Account name can't be empty."
    AccountError.NAME_TOO_LONG -> "Account name can be at most ${AccountValidator.MAX_NAME} characters."
    AccountError.INVALID_EMAIL -> "Enter a valid email address, or leave it empty."
    AccountError.DUPLICATE -> "An account with this name or email already exists."
    AccountError.CAPACITY_REACHED -> "Account limit reached ($MAX_ACCOUNTS). Delete one to add another."
    AccountError.NOT_FOUND -> "This account no longer exists."
    AccountError.DATABASE -> "Something went wrong saving your data. Please try again."
}

fun BackupError.message(): String = when (this) {
    BackupError.IO -> "Couldn't read or write that file."
    BackupError.UNREADABLE -> "That file isn't a valid backup (couldn't be parsed)."
    BackupError.NOT_MUSENATIX -> "That file isn't a MUSENATIX backup."
    BackupError.UNSUPPORTED_VERSION -> "This backup was made by an unsupported app version."
    BackupError.TOO_LARGE -> "That file is too large to be a backup."
    BackupError.DATABASE -> "Import failed while saving. Nothing was lost; please try again."
}
