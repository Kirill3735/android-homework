package com.example.serversimulator.ui.server

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serversimulator.data.ServerRepository
import com.example.serversimulator.data.WeatherLoadException
import com.example.serversimulator.data.network.MockNetworkMode
import com.example.serversimulator.data.network.NetworkModeController
import com.example.serversimulator.model.CachedWeather
import com.example.serversimulator.model.DataCenter
import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerRules
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeatherUiState(
    val cachedTemperature: Double? = null,
    val lastUpdatedLabel: String? = null,
    val isLoading: Boolean = false,
    val isStale: Boolean = false,
    val hasError: Boolean = false,
) {
    val isFreeCooling: Boolean
        get() = cachedTemperature != null && !isStale && ServerRules.isFreeCooling(cachedTemperature)
}

data class ServerUiState(
    val isLoaded: Boolean = false,
    val server: Server? = null,
    val nameDraft: String = "",
    val weather: WeatherUiState = WeatherUiState(),
    val transferTarget: Server? = null,
    val isTestMode: Boolean = false,
    val mockMode: MockNetworkMode = MockNetworkMode.NORMAL,
) {
    val isNameValid: Boolean
        get() = ServerRules.isValidName(nameDraft)
}

@HiltViewModel(assistedFactory = ServerViewModel.Factory::class)
class ServerViewModel @AssistedInject constructor(
    @Assisted private val serverId: Int,
    private val repo: ServerRepository,
    private val networkModeController: NetworkModeController,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(serverId: Int): ServerViewModel
    }

    private val nameDraft = MutableStateFlow<String?>(null)
    private val isWeatherLoading = MutableStateFlow(false)
    private val weatherError = MutableStateFlow(false)
    private var loadJob: Job? = null

    private val serverFlow = repo.observeServer(serverId)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cachedWeatherFlow = serverFlow
        .map { it?.dataCenter }
        .distinctUntilChanged()
        .flatMapLatest { dc -> if (dc == null) flowOf(null) else repo.observeWeather(dc) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val transferTargetFlow = serverFlow
        .map { it?.dataCenter }
        .distinctUntilChanged()
        .flatMapLatest { dc ->
            if (dc == null) flowOf(null) else repo.observeTransferTarget(serverId, dc)
        }

    private val clockFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000L)
        }
    }

    private val weatherStateFlow = combine(
        cachedWeatherFlow,
        isWeatherLoading,
        weatherError,
        clockFlow,
    ) { cached, loading, error, now ->
        buildWeatherUiState(cached, loading, error, now)
    }

    val uiState: StateFlow<ServerUiState> = combine(
        serverFlow,
        nameDraft,
        weatherStateFlow,
        transferTargetFlow,
        networkModeController.currentMode,
    ) { server, draft, weather, target, mockMode ->
        ServerUiState(
            isLoaded = true,
            server = server,
            nameDraft = draft ?: server?.name.orEmpty(),
            weather = weather,
            transferTarget = target,
            isTestMode = networkModeController.isTestMode,
            mockMode = mockMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServerUiState(isTestMode = networkModeController.isTestMode),
    )

    init {
        viewModelScope.launch {
            val server = serverFlow.filterNotNull().first()
            if (nameDraft.value == null) nameDraft.value = server.name
            refreshWeather(server.dataCenter)
        }
    }

    fun onRename(name: String) {
        nameDraft.value = name
        viewModelScope.launch { repo.rename(serverId, name) }
    }

    fun onStart() {
        viewModelScope.launch { repo.start(serverId) }
    }

    fun onAddLoad() {
        viewModelScope.launch { repo.addLoad(serverId) }
    }

    fun onCoolDown() {
        val weather = uiState.value.weather
        val freshAirTemp = weather.cachedTemperature?.takeUnless { weather.isStale }
        viewModelScope.launch { repo.coolDown(serverId, freshAirTemp) }
    }

    fun onUpdateVersion() {
        viewModelScope.launch { repo.updateVersion(serverId) }
    }

    fun onTogglePinned() {
        viewModelScope.launch { repo.togglePinned(serverId) }
    }

    fun onTransferLoad() {
        val targetId = uiState.value.transferTarget?.id ?: return
        viewModelScope.launch { repo.transferLoad(fromId = serverId, toId = targetId) }
    }

    fun onReset() {
        viewModelScope.launch {
            repo.reset(serverId)
            nameDraft.value = uiState.value.server?.name.orEmpty()
        }
    }

    fun onReloadWeather() {
        val dc = uiState.value.server?.dataCenter ?: return
        refreshWeather(dc)
    }

    fun onMockModeChange(mode: MockNetworkMode) {
        networkModeController.setMode(mode)
    }

    private fun refreshWeather(dataCenter: DataCenter) {
        if (isWeatherLoading.value && loadJob?.isActive == true) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            isWeatherLoading.value = true
            weatherError.value = false
            try {
                repo.refreshWeather(dataCenter)
            } catch (e: WeatherLoadException) {
                weatherError.value = true
            } finally {
                isWeatherLoading.value = false
            }
        }
    }

    private fun buildWeatherUiState(
        cached: CachedWeather?,
        loading: Boolean,
        error: Boolean,
        nowMillis: Long,
    ): WeatherUiState {
        if (cached == null) {
            return WeatherUiState(isLoading = loading, hasError = error)
        }
        val maxAgeMillis = ServerRules.AIR_TEMP_MAX_AGE_MINUTES * 60_000L
        val isStale = (nowMillis - cached.updatedAtMillis) >= maxAgeMillis
        val formatter = SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault())
        return WeatherUiState(
            cachedTemperature = cached.temperature,
            lastUpdatedLabel = formatter.format(Date(cached.updatedAtMillis)),
            isLoading = loading,
            isStale = isStale,
            hasError = error,
        )
    }
}
