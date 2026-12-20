package com.musenatix.app

import com.musenatix.app.data.model.AccountDraft
import com.musenatix.app.data.model.SortOrder
import com.musenatix.app.data.repository.AccountRepository
import com.musenatix.app.ui.screens.accounts.AccountsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountsViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun search_sort_and_favorites_drive_ui_state() = runTest {
        val repo = AccountRepository(FakeAccountDao())
        repo.addAccount(AccountDraft("Alpha", "a@x.com"))
        repo.addAccount(AccountDraft("Beta", "b@x.com"))
        repo.addAccount(AccountDraft("Gamma", "g@x.com"))

        val vm = AccountsViewModel(repo, flowOf(SortOrder.ALPHABETICAL))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertEquals(listOf("Alpha", "Beta", "Gamma"), vm.uiState.value.accounts.map { it.accountName })

        vm.onQueryChange("bet")
        assertEquals(listOf("Beta"), vm.uiState.value.accounts.map { it.accountName })
        assertEquals(3, vm.uiState.value.total)

        vm.onQueryChange("")
        val gamma = vm.uiState.value.accounts.first { it.accountName == "Gamma" }
        vm.toggleFavorite(gamma)
        vm.onFavoritesOnlyChange(true)
        assertEquals(listOf("Gamma"), vm.uiState.value.accounts.map { it.accountName })
    }

    @Test
    fun add_returns_error_for_invalid_input() = runTest {
        val vm = AccountsViewModel(AccountRepository(FakeAccountDao()), flowOf(SortOrder.ALPHABETICAL))
        val error = vm.addAccount(AccountDraft(""))
        assertEquals(com.musenatix.app.data.model.AccountError.EMPTY_NAME, error)
    }
}
