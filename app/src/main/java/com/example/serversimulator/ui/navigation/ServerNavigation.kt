package com.example.serversimulator.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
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

    val list: ServerListViewModel = hiltViewModel()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, list) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { list.watchExternalWrites() }
    }
    val summary by list.summary.collectAsStateWithLifecycle()
    Column(modifier.padding(contentPadding)) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
            Text(
                summary?.let { "Всего ${it.total}  ·  Работают ${it.running}  ·  ★ ${it.pinned}" } ?: "Загрузка…",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.weight(1f),
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<ServerListKey> {
                    val viewModel = list
                    val owner = LocalLifecycleOwner.current
                    val scope = rememberCoroutineScope()
                    LaunchedEffect(owner, viewModel) {
                        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.poll() }
                    }
                    Messages(viewModel.messages)
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    ServerListScreen(
                        state = state,
                        onSearch = viewModel::onSearch,
                        onRefresh = { scope.launch { viewModel.refresh() } },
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
                        contentPadding = PaddingValues(),
                    )
                }
                entry<ServerKey> { key ->
                    val viewModel = hiltViewModel<ServerViewModel, ServerViewModel.Factory>(
                        creationCallback = { it.create(key.serverId) },
                    )
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    Messages(viewModel.messages)
                    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.cancelWeather() }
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
                        contentPadding = PaddingValues(),
                    )
                }
            },
        )
    }
}

@Composable
private fun Messages(messages: Flow<String>) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, messages) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
        }
    }
}
