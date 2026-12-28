package com.vartika.sample.bluetooth.domain.model

data class DiscoveredDevice(
    val address: String,
    val name: String?,
    val signalDbm: Int?,
    val category: DeviceCategory,
    val transports: Set<BluetoothTransport>,
    val isPaired: Boolean,
    /** Brand read from the advertisement. Null when it is absent, unknown or ambiguous. */
    val manufacturer: String? = null,
) {
    val signalStrength: SignalStrength
        get() = SignalStrength.fromDbm(signalDbm)

    /**
     * Combines this device with a newer sighting of the same address. The newer values win, but a
     * sighting that lacks a detail (advertisements often omit the name) does not erase it.
     */
    fun mergedWith(newer: DiscoveredDevice): DiscoveredDevice {
        require(address == newer.address) { "Cannot merge sightings of different devices" }
        return DiscoveredDevice(
            address = address,
            name = newer.name ?: name,
            signalDbm = newer.signalDbm ?: signalDbm,
            category = newer.category.takeUnless { it == DeviceCategory.Unknown } ?: category,
            transports = transports + newer.transports,
            isPaired = newer.isPaired,
            manufacturer = newer.manufacturer ?: manufacturer,
        )
    }
}

enum class BluetoothTransport { Classic, LowEnergy }

enum class DeviceCategory {
    Phone,
    Computer,
    Audio,
    Wearable,
    Peripheral,
    Health,
    Fitness,
    Sensor,
    Tracker,
    Beacon,
    Unknown,
}

/** Declared weakest to strongest, so natural ordering compares strength. */
enum class SignalStrength {
    Unknown,
    Weak,
    Fair,
    Strong;

    companion object {
        private const val STRONG_MIN_DBM = -60
        private const val FAIR_MIN_DBM = -80

        fun fromDbm(dbm: Int?): SignalStrength = when {
            dbm == null -> Unknown
            dbm >= STRONG_MIN_DBM -> Strong
            dbm >= FAIR_MIN_DBM -> Fair
            else -> Weak
        }
    }
}
