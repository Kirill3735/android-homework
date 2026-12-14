package com.example.serversimulator.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.serversimulator.ui.server.ServerScreen
import com.example.serversimulator.ui.server.ServerViewModel
import com.example.serversimulator.ui.serverlist.ServerListScreen
import com.example.serversimulator.ui.serverlist.ServerListViewModel
import kotlinx.serialization.Serializable

@Serializable
data object ServerListKey : NavKey

@Serializable
data class ServerKey(val serverId: Int) : NavKey

@Composable
fun ServerNavigation(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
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
                val viewModel: ServerListViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                ServerListScreen(
                    state = state,
                    onAdd = viewModel::onAdd,
                    onDelete = viewModel::onDelete,
                    onTogglePinned = viewModel::onTogglePinned,
                    onFilterStatus = viewModel::onFilterStatus,
                    onToggleOnlyPinned = viewModel::onToggleOnlyPinned,
                    onSortChange = viewModel::onSortChange,
                    onMockModeChange = viewModel::onMockModeChange,
                    onOpenServer = { id ->
                        if (backStack.lastOrNull() == ServerListKey) {
                            backStack.add(ServerKey(id))
                        }
                    },
                    contentPadding = contentPadding,
                )
            }
            entry<ServerKey> { key ->
                val viewModel = hiltViewModel<ServerViewModel, ServerViewModel.Factory>(
                    creationCallback = { it.create(key.serverId) },
                )
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val close: () -> Unit = {
                    if (backStack.lastOrNull() == key) backStack.removeLastOrNull()
                }
                ServerScreen(
                    state = state,
                    onNameChange = viewModel::onRename,
                    onStart = viewModel::onStart,
                    onAddLoad = viewModel::onAddLoad,
                    onCoolDown = viewModel::onCoolDown,
                    onUpdateVersion = viewModel::onUpdateVersion,
                    onTogglePinned = viewModel::onTogglePinned,
                    onTransferLoad = viewModel::onTransferLoad,
                    onReset = viewModel::onReset,
                    onReloadWeather = viewModel::onReloadWeather,
                    onMockModeChange = viewModel::onMockModeChange,
                    onBack = close,
                    contentPadding = contentPadding,
                )
            }
        },
    )
}
