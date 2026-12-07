package com.example.serversimulator.data.network

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

@Singleton
class MockNetworkModeController @Inject constructor() : NetworkModeController {
    override val isTestMode: Boolean = true
    private val _currentMode = MutableStateFlow(MockNetworkMode.NORMAL)
    override val currentMode: StateFlow<MockNetworkMode> = _currentMode.asStateFlow()

    override fun setMode(mode: MockNetworkMode) {
        _currentMode.value = mode
    }
}

@Singleton
class FakeWeatherApi @Inject constructor(
    private val controller: MockNetworkModeController,
) : WeatherApi {

    override suspend fun currentWeather(latitude: Double, longitude: Double): WeatherDto {
        return when (controller.currentMode.value) {
            MockNetworkMode.NORMAL -> WeatherDto(
                current = CurrentWeatherDto(temperature = mockTemperatureFor(latitude))
            )
            MockNetworkMode.SLOW -> {
                delay(3.seconds)
                WeatherDto(
                    current = CurrentWeatherDto(temperature = mockTemperatureFor(latitude))
                )
            }
            MockNetworkMode.SERVER_ERROR -> {
                val errorBody = "Service Unavailable".toResponseBody("text/plain".toMediaType())
                throw HttpException(Response.error<WeatherDto>(503, errorBody))
            }
            MockNetworkMode.OFFLINE -> {
                throw IOException("Тестовый режим: сеть отключена")
            }
        }
    }

    private fun mockTemperatureFor(latitude: Double): Double =
        if (latitude > 55.0) -4.0 else 16.0
}
