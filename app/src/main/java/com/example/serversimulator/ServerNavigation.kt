package com.example.serversimulator

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable

@Serializable
data object ServerListKey : NavKey

@Serializable
data class ServerKey(val serverId: Int) : NavKey

@Composable
fun ServerNavigation(
    repo: ServerRepository,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val backStack = rememberNavBackStack(ServerListKey)

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<ServerListKey> {
                val viewModel = viewModel { ServerListViewModel(repo) }
                ServerListScreen(
                    state = viewModel.uiState,
                    onAdd = viewModel::onAdd,
                    onDelete = viewModel::onDelete,
                    onOpenServer = { id ->
                        if (backStack.lastOrNull() == ServerListKey) {
                            backStack.add(ServerKey(id))
                        }
                    },
                    contentPadding = contentPadding
                )
            }
            entry<ServerKey> { key ->
                val viewModel = viewModel { ServerViewModel(key.serverId, repo) }
                val close: () -> Unit = {
                    if (backStack.lastOrNull() == key) backStack.removeLastOrNull()
                }
                ServerScreen(
                    state = viewModel.uiState,
                    onNameChange = viewModel::onRename,
                    onStart = viewModel::onStart,
                    onAddLoad = viewModel::onAddLoad,
                    onCoolDown = viewModel::onCoolDown,
                    onUpdateVersion = viewModel::onUpdateVersion,
                    onReset = viewModel::onReset,
                    onBack = close,
                    contentPadding = contentPadding
                )
            }
        },
    )
}
