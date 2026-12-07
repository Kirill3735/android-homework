package com.example.serversimulator.ui.navigation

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
import com.example.serversimulator.data.ServerRepository
import com.example.serversimulator.ui.server.ServerScreen
import com.example.serversimulator.ui.server.ServerViewModel
import com.example.serversimulator.ui.serverlist.ServerListScreen
import com.example.serversimulator.ui.serverlist.ServerListViewModel
import kotlinx.serialization.Serializable

@Serializable
data object ServerListKey : NavKey

// В ключе только id, а не сам сервер
@Serializable
data class ServerKey(val serverId: Int) : NavKey

@Composable
fun ServerNavigation(
    repo: ServerRepository,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    // Стек переживает поворот экрана
    val backStack = rememberNavBackStack(ServerListKey)

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        // Своя ViewModel у каждого экрана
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
                    onReloadWeather = viewModel::onReloadWeather,
                    onBack = close,
                    contentPadding = contentPadding
                )
            }
        },
    )
}
