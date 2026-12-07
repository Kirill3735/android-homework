package com.example.serversimulator.ui.server

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serversimulator.data.ServerRepository
import com.example.serversimulator.data.WeatherLoadException
import com.example.serversimulator.model.DataCenter
import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerRules
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Температура воздуха у дата-центра, полученная из сети: ровно одно из трёх состояний. */
sealed interface WeatherUiState {
    data object Loading : WeatherUiState

    // isStale: значение старше AIR_TEMP_MAX_AGE_MINUTES, для охлаждения оно уже не используется
    data class Content(val temperature: Int, val isStale: Boolean = false) : WeatherUiState {
        val isFreeCooling: Boolean
            get() = !isStale && ServerRules.isFreeCooling(temperature)
    }

    data object Error : WeatherUiState
}

data class ServerUiState(
    val server: Server?,
    // Текст в поле имени: может быть пустым, пока пользователь печатает
    val nameDraft: String = server?.name.orEmpty(),
    val weather: WeatherUiState = WeatherUiState.Loading
) {
    val isNameValid: Boolean
        get() = ServerRules.isValidName(nameDraft)
}

class ServerViewModel(
    private val serverId: Int,
    private val repo: ServerRepository
) : ViewModel() {

    private var nameDraft by mutableStateOf(repo.server(serverId)?.name.orEmpty())

    private var weather: WeatherUiState by mutableStateOf(WeatherUiState.Loading)

    private var loadJob: Job? = null

    val uiState: ServerUiState
        get() = ServerUiState(
            server = repo.server(serverId),
            nameDraft = nameDraft,
            weather = weather
        )

    init {
        loadWeather()
    }

    // Черновик меняется всегда, а сервер переименовывается только если имя допустимо
    fun onRename(name: String) {
        nameDraft = name
        repo.rename(serverId, name)
    }

    fun onStart() = repo.start(serverId)

    fun onAddLoad() = repo.addLoad(serverId)

    // Свободное охлаждение только по актуальной температуре воздуха
    fun onCoolDown() = repo.coolDown(serverId, freshAirTemperature())

    fun onUpdateVersion() = repo.updateVersion(serverId)

    fun onReset() {
        repo.reset(serverId)
        nameDraft = repo.server(serverId)?.name.orEmpty()
    }

    // Кнопки «Повторить» и «Обновить»: во время загрузки второй запрос не запускается
    fun onReloadWeather() = loadWeather()

    private fun freshAirTemperature(): Int? =
        (weather as? WeatherUiState.Content)?.takeUnless { it.isStale }?.temperature

    private fun loadWeather() {
        if (weather == WeatherUiState.Loading && loadJob?.isActive == true) return
        val dataCenter = repo.server(serverId)?.dataCenter ?: return
        // Если идёт ожидание устаревания старого значения, оно отменяется
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            weather = WeatherUiState.Loading
            val result = fetchWeather(dataCenter)
            weather = result
            if (result is WeatherUiState.Content) {
                delay(ServerRules.AIR_TEMP_MAX_AGE_MINUTES.minutes)
                weather = result.copy(isStale = true)
            }
        }
    }

    // Ловим только свою ошибку: отмена корутины проходит насквозь
    private suspend fun fetchWeather(dataCenter: DataCenter): WeatherUiState = try {
        WeatherUiState.Content(repo.airTemperature(dataCenter))
    } catch (e: WeatherLoadException) {
        WeatherUiState.Error
    }
}
