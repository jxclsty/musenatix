package com.musenatix.app

import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.AccountFilter
import com.musenatix.app.data.model.AccountStatus
import com.musenatix.app.data.model.AccountValidator
import com.musenatix.app.data.model.AvatarColors
import com.musenatix.app.data.model.SortOrder
import com.musenatix.app.integration.TargetValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    private fun acc(name: String, email: String = "", fav: Boolean = false, used: Long? = null) =
        AccountEntity(accountName = name, email = email, notes = null, avatarColor = "#8B5CF6",
            isFavorite = fav, lastUsedAt = used, createdAt = 0, updatedAt = 0)

    @Test
    fun validator_rules() {
        assertEquals(AccountError.EMPTY_NAME, AccountValidator.validate(AccountDraft("")))
        assertEquals(AccountError.NAME_TOO_LONG, AccountValidator.validate(AccountDraft("x".repeat(51))))
        assertEquals(AccountError.INVALID_EMAIL, AccountValidator.validate(AccountDraft("A", "a@b")))
        assertNull(AccountValidator.validate(AccountDraft("A", "")))
        assertNull(AccountValidator.validate(AccountDraft("A", "a.b+c@mail.example.com")))
    }

    @Test
    fun normalize_fixes_bad_color_and_blank_notes() {
        val d = AccountValidator.normalize(AccountDraft(" A ", "", "   ", "red"))
        assertEquals("A", d.accountName)
        assertNull(d.notes)
        assertEquals(AvatarColors.default, d.avatarColor)
    }

    @Test
    fun filter_search_sort_and_favorites() {
        val list = listOf(
            acc("Charlie", "c@x.com", fav = true, used = 10),
            acc("alice", "a@x.com", used = 99),
            acc("Bob", "b@y.com"),
        )
        assertEquals(listOf("alice", "Bob", "Charlie"),
            AccountFilter.apply(list, "", SortOrder.ALPHABETICAL, false).map { it.accountName })
        assertEquals(listOf("alice", "Charlie", "Bob"),
            AccountFilter.apply(list, "", SortOrder.RECENT, false).map { it.accountName })
        assertEquals(listOf("Charlie"),
            AccountFilter.apply(list, "", SortOrder.ALPHABETICAL, true).map { it.accountName })
        assertEquals(listOf("Bob"),
            AccountFilter.apply(list, "y.com", SortOrder.ALPHABETICAL, false).map { it.accountName })
    }

    @Test
    fun status_windows() {
        val now = 10L * AccountStatus.RECENT_WINDOW_MS
        assertEquals(AccountStatus.NEVER_USED, AccountStatus.of(null, now))
        assertEquals(AccountStatus.RECENT, AccountStatus.of(now - 1000, now))
        assertEquals(AccountStatus.IDLE, AccountStatus.of(now - AccountStatus.RECENT_WINDOW_MS - 1, now))
    }

    @Test
    fun target_validator() {
        assertTrue(TargetValidator.isValidPackage(""))
        assertTrue(TargetValidator.isValidPackage("com.example.app"))
        assertFalse(TargetValidator.isValidPackage("not a package"))
        assertFalse(TargetValidator.isValidPackage("single"))
        assertTrue(TargetValidator.isValidUrl("https://example.com/path"))
        assertFalse(TargetValidator.isValidUrl("ftp://example.com"))
        assertFalse(TargetValidator.isValidUrl("javascript:alert(1)"))
    }
}
