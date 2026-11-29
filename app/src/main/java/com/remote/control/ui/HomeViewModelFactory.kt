package com.remote.control.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.remote.control.data.ConnectionManager
import com.remote.control.data.bluetooth.AirMouseController
import com.remote.control.data.device.DeviceRepository
import com.remote.control.data.lg.LgScanner
import com.remote.control.data.lg.LgWebOsConnectionManager
import com.remote.control.data.projector.ProjectorConnectionManager
import com.remote.control.data.projector.ProjectorScanner
import com.remote.control.data.samsung.SamsungConnectionManager
import com.remote.control.data.samsung.SamsungScanner
import com.remote.control.data.wifi.NsdScanner
import com.remote.control.data.wifi.PairingRepository

class HomeViewModelFactory(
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
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(
                context,
                repository,
                connectionManager,
                pairingRepository,
                nsdScanner,
                airMouseController,
                samsungConnectionManager,
                samsungScanner,
                lgWebOsConnectionManager,
                lgScanner,
                projectorConnectionManager,
                projectorScanner
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
