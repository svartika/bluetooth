package com.vartika.sample.bluetooth.data.repository

import android.util.Log
import com.vartika.sample.bluetooth.data.source.BluetoothScanDataSource
import com.vartika.sample.bluetooth.data.source.BluetoothStatusDataSource
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import com.vartika.sample.bluetooth.domain.repository.BluetoothRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import java.util.Collections
import javax.inject.Inject

class BluetoothRepositoryImpl @Inject constructor(
    private val statusDataSource: BluetoothStatusDataSource,
    private val scanDataSources: Set<@JvmSuppressWildcards BluetoothScanDataSource>,
) : BluetoothRepository {

    override fun observeStatus(): Flow<BluetoothStatus> = statusDataSource.observe()

    // One kind of scan can fail while the other still finds devices, so only a failure of every
    // source ends the discovery.
    override fun discoverDevices(): Flow<DiscoveredDevice> = flow {
        val failures = Collections.synchronizedList(mutableListOf<DiscoveryException>())
        val scans = scanDataSources.map { source ->
            source.scan().catch { cause ->
                Log.w(TAG, "${source::class.simpleName} failed", cause)
                failures += cause.toDiscoveryException()
            }
        }
        emitAll(scans.merge())

        if (failures.size == scanDataSources.size) {
            // DiscoveryError is declared most actionable first.
            failures.minByOrNull { it.error }?.let { throw it }
        }
    }

    private fun Throwable.toDiscoveryException(): DiscoveryException = when (this) {
        is DiscoveryException -> this
        is SecurityException ->
            DiscoveryException(DiscoveryError.PermissionDenied, "Missing Bluetooth permission", this)
        else -> DiscoveryException(DiscoveryError.ScanFailed, "Scan failed unexpectedly", this)
    }

    private companion object {
        const val TAG = "BluetoothRepository"
    }
}
