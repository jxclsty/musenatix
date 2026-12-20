package com.musenatix.app.ui.screens.accounts

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.AvatarColors
import com.musenatix.app.data.model.MAX_ACCOUNTS
import com.musenatix.app.data.model.SortOrder
import com.musenatix.app.ui.AppViewModelProvider
import com.musenatix.app.ui.components.AccountCard
import com.musenatix.app.ui.components.AccountSearchBar
import com.musenatix.app.ui.components.AddAccountDialog
import com.musenatix.app.ui.components.EmptyState
import com.musenatix.app.ui.util.message
import kotlinx.coroutines.launch

@Composable
fun AccountsScreen(
    snackbarHostState: SnackbarHostState,
    onOpenAccount: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAdd by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.errors.collect { snackbarHostState.showSnackbar(it.message()) }
    }

    val onAddClick: () -> Unit = {
        if (state.total >= MAX_ACCOUNTS) {
            scope.launch { snackbarHostState.showSnackbar(AccountError.CAPACITY_REACHED.message()) }
        } else {
            showAdd = true
        }
    }

    Box(modifier.fillMaxSize().testTag("screen_accounts")) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Accounts", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                Text(
                    "${state.total}/$MAX_ACCOUNTS",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            AccountSearchBar(query = state.query, onQueryChange = viewModel::onQueryChange)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.sort == SortOrder.ALPHABETICAL,
                    onClick = { viewModel.onSortChange(SortOrder.ALPHABETICAL) },
                    label = { Text("A–Z") },
                    modifier = Modifier.testTag("chip_az"),
                )
                FilterChip(
                    selected = state.sort == SortOrder.RECENT,
                    onClick = { viewModel.onSortChange(SortOrder.RECENT) },
                    label = { Text("Recent") },
                    modifier = Modifier.testTag("chip_recent"),
                )
                FilterChip(
                    selected = state.favoritesOnly,
                    onClick = { viewModel.onFavoritesOnlyChange(!state.favoritesOnly) },
                    label = { Text("Favorites") },
                    leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("chip_favorites"),
                )
            }
            Spacer(Modifier.height(8.dp))

            when {
                state.total == 0 -> EmptyState(
                    title = "No accounts yet",
                    message = "Tap + to add your first account profile.",
                    actionLabel = "Add account",
                    onAction = onAddClick,
                )
                state.accounts.isEmpty() -> EmptyState(
                    title = "No matches",
                    message = "Try a different search or clear the favorites filter.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.accounts, key = { it.id }) { account ->
                        AccountCard(
                            account = account,
                            onClick = { onOpenAccount(account.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(account) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddClick,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("fab_add"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add account")
        }
    }

    if (showAdd) {
        AddAccountDialog(
            initialColor = AvatarColors.forIndex(state.total),
            onSubmit = viewModel::addAccount,
            onDismiss = { showAdd = false },
        )
    }
}
