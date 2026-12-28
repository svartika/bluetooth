package com.vartika.sample.bluetooth.data.source

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import com.vartika.sample.bluetooth.data.mapper.AdvertisementInfo
import com.vartika.sample.bluetooth.data.mapper.toAdvertisementInfo
import com.vartika.sample.bluetooth.data.mapper.toDiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/** Finds Bluetooth Low Energy devices that are advertising. Runs until it is cancelled. */
@SuppressLint("MissingPermission") // The repository turns SecurityException into a domain error.
class LowEnergyScanDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val bluetoothManager: BluetoothManager?,
) : BluetoothScanDataSource {

    override fun scan(): Flow<DiscoveredDevice> {
        val supported = context.packageManager
            .hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        return if (supported) scanLowEnergy() else flow { throw notSupported() }
    }

    // A failure rather than an empty scan, so that a Classic failure on such hardware is still shown.
    private fun notSupported() =
        DiscoveryException(DiscoveryError.ScanFailed, "Low Energy is not supported")

    private fun scanLowEnergy(): Flow<DiscoveredDevice> = callbackFlow {
        val adapter = bluetoothManager?.adapter
        // The scanner is null while Bluetooth is off.
        val scanner = adapter?.bluetoothLeScanner
            ?: throw DiscoveryException(DiscoveryError.BluetoothUnavailable, "No LE scanner")

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                try {
                    trySend(
                        result.device.toDiscoveredDevice(
                            foundBy = BluetoothTransport.LowEnergy,
                            advertisedName = result.scanRecord?.deviceName,
                            signalDbm = result.rssi,
                            advertisement = result.scanRecord?.toAdvertisementInfo()
                                ?: AdvertisementInfo(),
                        ),
                    )
                } catch (e: SecurityException) {
                    channel.close(e)
                }
            }

            override fun onScanFailed(errorCode: Int) {
                channel.close(
                    DiscoveryException(
                        DiscoveryError.ScanFailed,
                        "LE scan failed with code $errorCode",
                    ),
                )
            }
        }
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            // Also report Bluetooth 5 extended advertisements where the hardware can receive them.
            .setLegacy(!adapter.isLeExtendedAdvertisingSupported)
            .build()

        try {
            scanner.startScan(null, settings, callback)
        } catch (e: SecurityException) {
            channel.close(e)
        }

        awaitClose {
            // Throws if Bluetooth was turned off or permission was revoked during the scan.
            runCatching { scanner.stopScan(callback) }
        }
    }
}
