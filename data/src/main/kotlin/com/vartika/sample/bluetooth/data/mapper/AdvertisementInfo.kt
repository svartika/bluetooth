package com.vartika.sample.bluetooth.data.mapper

import android.bluetooth.le.ScanRecord
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import java.util.UUID

/** What a Low Energy advertisement says about a device, which often has no name. */
internal data class AdvertisementInfo(
    val manufacturer: String? = null,
    val category: DeviceCategory = DeviceCategory.Unknown,
)

internal fun ScanRecord.toAdvertisementInfo(): AdvertisementInfo {
    val companyData = manufacturerSpecificData?.let { data ->
        (0 until data.size()).associate { data.keyAt(it) to data.valueAt(it) }
    }
    val uuids = serviceUuids.orEmpty() + serviceData?.keys.orEmpty()
    return advertisementInfoOf(
        companyData = companyData.orEmpty(),
        services = uuids.mapNotNull { shortServiceIdOf(it.uuid) }.toSet(),
    )
}

/**
 * @param companyData manufacturer data by Bluetooth SIG company identifier
 * @param services 16-bit service identifiers
 */
internal fun advertisementInfoOf(
    companyData: Map<Int, ByteArray>,
    services: Set<Int>,
): AdvertisementInfo {
    val isIBeacon = companyData[APPLE]?.startsWith(IBEACON_PREFIX) == true
    val manufacturer = companyData.entries.firstNotNullOfOrNull { (company, data) ->
        COMPANIES[company].takeUnless { isSharedFormat(company, data) }
    } ?: services.firstNotNullOfOrNull { SERVICE_OWNERS[it] }
    val category = if (isIBeacon) {
        DeviceCategory.Beacon
    } else {
        SERVICE_CATEGORIES.entries.firstOrNull { it.key in services }?.value
            ?: DeviceCategory.Unknown
    }
    return AdvertisementInfo(manufacturer, category)
}

/** Returns the 16-bit form of a standard Bluetooth UUID, or null for a vendor's own UUID. */
internal fun shortServiceIdOf(uuid: UUID): Int? {
    val isShort = uuid.leastSignificantBits == BASE_UUID.leastSignificantBits &&
        (uuid.mostSignificantBits and SHORT_ID_MASK.inv()) == BASE_UUID.mostSignificantBits
    return if (isShort) ((uuid.mostSignificantBits and SHORT_ID_MASK) ushr SHORT_ID_SHIFT).toInt() else null
}

/** Formats that any brand may send under the identifier of the company that designed them. */
private fun isSharedFormat(company: Int, data: ByteArray): Boolean = when (company) {
    APPLE -> data.startsWith(IBEACON_PREFIX)
    MICROSOFT -> data.startsWith(SWIFT_PAIR_PREFIX)
    else -> false
}

private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

private const val APPLE = 0x004C
private const val MICROSOFT = 0x0006
private val IBEACON_PREFIX = byteArrayOf(0x02, 0x15)
private val SWIFT_PAIR_PREFIX = byteArrayOf(0x03)

private val BASE_UUID = UUID.fromString("00000000-0000-1000-8000-00805f9b34fb")
private const val SHORT_ID_MASK = 0x0000FFFF_00000000L
private const val SHORT_ID_SHIFT = 32

// Common consumer brands from https://www.bluetooth.com/specifications/assigned-numbers/.
// Chip makers are left out because their identifier does not tell who made the device.
private val COMPANIES = mapOf(
    MICROSOFT to "Microsoft",
    APPLE to "Apple",
    0x0055 to "Plantronics",
    0x0057 to "Harman",
    0x0065 to "HP",
    0x006B to "Polar",
    0x0075 to "Samsung",
    0x0087 to "Garmin",
    0x009E to "Bose",
    0x00C4 to "LG",
    0x00CC to "Beats",
    0x00D1 to "Polar",
    0x00E0 to "Google",
    0x0103 to "Bang & Olufsen",
    0x012D to "Sony",
    0x0157 to "Huami",
    0x0171 to "Amazon",
    0x018E to "Google",
    0x01AB to "Meta",
    0x01DA to "Logitech",
    0x01FC to "Wahoo",
    0x022B to "Tesla",
    0x027D to "Huawei",
    0x02B2 to "Oura",
    0x02C5 to "Lenovo",
    0x0304 to "Oura",
    0x038F to "Xiaomi",
    0x03FF to "Withings",
    0x041E to "Dell",
    0x0494 to "Sennheiser",
    0x0499 to "Ruuvi",
    0x0553 to "Nintendo",
    0x058E to "Meta",
    0x05A7 to "Sonos",
    0x060F to "Signify",
    0x067C to "Tile",
    0x072F to "OnePlus",
    0x0768 to "Peloton",
    0x079A to "Oppo",
    0x07A2 to "Roku",
    0x07C9 to "Skullcandy",
    0x0837 to "vivo",
    0x08C3 to "Chipolo",
    0x0CC2 to "Anker",
    0x0CCB to "Nothing",
)

// Leaves out services that other brands also use, such as Google's Fast Pair (0xFE2C).
private val SERVICE_OWNERS = mapOf(
    0xFD5A to "Samsung",
    0xFD84 to "Tile",
    0xFE07 to "Sonos",
    0xFEBE to "Bose",
    0xFEEC to "Tile",
    0xFEED to "Tile",
)

// In order of preference, because a device can offer several services.
private val SERVICE_CATEGORIES = mapOf(
    0xFD5A to DeviceCategory.Tracker, // Samsung SmartTag
    0xFD84 to DeviceCategory.Tracker, // Tile
    0xFEEC to DeviceCategory.Tracker, // Tile
    0xFEED to DeviceCategory.Tracker, // Tile
    0xFEAA to DeviceCategory.Beacon, // Eddystone
    0x1808 to DeviceCategory.Health, // Glucose
    0x1809 to DeviceCategory.Health, // Health Thermometer
    0x1810 to DeviceCategory.Health, // Blood Pressure
    0x181D to DeviceCategory.Health, // Weight Scale
    0x181F to DeviceCategory.Health, // Continuous Glucose Monitoring
    0x1822 to DeviceCategory.Health, // Pulse Oximeter
    0x180D to DeviceCategory.Fitness, // Heart Rate
    0x1814 to DeviceCategory.Fitness, // Running Speed and Cadence
    0x1816 to DeviceCategory.Fitness, // Cycling Speed and Cadence
    0x1818 to DeviceCategory.Fitness, // Cycling Power
    0x1826 to DeviceCategory.Fitness, // Fitness Machine
    0x1812 to DeviceCategory.Peripheral, // Human Interface Device
    0x184E to DeviceCategory.Audio, // Audio Stream Control
    0x1854 to DeviceCategory.Audio, // Hearing Access
    0x181A to DeviceCategory.Sensor, // Environmental Sensing
)
