package com.musenatix.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.musenatix.app.data.local.AccountEntity
import com.musenatix.app.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a device/emulator against a real (in-memory) Room database. */
@RunWith(AndroidJUnit4::class)
class AccountDaoTest {
    private lateinit var db: AppDatabase

    @Before
    fun create() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun close() = db.close()

    private fun entity(name: String, email: String = "") = AccountEntity(
        accountName = name, email = email, notes = null, avatarColor = "#8B5CF6",
        isFavorite = false, lastUsedAt = null, createdAt = 1, updatedAt = 1,
    )

    @Test
    fun insert_query_update_delete() = runBlocking {
        val dao = db.accountDao()
        val id = dao.insert(entity("Alice", "a@mail.com"))
        assertEquals(1, dao.count())
        assertEquals("Alice", dao.getById(id)?.accountName)

        dao.setFavorite(id, true, 5)
        dao.setLastUsed(id, 9)
        val updated = dao.getById(id)!!
        assertEquals(true, updated.isFavorite)
        assertEquals(9L, updated.lastUsedAt)

        assertEquals(1, dao.observeFavorites().first().size)
        assertEquals(1, dao.search("mail").first().size)
        assertEquals(1, dao.countByName("ALICE", 0))
        assertEquals(0, dao.countByName("ALICE", id))

        dao.deleteById(id)
        assertNull(dao.getById(id))
    }

    @Test
    fun results_are_sorted_case_insensitively() = runBlocking {
        val dao = db.accountDao()
        dao.insert(entity("bob"))
        dao.insert(entity("Alice"))
        dao.insert(entity("charlie"))
        assertEquals(listOf("Alice", "bob", "charlie"), dao.observeAll().first().map { it.accountName })
    }
}
