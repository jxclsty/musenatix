package com.musenatix.app

import com.musenatix.app.data.backup.BackupCodec
import com.musenatix.app.data.backup.BackupError
import com.musenatix.app.data.backup.DecodeResult
import com.musenatix.app.data.local.AccountEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private val sample = AccountEntity(
        id = 3, accountName = "Alice", email = "a@mail.com", notes = "n", avatarColor = "#8B5CF6",
        isFavorite = true, lastUsedAt = 50L, createdAt = 10L, updatedAt = 20L,
    )

    @Test
    fun round_trip_preserves_profile_fields() {
        val text = BackupCodec.encode(listOf(sample), exportedAt = 99L)
        val result = BackupCodec.decode(text) as DecodeResult.Success
        val c = result.candidates.single()
        assertEquals("Alice", c.draft.accountName)
        assertEquals("a@mail.com", c.draft.email)
        assertTrue(c.draft.isFavorite)
        assertEquals(50L, c.lastUsedAt)
        assertEquals(10L, c.createdAt)
        assertEquals(0, result.skippedInvalid)
    }

    @Test
    fun export_contains_no_credential_fields() {
        val text = BackupCodec.encode(listOf(sample), 1L).lowercase()
        assertFalse(text.contains("password"))
        assertFalse(text.contains("token"))
        assertFalse(text.contains("cookie"))
    }

    @Test
    fun garbage_is_unreadable() {
        val r = BackupCodec.decode("this is not json") as DecodeResult.Failure
        assertEquals(BackupError.UNREADABLE, r.error)
    }

    @Test
    fun other_json_is_not_a_musenatix_backup() {
        val r = BackupCodec.decode("""{"hello":"world"}""") as DecodeResult.Failure
        assertEquals(BackupError.NOT_MUSENATIX, r.error)
    }

    @Test
    fun future_version_is_rejected() {
        val r = BackupCodec.decode("""{"app":"MUSENATIX","version":99,"accounts":[]}""") as DecodeResult.Failure
        assertEquals(BackupError.UNSUPPORTED_VERSION, r.error)
    }

    @Test
    fun invalid_entries_are_skipped_and_counted() {
        val json = """
            {"app":"MUSENATIX","version":1,"accounts":[
              {"accountName":"Good","email":"g@mail.com"},
              {"accountName":"","email":""},
              {"accountName":"BadMail","email":"nope"}
            ]}
        """.trimIndent()
        val r = BackupCodec.decode(json) as DecodeResult.Success
        assertEquals(listOf("Good"), r.candidates.map { it.draft.accountName })
        assertEquals(2, r.skippedInvalid)
    }

    @Test
    fun oversized_input_is_rejected() {
        val r = BackupCodec.decode("x".repeat(BackupCodec.MAX_BYTES + 1)) as DecodeResult.Failure
        assertEquals(BackupError.TOO_LARGE, r.error)
    }
}
