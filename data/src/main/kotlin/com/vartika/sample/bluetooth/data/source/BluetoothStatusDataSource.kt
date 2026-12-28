package com.vartika.sample.bluetooth.data.source

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

interface BluetoothStatusDataSource {
    fun observe(): Flow<BluetoothStatus>
}

class SystemBluetoothStatusDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val bluetoothManager: BluetoothManager?,
) : BluetoothStatusDataSource {

    override fun observe(): Flow<BluetoothStatus> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(currentStatus())
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(LocationManager.MODE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        trySend(currentStatus())

        awaitClose { context.unregisterReceiver(receiver) }
    }.distinctUntilChanged()

    private fun currentStatus(): BluetoothStatus {
        val adapter = bluetoothManager?.adapter
        return when {
            adapter == null -> BluetoothStatus.Unsupported
            !adapter.isEnabled -> BluetoothStatus.PoweredOff
            isLocationRequired && !isLocationEnabled() -> BluetoothStatus.LocationOff
            else -> BluetoothStatus.Ready
        }
    }

    private val isLocationRequired = Build.VERSION.SDK_INT < Build.VERSION_CODES.S

    private fun isLocationEnabled(): Boolean =
        context.getSystemService(LocationManager::class.java)?.isLocationEnabled == true
}
