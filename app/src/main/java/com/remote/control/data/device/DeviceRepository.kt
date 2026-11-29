package com.remote.control.data.device

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.remote.control.utils.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "devices")

private val jsonConfig = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
    isLenient = true
}

@Serializable
data class Device(
    val ip: String,
    val name: String,
    val isSamsung: Boolean = false,
    val isLg: Boolean = false,
    val isProjector: Boolean = false
)

@Serializable
data class CustomShortcutData(
    val title: String,
    val deepLink: String,
    val iconName: String = "tv"
)

class DeviceRepository(private val context: Context) {
    private val DEVICES_KEY = stringPreferencesKey("paired_devices")
    private val SELECTED_IP_KEY = stringPreferencesKey("selected_device_ip")
    private val SHORTCUTS_KEY = stringPreferencesKey("custom_shortcuts")
    private val DARK_THEME_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("is_dark_theme")
    private val SUBSCRIPTION_TIER_KEY = stringPreferencesKey("subscription_tier")
    private val APP_LANGUAGE_KEY = stringPreferencesKey("app_language")

    private val preferencesFlow: Flow<androidx.datastore.preferences.core.Preferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Logger.log("DeviceRepository: Ошибка чтения DataStore: ${exception.message}")
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val appLanguage: Flow<String> = preferencesFlow.map { preferences ->
        preferences[APP_LANGUAGE_KEY] ?: "system"
    }

    suspend fun setAppLanguage(language: String) {
        try {
            context.dataStore.edit { preferences ->
                preferences[APP_LANGUAGE_KEY] = language
            }
        } catch (e: Exception) {
            Logger.log("DeviceRepository: Ошибка записи appLanguage: ${e.message}")
        }
    }

    val isDarkTheme: Flow<Boolean> = preferencesFlow.map { preferences ->
        preferences[DARK_THEME_KEY] ?: false // По умолчанию светлая тема (false)
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        try {
            context.dataStore.edit { preferences ->
                preferences[DARK_THEME_KEY] = enabled
            }
        } catch (e: Exception) {
            Logger.log("DeviceRepository: Ошибка записи isDarkTheme: ${e.message}")
        }
    }

    val subscriptionTier: Flow<String> = preferencesFlow.map { preferences ->
        preferences[SUBSCRIPTION_TIER_KEY] ?: "Free"
    }

    suspend fun setSubscriptionTier(tier: String) {
        try {
            context.dataStore.edit { preferences ->
                preferences[SUBSCRIPTION_TIER_KEY] = tier
            }
        } catch (e: Exception) {
            Logger.log("DeviceRepository: Ошибка записи subscriptionTier: ${e.message}")
        }
    }

    val pairedDevices: Flow<List<Device>> = preferencesFlow.map { preferences ->
        val json = preferences[DEVICES_KEY] ?: "[]"
        try {
            jsonConfig.decodeFromString<List<Device>>(json)
        } catch (e: Exception) {
            emptyList()
        }
    }

    val selectedDeviceIp: Flow<String?> = preferencesFlow.map { preferences ->
        preferences[SELECTED_IP_KEY]
    }

    val customShortcuts: Flow<List<CustomShortcutData>> = preferencesFlow.map { preferences ->
        val json = preferences[SHORTCUTS_KEY] ?: "[]"
        try {
            jsonConfig.decodeFromString<List<CustomShortcutData>>(json)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun addDevice(device: Device) {
        context.dataStore.edit { preferences ->
            val json = preferences[DEVICES_KEY] ?: "[]"
            val currentList = try {
                jsonConfig.decodeFromString<List<Device>>(json).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            val existingIdx = currentList.indexOfFirst { it.ip == device.ip }
            if (existingIdx >= 0) {
                currentList[existingIdx] = device
            } else {
                currentList.add(device)
            }
            preferences[DEVICES_KEY] = jsonConfig.encodeToString(currentList)
            preferences[SELECTED_IP_KEY] = device.ip
        }
    }

    suspend fun renameDevice(ip: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        context.dataStore.edit { preferences ->
            val json = preferences[DEVICES_KEY] ?: "[]"
            val currentList = try {
                jsonConfig.decodeFromString<List<Device>>(json).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            val idx = currentList.indexOfFirst { it.ip == ip }
            if (idx >= 0) {
                currentList[idx] = currentList[idx].copy(name = cleanName)
                preferences[DEVICES_KEY] = jsonConfig.encodeToString(currentList)
            }
        }
    }

    suspend fun toggleDeviceType(ip: String) {
        context.dataStore.edit { preferences ->
            val json = preferences[DEVICES_KEY] ?: "[]"
            val currentList = try {
                jsonConfig.decodeFromString<List<Device>>(json).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            val idx = currentList.indexOfFirst { it.ip == ip }
            if (idx >= 0) {
                val currentDevice = currentList[idx]
                val nextDevice = when {
                    !currentDevice.isSamsung && !currentDevice.isLg && !currentDevice.isProjector -> currentDevice.copy(isSamsung = true, isLg = false, isProjector = false)
                    currentDevice.isSamsung -> currentDevice.copy(isSamsung = false, isLg = true, isProjector = false)
                    currentDevice.isLg -> currentDevice.copy(isSamsung = false, isLg = false, isProjector = true)
                    else -> currentDevice.copy(isSamsung = false, isLg = false, isProjector = false)
                }
                currentList[idx] = nextDevice
                preferences[DEVICES_KEY] = jsonConfig.encodeToString(currentList)
            }
        }
    }

    suspend fun removeDevice(ip: String) {
        try {
            context.dataStore.edit { preferences ->
                val json = preferences[DEVICES_KEY] ?: "[]"
                val currentList = try {
                    jsonConfig.decodeFromString<List<Device>>(json).toMutableList()
                } catch (e: Exception) {
                    mutableListOf()
                }
                currentList.removeAll { it.ip == ip }
                preferences[DEVICES_KEY] = jsonConfig.encodeToString(currentList)
                if (preferences[SELECTED_IP_KEY] == ip) {
                    val nextIp = currentList.firstOrNull()?.ip
                    if (nextIp != null) {
                        preferences[SELECTED_IP_KEY] = nextIp
                    } else {
                        preferences.remove(SELECTED_IP_KEY)
                    }
                }
            }
        } catch (e: Exception) {
            Logger.log("DeviceRepository: Ошибка при removeDevice: ${e.message}")
        }
    }

    suspend fun setSelectedDevice(ip: String) {
        try {
            context.dataStore.edit { preferences ->
                preferences[SELECTED_IP_KEY] = ip
            }
        } catch (e: Exception) {
            Logger.log("DeviceRepository: Ошибка при setSelectedDevice: ${e.message}")
        }
    }

    suspend fun addCustomShortcut(shortcut: CustomShortcutData) {
        try {
            context.dataStore.edit { preferences ->
                val json = preferences[SHORTCUTS_KEY] ?: "[]"
                val currentList = try {
                    jsonConfig.decodeFromString<List<CustomShortcutData>>(json).toMutableList()
                } catch (e: Exception) {
                    mutableListOf()
                }
                currentList.removeAll { it.title.equals(shortcut.title, ignoreCase = true) }
                currentList.add(shortcut)
                preferences[SHORTCUTS_KEY] = jsonConfig.encodeToString(currentList)
            }
        } catch (e: Exception) {
            Logger.log("DeviceRepository: Ошибка при addCustomShortcut: ${e.message}")
        }
    }

    suspend fun removeCustomShortcut(title: String) {
        try {
            context.dataStore.edit { preferences ->
                val json = preferences[SHORTCUTS_KEY] ?: "[]"
                val currentList = try {
                    jsonConfig.decodeFromString<List<CustomShortcutData>>(json).toMutableList()
                } catch (e: Exception) {
                    mutableListOf()
                }
                currentList.removeAll { it.title == title }
                preferences[SHORTCUTS_KEY] = jsonConfig.encodeToString(currentList)
            }
        } catch (e: Exception) {
            Logger.log("DeviceRepository: Ошибка при removeCustomShortcut: ${e.message}")
        }
    }
}
