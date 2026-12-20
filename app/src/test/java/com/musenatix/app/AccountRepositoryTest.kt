package com.musenatix.app

import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.AccountResult
import com.musenatix.app.data.model.ImportCandidate
import com.musenatix.app.data.model.MAX_ACCOUNTS
import com.musenatix.app.data.repository.AccountRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountRepositoryTest {
    private var now = 1_000L
    private val dao = FakeAccountDao()
    private val repo = AccountRepository(dao) { now }

    private suspend fun add(name: String, email: String = "") = repo.addAccount(AccountDraft(name, email))
    private suspend fun all() = repo.getAllAccounts().first()

    @Test
    fun add_trims_input_and_persists() = runTest {
        val result = repo.addAccount(AccountDraft("  Alice  ", " alice@mail.com ", "  note "))
        assertTrue(result is AccountResult.Success)
        val saved = all().single()
        assertEquals("Alice", saved.accountName)
        assertEquals("alice@mail.com", saved.email)
        assertEquals("note", saved.notes)
        assertEquals(1_000L, saved.createdAt)
        assertNull(saved.lastUsedAt)
    }

    @Test
    fun add_rejects_empty_name_and_bad_email() = runTest {
        assertEquals(AccountError.EMPTY_NAME, (add("   ") as AccountResult.Failure).error)
        assertEquals(AccountError.INVALID_EMAIL, (add("Bob", "not-an-email") as AccountResult.Failure).error)
        assertTrue(all().isEmpty())
    }

    @Test
    fun email_is_optional() = runTest {
        assertTrue(add("NoEmail") is AccountResult.Success)
    }

    @Test
    fun duplicates_are_rejected_case_insensitively() = runTest {
        add("Alice", "alice@mail.com")
        assertEquals(AccountError.DUPLICATE, (add("ALICE", "other@mail.com") as AccountResult.Failure).error)
        assertEquals(AccountError.DUPLICATE, (add("Different", "ALICE@mail.com") as AccountResult.Failure).error)
        assertEquals(1, all().size)
    }

    @Test
    fun capacity_is_enforced() = runTest {
        repeat(MAX_ACCOUNTS) { assertTrue(add("Account $it") is AccountResult.Success) }
        val result = add("One too many")
        assertEquals(AccountError.CAPACITY_REACHED, (result as AccountResult.Failure).error)
        assertEquals(MAX_ACCOUNTS, all().size)
    }

    @Test
    fun update_changes_fields_and_allows_keeping_own_name() = runTest {
        val id = (add("Alice", "a@mail.com") as AccountResult.Success).value
        now = 2_000L
        val result = repo.updateAccount(id, AccountDraft("Alice", "new@mail.com", "hello"))
        assertTrue(result is AccountResult.Success)
        val saved = repo.getAccountById(id)!!
        assertEquals("new@mail.com", saved.email)
        assertEquals("hello", saved.notes)
        assertEquals(1_000L, saved.createdAt)
        assertEquals(2_000L, saved.updatedAt)
    }

    @Test
    fun update_to_existing_name_is_duplicate_and_unknown_id_is_not_found() = runTest {
        add("Alice")
        val bob = (add("Bob") as AccountResult.Success).value
        assertEquals(AccountError.DUPLICATE, (repo.updateAccount(bob, AccountDraft("alice")) as AccountResult.Failure).error)
        assertEquals(AccountError.NOT_FOUND, (repo.updateAccount(999, AccountDraft("Zed")) as AccountResult.Failure).error)
    }

    @Test
    fun delete_removes_account() = runTest {
        val id = (add("Alice") as AccountResult.Success).value
        assertTrue(repo.deleteAccount(id) is AccountResult.Success)
        assertTrue(all().isEmpty())
        assertEquals(AccountError.NOT_FOUND, (repo.deleteAccount(id) as AccountResult.Failure).error)
    }

    @Test
    fun favorites_and_last_used() = runTest {
        val id = (add("Alice") as AccountResult.Success).value
        add("Bob")
        repo.updateFavoriteStatus(id, true)
        assertEquals(listOf("Alice"), repo.getFavoriteAccounts().first().map { it.accountName })
        now = 5_000L
        repo.updateLastUsed(id)
        assertEquals(5_000L, repo.getAccountById(id)!!.lastUsedAt)
        repo.updateFavoriteStatus(id, false)
        assertTrue(repo.getFavoriteAccounts().first().isEmpty())
    }

    @Test
    fun search_matches_name_or_email() = runTest {
        add("Alice", "a@work.com")
        add("Bob", "bob@home.com")
        assertEquals(listOf("Alice"), repo.searchAccounts("alic").first().map { it.accountName })
        assertEquals(listOf("Bob"), repo.searchAccounts("home").first().map { it.accountName })
        assertEquals(2, repo.searchAccounts("  ").first().size)
    }

    @Test
    fun database_failure_is_reported_not_thrown() = runTest {
        dao.failOnInsert = true
        assertEquals(AccountError.DATABASE, (add("Alice") as AccountResult.Failure).error)
    }

    @Test
    fun import_skips_duplicates_invalid_and_over_capacity() = runTest {
        add("Alice")
        val summary = (repo.importAccounts(
            listOf(
                ImportCandidate(AccountDraft("alice")),
                ImportCandidate(AccountDraft("")),
                ImportCandidate(AccountDraft("Carol"), lastUsedAt = 42L, createdAt = 7L),
            )
        ) as AccountResult.Success).value
        assertEquals(1, summary.added)
        assertEquals(1, summary.duplicates)
        assertEquals(1, summary.invalid)
        val carol = all().first { it.accountName == "Carol" }
        assertEquals(42L, carol.lastUsedAt)
        assertEquals(7L, carol.createdAt)
    }

    @Test
    fun clear_all_empties_store() = runTest {
        add("Alice")
        repo.clearAll()
        assertTrue(all().isEmpty())
    }
}
