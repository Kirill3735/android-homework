package com.example.serversimulator.ui.server

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.serversimulator.R
import com.example.serversimulator.model.DataCenter
import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerRules
import com.example.serversimulator.model.ServerStatus
import com.example.serversimulator.ui.ServerColors

private val IMAGE_HEIGHT = 140.dp
private const val IMAGE_ALPHA_OFFLINE = 0.4f

@Composable
fun ServerScreen(
    state: ServerUiState,
    onNameChange: (String) -> Unit,
    onStart: () -> Unit,
    onAddLoad: () -> Unit,
    onCoolDown: () -> Unit,
    onUpdateVersion: () -> Unit,
    onReset: () -> Unit,
    onReloadWeather: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val server = state.server
    if (server == null) {
        ServerNotFound(onBack = onBack, modifier = modifier, contentPadding = contentPadding)
    } else {
        ServerDetails(
            server = server,
            nameDraft = state.nameDraft,
            isNameValid = state.isNameValid,
            weather = state.weather,
            onNameChange = onNameChange,
            onStart = onStart,
            onAddLoad = onAddLoad,
            onCoolDown = onCoolDown,
            onUpdateVersion = onUpdateVersion,
            onReset = onReset,
            onReloadWeather = onReloadWeather,
            onBack = onBack,
            modifier = modifier,
            contentPadding = contentPadding
        )
    }
}

@Composable
private fun ServerNotFound(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Сервер не найден",
            style = MaterialTheme.typography.headlineSmall
        )
        OutlinedButton(onClick = onBack) {
            Text("К списку серверов")
        }
    }
}

@Composable
private fun ServerDetails(
    server: Server,
    nameDraft: String,
    isNameValid: Boolean,
    weather: WeatherUiState,
    onNameChange: (String) -> Unit,
    onStart: () -> Unit,
    onAddLoad: () -> Unit,
    onCoolDown: () -> Unit,
    onUpdateVersion: () -> Unit,
    onReset: () -> Unit,
    onReloadWeather: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    // Фон на весь экран, включая область под системными панелями
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ServerColors.backgroundFor(server.status))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.server),
                contentDescription = "Серверная стойка",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IMAGE_HEIGHT)
                    .alpha(if (server.status == ServerStatus.OFFLINE) IMAGE_ALPHA_OFFLINE else 1f)
            )

            Text(text = "Сервер: ${server.name}", fontSize = 22.sp)

            TextField(
                value = nameDraft,
                onValueChange = onNameChange,
                label = { Text("Имя сервера") },
                singleLine = true,
                enabled = server.canRename,
                isError = !isNameValid,
                supportingText = {
                    if (!isNameValid) Text("Имя не может быть пустым")
                },
                modifier = Modifier.fillMaxWidth()
            )

            Text(text = "Состояние: ${server.status.label}", fontSize = 18.sp)
            Text(text = "Загрузка CPU: ${server.cpuLoad}%", fontSize = 16.sp)
            Text(text = "Температура: ${server.temperature} °C", fontSize = 16.sp)
            Text(text = "Версия ПО: v${server.version}", fontSize = 16.sp)

            AirTemperature(
                dataCenter = server.dataCenter,
                weather = weather,
                onReload = onReloadWeather
            )

            if (server.status == ServerStatus.OVERLOADED) {
                Text(
                    text = "Внимание! Перегрузка сервера. Обновление ПО заблокировано.",
                    color = ServerColors.Warning
                )
            }
            if (server.status == ServerStatus.CRASHED) {
                Text(
                    text = "АВАРИЯ! Сервер упал от перегрева или предельной нагрузки. " +
                            "Охлаждение переведёт его в состояние «Остановлен».",
                    color = ServerColors.Error
                )
            }
            if (server.isTooHotToStart) {
                Text(
                    text = "Сервер остановлен, но слишком горячий (${server.temperature} °C). " +
                            "Охладите его ниже ${ServerRules.MAX_START_TEMP} °C для запуска.",
                    color = ServerColors.Warning
                )
            }

            Button(
                onClick = onStart,
                enabled = server.canStart,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Запустить сервер (нужна t < ${ServerRules.MAX_START_TEMP} °C)")
            }

            Button(
                onClick = onAddLoad,
                enabled = server.canAddLoad,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Дать нагрузку (+${ServerRules.LOAD_CPU_STEP}% CPU, " +
                            "+${ServerRules.LOAD_TEMP_STEP} °C)"
                )
            }

            Button(
                onClick = onCoolDown,
                enabled = server.canCoolDown,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Охладить и разгрузить")
            }

            Button(
                onClick = onUpdateVersion,
                enabled = server.canUpdateVersion,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Обновить ПО (CPU ≤ ${ServerRules.MAX_UPDATE_CPU}%, " +
                            "t ≤ ${ServerRules.MAX_UPDATE_TEMP} °C)"
                )
            }

            Button(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сбросить в исходное состояние")
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("К списку серверов")
            }
        }
    }
}

/**
 * Температура воздуха у дата-центра с сервиса погоды: загрузка, результат или ошибка.
 * Остальной экран от этих данных не зависит. Обновить значение можно в любой момент.
 */
@Composable
private fun AirTemperature(
    dataCenter: DataCenter,
    weather: WeatherUiState,
    onReload: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Дата-центр: ${dataCenter.city}", fontSize = 16.sp)
        when (weather) {
            WeatherUiState.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(text = "Загружаем температуру воздуха…")
            }

            is WeatherUiState.Content -> {
                Text(
                    text = "Температура воздуха у дата-центра: ${weather.temperature} °C",
                    fontSize = 16.sp
                )
                when {
                    weather.isStale -> Text(
                        text = "Данные устарели и для охлаждения не используются. " +
                                "Нажмите «Обновить».",
                        color = ServerColors.Warning
                    )

                    weather.isFreeCooling -> Text(
                        text = "Свободное охлаждение: охлаждение сильнее на " +
                                "${ServerRules.FREE_COOLING_BONUS} °C",
                        color = ServerColors.Success
                    )
                }
                OutlinedButton(onClick = onReload) {
                    Text("Обновить")
                }
            }

            WeatherUiState.Error -> {
                Text(
                    text = "Не удалось получить температуру воздуха у дата-центра. " +
                            "Сервер работает без неё.",
                    color = ServerColors.Warning
                )
                OutlinedButton(onClick = onReload) {
                    Text("Повторить")
                }
            }
        }
    }
}

private val previewServer = Server(
    id = 3,
    status = ServerStatus.OVERLOADED,
    cpuLoad = 80,
    temperature = 80
)

@Composable
private fun ServerScreenPreview(state: ServerUiState) {
    MaterialTheme {
        ServerScreen(
            state = state,
            onNameChange = {},
            onStart = {},
            onAddLoad = {},
            onCoolDown = {},
            onUpdateVersion = {},
            onReset = {},
            onReloadWeather = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true, name = "Перегрузка, температура загружена")
@Composable
fun ServerScreenContentPreview() = ServerScreenPreview(
    ServerUiState(previewServer, weather = WeatherUiState.Content(temperature = -3))
)

@Preview(showBackground = true, name = "Загрузка температуры")
@Composable
fun ServerScreenLoadingPreview() = ServerScreenPreview(
    ServerUiState(previewServer, weather = WeatherUiState.Loading)
)

@Preview(showBackground = true, name = "Данные устарели")
@Composable
fun ServerScreenStalePreview() = ServerScreenPreview(
    ServerUiState(previewServer, weather = WeatherUiState.Content(temperature = -3, isStale = true))
)

@Preview(showBackground = true, name = "Ошибка с повтором")
@Composable
fun ServerScreenErrorPreview() = ServerScreenPreview(
    ServerUiState(previewServer, weather = WeatherUiState.Error)
)

@Preview(showBackground = true, name = "Сервер не найден")
@Composable
fun ServerScreenNotFoundPreview() = ServerScreenPreview(
    ServerUiState(server = null)
)
