package com.musenatix.app.data.backup

import android.content.Context
import android.net.Uri
import com.musenatix.app.data.model.AccountResult
import com.musenatix.app.data.model.ImportSummary
import com.musenatix.app.data.repository.AccountManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

sealed interface BackupOutcome {
    data class Exported(val count: Int) : BackupOutcome
    data class Imported(val summary: ImportSummary, val skippedInvalid: Int) : BackupOutcome
    data class Failed(val error: BackupError) : BackupOutcome
}

private class TooLargeException : IOException("Backup file too large")

/** Storage Access Framework backup. The user picks the file; the app needs no storage permission. */
class BackupService(
    private val context: Context,
    private val manager: AccountManager,
) {
    suspend fun exportTo(uri: Uri): BackupOutcome = withContext(Dispatchers.IO) {
        try {
            val accounts = manager.getAllAccounts().first()
            val text = BackupCodec.encode(accounts, System.currentTimeMillis())
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: return@withContext BackupOutcome.Failed(BackupError.IO)
            stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            BackupOutcome.Exported(accounts.size)
        } catch (e: IOException) {
            BackupOutcome.Failed(BackupError.IO)
        } catch (e: SecurityException) {
            BackupOutcome.Failed(BackupError.IO)
        }
    }

    suspend fun importFrom(uri: Uri): BackupOutcome = withContext(Dispatchers.IO) {
        val bytes: ByteArray = try {
            context.contentResolver.openInputStream(uri)?.use { readLimited(it) }
                ?: return@withContext BackupOutcome.Failed(BackupError.IO)
        } catch (e: TooLargeException) {
            return@withContext BackupOutcome.Failed(BackupError.TOO_LARGE)
        } catch (e: IOException) {
            return@withContext BackupOutcome.Failed(BackupError.IO)
        } catch (e: SecurityException) {
            return@withContext BackupOutcome.Failed(BackupError.IO)
        }

        when (val decoded = BackupCodec.decode(String(bytes, Charsets.UTF_8))) {
            is DecodeResult.Failure -> BackupOutcome.Failed(decoded.error)
            is DecodeResult.Success -> when (val result = manager.importAccounts(decoded.candidates)) {
                is AccountResult.Success -> BackupOutcome.Imported(result.value, decoded.skippedInvalid)
                is AccountResult.Failure -> BackupOutcome.Failed(BackupError.DATABASE)
            }
        }
    }

    private fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > BackupCodec.MAX_BYTES) throw TooLargeException()
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }
}
