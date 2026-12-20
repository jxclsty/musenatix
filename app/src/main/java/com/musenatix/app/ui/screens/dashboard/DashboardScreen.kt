package com.musenatix.app.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musenatix.app.data.model.AccountError
import com.musenatix.app.data.model.AvatarColors
import com.musenatix.app.data.model.MAX_ACCOUNTS
import com.musenatix.app.ui.AppViewModelProvider
import com.musenatix.app.ui.components.AccountAvatar
import com.musenatix.app.ui.components.AddAccountDialog
import com.musenatix.app.ui.components.DashboardStatCard
import com.musenatix.app.ui.components.EmptyState
import com.musenatix.app.ui.util.formatTimestamp
import com.musenatix.app.ui.util.message
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    snackbarHostState: SnackbarHostState,
    onOpenAccount: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAdd by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val onAddClick: () -> Unit = {
        if (state.total >= MAX_ACCOUNTS) {
            scope.launch { snackbarHostState.showSnackbar(AccountError.CAPACITY_REACHED.message()) }
        } else {
            showAdd = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_dashboard")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        BrandHeader()

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardStatCard("Accounts", "${state.total}/$MAX_ACCOUNTS", Modifier.weight(1f))
            DashboardStatCard("Favorites", "${state.favoriteCount}", Modifier.weight(1f))
        }

        if (state.total == 0) {
            EmptyState(
                title = "No accounts yet",
                message = "Add your Muse AI account profiles to keep them organized in one place.",
            )
        } else {
            val recent = state.recent
            if (recent != null) {
                SectionTitle("Recently used")
                Card(
                    onClick = { onOpenAccount(recent.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        AccountAvatar(recent.accountName, recent.avatarColor, size = 52.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                recent.accountName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Last used ${formatTimestamp(recent.lastUsedAt ?: 0L)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            SectionTitle("Quick access")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.quickAccess, key = { it.id }) { account ->
                    Column(
                        modifier = Modifier
                            .width(76.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onOpenAccount(account.id) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AccountAvatar(account.accountName, account.avatarColor, size = 56.dp)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            account.accountName,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        Button(
            onClick = onAddClick,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("add_account_button"),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add account")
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

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text("M", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text("MUSENATIX", style = MaterialTheme.typography.titleLarge)
            Text(
                "Account switcher",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
}
