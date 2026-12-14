package com.example.serversimulator.model

enum class ServerStatus(val label: String) {
    OFFLINE("Остановлен"),
    RUNNING("Работает"),
    OVERLOADED("Перегрузка"),
    CRASHED("Авария (Сбой)")
}

data class Server(
    val id: Int,
    val name: String = ServerRules.defaultName(id),
    val status: ServerStatus = ServerStatus.OFFLINE,
    val cpuLoad: Int = ServerRules.OFFLINE_CPU,
    val temperature: Int = ServerRules.AMBIENT_TEMP,
    val version: Int = ServerRules.INITIAL_VERSION,
    val dataCenter: DataCenter = DataCenter.forId(id),
    val isPinned: Boolean = false,
) {
    init {
        require(ServerRules.isValidName(name)) { "Имя сервера не может быть пустым" }
        require(cpuLoad in ServerRules.OFFLINE_CPU..ServerRules.MAX_CPU) {
            "Загрузка CPU вне допустимых пределов: $cpuLoad"
        }
        require(temperature in ServerRules.AMBIENT_TEMP..ServerRules.MAX_TEMP) {
            "Температура вне допустимых пределов: $temperature"
        }
        when (status) {
            ServerStatus.OFFLINE, ServerStatus.CRASHED ->
                require(cpuLoad == ServerRules.OFFLINE_CPU) {
                    "Остановленный сервер не может иметь загрузку CPU: $cpuLoad"
                }
            ServerStatus.RUNNING, ServerStatus.OVERLOADED -> {
                require(cpuLoad >= ServerRules.MIN_RUNNING_CPU) {
                    "У работающего сервера загрузка CPU не ниже ${ServerRules.MIN_RUNNING_CPU}"
                }
                require(status == statusFor(cpuLoad, temperature)) {
                    "Состояние $status не соответствует CPU $cpuLoad и температуре $temperature"
                }
            }
        }
        if (status != ServerStatus.OFFLINE) {
            require(temperature >= ServerRules.MIN_RUNNING_TEMP) {
                "У включённого сервера температура не ниже ${ServerRules.MIN_RUNNING_TEMP}"
            }
        }
    }

    val canRename: Boolean
        get() = status != ServerStatus.CRASHED

    val canStart: Boolean
        get() = status == ServerStatus.OFFLINE &&
            temperature < ServerRules.MAX_START_TEMP

    val isTooHotToStart: Boolean
        get() = status == ServerStatus.OFFLINE &&
            temperature >= ServerRules.MAX_START_TEMP

    val canAddLoad: Boolean
        get() = status == ServerStatus.RUNNING || status == ServerStatus.OVERLOADED

    val canCoolDown: Boolean
        get() = when (status) {
            ServerStatus.OFFLINE -> temperature > ServerRules.AMBIENT_TEMP
            ServerStatus.RUNNING, ServerStatus.OVERLOADED ->
                cpuLoad > ServerRules.MIN_RUNNING_CPU ||
                    temperature > ServerRules.MIN_RUNNING_TEMP
            ServerStatus.CRASHED -> true
        }

    val canUpdateVersion: Boolean
        get() = status == ServerStatus.RUNNING &&
            cpuLoad <= ServerRules.MAX_UPDATE_CPU &&
            temperature <= ServerRules.MAX_UPDATE_TEMP

    val canTransferLoad: Boolean
        get() = (status == ServerStatus.RUNNING || status == ServerStatus.OVERLOADED) &&
            cpuLoad > ServerRules.MIN_RUNNING_CPU

    fun rename(newName: String): Server =
        if (canRename && ServerRules.isValidName(newName)) copy(name = newName) else this

    fun start(): Server {
        if (!canStart) return this
        return copy(
            status = ServerStatus.RUNNING,
            cpuLoad = ServerRules.START_CPU,
            temperature = maxOf(temperature, ServerRules.START_TEMP)
        )
    }

    fun addLoad(): Server {
        if (!canAddLoad) return this
        return withLoad(
            cpu = (cpuLoad + ServerRules.LOAD_CPU_STEP).coerceAtMost(ServerRules.MAX_CPU),
            temp = (temperature + ServerRules.LOAD_TEMP_STEP).coerceAtMost(ServerRules.MAX_TEMP)
        )
    }

    fun transferLoadTo(target: Server): Pair<Server, Server>? {
        if (!canTransferLoad || target.id == id || target.status != ServerStatus.RUNNING) return null
        val amount = minOf(ServerRules.LOAD_CPU_STEP, cpuLoad - ServerRules.MIN_RUNNING_CPU)
        val sourceAfter = withLoad(
            cpu = cpuLoad - amount,
            temp = (temperature - ServerRules.TRANSFER_TEMP_STEP)
                .coerceAtLeast(ServerRules.MIN_RUNNING_TEMP)
        )
        val targetAfter = target.withLoad(
            cpu = target.cpuLoad + amount,
            temp = target.temperature + ServerRules.LOAD_TEMP_STEP
        )
        return sourceAfter to targetAfter
    }

    fun coolDown(airTemp: Double? = null): Server {
        if (!canCoolDown) return this
        val tempStep = ServerRules.coolTempStep(airTemp)
        return when (status) {
            ServerStatus.CRASHED -> copy(
                status = ServerStatus.OFFLINE,
                cpuLoad = ServerRules.OFFLINE_CPU,
                temperature = (temperature - tempStep).coerceAtLeast(ServerRules.AMBIENT_TEMP)
            )
            ServerStatus.OFFLINE -> copy(
                temperature = (temperature - tempStep).coerceAtLeast(ServerRules.AMBIENT_TEMP)
            )
            ServerStatus.RUNNING, ServerStatus.OVERLOADED -> withLoad(
                cpu = (cpuLoad - ServerRules.COOL_CPU_STEP)
                    .coerceAtLeast(ServerRules.MIN_RUNNING_CPU),
                temp = (temperature - tempStep).coerceAtLeast(ServerRules.MIN_RUNNING_TEMP)
            )
        }
    }

    fun updateVersion(): Server {
        if (!canUpdateVersion) return this
        return withLoad(
            cpu = cpuLoad + ServerRules.UPDATE_CPU_STEP,
            temp = temperature + ServerRules.UPDATE_TEMP_STEP
        ).copy(version = version + 1)
    }

    fun togglePinned(): Server = copy(isPinned = !isPinned)

    fun reset(): Server = Server(
        id = id,
        name = name,
        dataCenter = dataCenter,
        isPinned = isPinned,
    )

    private fun withLoad(cpu: Int, temp: Int): Server {
        val newStatus = statusFor(cpu, temp)
        val newCpu = if (newStatus == ServerStatus.CRASHED) ServerRules.OFFLINE_CPU else cpu
        return copy(status = newStatus, cpuLoad = newCpu, temperature = temp)
    }

    private fun statusFor(cpu: Int, temp: Int): ServerStatus = when {
        cpu >= ServerRules.CRASH_CPU_THRESHOLD ||
            temp >= ServerRules.CRASH_TEMP_THRESHOLD -> ServerStatus.CRASHED
        cpu >= ServerRules.OVERLOAD_CPU_THRESHOLD ||
            temp >= ServerRules.OVERLOAD_TEMP_THRESHOLD -> ServerStatus.OVERLOADED
        else -> ServerStatus.RUNNING
    }
}
