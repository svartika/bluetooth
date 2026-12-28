package com.vartika.sample.bluetooth.data.mapper

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice

@SuppressLint("MissingPermission") // Callers handle SecurityException.
internal fun BluetoothDevice.toDiscoveredDevice(
    transport: BluetoothTransport,
    advertisedName: String?,
    signalDbm: Int?,
) = DiscoveredDevice(
    address = address,
    name = (advertisedName ?: name)?.takeIf { it.isNotBlank() },
    signalDbm = signalDbm,
    category = deviceCategoryOf(bluetoothClass?.majorDeviceClass),
    transports = setOf(transport),
    isPaired = bondState == BluetoothDevice.BOND_BONDED,
)

internal fun deviceCategoryOf(majorDeviceClass: Int?): DeviceCategory = when (majorDeviceClass) {
    BluetoothClass.Device.Major.PHONE -> DeviceCategory.Phone
    BluetoothClass.Device.Major.COMPUTER -> DeviceCategory.Computer
    BluetoothClass.Device.Major.AUDIO_VIDEO -> DeviceCategory.Audio
    BluetoothClass.Device.Major.WEARABLE -> DeviceCategory.Wearable
    BluetoothClass.Device.Major.PERIPHERAL -> DeviceCategory.Peripheral
    BluetoothClass.Device.Major.HEALTH -> DeviceCategory.Health
    else -> DeviceCategory.Unknown
}
