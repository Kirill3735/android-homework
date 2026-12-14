package com.example.serversimulator.ui.serverlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serversimulator.data.ServerRepository
import com.example.serversimulator.data.network.MockNetworkMode
import com.example.serversimulator.data.network.NetworkModeController
import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerSort
import com.example.serversimulator.model.ServerStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ServerListUiState(
    val servers: List<Server> = emptyList(),
    val selectedStatus: ServerStatus? = null,
    val onlyPinned: Boolean = false,
    val sort: ServerSort = ServerSort.ID_DESC,
    val isTestMode: Boolean = false,
    val mockMode: MockNetworkMode = MockNetworkMode.NORMAL,
)

@HiltViewModel
class ServerListViewModel @Inject constructor(
    private val repo: ServerRepository,
    private val networkModeController: NetworkModeController,
) : ViewModel() {

    private val filterStatus = MutableStateFlow<ServerStatus?>(null)
    private val onlyPinned = MutableStateFlow(false)
    private val sort = MutableStateFlow(ServerSort.ID_DESC)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val serversFlow = combine(filterStatus, onlyPinned, sort) { status, pinned, sortOrder ->
        Triple(status, pinned, sortOrder)
    }.flatMapLatest { (status, pinned, sortOrder) ->
        repo.observeServers(status = status, onlyPinned = pinned, sort = sortOrder)
    }

    val uiState: StateFlow<ServerListUiState> = combine(
        serversFlow,
        filterStatus,
        onlyPinned,
        sort,
        networkModeController.currentMode,
    ) { servers, status, pinned, sortOrder, mockMode ->
        ServerListUiState(
            servers = servers,
            selectedStatus = status,
            onlyPinned = pinned,
            sort = sortOrder,
            isTestMode = networkModeController.isTestMode,
            mockMode = mockMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServerListUiState(isTestMode = networkModeController.isTestMode),
    )

    fun onAdd() {
        viewModelScope.launch { repo.add() }
    }

    fun onDelete(id: Int) {
        viewModelScope.launch { repo.remove(id) }
    }

    fun onTogglePinned(id: Int) {
        viewModelScope.launch { repo.togglePinned(id) }
    }

    fun onFilterStatus(status: ServerStatus?) {
        filterStatus.value = status
    }

    fun onToggleOnlyPinned() {
        onlyPinned.value = !onlyPinned.value
    }

    fun onSortChange(newSort: ServerSort) {
        sort.value = newSort
    }

    fun onMockModeChange(mode: MockNetworkMode) {
        networkModeController.setMode(mode)
    }
}
