package com.vartika.sample.bluetooth.presentation.discovery

import androidx.compose.runtime.Immutable
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError

@Immutable
data class DiscoveryUiState(
    /** Null until the first status arrives. */
    val status: BluetoothStatus? = null,
    val hasPermissions: Boolean = false,
    val permissionsDenied: Boolean = false,
    val isScanning: Boolean = false,
    val hasScanned: Boolean = false,
    val devices: List<DiscoveredDevice> = emptyList(),
    val showNamedOnly: Boolean = false,
    val error: DiscoveryError? = null,
) {
    val visibleDevices: List<DiscoveredDevice>
        get() = if (showNamedOnly) devices.filter { it.name != null } else devices

    /** What the user has to fix before scanning is possible, most fundamental first. */
    val blocker: ScanBlocker?
        get() = when {
            status == BluetoothStatus.Unsupported -> ScanBlocker.Unsupported
            !hasPermissions -> ScanBlocker.PermissionRequired
            status == BluetoothStatus.PoweredOff -> ScanBlocker.PoweredOff
            status == BluetoothStatus.LocationOff -> ScanBlocker.LocationOff
            else -> null
        }

    val canScan: Boolean
        get() = status == BluetoothStatus.Ready && hasPermissions
}

enum class ScanBlocker { Unsupported, PermissionRequired, PoweredOff, LocationOff }
