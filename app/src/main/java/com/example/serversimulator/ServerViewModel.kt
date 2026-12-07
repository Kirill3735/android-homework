package com.example.serversimulator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

data class ServerUiState(
    val server: Server?,
    val nameDraft: String = server?.name.orEmpty()
) {
    val isNameValid: Boolean
        get() = ServerRules.isValidName(nameDraft)
}

class ServerViewModel(
    private val serverId: Int,
    private val repo: ServerRepository
) : ViewModel() {

    private var nameDraft by mutableStateOf(repo.server(serverId)?.name.orEmpty())

    val uiState: ServerUiState
        get() = ServerUiState(server = repo.server(serverId), nameDraft = nameDraft)

    fun onRename(name: String) {
        nameDraft = name
        repo.rename(serverId, name)
    }

    fun onStart() = repo.start(serverId)

    fun onAddLoad() = repo.addLoad(serverId)

    fun onCoolDown() = repo.coolDown(serverId)

    fun onUpdateVersion() = repo.updateVersion(serverId)

    fun onReset() {
        repo.reset(serverId)
        nameDraft = repo.server(serverId)?.name.orEmpty()
    }
}
