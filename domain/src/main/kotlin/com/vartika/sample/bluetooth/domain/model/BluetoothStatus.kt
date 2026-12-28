package com.vartika.sample.bluetooth.domain.model

/** Whether the device itself is able to scan. Runtime permissions are tracked separately. */
enum class BluetoothStatus {
    Ready,
    PoweredOff,

    /** Android 11 and lower return no scan results while location services are off. */
    LocationOff,
    Unsupported,
}
