package com.vartika.sample.bluetooth.data.source

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.vartika.sample.bluetooth.data.mapper.toDiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

/**
 * Runs the system's discovery, which finds discoverable Classic devices and also some Low Energy
 * ones. Completes when the discovery ends.
 */
@SuppressLint("MissingPermission") // The repository turns SecurityException into a domain error.
class ClassicScanDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val bluetoothManager: BluetoothManager?,
) : BluetoothScanDataSource {

    override fun scan(): Flow<DiscoveredDevice> = callbackFlow {
        val adapter = bluetoothManager?.adapter
            ?: throw DiscoveryException(DiscoveryError.BluetoothUnavailable, "No Bluetooth adapter")

        val receiver = object : BroadcastReceiver() {
            private var started = false

            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothAdapter.ACTION_DISCOVERY_STARTED -> started = true
                    // A "finished" broadcast from a previous, cancelled scan can still arrive here.
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> if (started) channel.close()
                    BluetoothDevice.ACTION_FOUND -> try {
                        intent.toDiscoveredDevice()?.let { trySend(it) }
                    } catch (e: SecurityException) {
                        channel.close(e)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_FOUND)
        }
        // Exported because the Bluetooth stack runs under its own UID. Other apps cannot send
        // these protected broadcasts.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)

        try {
            if (!adapter.startDiscovery()) {
                channel.close(
                    DiscoveryException(DiscoveryError.ScanFailed, "Classic discovery did not start"),
                )
            }
        } catch (e: SecurityException) {
            channel.close(e)
        }

        awaitClose {
            context.unregisterReceiver(receiver)
            // Permission can be revoked during a scan, and cleanup must not crash.
            runCatching { adapter.cancelDiscovery() }
        }
    }

    private fun Intent.toDiscoveredDevice(): DiscoveredDevice? {
        val device = IntentCompat.getParcelableExtra(
            this,
            BluetoothDevice.EXTRA_DEVICE,
            BluetoothDevice::class.java,
        ) ?: return null
        val rssi = getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE)
        return device.toDiscoveredDevice(
            foundBy = BluetoothTransport.Classic,
            advertisedName = getStringExtra(BluetoothDevice.EXTRA_NAME),
            signalDbm = rssi.takeIf { it != Short.MIN_VALUE }?.toInt(),
        )
    }
}
