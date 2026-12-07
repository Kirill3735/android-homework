package com.example.serversimulator.ui.serverlist

import androidx.lifecycle.ViewModel
import com.example.serversimulator.data.ServerRepository
import com.example.serversimulator.model.Server

data class ServerListUiState(
    val servers: List<Server> = emptyList()
)

class ServerListViewModel(private val repo: ServerRepository) : ViewModel() {

    // Это обычный геттер, но repo.servers хранится в mutableStateOf. Когда composable читает
    // uiState, Compose запоминает, что чтение зависит от этого State. При записи нового списка
    // в repo.servers Compose помечает такие composable устаревшими и перерисовывает их.
    val uiState: ServerListUiState
        get() = ServerListUiState(servers = repo.servers)

    fun onAdd() = repo.add()

    fun onDelete(id: Int) = repo.remove(id)
}
