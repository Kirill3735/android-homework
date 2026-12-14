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
import com.example.serversimulator.data.network.MockNetworkMode
import com.example.serversimulator.model.DataCenter
import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerRules
import com.example.serversimulator.model.ServerStatus
import com.example.serversimulator.ui.MockModeBar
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
    onTogglePinned: () -> Unit,
    onTransferLoad: () -> Unit,
    onReset: () -> Unit,
    onReloadWeather: () -> Unit,
    onMockModeChange: (MockNetworkMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    if (!state.isLoaded) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val server = state.server
    if (server == null) {
        ServerNotFound(onBack = onBack, modifier = modifier, contentPadding = contentPadding)
    } else {
        ServerDetails(
            server = server,
            nameDraft = state.nameDraft,
            isNameValid = state.isNameValid,
            weather = state.weather,
            transferTarget = state.transferTarget,
            isTestMode = state.isTestMode,
            mockMode = state.mockMode,
            onNameChange = onNameChange,
            onStart = onStart,
            onAddLoad = onAddLoad,
            onCoolDown = onCoolDown,
            onUpdateVersion = onUpdateVersion,
            onTogglePinned = onTogglePinned,
            onTransferLoad = onTransferLoad,
            onReset = onReset,
            onReloadWeather = onReloadWeather,
            onMockModeChange = onMockModeChange,
            onBack = onBack,
            modifier = modifier,
            contentPadding = contentPadding,
        )
    }
}

@Composable
private fun ServerNotFound(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Сервер не найден",
            style = MaterialTheme.typography.headlineSmall,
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
    transferTarget: Server?,
    isTestMode: Boolean,
    mockMode: MockNetworkMode,
    onNameChange: (String) -> Unit,
    onStart: () -> Unit,
    onAddLoad: () -> Unit,
    onCoolDown: () -> Unit,
    onUpdateVersion: () -> Unit,
    onTogglePinned: () -> Unit,
    onTransferLoad: () -> Unit,
    onReset: () -> Unit,
    onReloadWeather: () -> Unit,
    onMockModeChange: (MockNetworkMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isTestMode) {
                MockModeBar(
                    currentMode = mockMode,
                    onModeChange = onMockModeChange,
                )
            }

            Image(
                painter = painterResource(R.drawable.server),
                contentDescription = "Серверная стойка",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IMAGE_HEIGHT)
                    .alpha(if (server.status == ServerStatus.OFFLINE) IMAGE_ALPHA_OFFLINE else 1f),
            )

            Text(
                text = if (server.isPinned) "★ Сервер: ${server.name}" else "Сервер: ${server.name}",
                fontSize = 22.sp,
            )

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
                modifier = Modifier.fillMaxWidth(),
            )

            Text(text = "Состояние: ${server.status.label}", fontSize = 18.sp)
            Text(text = "Загрузка CPU: ${server.cpuLoad}%", fontSize = 16.sp)
            Text(text = "Температура: ${server.temperature} °C", fontSize = 16.sp)
            Text(text = "Версия ПО: v${server.version}", fontSize = 16.sp)

            AirTemperature(
                dataCenter = server.dataCenter,
                weather = weather,
                onReload = onReloadWeather,
            )

            if (server.status == ServerStatus.OVERLOADED) {
                Text(
                    text = "Внимание! Перегрузка сервера. Обновление ПО заблокировано.",
                    color = ServerColors.Warning,
                )
            }
            if (server.status == ServerStatus.CRASHED) {
                Text(
                    text = "АВАРИЯ! Сервер упал от перегрева или предельной нагрузки. " +
                        "Охлаждение переведёт его в состояние «Остановлен».",
                    color = ServerColors.Error,
                )
            }
            if (server.isTooHotToStart) {
                Text(
                    text = "Сервер остановлен, но слишком горячий (${server.temperature} °C). " +
                        "Охладите его ниже ${ServerRules.MAX_START_TEMP} °C для запуска.",
                    color = ServerColors.Warning,
                )
            }

            OutlinedButton(
                onClick = onTogglePinned,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (server.isPinned) "Убрать из закреплённых" else "Закрепить сервер ★")
            }

            Button(
                onClick = onStart,
                enabled = server.canStart,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Запустить сервер (нужна t < ${ServerRules.MAX_START_TEMP} °C)")
            }

            Button(
                onClick = onAddLoad,
                enabled = server.canAddLoad,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Дать нагрузку (+${ServerRules.LOAD_CPU_STEP}% CPU, " +
                        "+${ServerRules.LOAD_TEMP_STEP} °C)"
                )
            }

            Button(
                onClick = onTransferLoad,
                enabled = server.canTransferLoad && transferTarget != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (transferTarget != null) {
                        "Перенести нагрузку → ${transferTarget.name} (${transferTarget.dataCenter.city})"
                    } else {
                        "Перенести нагрузку (нет подходящего сервера)"
                    }
                )
            }

            Button(
                onClick = onCoolDown,
                enabled = server.canCoolDown,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Охладить и разгрузить")
            }

            Button(
                onClick = onUpdateVersion,
                enabled = server.canUpdateVersion,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Обновить ПО (CPU ≤ ${ServerRules.MAX_UPDATE_CPU}%, " +
                        "t ≤ ${ServerRules.MAX_UPDATE_TEMP} °C)"
                )
            }

            Button(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Сбросить в исходное состояние")
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("К списку серверов")
            }
        }
    }
}

@Composable
private fun AirTemperature(
    dataCenter: DataCenter,
    weather: WeatherUiState,
    onReload: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Дата-центр: ${dataCenter.city}", fontSize = 16.sp)

        if (weather.cachedTemperature != null) {
            Text(
                text = "Температура воздуха у дата-центра: ${weather.cachedTemperature} °C",
                fontSize = 16.sp,
            )
            weather.lastUpdatedLabel?.let { time ->
                Text(
                    text = "Последнее обновление: $time",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            when {
                weather.hasError -> Text(
                    text = "Нет связи с сервером — показаны сохранённые данные, они могут быть устаревшими.",
                    color = ServerColors.Warning,
                )
                weather.isStale -> Text(
                    text = "Данные устарели и для охлаждения не используются. Нажмите «Обновить».",
                    color = ServerColors.Warning,
                )
                weather.isFreeCooling -> Text(
                    text = "Свободное охлаждение: охлаждение сильнее на " +
                        "${ServerRules.FREE_COOLING_BONUS} °C",
                    color = ServerColors.Success,
                )
            }
        } else if (weather.hasError) {
            Text(
                text = "Не удалось получить температуру воздуха у дата-центра. " +
                    "Сервер работает без неё.",
                color = ServerColors.Warning,
            )
        }

        if (weather.isLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(text = "Обновляем температуру воздуха…")
            }
        } else {
            OutlinedButton(onClick = onReload) {
                Text(
                    if (weather.hasError && weather.cachedTemperature == null) {
                        "Повторить"
                    } else {
                        "Обновить"
                    }
                )
            }
        }
    }
}

private val previewServer = Server(
    id = 3,
    status = ServerStatus.OVERLOADED,
    cpuLoad = 80,
    temperature = 80,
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
            onTogglePinned = {},
            onTransferLoad = {},
            onReset = {},
            onReloadWeather = {},
            onMockModeChange = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true, name = "Перегрузка, температура загружена")
@Composable
fun ServerScreenContentPreview() = ServerScreenPreview(
    ServerUiState(
        isLoaded = true,
        server = previewServer,
        nameDraft = previewServer.name,
        weather = WeatherUiState(cachedTemperature = -3.0, lastUpdatedLabel = "07.12 12:00:00"),
    )
)

@Preview(showBackground = true, name = "Офлайн-кэш с ошибкой")
@Composable
fun ServerScreenOfflineCachePreview() = ServerScreenPreview(
    ServerUiState(
        isLoaded = true,
        server = previewServer,
        nameDraft = previewServer.name,
        weather = WeatherUiState(
            cachedTemperature = 14.0,
            lastUpdatedLabel = "07.12 11:30:00",
            hasError = true,
        ),
    )
)

@Preview(showBackground = true, name = "Сервер не найден")
@Composable
fun ServerScreenNotFoundPreview() = ServerScreenPreview(
    ServerUiState(isLoaded = true, server = null)
)
