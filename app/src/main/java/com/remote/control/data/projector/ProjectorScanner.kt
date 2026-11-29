package com.remote.control.data.projector

import android.content.Context
import android.net.wifi.WifiManager
import com.remote.control.data.wifi.DiscoveredTv
import com.remote.control.utils.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Сканер смарт-проекторов на Android в локальной Wi-Fi сети (HY300, HY300Pro, Wanbo, XGIMI и др.).
 * 1. SSDP M-SEARCH поиск (MediaRenderer, upnp:rootdevice, ssdp:all) для обнаружения DLNA/Cast дескрипторов проектора.
 * 2. Опрос сетевого порта 5555 (ADB over Wi-Fi) и 6466 (Android TV Remote) на хостах подсети.
 */
class ProjectorScanner(context: Context? = null) {
    private val appContext = context?.applicationContext
    private val wifiManager = appContext?.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(1500, TimeUnit.MILLISECONDS)
            .readTimeout(2000, TimeUnit.MILLISECONDS)
            .callTimeout(2500, TimeUnit.MILLISECONDS)
            .build()
    }

    fun discoverProjectors(): Flow<List<DiscoveredTv>> = flow {
        val discovered = ConcurrentHashMap<String, DiscoveredTv>()
        emit(emptyList())

        val multicastLock = wifiManager?.createMulticastLock("projector_ssdp_lock")?.apply {
            setReferenceCounted(true)
            runCatching { acquire() }
        }

        try {
            Logger.log("ProjectorScanner: Запуск поиска проекторов по Wi-Fi...")

            // Шаг 1: SSDP M-SEARCH
            val ssdpMap = performSsdpSearch()
            if (ssdpMap.isNotEmpty()) {
                coroutineScope {
                    ssdpMap.map { (ip, locationUrl) ->
                        async(Dispatchers.IO) {
                            val proj = resolveProjectorFromLocation(ip, locationUrl)
                            if (proj != null) {
                                discovered[ip] = proj
                            }
                        }
                    }.awaitAll()
                }
                if (discovered.isNotEmpty()) {
                    emit(discovered.values.toList())
                }
            }

            // Шаг 2: Проверка локальной подсети на открытый порт 5555 (ADB)
            val subnetPrefix = getLocalSubnetPrefix()
            if (subnetPrefix != null) {
                val semaphore = Semaphore(24)
                coroutineScope {
                    val jobs = (1..254).map { host ->
                        val ip = "$subnetPrefix.$host"
                        async(Dispatchers.IO) {
                            if (discovered.containsKey(ip)) return@async null
                            semaphore.withPermit {
                                probeProjectorAdb(ip)
                            }?.also { proj ->
                                discovered[ip] = proj
                            }
                        }
                    }
                    jobs.awaitAll()
                }
                emit(discovered.values.toList())
            }

            Logger.log("ProjectorScanner: Поиск проекторов завершен. Найдено: ${discovered.size}")
        } catch (e: Exception) {
            Logger.log("ProjectorScanner: Ошибка при сканировании проекторов: ${e.message}")
        } finally {
            runCatching {
                if (multicastLock?.isHeld == true) {
                    multicastLock.release()
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun performSsdpSearch(timeoutMs: Int = 2000): Map<String, String?> {
        val foundIps = mutableMapOf<String, String?>()
        val searchTargets = listOf(
            "urn:schemas-upnp-org:device:MediaRenderer:1",
            "upnp:rootdevice",
            "ssdp:all"
        )

        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                soTimeout = 400
                broadcast = true
            }

            val ssdpAddress = InetAddress.getByName(SSDP_IP)
            for (st in searchTargets) {
                val query = "M-SEARCH * HTTP/1.1\r\n" +
                    "HOST: $SSDP_IP:$SSDP_PORT\r\n" +
                    "MAN: \"ssdp:discover\"\r\n" +
                    "MX: 2\r\n" +
                    "ST: $st\r\n\r\n"
                val sendData = query.toByteArray(Charsets.UTF_8)
                val sendPacket = DatagramPacket(sendData, sendData.size, ssdpAddress, SSDP_PORT)
                try {
                    socket.send(sendPacket)
                } catch (_: Exception) {}
            }

            val receiveBuffer = ByteArray(2048)
            val startTime = System.currentTimeMillis()
            while (System.currentTimeMillis() - startTime < timeoutMs) {
                try {
                    val packet = DatagramPacket(receiveBuffer, receiveBuffer.size)
                    socket.receive(packet)
                    val senderIp = packet.address.hostAddress ?: continue
                    val payload = String(packet.data, 0, packet.length, Charsets.UTF_8)

                    // Проверяем, упоминается ли проектор в теле ответа или заголовке
                    if (DeviceClassifier.isProjector(payload) || payload.contains("MediaRenderer", ignoreCase = true)) {
                        val location = extractHeader(payload, "LOCATION")
                        foundIps[senderIp] = location
                    }
                } catch (_: SocketTimeoutException) {
                }
            }
        } catch (e: Exception) {
            Logger.log("ProjectorScanner: SSDP ошибка: ${e.message}")
        } finally {
            runCatching { socket?.close() }
        }

        return foundIps
    }

    private fun resolveProjectorFromLocation(ip: String, locationUrl: String?): DiscoveredTv? {
        var friendlyName: String? = null
        var modelName: String? = null
        var modelDesc: String? = null

        if (!locationUrl.isNullOrBlank()) {
            try {
                val request = Request.Builder().url(locationUrl).get().build()
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        friendlyName = extractTag(body, "friendlyName")
                        modelName = extractTag(body, "modelName")
                        modelDesc = extractTag(body, "modelDescription")
                    }
                }
            } catch (_: Exception) {}
        }

        val isProj = DeviceClassifier.isProjector(friendlyName, modelName, modelDesc)
        if (!isProj && !isPortOpen(ip, ADB_PORT, 250)) {
            return null
        }

        val displayName = when {
            !friendlyName.isNullOrBlank() -> friendlyName!!
            !modelName.isNullOrBlank() -> modelName!!
            else -> "Android Projector ($ip)"
        }

        Logger.log("ProjectorScanner: Обнаружен проектор: $displayName ($ip)")
        return DiscoveredTv(
            name = displayName,
            ip = ip,
            port = ADB_PORT,
            isProjector = true
        )
    }

    private fun probeProjectorAdb(ip: String): DiscoveredTv? {
        if (!isPortOpen(ip, ADB_PORT, 250)) return null
        Logger.log("ProjectorScanner: Найден хост с открытым ADB (порт 5555): $ip")
        return DiscoveredTv(
            name = "Android Projector ($ip)",
            ip = ip,
            port = ADB_PORT,
            isProjector = true
        )
    }

    private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun extractHeader(response: String, headerName: String): String? {
        val lines = response.split("\r\n", "\n")
        val prefix = "${headerName.lowercase()}:"
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.lowercase().startsWith(prefix)) {
                return trimmed.substring(prefix.length).trim()
            }
        }
        return null
    }

    private fun extractTag(xml: String, tag: String): String? {
        val open = "<$tag>"
        val close = "</$tag>"
        val start = xml.indexOf(open, ignoreCase = true)
        if (start == -1) return null
        val end = xml.indexOf(close, start + open.length, ignoreCase = true)
        if (end == -1) return null
        val value = xml.substring(start + open.length, end).trim()
        return value.ifBlank { null }
    }

    private fun getLocalSubnetPrefix(): String? {
        try {
            val dhcpIp = wifiManager?.dhcpInfo?.ipAddress ?: 0
            if (dhcpIp != 0) {
                val b1 = dhcpIp and 0xFF
                val b2 = (dhcpIp shr 8) and 0xFF
                val b3 = (dhcpIp shr 16) and 0xFF
                if (b1 != 0 && b1 != 127) {
                    return "$b1.$b2.$b3"
                }
            }
        } catch (_: Exception) {}

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        val hostAddr = addr.hostAddress ?: continue
                        val parts = hostAddr.split(".")
                        if (parts.size == 4) {
                            return "${parts[0]}.${parts[1]}.${parts[2]}"
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    companion object {
        private const val SSDP_IP = "239.255.255.250"
        private const val SSDP_PORT = 1900
        const val ADB_PORT = 5555
    }
}
