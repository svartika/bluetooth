package com.vartika.sample.bluetooth.data.mapper

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice

@SuppressLint("MissingPermission") // Callers handle SecurityException.
internal fun BluetoothDevice.toDiscoveredDevice(
    foundBy: BluetoothTransport,
    advertisedName: String?,
    signalDbm: Int?,
    advertisement: AdvertisementInfo = AdvertisementInfo(),
) = DiscoveredDevice(
    address = address,
    name = (advertisedName ?: name)?.takeIf { it.isNotBlank() },
    signalDbm = signalDbm,
    category = deviceCategoryOf(bluetoothClass?.majorDeviceClass)
        .takeUnless { it == DeviceCategory.Unknown }
        ?: advertisement.category,
    transports = transportsOf(type, foundBy),
    isPaired = bondState == BluetoothDevice.BOND_BONDED,
    manufacturer = advertisement.manufacturer,
)

/**
 * Trusts the type Android reports, because Classic discovery also returns Low Energy devices.
 * A Low Energy scan result is itself proof of Low Energy, whatever the type says.
 */
internal fun transportsOf(deviceType: Int, foundBy: BluetoothTransport): Set<BluetoothTransport> {
    val reported = when (deviceType) {
        BluetoothDevice.DEVICE_TYPE_CLASSIC -> setOf(BluetoothTransport.Classic)
        BluetoothDevice.DEVICE_TYPE_LE -> setOf(BluetoothTransport.LowEnergy)
        BluetoothDevice.DEVICE_TYPE_DUAL ->
            setOf(BluetoothTransport.Classic, BluetoothTransport.LowEnergy)
        else -> emptySet()
    }
    return when (foundBy) {
        BluetoothTransport.LowEnergy -> reported + foundBy
        BluetoothTransport.Classic -> reported.ifEmpty { setOf(foundBy) }
    }
}

internal fun deviceCategoryOf(majorDeviceClass: Int?): DeviceCategory = when (majorDeviceClass) {
    BluetoothClass.Device.Major.PHONE -> DeviceCategory.Phone
    BluetoothClass.Device.Major.COMPUTER -> DeviceCategory.Computer
    BluetoothClass.Device.Major.AUDIO_VIDEO -> DeviceCategory.Audio
    BluetoothClass.Device.Major.WEARABLE -> DeviceCategory.Wearable
    BluetoothClass.Device.Major.PERIPHERAL -> DeviceCategory.Peripheral
    BluetoothClass.Device.Major.HEALTH -> DeviceCategory.Health
    else -> DeviceCategory.Unknown
}
