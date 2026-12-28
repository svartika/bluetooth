package com.vartika.sample.bluetooth.domain.repository

import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import kotlinx.coroutines.flow.Flow

interface BluetoothRepository {

    /** Emits the current status, then every change to it. */
    fun observeStatus(): Flow<BluetoothStatus>

    /**
     * Scans while collected and emits each sighting, so one device can be emitted many times.
     * Fails with [DiscoveryException].
     */
    fun discoverDevices(): Flow<DiscoveredDevice>
}
