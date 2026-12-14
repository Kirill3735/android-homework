package com.example.serversimulator.ui.serverlist

import android.os.SystemClock
import android.util.Log
import com.example.serversimulator.data.WeatherLoadException
import com.example.serversimulator.model.DataCenter
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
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
    val search: String = "",
    val air: Map<DataCenter, Double> = emptyMap(),
    val updated: String = "Ещё не обновлялась",
    val failed: Boolean = false,
    val loading: Boolean = false,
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

    val summary = repo.observeSummary().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val search = MutableStateFlow("")
    private val failed = MutableStateFlow(false)
    private val loading = MutableStateFlow(false)
    private val events = Channel<String>(Channel.BUFFERED)
    val messages = events.receiveAsFlow()
    private var nextRefresh = 0L

    private val clock = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(10_000)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    private val results = combine(filterStatus, onlyPinned, sort, search.debounce(350)) {
            status, pinned, order, term ->
        ServerListUiState(selectedStatus = status, onlyPinned = pinned, sort = order, search = term)
    }.flatMapLatest { options ->
        repo.observeServers(options.selectedStatus, options.onlyPinned, options.sort, options.search.trim())
    }

    private val filters = combine(search, filterStatus, onlyPinned, sort, networkModeController.currentMode) {
            term, status, pinned, order, mode ->
        ServerListUiState(search = term, selectedStatus = status, onlyPinned = pinned,
            sort = order, mockMode = mode, isTestMode = networkModeController.isTestMode)
    }

    private val weather = combine(repo.observeAllWeather(), clock) { cache, now ->
        cache.mapValues { it.value.temperature } to relativeTime(cache.values.maxOfOrNull { it.updatedAtMillis }, now)
    }

    val uiState: StateFlow<ServerListUiState> = combine(results, filters, weather, failed, loading) {
            servers, options, report, error, busy ->
        options.copy(servers = servers, air = report.first, updated = report.second, failed = error, loading = busy)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ServerListUiState(isTestMode = networkModeController.isTestMode))

    suspend fun watchExternalWrites() {
        while (true) {
            repo.checkExternalWrites()
            delay(1000)
        }
    }

    suspend fun poll() {
        Log.i("ServerSync", "list visible, next in ${(nextRefresh - SystemClock.elapsedRealtime()).coerceAtLeast(0)} ms")
        while (true) {
            delay((nextRefresh - SystemClock.elapsedRealtime()).coerceAtLeast(0))
            if (loading.value) delay(1000) else refresh()
        }
    }

    suspend fun refresh() {
        if (loading.value) return
        loading.value = true
        nextRefresh = SystemClock.elapsedRealtime() + 60_000
        try {
            Log.i("ServerSync", "list refresh")
            val errors = coroutineScope {
                DataCenter.entries.map { dc ->
                    async {
                        try {
                            repo.refreshWeather(dc)
                            false
                        } catch (_: WeatherLoadException) {
                            true
                        }
                    }
                }.awaitAll()
            }
            failed.value = errors.any { it }
        } finally {
            loading.value = false
        }
    }

    fun onSearch(value: String) { search.value = value }

    fun onAdd() {
        viewModelScope.launch {
            repo.add()
            events.send("Сервер добавлен")
        }
    }

    fun onDelete(id: Int) {
        viewModelScope.launch {
            repo.remove(id)
            events.send("Сервер удалён")
        }
    }

    fun onTogglePinned(id: Int) {
        viewModelScope.launch {
            repo.togglePinned(id)
            events.send("Закрепление изменено")
        }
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

internal fun relativeTime(updated: Long?, now: Long): String {
    if (updated == null) return "нет данных"
    val minutes = (now - updated).coerceAtLeast(0) / 60_000
    return when {
        minutes == 0L -> "только что"
        minutes < 60 -> "$minutes мин назад"
        minutes < 1440 -> "${minutes / 60} ч назад"
        minutes < 2880 -> "вчера"
        else -> "${minutes / 1440} дн. назад"
    }
}
