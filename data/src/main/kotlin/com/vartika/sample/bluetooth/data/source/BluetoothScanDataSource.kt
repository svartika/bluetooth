package com.vartika.sample.bluetooth.data.source

import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import kotlinx.coroutines.flow.Flow

/** One way of finding devices. Scanning starts on collection and stops on cancellation. */
interface BluetoothScanDataSource {
    fun scan(): Flow<DiscoveredDevice>
}
