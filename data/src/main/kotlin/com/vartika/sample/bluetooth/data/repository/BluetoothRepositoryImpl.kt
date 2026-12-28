package com.vartika.sample.bluetooth.data.repository

import com.vartika.sample.bluetooth.data.source.BluetoothScanDataSource
import com.vartika.sample.bluetooth.data.source.BluetoothStatusDataSource
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import com.vartika.sample.bluetooth.domain.repository.BluetoothRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.merge
import javax.inject.Inject

class BluetoothRepositoryImpl @Inject constructor(
    private val statusDataSource: BluetoothStatusDataSource,
    private val scanDataSources: Set<@JvmSuppressWildcards BluetoothScanDataSource>,
) : BluetoothRepository {

    override fun observeStatus(): Flow<BluetoothStatus> = statusDataSource.observe()

    override fun discoverDevices(): Flow<DiscoveredDevice> =
        scanDataSources.map { it.scan() }
            .merge()
            .catch { cause -> throw cause.toDiscoveryException() }

    private fun Throwable.toDiscoveryException(): DiscoveryException = when (this) {
        is DiscoveryException -> this
        is SecurityException ->
            DiscoveryException(DiscoveryError.PermissionDenied, "Missing Bluetooth permission", this)
        else -> DiscoveryException(DiscoveryError.ScanFailed, "Scan failed unexpectedly", this)
    }
}
