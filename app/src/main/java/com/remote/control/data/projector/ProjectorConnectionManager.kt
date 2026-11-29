package com.remote.control.data.projector

import android.content.Context
import com.remote.control.utils.Logger
import dadb.AdbKeyPair
import dadb.Dadb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import remote.RemoteKeyCode
import java.io.File

/**
 * Менеджер управления проекторами по Wi-Fi через ADB (Android Debug Bridge) протокол (порт 5555).
 * Позволяет управлять любыми Android-проекторами (HY300, HY300Pro, Wanbo, Magcubic и др.)
 * напрямую по локальной сети без необходимости сертификации Google TV.
 */
class ProjectorConnectionManager(private val context: Context) {

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _status = MutableStateFlow("Не подключено")
    val status: StateFlow<String> = _status.asStateFlow()

    private var targetIp: String? = null
    private var adbClient: Dadb? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private fun loadOrCreateKeyPair(): AdbKeyPair {
        val privateKeyFile = File(context.filesDir, "adbkey")
        val publicKeyFile = File(context.filesDir, "adbkey.pub")
        if (!privateKeyFile.exists() || !publicKeyFile.exists()) {
            AdbKeyPair.generate(privateKeyFile, publicKeyFile)
        }
        return AdbKeyPair.read(privateKeyFile, publicKeyFile)
    }

    fun connect(ip: String, port: Int = 5555, onConnected: () -> Unit = {}) {
        targetIp = ip
        scope.launch {
            try {
                _status.value = "Подключение к проектору $ip:$port..."
                val keyPair = loadOrCreateKeyPair()
                adbClient?.close()
                val client = Dadb.create(ip, port, keyPair)
                adbClient = client
                _isConnected.value = true
                _status.value = "Подключено к проектору"
                Logger.log("ProjectorConnectionManager: Успешно подключено к проектору $ip:$port по ADB")
                withContext(Dispatchers.Main) { onConnected() }
            } catch (e: Exception) {
                Logger.log("ProjectorConnectionManager: Ошибка подключения к проектору $ip:$port (${e.message})")
                _isConnected.value = false
                _status.value = "Ошибка подключения: ${e.message}"
            }
        }
    }

    fun disconnect() {
        scope.launch {
            try {
                adbClient?.close()
            } catch (_: Exception) {}
            adbClient = null
            _isConnected.value = false
            _status.value = "Отключено"
        }
    }

    fun sendKey(keyCode: RemoteKeyCode) {
        val adbCode = mapKeyCodeToAdb(keyCode) ?: return
        scope.launch {
            try {
                val client = adbClient ?: targetIp?.let { ip ->
                    val keyPair = loadOrCreateKeyPair()
                    val c = Dadb.create(ip, 5555, keyPair)
                    adbClient = c
                    _isConnected.value = true
                    c
                }
                client?.shell("input keyevent $adbCode")
                Logger.log("ProjectorConnectionManager: Отправлена команда ADB keyevent $adbCode (${keyCode.name})")
            } catch (e: Exception) {
                Logger.log("ProjectorConnectionManager: Ошибка отправки ADB клавиши ${keyCode.name}: ${e.message}")
            }
        }
    }

    fun sendText(text: String) {
        scope.launch {
            try {
                val client = adbClient ?: targetIp?.let { ip ->
                    val keyPair = loadOrCreateKeyPair()
                    val c = Dadb.create(ip, 5555, keyPair)
                    adbClient = c
                    _isConnected.value = true
                    c
                }
                val escaped = text.replace(" ", "%s").replace("'", "\\'")
                client?.shell("input text '$escaped'")
                Logger.log("ProjectorConnectionManager: Отправлен текст через ADB: $text")
            } catch (e: Exception) {
                Logger.log("ProjectorConnectionManager: Ошибка отправки текста ADB: ${e.message}")
            }
        }
    }

    private fun mapKeyCodeToAdb(keyCode: RemoteKeyCode): Int? {
        return when (keyCode) {
            RemoteKeyCode.KEYCODE_DPAD_UP -> 19
            RemoteKeyCode.KEYCODE_DPAD_DOWN -> 20
            RemoteKeyCode.KEYCODE_DPAD_LEFT -> 21
            RemoteKeyCode.KEYCODE_DPAD_RIGHT -> 22
            RemoteKeyCode.KEYCODE_DPAD_CENTER, RemoteKeyCode.KEYCODE_ENTER -> 23
            RemoteKeyCode.KEYCODE_BACK -> 4
            RemoteKeyCode.KEYCODE_HOME -> 3
            RemoteKeyCode.KEYCODE_VOLUME_UP -> 24
            RemoteKeyCode.KEYCODE_VOLUME_DOWN -> 25
            RemoteKeyCode.KEYCODE_VOLUME_MUTE -> 164
            RemoteKeyCode.KEYCODE_POWER -> 26
            RemoteKeyCode.KEYCODE_MEDIA_PLAY_PAUSE -> 85
            RemoteKeyCode.KEYCODE_SETTINGS -> 176
            RemoteKeyCode.KEYCODE_ALL_APPS -> 284
            else -> null
        }
    }
}
