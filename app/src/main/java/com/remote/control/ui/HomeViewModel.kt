package com.remote.control.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remote.control.data.ConnectionManager
import com.remote.control.data.bluetooth.AirMouseController
import com.remote.control.data.device.CustomShortcutData
import com.remote.control.data.device.Device
import com.remote.control.data.device.DeviceRepository
import com.remote.control.data.lg.LgAppInfo
import com.remote.control.data.lg.LgScanner
import com.remote.control.data.lg.LgWebOsConnectionManager
import com.remote.control.data.projector.DeviceClassifier
import com.remote.control.data.projector.ProjectorConnectionManager
import com.remote.control.data.projector.ProjectorScanner
import com.remote.control.data.samsung.SamsungConnectionManager
import com.remote.control.data.samsung.SamsungScanner
import com.remote.control.data.wifi.DiscoveredTv
import com.remote.control.data.wifi.NsdScanner
import com.remote.control.data.wifi.PairingRepository
import com.remote.control.service.TvRemoteForegroundService
import com.remote.control.utils.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import remote.RemoteAppLinkLaunchRequest
import remote.RemoteKeyCode
import remote.RemoteMessage
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

data class AppShortcut(
    val title: String,
    val deepLink: String,
    val iconName: String = "tv",
    val fallbackKey: RemoteKeyCode? = null,
    val isCustom: Boolean = false
)

val defaultShortcuts = listOf(
    AppShortcut("YouTube", "https://www.youtube.com", "youtube"),
    AppShortcut("Netflix", "https://www.netflix.com/title", "movie"),
    AppShortcut("Prime Video", "https://app.primevideo.com", "video"),
    AppShortcut("Браузер", "https://www.google.com", "web"),
    AppShortcut("Настройки", "", "settings", RemoteKeyCode.KEYCODE_SETTINGS),
    AppShortcut("Приложения", "", "apps", RemoteKeyCode.KEYCODE_ALL_APPS)
)

data class RemoteState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val isSamsungMode: Boolean = false,
    val isLgMode: Boolean = false,
    val isProjectorMode: Boolean = false,
    val status: String = "Не подключено",
    val selectedDeviceName: String = "Xiaomi TV",
    val selectedDeviceIp: String? = null,
    val discoveredDevices: List<DiscoveredTv> = emptyList(),
    val isScanning: Boolean = false,
    val isPairingPinRequired: Boolean = false,
    val pendingPairingName: String = "",
    val pendingPairingIp: String = "",
    val pairingError: String? = null,
    val isVoiceActive: Boolean = false,
    val imeVisible: Boolean = false,
    val isGyroEnabled: Boolean = false,
    val isBtMouseConnected: Boolean = false,
    val isBtScanning: Boolean = false,
    val discoveredBtDevices: List<com.remote.control.data.bluetooth.DiscoveredBluetoothDevice> = emptyList(),
    val btMouseStatus: String = "Тачпад (Wi-Fi) / Курсор на ТВ",
    val btPairingPromptDevice: String? = null,
    val apps: List<AppShortcut> = defaultShortcuts,
    val availableTvApps: List<com.remote.control.data.apps.TvAppCandidate> = emptyList(),
    val isLoadingApps: Boolean = false,
    val mouseSensitivity: Float = 1.5f,
    val cursorPosition: Pair<Float, Float> = Pair(0f, 0f)
)

class HomeViewModel(
    private val context: Context,
    private val repository: DeviceRepository,
    private val connectionManager: ConnectionManager,
    private val pairingRepository: PairingRepository,
    private val nsdScanner: NsdScanner,
    private val airMouseController: AirMouseController,
    private val samsungConnectionManager: SamsungConnectionManager,
    private val samsungScanner: SamsungScanner,
    private val lgWebOsConnectionManager: LgWebOsConnectionManager,
    private val lgScanner: LgScanner,
    private val projectorConnectionManager: ProjectorConnectionManager,
    private val projectorScanner: ProjectorScanner
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemoteState())
    val uiState: StateFlow<RemoteState> = _uiState.asStateFlow()
    private val isConnecting = AtomicBoolean(false)
    private var lastReconnectAttemptTimeMs: Long = 0L

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        sendKey(RemoteKeyCode.KEYCODE_VOLUME_MUTE)
    }

    private var scanJob: Job? = null

    val pairedDevices: StateFlow<List<Device>> = repository.pairedDevices.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val isDarkTheme: StateFlow<Boolean> = repository.isDarkTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false // По умолчанию светлая тема
    )

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(enabled)
        }
    }

    val appLanguage: StateFlow<String> = repository.appLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "system"
    )

    fun setAppLanguage(language: String) {
        viewModelScope.launch {
            repository.setAppLanguage(language)
        }
    }

    val subscriptionTier: StateFlow<String> = repository.subscriptionTier.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "Free"
    )

    fun setSubscriptionPlan(tier: String) {
        viewModelScope.launch {
            repository.setSubscriptionTier(tier)
        }
    }

    fun applyPromoCode(code: String): String? {
        val trimmed = code.trim().lowercase()
        val newTier = when {
            trimmed == "1" || trimmed == "free" || trimmed == "promo1" || trimmed == "промокод 1" || trimmed == "промокод1" -> "Free"
            trimmed == "2" || trimmed == "premium" || trimmed == "promo2" || trimmed == "промокод 2" || trimmed == "промокод2" || trimmed == "pro" -> "Premium"
            else -> null
        }
        if (newTier != null) {
            viewModelScope.launch {
                repository.setSubscriptionTier(newTier)
            }
        }
        return newTier
    }

    init {
        TvRemoteForegroundService.onRemoteAction = { action ->
            viewModelScope.launch {
                when (action) {
                    TvRemoteForegroundService.ACTION_VOL_UP -> sendKey(RemoteKeyCode.KEYCODE_VOLUME_UP)
                    TvRemoteForegroundService.ACTION_VOL_DOWN -> sendKey(RemoteKeyCode.KEYCODE_VOLUME_DOWN)
                    TvRemoteForegroundService.ACTION_MUTE -> sendKey(RemoteKeyCode.KEYCODE_VOLUME_MUTE)
                    TvRemoteForegroundService.ACTION_POWER -> sendKey(RemoteKeyCode.KEYCODE_POWER)
                    TvRemoteForegroundService.ACTION_PLAY_PAUSE -> sendKey(RemoteKeyCode.KEYCODE_MEDIA_PLAY_PAUSE)
                }
            }
        }

        airMouseController.onFallbackDirection = { dx, dy ->
            if (abs(dx) > abs(dy)) {
                sendGyroKey(if (dx > 0) RemoteKeyCode.KEYCODE_DPAD_RIGHT else RemoteKeyCode.KEYCODE_DPAD_LEFT)
            } else {
                sendGyroKey(if (dy > 0) RemoteKeyCode.KEYCODE_DPAD_DOWN else RemoteKeyCode.KEYCODE_DPAD_UP)
            }
        }

        airMouseController.onVisualCursorDelta = { dx, dy ->
            val current = _uiState.value.cursorPosition
            val newX = (current.first + dx * 0.4f).coerceIn(-120f, 120f)
            val newY = (current.second + dy * 0.4f).coerceIn(-65f, 65f)
            _uiState.value = _uiState.value.copy(cursorPosition = Pair(newX, newY))
            if (_uiState.value.isLgMode && lgWebOsConnectionManager.isConnected.value) {
                lgWebOsConnectionManager.sendPointerMove(dx, dy)
            }
        }

        viewModelScope.launch {
            combine(
                connectionManager.isConnected,
                samsungConnectionManager.isConnected,
                lgWebOsConnectionManager.isConnected,
                projectorConnectionManager.isConnected
            ) { atvConn, samConn, lgConn, projConn ->
                val isProj = _uiState.value.isProjectorMode
                val isSam = _uiState.value.isSamsungMode
                val isLg = _uiState.value.isLgMode
                val connected = when {
                    isProj -> projConn || atvConn
                    isLg -> lgConn
                    isSam -> samConn
                    else -> atvConn
                }
                val ip = _uiState.value.selectedDeviceIp
                val prefix = when {
                    isProj -> "Проектор"
                    isLg -> "LG webOS"
                    isSam -> "Samsung Tizen"
                    else -> "Android TV"
                }
                _uiState.value = _uiState.value.copy(
                    isConnected = connected,
                    status = when {
                        connected && ip != null -> "$prefix Подключено ($ip)"
                        ip != null -> "$prefix Отключено ($ip)"
                        else -> "Не подключено"
                    }
                )

                if (connected) {
                    val tvName = _uiState.value.selectedDeviceName ?: ip ?: "ТВ"
                    TvRemoteForegroundService.start(context.applicationContext, tvName, prefix)
                } else {
                    TvRemoteForegroundService.stop(context.applicationContext)
                }
            }.collect {}
        }

        viewModelScope.launch {
            connectionManager.isVoiceActive.collect { active ->
                _uiState.value = _uiState.value.copy(isVoiceActive = active)
            }
        }

        viewModelScope.launch {
            connectionManager.imeVisible.collect { visible ->
                _uiState.value = _uiState.value.copy(imeVisible = visible)
            }
        }

        viewModelScope.launch {
            airMouseController.isGyroEnabled.collect { gyro ->
                _uiState.value = _uiState.value.copy(isGyroEnabled = gyro)
            }
        }

        viewModelScope.launch {
            airMouseController.isBtConnected.collect { btConn ->
                _uiState.value = _uiState.value.copy(isBtMouseConnected = btConn)
            }
        }

        viewModelScope.launch {
            airMouseController.btStatus.collect { status ->
                _uiState.value = _uiState.value.copy(btMouseStatus = status)
            }
        }

        // Подписка на статус Bluetooth-сканирования для отображения индикатора загрузки
        viewModelScope.launch {
            airMouseController.isBtScanning.collect { scanning ->
                _uiState.value = _uiState.value.copy(isBtScanning = scanning)
            }
        }

        // Подписка на список найденных Bluetooth-устройств (отсортированных по убыванию RSSI)
        viewModelScope.launch {
            airMouseController.discoveredBtDevices.collect { list ->
                _uiState.value = _uiState.value.copy(discoveredBtDevices = list)
            }
        }

        viewModelScope.launch {
            airMouseController.btPairingPromptDevice.collect { deviceName ->
                _uiState.value = _uiState.value.copy(btPairingPromptDevice = deviceName)
            }
        }

        viewModelScope.launch {
            repository.customShortcuts.collect { customList ->
                val mapped = customList.map {
                    AppShortcut(
                        title = it.title,
                        deepLink = it.deepLink,
                        iconName = it.iconName,
                        isCustom = true
                    )
                }
                _uiState.value = _uiState.value.copy(apps = defaultShortcuts + mapped)
            }
        }

        viewModelScope.launch {
            val savedList = repository.pairedDevices.firstOrNull().orEmpty()
            val lastIp = repository.selectedDeviceIp.firstOrNull() ?: savedList.firstOrNull()?.ip
            val savedDevice = savedList.find { it.ip == lastIp } ?: savedList.firstOrNull()
            if (savedDevice != null) {
                connectToSavedDevice(savedDevice)
            }
        }

        startDiscovery()
    }

    fun setSensitivity(value: Float) {
        airMouseController.sensitivity = value
        _uiState.value = _uiState.value.copy(mouseSensitivity = value)
    }

    fun resetCursorCenter() {
        _uiState.value = _uiState.value.copy(cursorPosition = Pair(0f, 0f))
    }

    fun updateCursor(dx: Float, dy: Float) {
        val current = _uiState.value.cursorPosition
        val sensitivity = _uiState.value.mouseSensitivity
        val newX = (current.first + dx * 0.35f * sensitivity).coerceIn(-120f, 120f)
        val newY = (current.second + dy * 0.35f * sensitivity).coerceIn(-65f, 65f)
        _uiState.value = _uiState.value.copy(cursorPosition = Pair(newX, newY))
        if (_uiState.value.isLgMode) {
            lgWebOsConnectionManager.sendPointerMove(dx * sensitivity, dy * sensitivity)
        } else {
            airMouseController.sendMouseDelta(dx, dy)
        }
    }

    fun startDiscovery() {
        scanJob?.cancel()
        _uiState.value = _uiState.value.copy(isScanning = true)
        scanJob = viewModelScope.launch {
            try {
                combine(
                    nsdScanner.discover(),
                    samsungScanner.discoverSamsungTvs(),
                    lgScanner.discoverLgTvs(),
                    projectorScanner.discoverProjectors()
                ) { nsdList, samsungList, lgList, projList ->
                    val mergedMap = LinkedHashMap<String, DiscoveredTv>()

                    for (tv in nsdList) {
                        val isProj = tv.isProjector || DeviceClassifier.isProjector(tv.name)
                        mergedMap[tv.ip] = if (isProj) tv.copy(isProjector = true) else tv
                    }

                    for (samsung in samsungList) {
                        val existing = mergedMap[samsung.ip]
                        val displayName = when {
                            samsung.name.isNotBlank() && !samsung.name.equals("Samsung Smart TV", ignoreCase = true) -> samsung.name
                            existing != null && existing.name.isNotBlank() -> existing.name
                            else -> "Samsung Smart TV"
                        }
                        mergedMap[samsung.ip] = DiscoveredTv(
                            name = displayName,
                            ip = samsung.ip,
                            port = samsung.port
                        )
                    }

                    for (lg in lgList) {
                        val existing = mergedMap[lg.ip]
                        val displayName = when {
                            lg.name.isNotBlank() && !lg.name.equals("LG webOS Smart TV", ignoreCase = true) -> lg.name
                            existing != null && existing.name.isNotBlank() -> existing.name
                            else -> "LG webOS Smart TV"
                        }
                        mergedMap[lg.ip] = DiscoveredTv(
                            name = displayName,
                            ip = lg.ip,
                            port = lg.port
                        )
                    }

                    for (proj in projList) {
                        val existing = mergedMap[proj.ip]
                        val displayName = when {
                            proj.name.isNotBlank() && !proj.name.equals("Android Projector", ignoreCase = true) -> proj.name
                            existing != null && existing.name.isNotBlank() -> existing.name
                            else -> "Android Projector"
                        }
                        mergedMap[proj.ip] = DiscoveredTv(
                            name = displayName,
                            ip = proj.ip,
                            port = proj.port,
                            isProjector = true
                        )
                    }

                    mergedMap.values.toList()
                }.collect { combinedList ->
                    _uiState.value = _uiState.value.copy(
                        discoveredDevices = combinedList,
                        isScanning = true
                    )
                }
            } catch (e: Exception) {
                Logger.log("Ошибка сканирования сети: ${e.message}")
                _uiState.value = _uiState.value.copy(isScanning = false)
            }
        }
    }

    fun connectToLgTv(name: String, ip: String, onConnected: () -> Unit = {}) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return
        val devName = name.ifBlank { "LG webOS TV ($cleanIp)" }
        viewModelScope.launch {
            repository.addDevice(Device(cleanIp, devName, isSamsung = false, isLg = true))
            _uiState.value = _uiState.value.copy(
                isSamsungMode = false,
                isLgMode = true,
                selectedDeviceIp = cleanIp,
                selectedDeviceName = devName,
                isConnecting = true,
                pairingError = null,
                status = "Подключение к LG webOS $cleanIp..."
            )
            repository.setSelectedDevice(cleanIp)
            connectionManager.disconnect()
            samsungConnectionManager.disconnect()
            Logger.log("Запуск подключения к LG webOS TV ($cleanIp) по WebSocket...")
            lgWebOsConnectionManager.connect(cleanIp)
            delay(500)
            _uiState.value = _uiState.value.copy(isConnecting = false)
            onConnected()
        }
    }

    fun connectToSamsungTv(name: String, ip: String, onConnected: () -> Unit = {}) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return
        val devName = name.ifBlank { "Samsung TV ($cleanIp)" }
        viewModelScope.launch {
            repository.addDevice(Device(cleanIp, devName, isSamsung = true, isLg = false))
            _uiState.value = _uiState.value.copy(
                isSamsungMode = true,
                isLgMode = false,
                selectedDeviceIp = cleanIp,
                selectedDeviceName = devName,
                isConnecting = true,
                pairingError = null,
                status = "Подключение к $cleanIp..."
            )
            repository.setSelectedDevice(cleanIp)
            connectionManager.disconnect()
            lgWebOsConnectionManager.disconnect()
            Logger.log("Запуск подключения к Samsung TV ($cleanIp) по WebSocket...")
            samsungConnectionManager.connect(cleanIp)
            delay(500)
            _uiState.value = _uiState.value.copy(isConnecting = false)
            onConnected()
        }
    }

    fun connectToProjector(name: String, ip: String, onConnected: () -> Unit = {}) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return
        val devName = name.ifBlank { "Android Projector ($cleanIp)" }
        viewModelScope.launch {
            repository.addDevice(Device(cleanIp, devName, isSamsung = false, isLg = false, isProjector = true))
            _uiState.value = _uiState.value.copy(
                isSamsungMode = false,
                isLgMode = false,
                isProjectorMode = true,
                selectedDeviceIp = cleanIp,
                selectedDeviceName = devName,
                isConnecting = true,
                pairingError = null,
                status = "Подключение к проектору $cleanIp..."
            )
            repository.setSelectedDevice(cleanIp)
            connectionManager.disconnect()
            samsungConnectionManager.disconnect()
            lgWebOsConnectionManager.disconnect()
            Logger.log("Запуск подключения к проектору ($cleanIp) по ADB...")
            projectorConnectionManager.connect(cleanIp) {
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    isConnected = true,
                    status = "Проектор Подключено ($cleanIp)"
                )
                onConnected()
            }
            delay(500)
            _uiState.value = _uiState.value.copy(isConnecting = false)
            onConnected()
        }
    }

    fun connectToSavedDevice(device: Device, onConnected: () -> Unit = {}) {
        viewModelScope.launch {
            if (!isConnecting.compareAndSet(false, true)) {
                Logger.log("Подключение к ${device.ip} уже выполняется, пропускаем повторный запуск")
                return@launch
            }

            _uiState.value = _uiState.value.copy(
                selectedDeviceName = device.name,
                selectedDeviceIp = device.ip,
                isSamsungMode = device.isSamsung,
                isLgMode = device.isLg,
                isProjectorMode = device.isProjector || DeviceClassifier.isProjector(device.name),
                isConnecting = true,
                pairingError = null,
                status = "Подключение к ${device.ip}..."
            )
            repository.setSelectedDevice(device.ip)

            try {
                if (device.isProjector || DeviceClassifier.isProjector(device.name)) {
                    connectionManager.disconnect()
                    samsungConnectionManager.disconnect()
                    lgWebOsConnectionManager.disconnect()
                    _uiState.value = _uiState.value.copy(
                        isProjectorMode = true,
                        isSamsungMode = false,
                        isLgMode = false
                    )
                    projectorConnectionManager.connect(device.ip) {
                        _uiState.value = _uiState.value.copy(
                            isConnecting = false,
                            isConnected = true,
                            status = "Проектор Подключено (${device.ip})"
                        )
                        onConnected()
                    }
                    delay(500)
                    _uiState.value = _uiState.value.copy(isConnecting = false)
                    onConnected()
                    return@launch
                }

                if (device.isLg) {
                    connectionManager.disconnect()
                    samsungConnectionManager.disconnect()
                    lgWebOsConnectionManager.connect(device.ip)
                    delay(500)
                    _uiState.value = _uiState.value.copy(isConnecting = false)
                    onConnected()
                    return@launch
                }

                if (device.isSamsung) {
                    connectionManager.disconnect()
                    lgWebOsConnectionManager.disconnect()
                    samsungConnectionManager.connect(device.ip)
                    delay(500)
                    _uiState.value = _uiState.value.copy(isConnecting = false)
                    onConnected()
                    return@launch
                }

                samsungConnectionManager.disconnect()
                lgWebOsConnectionManager.disconnect()

                try {
                    connectionManager.connect(device.ip, 6466)
                    delay(400)
                    if (connectionManager.isConnected.value) {
                        _uiState.value = _uiState.value.copy(
                            isConnecting = false,
                            status = "Android TV Подключено (${device.ip})"
                        )
                        onConnected()
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isConnecting = false,
                            status = "Не удалось подключиться к ${device.ip}"
                        )
                    }
                } catch (e: Exception) {
                    val isNetworkError = e is java.net.SocketTimeoutException ||
                        e is java.net.ConnectException ||
                        e is java.net.NoRouteToHostException ||
                        e.message?.contains("failed to connect", ignoreCase = true) == true ||
                        e.message?.contains("timed out", ignoreCase = true) == true ||
                        e.message?.contains("refused", ignoreCase = true) == true ||
                        e.message?.contains("ECONNREFUSED", ignoreCase = true) == true ||
                        e.message?.contains("EHOSTUNREACH", ignoreCase = true) == true ||
                        e.message?.contains("ENETUNREACH", ignoreCase = true) == true

                    val isSslError = e is javax.net.ssl.SSLException ||
                        e.cause is javax.net.ssl.SSLException ||
                        e.message?.contains("handshake", ignoreCase = true) == true ||
                        e.message?.contains("certificate", ignoreCase = true) == true ||
                        e.message?.contains("ssl", ignoreCase = true) == true

                    if (isSslError && !isNetworkError) {
                        Logger.log("ТВ ${device.ip} отклонил SSL-сертификат, требуется сопряжение: ${e.message}")
                        initiatePairing(device.name, device.ip)
                    } else {
                        Logger.log("Ошибка сетевого подключения к ${device.ip}:6466 (${e.message}). ТВ выключен или недоступен.")
                        _uiState.value = _uiState.value.copy(
                            isConnecting = false,
                            status = "Телевизор не отвечает по сети (возможно, выключен)"
                        )
                    }
                }
            } finally {
                isConnecting.set(false)
            }
        }
    }

    fun initiatePairing(name: String, ip: String) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isConnecting = true,
                isSamsungMode = false,
                isLgMode = false,
                pairingError = null,
                pendingPairingName = name.ifBlank { "Xiaomi TV ($cleanIp)" },
                pendingPairingIp = cleanIp,
                status = "Запрос PIN-кода у $cleanIp..."
            )
            val result = pairingRepository.startPairing(cleanIp)
            result.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isConnecting = false,
                        isPairingPinRequired = true,
                        pairingError = null,
                        status = "Введите PIN с экрана ТВ"
                    )
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isConnecting = false,
                        isPairingPinRequired = false,
                        pairingError = "Не удалось начать сопряжение с $cleanIp: ${err.message}",
                        status = "Ошибка сопряжения"
                    )
                }
            )
        }
    }

    fun confirmPin(pin: String, onSuccess: () -> Unit) {
        val ip = _uiState.value.pendingPairingIp
        val name = _uiState.value.pendingPairingName.ifBlank { "Xiaomi TV ($ip)" }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isConnecting = true,
                pairingError = null,
                status = "Проверка PIN-кода..."
            )
            val result = pairingRepository.confirmPin(pin)
            result.fold(
                onSuccess = {
                    val device = Device(ip = ip, name = name, isSamsung = false, isLg = false)
                    repository.addDevice(device)
                    _uiState.value = _uiState.value.copy(
                        isPairingPinRequired = false,
                        selectedDeviceIp = ip,
                        selectedDeviceName = name,
                        isSamsungMode = false,
                        isLgMode = false,
                        status = "Сопряжено! Подключение..."
                    )
                    delay(300)
                    runCatching { connectionManager.connect(ip, 6466) }
                    _uiState.value = _uiState.value.copy(isConnecting = false)
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isConnecting = false,
                        pairingError = "Ошибка PIN-кода: ${err.message}"
                    )
                }
            )
        }
    }

    fun dismissPinDialog() {
        _uiState.value = _uiState.value.copy(
            isPairingPinRequired = false,
            pairingError = null
        )
    }

    fun renameDevice(ip: String, newName: String) {
        val clean = newName.trim()
        if (ip.isBlank() || clean.isBlank()) return
        viewModelScope.launch {
            repository.renameDevice(ip, clean)
            if (_uiState.value.selectedDeviceIp == ip) {
                _uiState.value = _uiState.value.copy(selectedDeviceName = clean)
            }
            Logger.log("ТВ ($ip) переименован в \"$clean\"")
        }
    }

    fun toggleDeviceType(ip: String) {
        viewModelScope.launch {
            repository.toggleDeviceType(ip)
            val updated = repository.pairedDevices.firstOrNull()?.find { it.ip == ip }
            if (updated != null && _uiState.value.selectedDeviceIp == ip) {
                _uiState.value = _uiState.value.copy(
                    isSamsungMode = updated.isSamsung,
                    isLgMode = updated.isLg,
                    isProjectorMode = updated.isProjector
                )
            }
            Logger.log("Переключен тип устройства ($ip), Samsung=${updated?.isSamsung}, LG=${updated?.isLg}, Projector=${updated?.isProjector}")
        }
    }

    fun removeSavedDevice(ip: String) {
        viewModelScope.launch {
            repository.removeDevice(ip)
            if (_uiState.value.selectedDeviceIp == ip) {
                connectionManager.disconnect()
                samsungConnectionManager.disconnect()
                lgWebOsConnectionManager.disconnect()
                _uiState.value = _uiState.value.copy(
                    selectedDeviceIp = null,
                    selectedDeviceName = "Xiaomi TV",
                    status = "Не подключено"
                )
            }
        }
    }

    fun addCustomShortcut(title: String, deepLink: String, iconName: String) {
        val cleanTitle = title.trim()
        val cleanLink = deepLink.trim()
        if (cleanTitle.isEmpty() || cleanLink.isEmpty()) return
        viewModelScope.launch {
            val formattedLink = if (
                !cleanLink.startsWith("http://") &&
                !cleanLink.startsWith("https://") &&
                !cleanLink.contains("://")
            ) {
                "https://$cleanLink"
            } else {
                cleanLink
            }
            repository.addCustomShortcut(
                CustomShortcutData(
                    title = cleanTitle,
                    deepLink = formattedLink,
                    iconName = iconName
                )
            )
            Logger.log("Добавлен новый ярлык приложения: $cleanTitle -> $formattedLink")
        }
    }

    fun removeCustomShortcut(title: String) {
        viewModelScope.launch {
            repository.removeCustomShortcut(title)
            Logger.log("Удален ярлык приложения: $title")
        }
    }

    fun sendGyroKey(keyCode: RemoteKeyCode) {
        viewModelScope.launch {
            if (_uiState.value.isLgMode) {
                if (lgWebOsConnectionManager.isConnected.value) {
                    lgWebOsConnectionManager.sendKey(keyCode)
                }
            } else if (_uiState.value.isSamsungMode) {
                if (samsungConnectionManager.isConnected.value) {
                    samsungConnectionManager.sendKey(keyCode)
                }
            } else {
                if (connectionManager.isConnected.value) {
                    connectionManager.sendKey(keyCode)
                }
            }
        }
    }

    fun sendKey(keyCode: RemoteKeyCode) {
        if (keyCode == RemoteKeyCode.KEYCODE_VOLUME_MUTE) {
            _isMuted.value = !_isMuted.value
        } else if (keyCode == RemoteKeyCode.KEYCODE_VOLUME_UP || keyCode == RemoteKeyCode.KEYCODE_VOLUME_DOWN) {
            _isMuted.value = false
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val isLg = _uiState.value.isLgMode
            val isSamsung = _uiState.value.isSamsungMode
            val isProjector = _uiState.value.isProjectorMode
            val targetIp = _uiState.value.selectedDeviceIp
            val modeName = if (isProjector) "Projector" else if (isLg) "LG" else if (isSamsung) "Samsung" else "AndroidTV"
            Logger.log("HomeViewModel.sendKey: старт отправки ${keyCode.name} (mode=$modeName, ip=$targetIp)")

            if (isProjector) {
                Logger.log("Projector sendKey: ${keyCode.name} -> отправка через ADB")
                projectorConnectionManager.sendKey(keyCode)
                return@launch
            }

            if (isLg) {
                if (!lgWebOsConnectionManager.isConnected.value) {
                    val ip = targetIp ?: run {
                        Logger.log("HomeViewModel.sendKey: отмена, IP LG ТВ не выбран")
                        return@launch
                    }
                    if (now - lastReconnectAttemptTimeMs >= 5000L) {
                        lastReconnectAttemptTimeMs = now
                        Logger.log("Переподключение к LG webOS TV ($ip) перед отправкой ${keyCode.name}...")
                        lgWebOsConnectionManager.connect(ip)
                        delay(300)
                    }
                }
                Logger.log("LG webOS sendKey: ${keyCode.name} -> отправка через WebSocket")
                lgWebOsConnectionManager.sendKey(keyCode)
                return@launch
            }

            if (isSamsung) {
                if (!samsungConnectionManager.isConnected.value) {
                    val ip = targetIp ?: run {
                        Logger.log("HomeViewModel.sendKey: отмена, IP телевизора не выбран")
                        return@launch
                    }
                    if (now - lastReconnectAttemptTimeMs >= 5000L) {
                        lastReconnectAttemptTimeMs = now
                        Logger.log("Переподключение к Samsung TV ($ip) перед отправкой ${keyCode.name}...")
                        samsungConnectionManager.connect(ip)
                        delay(300)
                    }
                }
                Logger.log("Samsung Tizen sendKey: ${keyCode.name} -> отправка через WebSocket")
                samsungConnectionManager.sendKey(keyCode)
                return@launch
            }

            if (!connectionManager.isConnected.value) {
                val ip = targetIp ?: run {
                    Logger.log("HomeViewModel.sendKey: отмена, IP Android TV не выбран")
                    return@launch
                }
                if (now - lastReconnectAttemptTimeMs >= 5000L) {
                    if (isConnecting.compareAndSet(false, true)) {
                        lastReconnectAttemptTimeMs = now
                        try {
                            Logger.log("Переподключение к Android TV $ip перед отправкой ${keyCode.name}...")
                            connectionManager.connect(ip, 6466)
                        } catch (e: Exception) {
                            Logger.log("Ошибка подключения к $ip: ${e.message}")
                        } finally {
                            isConnecting.set(false)
                        }
                    }
                }
            }
            if (connectionManager.isConnected.value) {
                connectionManager.sendKey(keyCode)
                Logger.log("HomeViewModel.sendKey: клавиша ${keyCode.name} успешно передана в connectionManager")
            } else {
                Logger.log("HomeViewModel.sendKey: соединение с Android TV не активно, клавиша ${keyCode.name} не доставлена")
            }
        }
    }

    fun sendText(text: String) {
        if (text.isEmpty()) return
        viewModelScope.launch {
            if (_uiState.value.isProjectorMode) {
                projectorConnectionManager.sendText(text)
                return@launch
            }
            if (_uiState.value.isLgMode) {
                lgWebOsConnectionManager.sendText(text)
                return@launch
            }
            if (_uiState.value.isSamsungMode) {
                samsungConnectionManager.sendText(text)
                return@launch
            }
            if (!connectionManager.isConnected.value) {
                val ip = _uiState.value.selectedDeviceIp ?: return@launch
                if (!isConnecting.get()) {
                    runCatching { connectionManager.connect(ip, 6466) }
                }
            }
            connectionManager.sendText(text)
        }
    }

    fun dismissIme() {
        connectionManager.dismissIme()
    }

    fun sendTextAsKeys(text: String) {
        if (text.isEmpty()) return
        viewModelScope.launch {
            if (_uiState.value.isLgMode) {
                lgWebOsConnectionManager.sendText(text)
                return@launch
            }
            if (_uiState.value.isSamsungMode) {
                samsungConnectionManager.sendText(text)
                return@launch
            }
            for (ch in text) {
                connectionManager.sendCharKey(ch)
                delay(55)
            }
        }
    }

    fun toggleVoice() {
        viewModelScope.launch {
            if (connectionManager.isVoiceActive.value) {
                connectionManager.stopVoiceStream()
                return@launch
            }
            if (!connectionManager.isConnected.value) {
                val ip = _uiState.value.selectedDeviceIp
                if (ip != null && !isConnecting.get()) {
                    runCatching { connectionManager.connect(ip, 6466) }
                }
            }
            if (connectionManager.isConnected.value) {
                connectionManager.startVoiceStream()
            } else {
                Logger.log("Голос не запущен: нет соединения с ТВ")
            }
        }
    }

    fun connectBluetoothMouse() {
        airMouseController.initBluetoothHid()
    }

    /**
     * Автоматическое фоновое рукопожатие с ближайшим ТВ:
     * 1) Проверяет уже сопряженные устройства.
     * 2) Если сопряженного нет - запускает тихое сканирование BT, сортирует устройства по уровню сигнала (RSSI)
     *    и выполняет сопряжение (createBond) и HID-подключение от самого сильного сигнала к слабому.
     */
    fun autoConnectBluetoothMouse() {
        val targetName = _uiState.value.selectedDeviceName
        Logger.log("HomeViewModel.autoConnectBluetoothMouse: запуск тихого подключения к ТВ (targetName='$targetName')")
        airMouseController.autoConnectStrongestTv(targetName)
    }

    /**
     * Запуск сканирования окружающих BT-устройств с фиксацией уровня сигнала RSSI.
     */
    fun startBluetoothDiscovery() {
        Logger.log("HomeViewModel.startBluetoothDiscovery: ручной запуск сканирования устройств")
        airMouseController.startBluetoothDiscovery()
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun getBondedBluetoothDevices(): List<Pair<String, String>> {
        return airMouseController.getBondedDevices()
            .map { (it.name ?: "Bluetooth TV") to it.address }
            .also { Logger.log("BT список сопряженных устройств: ${it.size}") }
    }

    fun connectBluetoothMouseToAddress(address: String) {
        Logger.log("Выбрано BT-устройство для HID-мыши: $address")
        airMouseController.connectToAddress(address)
    }

    fun makeBluetoothDiscoverable(context: android.content.Context) {
        airMouseController.initBluetoothHid()
        airMouseController.makeDiscoverable(context)
    }

    fun dismissBtPairingPrompt() {
        airMouseController.dismissPairingPrompt()
    }

    // Таймер аэромыши (в секундах)
    // Начинаем с 0 секунд: доступ к тачпаду/аэромыши предоставляется только после просмотра рекламы (+5 минут)
    private val _airMouseSecondsRemaining = MutableStateFlow(0)
    val airMouseSecondsRemaining: StateFlow<Int> = _airMouseSecondsRemaining.asStateFlow()

    private val _showAirMouseAdDialog = MutableStateFlow(false)
    val showAirMouseAdDialog: StateFlow<Boolean> = _showAirMouseAdDialog.asStateFlow()

    private var airMouseTimerJob: kotlinx.coroutines.Job? = null

    fun startAirMouseTimer() {
        airMouseTimerJob?.cancel()
        airMouseTimerJob = viewModelScope.launch {
            while (isActive) {
                kotlinx.coroutines.delay(1000L)
                val isPrem = subscriptionTier.value.contains("Premium", ignoreCase = true)
                if (isPrem || com.remote.control.ads.AdManager.isDeveloperBypassEnabled.value) {
                    continue
                }
                if (_airMouseSecondsRemaining.value > 0) {
                    _airMouseSecondsRemaining.value -= 1
                    if (_airMouseSecondsRemaining.value <= 0) {
                        _showAirMouseAdDialog.value = true
                        break
                    }
                } else {
                    _showAirMouseAdDialog.value = true
                    break
                }
            }
        }
    }

    fun stopAirMouseTimer() {
        airMouseTimerJob?.cancel()
        airMouseTimerJob = null
    }

    fun addAirMouseMinutes(minutes: Int) {
        _airMouseSecondsRemaining.value += minutes * 60
        _showAirMouseAdDialog.value = false
        startAirMouseTimer()
    }

    fun setAirMouseSeconds(seconds: Int) {
        _airMouseSecondsRemaining.value = seconds
        if (seconds <= 0) {
            _showAirMouseAdDialog.value = true
        }
    }

    fun dismissAirMouseAdDialog() {
        _showAirMouseAdDialog.value = false
    }

    fun onAirMouseTabOpened() {
        Logger.log("HomeViewModel.onAirMouseTabOpened: пробуждение курсора для текущего ТВ режима")
        if (_uiState.value.isLgMode) {
            lgWebOsConnectionManager.wakeCursor()
        } else {
            if (airMouseController.isBtConnected.value) {
                airMouseController.wakeCursor()
            } else {
                autoConnectBluetoothMouse()
            }
        }
    }

    fun setGyroEnabled(enabled: Boolean) {
        airMouseController.setGyroEnabled(enabled)
        if (enabled) {
            if (_uiState.value.isLgMode) {
                lgWebOsConnectionManager.wakeCursor()
            } else if (airMouseController.isBtConnected.value) {
                airMouseController.wakeCursor()
            }
        }
    }

    fun onTouchpadMove(dx: Float, dy: Float) {
        if (_uiState.value.isLgMode) {
            val sensitivity = _uiState.value.mouseSensitivity
            val scaledDx = dx * sensitivity
            val scaledDy = dy * sensitivity
            val current = _uiState.value.cursorPosition
            val newX = (current.first + scaledDx * 0.35f).coerceIn(-120f, 120f)
            val newY = (current.second + scaledDy * 0.35f).coerceIn(-65f, 65f)
            _uiState.value = _uiState.value.copy(cursorPosition = Pair(newX, newY))
            lgWebOsConnectionManager.sendPointerMove(scaledDx, scaledDy)
        } else {
            airMouseController.sendMouseDelta(dx, dy)
        }
    }

    fun onMouseClick(left: Boolean) {
        Logger.log("AirMouse клик: left=$left, isLgMode=${_uiState.value.isLgMode}, btConnected=${airMouseController.isBtConnected.value}")
        if (_uiState.value.isLgMode) {
            if (left) {
                lgWebOsConnectionManager.sendPointerClick()
            } else {
                lgWebOsConnectionManager.sendPointerButton("BACK")
            }
        } else if (airMouseController.isBtConnected.value) {
            airMouseController.sendClick(left)
        } else {
            sendKey(if (left) RemoteKeyCode.KEYCODE_DPAD_CENTER else RemoteKeyCode.KEYCODE_BACK)
        }
    }

    fun onMouseScroll(wheel: Int) {
        if (_uiState.value.isLgMode) {
            lgWebOsConnectionManager.sendPointerScroll(-wheel * 15)
        } else if (airMouseController.isBtConnected.value) {
            airMouseController.sendMouseDelta(0f, 0f, wheel = wheel)
        } else {
            // Для Android TV / Проектора / Wi-Fi:
            // KEYCODE_PAGE_UP / KEYCODE_PAGE_DOWN нативно прокручивают страницы в браузерах и списках
            val pageKey = if (wheel > 0) RemoteKeyCode.KEYCODE_PAGE_UP else RemoteKeyCode.KEYCODE_PAGE_DOWN
            sendKey(pageKey)

            val targetIp = _uiState.value.selectedDeviceIp
            if (!targetIp.isNullOrBlank()) {
                viewModelScope.launch(Dispatchers.IO) {
                    try {
                        val keyPairFile = java.io.File(context.filesDir, "adbkey")
                        val pubFile = java.io.File(context.filesDir, "adbkey.pub")
                        if (keyPairFile.exists() && pubFile.exists()) {
                            val kp = dadb.AdbKeyPair.read(keyPairFile, pubFile)
                            dadb.Dadb.create(targetIp, 5555, kp).use { dadb ->
                                dadb.shell("input roll 0 ${if (wheel > 0) -4 else 4}")
                            }
                        }
                    } catch (_: Exception) {}
                }
            }
        }
    }

    /**
     * Обработка голосовых команд: запуск приложений, управление медиа, громкостью и питанием.
     * Возвращает true, если распознана управляющая команда.
     * Возвращает false, если это произвольный текст для ввода на ТВ.
     */
    fun handleVoiceCommand(rawText: String, context: Context): Boolean {
        val clean = rawText.trim().lowercase()
        Logger.log("HomeViewModel.handleVoiceCommand: '$clean'")

        // 1. Запуск популярных приложений
        when {
            clean.contains("ютуб") || clean.contains("youtube") || clean.contains("ютюб") -> {
                launchShortcut(AppShortcut("YouTube", "https://www.youtube.com", "youtube"), context)
                android.widget.Toast.makeText(context, "Команда: YouTube", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("нетфликс") || clean.contains("netflix") || clean.contains("нетфлікс") -> {
                launchShortcut(AppShortcut("Netflix", "https://www.netflix.com/title", "movie"), context)
                android.widget.Toast.makeText(context, "Команда: Netflix", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("мегого") || clean.contains("megogo") -> {
                launchShortcut(AppShortcut("Megogo", "https://megogo.net", "movie"), context)
                android.widget.Toast.makeText(context, "Команда: Megogo", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("свит") || clean.contains("світ") || clean.contains("sweet") -> {
                launchShortcut(AppShortcut("Sweet.tv", "https://sweet.tv", "movie"), context)
                android.widget.Toast.makeText(context, "Команда: Sweet.tv", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("киевстар") || clean.contains("київстар") || clean.contains("kyivstar") -> {
                launchShortcut(AppShortcut("Київстар ТБ", "https://tv.kyivstar.ua", "tv"), context)
                android.widget.Toast.makeText(context, "Команда: Київстар ТБ", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("резка") || clean.contains("rezka") -> {
                launchShortcut(AppShortcut("HDRezka", "https://rezka.ag", "movie"), context)
                android.widget.Toast.makeText(context, "Команда: HDRezka", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("фильмикс") || clean.contains("фільмікс") || clean.contains("filmix") -> {
                launchShortcut(AppShortcut("Filmix", "https://filmix.biz", "movie"), context)
                android.widget.Toast.makeText(context, "Команда: Filmix", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("эпл") || clean.contains("apple tv") || clean.contains("apple") -> {
                launchShortcut(AppShortcut("Apple TV", "https://tv.apple.com", "movie"), context)
                android.widget.Toast.makeText(context, "Команда: Apple TV", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("браузер") || clean.contains("хром") || clean.contains("chrome") || clean.contains("browser") || clean.contains("інтернет") || clean.contains("интернет") -> {
                launchShortcut(AppShortcut("Браузер", "https://www.google.com", "web"), context)
                android.widget.Toast.makeText(context, "Команда: Браузер", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("кинопоиск") || clean.contains("кінопошук") || clean.contains("kinopoisk") -> {
                launchShortcut(AppShortcut("Кинопоиск", "https://hd.kinopoisk.ru", "movie"), context)
                android.widget.Toast.makeText(context, "Команда: Кинопоиск", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("иви") || clean.contains("іві") || clean.contains("ivi") -> {
                launchShortcut(AppShortcut("Иви", "https://www.ivi.ru", "movie"), context)
                android.widget.Toast.makeText(context, "Команда: Иви", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("окко") || clean.contains("okko") -> {
                launchShortcut(AppShortcut("Okko", "https://okko.tv", "movie"), context)
                android.widget.Toast.makeText(context, "Команда: Okko", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("прайм") || clean.contains("prime") || clean.contains("амазон") -> {
                launchShortcut(AppShortcut("Prime Video", "https://app.primevideo.com", "video"), context)
                android.widget.Toast.makeText(context, "Команда: Prime Video", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("настройки") || clean.contains("налаштування") || clean.contains("settings") -> {
                sendKey(RemoteKeyCode.KEYCODE_SETTINGS)
                android.widget.Toast.makeText(context, "Команда: Настройки", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("приложения") || clean.contains("додатки") || clean.contains("apps") -> {
                sendKey(RemoteKeyCode.KEYCODE_ALL_APPS)
                android.widget.Toast.makeText(context, "Команда: Приложения", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
        }

        // 2. Медиа и воспроизведение
        when {
            clean.contains("пауза") || clean.contains("стоп") || clean.contains("pause") ||
            clean.contains("плей") || clean.contains("play") || clean.contains("играть") ||
            clean.contains("грати") || clean.contains("пуск") || clean.contains("продолжить") -> {
                sendKey(RemoteKeyCode.KEYCODE_MEDIA_PLAY_PAUSE)
                android.widget.Toast.makeText(context, "Команда: Пауза / Воспроизведение", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("следующ") || clean.contains("наступн") || clean.contains("next") || clean.contains("вперед") -> {
                sendKey(RemoteKeyCode.KEYCODE_MEDIA_NEXT)
                android.widget.Toast.makeText(context, "Команда: Следующий", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("предыдущ") || clean.contains("попередн") || clean.contains("previous") -> {
                sendKey(RemoteKeyCode.KEYCODE_MEDIA_PREVIOUS)
                android.widget.Toast.makeText(context, "Команда: Предыдущий", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
        }

        // 3. Громкость
        when {
            clean.contains("громче") || clean.contains("гучніше") || clean.contains("добавь звук") ||
            clean.contains("додай звук") || clean.contains("добавить звук") || clean.contains("volume up") || clean.contains("louder") -> {
                sendKey(RemoteKeyCode.KEYCODE_VOLUME_UP)
                android.widget.Toast.makeText(context, "Команда: Громче", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("тише") || clean.contains("тихіше") || clean.contains("убавь звук") ||
            clean.contains("зменш звук") || clean.contains("сделай тише") || clean.contains("volume down") || clean.contains("quieter") -> {
                sendKey(RemoteKeyCode.KEYCODE_VOLUME_DOWN)
                android.widget.Toast.makeText(context, "Команда: Тише", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("без звука") || clean.contains("выключи звук") || clean.contains("вимкни звук") ||
            clean.contains("заглуши") || clean.contains("мут") || clean.contains("mute") -> {
                toggleMute()
                android.widget.Toast.makeText(context, "Команда: Без звука", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
        }

        // 4. Навигация и питание
        when {
            clean == "домой" || clean == "додому" || clean == "главный экран" || clean == "головний екран" || clean == "home" -> {
                sendKey(RemoteKeyCode.KEYCODE_HOME)
                android.widget.Toast.makeText(context, "Команда: Домой", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean == "назад" || clean == "back" || clean == "повернись" -> {
                sendKey(RemoteKeyCode.KEYCODE_BACK)
                android.widget.Toast.makeText(context, "Команда: Назад", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
            clean.contains("выключи") || clean.contains("вимкни") || clean.contains("power off") || clean.contains("выключить") -> {
                sendKey(RemoteKeyCode.KEYCODE_POWER)
                android.widget.Toast.makeText(context, "Команда: Питание", android.widget.Toast.LENGTH_SHORT).show()
                return true
            }
        }

        return false
    }

    fun loadAvailableTvApps(context: android.content.Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingApps = true)
            try {
                val isSamsung = _uiState.value.isSamsungMode
                val deviceIp = _uiState.value.selectedDeviceIp
                if (isSamsung) {
                    samsungConnectionManager.requestInstalledApps()
                    delay(300)
                }
                val allApps = com.remote.control.data.apps.TvAppCatalog.getAvailableTvApps(
                    context = context,
                    deviceIp = deviceIp,
                    isSamsung = isSamsung,
                    samsungManager = samsungConnectionManager
                )
                // Исключаем те, что уже есть на главном экране в быстром запуске
                val currentShortcuts = _uiState.value.apps
                val filtered = allApps.filter { candidate ->
                    currentShortcuts.none { existing ->
                        existing.title.equals(candidate.title, ignoreCase = true) ||
                            (candidate.deepLink.isNotBlank() && existing.deepLink.equals(candidate.deepLink, ignoreCase = true))
                    }
                }
                _uiState.value = _uiState.value.copy(availableTvApps = filtered, isLoadingApps = false)
                Logger.log("HomeViewModel.loadAvailableTvApps: доступно для добавления ${filtered.size} приложений")
            } catch (e: Exception) {
                Logger.log("HomeViewModel.loadAvailableTvApps ошибка: ${e.message}")
                _uiState.value = _uiState.value.copy(isLoadingApps = false)
            }
        }
    }

    fun launchShortcut(shortcut: AppShortcut, context: android.content.Context? = null) {
        viewModelScope.launch {
            if (_uiState.value.isLgMode) {
                lgWebOsConnectionManager.launchApp(shortcut.title)
                return@launch
            }
            if (_uiState.value.isSamsungMode) {
                samsungConnectionManager.launchApp(shortcut.title)
                return@launch
            }
            if (shortcut.fallbackKey != null) {
                sendKey(shortcut.fallbackKey)
                return@launch
            }

            // Попытка прямого запуска через ADB по пакету, если deepLink или пакет известен
            val targetIp = _uiState.value.selectedDeviceIp
            if (!targetIp.isNullOrBlank() && context != null) {
                val adbSuccess = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    try {
                        val keyPairFile = java.io.File(context.filesDir, "adbkey")
                        val pubFile = java.io.File(context.filesDir, "adbkey.pub")
                        if (keyPairFile.exists() && pubFile.exists()) {
                            val kp = dadb.AdbKeyPair.read(keyPairFile, pubFile)
                            dadb.Dadb.create(targetIp, 5555, kp).use { dadb ->
                                val pkgCandidate = if (!shortcut.deepLink.startsWith("http") && !shortcut.deepLink.contains("/")) {
                                    shortcut.deepLink
                                } else {
                                    com.remote.control.data.apps.TvAppCatalog.POPULAR_APPS.find {
                                        it.title.equals(shortcut.title, ignoreCase = true)
                                    }?.packageNameOrAppId
                                }
                                if (!pkgCandidate.isNullOrBlank()) {
                                    Logger.log("HomeViewModel.launchShortcut: ADB запуск monkey -p $pkgCandidate")
                                    dadb.shell("monkey -p $pkgCandidate -c android.intent.category.LAUNCHER 1")
                                    true
                                } else {
                                    false
                                }
                            }
                        } else false
                    } catch (e: Exception) {
                        Logger.log("HomeViewModel.launchShortcut: ADB запуск не удался (${e.message})")
                        false
                    }
                }
                if (adbSuccess) return@launch
            }

            if (shortcut.deepLink.isNotBlank()) {
                Logger.log("Запуск ярлыка приложения: ${shortcut.title} (${shortcut.deepLink})")
                val msg = RemoteMessage.newBuilder()
                    .setRemoteAppLinkLaunchRequest(
                        RemoteAppLinkLaunchRequest.newBuilder()
                            .setAppLink(shortcut.deepLink)
                            .build()
                    )
                    .build()
                connectionManager.sendMessage(msg)
            }
        }
    }

    /**
     * Быстрое восстановление соединения при разблокировке смартфона или возвращении в приложение.
     */
    fun ensureConnected() {
        val ip = _uiState.value.selectedDeviceIp ?: return
        val isLg = _uiState.value.isLgMode
        val isSam = _uiState.value.isSamsungMode

        viewModelScope.launch {
            if (isLg && !lgWebOsConnectionManager.isConnected.value) {
                Logger.log("HomeViewModel.ensureConnected: Быстрое переподключение к LG webOS ($ip)...")
                lgWebOsConnectionManager.connect(ip)
            } else if (isSam && !samsungConnectionManager.isConnected.value) {
                Logger.log("HomeViewModel.ensureConnected: Быстрое переподключение к Samsung Tizen ($ip)...")
                samsungConnectionManager.connect(ip)
            } else if (!isLg && !isSam && !connectionManager.isConnected.value) {
                Logger.log("HomeViewModel.ensureConnected: Быстрое переподключение к Android TV ($ip)...")
                if (isConnecting.compareAndSet(false, true)) {
                    try {
                        connectionManager.connect(ip, 6466)
                    } catch (e: Exception) {
                        Logger.log("HomeViewModel.ensureConnected ошибка: ${e.message}")
                    } finally {
                        isConnecting.set(false)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        TvRemoteForegroundService.stop(context.applicationContext)
    }
}
