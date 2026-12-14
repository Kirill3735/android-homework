package com.example.serversimulator.ui.serverlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.serversimulator.data.network.MockNetworkMode
import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerSort
import com.example.serversimulator.model.ServerStatus
import com.example.serversimulator.ui.MockModeBar
import com.example.serversimulator.ui.ServerColors

@Composable
fun ServerListScreen(
    state: ServerListUiState,
    onAdd: () -> Unit,
    onDelete: (Int) -> Unit,
    onTogglePinned: (Int) -> Unit,
    onFilterStatus: (ServerStatus?) -> Unit,
    onToggleOnlyPinned: () -> Unit,
    onSortChange: (ServerSort) -> Unit,
    onMockModeChange: (MockNetworkMode) -> Unit,
    onOpenServer: (Int) -> Unit,
    onSearch: (String) -> Unit = {},
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (state.isTestMode) {
                    MockModeBar(
                        currentMode = state.mockMode,
                        onModeChange = onMockModeChange,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Погода · ${state.updated}", style = MaterialTheme.typography.bodyMedium)
                        if (state.failed) Text("Нет свежих данных", color = ServerColors.Warning)
                    }
                    TextButton(onClick = onRefresh, enabled = !state.loading) {
                        Text(if (state.loading) "Загрузка…" else "Обновить")
                    }
                }
                OutlinedTextField(
                    value = state.search, onValueChange = onSearch, singleLine = true,
                    label = { Text("Поиск по имени") }, modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.selectedStatus == null,
                        onClick = { onFilterStatus(null) },
                        label = { Text("Все") },
                    )
                    ServerStatus.entries.forEach { status ->
                        FilterChip(
                            selected = state.selectedStatus == status,
                            onClick = {
                                onFilterStatus(if (state.selectedStatus == status) null else status)
                            },
                            label = { Text(status.label) },
                        )
                    }
                    FilterChip(
                        selected = state.onlyPinned,
                        onClick = onToggleOnlyPinned,
                        label = { Text("★ Закреплённые") },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ServerSort.entries.forEach { sortOption ->
                        FilterChip(
                            selected = state.sort == sortOption,
                            onClick = { onSortChange(sortOption) },
                            label = { Text(sortOption.label) },
                        )
                    }
                }

                Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
                    Text("Добавить сервер · найдено ${state.servers.size}")
                }
            }
        }
        if (state.servers.isEmpty()) {
            item { Text("Список пуст по текущим фильтрам.") }
        }
        items(state.servers, key = { it.id }) { server ->
            ServerRow(
                server = server,
                air = state.air[server.dataCenter],
                onClick = { onOpenServer(server.id) },
                onTogglePinned = { onTogglePinned(server.id) },
                onDelete = { onDelete(server.id) },
            )
        }
    }
}

@Composable
fun ServerRow(
    server: Server,
    onClick: () -> Unit,
    onTogglePinned: () -> Unit,
    onDelete: () -> Unit,
    air: Double? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = ServerColors.backgroundFor(server.status)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (server.isPinned) "★ ${server.name}" else server.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${server.status.label} · ${server.dataCenter.city}" + (air?.let { " · $it °C" } ?: ""),
                    color = ServerColors.labelFor(server.status),
                )
                Text(
                    text = "CPU ${server.cpuLoad}% · ${server.temperature} °C · v${server.version}",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (server.isTooHotToStart) {
                    Text(
                        text = "Слишком горячий для запуска",
                        color = ServerColors.Warning,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onTogglePinned) {
                    Text(if (server.isPinned) "Открепить" else "Закрепить")
                }
                TextButton(onClick = onDelete) {
                    Text("Удалить")
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Список серверов")
@Composable
fun ServerListScreenPreview() {
    MaterialTheme {
        ServerListScreen(
            state = ServerListUiState(
                servers = listOf(
                    Server(id = 1, isPinned = true),
                    Server(id = 2, status = ServerStatus.RUNNING, cpuLoad = 20, temperature = 40),
                    Server(id = 3, status = ServerStatus.OVERLOADED, cpuLoad = 80, temperature = 80),
                    Server(id = 4, status = ServerStatus.CRASHED, cpuLoad = 0, temperature = 100),
                    Server(id = 5, temperature = 75),
                )
            ),
            onAdd = {},
            onDelete = {},
            onTogglePinned = {},
            onFilterStatus = {},
            onToggleOnlyPinned = {},
            onSortChange = {},
            onMockModeChange = {},
            onOpenServer = {},
        )
    }
}

@Preview(showBackground = true, name = "Пустой список")
@Composable
fun ServerListEmptyPreview() {
    MaterialTheme {
        ServerListScreen(
            state = ServerListUiState(),
            onAdd = {},
            onDelete = {},
            onTogglePinned = {},
            onFilterStatus = {},
            onToggleOnlyPinned = {},
            onSortChange = {},
            onMockModeChange = {},
            onOpenServer = {},
        )
    }
}
