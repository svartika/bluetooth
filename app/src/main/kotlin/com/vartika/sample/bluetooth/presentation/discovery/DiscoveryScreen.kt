package com.vartika.sample.bluetooth.presentation.discovery

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vartika.sample.bluetooth.R
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.SignalStrength
import com.vartika.sample.bluetooth.presentation.theme.BluetoothTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryScreen(
    uiState: DiscoveryUiState,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onShowNamedOnlyChange: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onTurnOnBluetooth: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    if (uiState.isScanning) {
                        TextButton(onClick = onStopScan) {
                            Text(stringResource(R.string.stop_scan))
                        }
                    } else if (uiState.canScan) {
                        TextButton(onClick = onStartScan) {
                            Text(stringResource(R.string.start_scan))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (uiState.isScanning) LinearProgressIndicator(Modifier.fillMaxWidth())

            val blocker = uiState.blocker
            when {
                uiState.status == null -> Unit
                blocker != null -> BlockerMessage(
                    blocker = blocker,
                    showAppSettings = uiState.permissionsDenied,
                    onRequestPermissions = onRequestPermissions,
                    onOpenAppSettings = onOpenAppSettings,
                    onTurnOnBluetooth = onTurnOnBluetooth,
                    onOpenLocationSettings = onOpenLocationSettings,
                )
                else -> {
                    uiState.error?.let { ErrorMessage(it) }
                    if (uiState.devices.isEmpty()) {
                        if (uiState.error == null) CenteredMessage(emptyMessageFor(uiState))
                    } else {
                        NamedOnlyFilter(uiState.showNamedOnly, onShowNamedOnlyChange)
                        if (uiState.visibleDevices.isEmpty()) {
                            CenteredMessage(R.string.no_named_devices)
                        } else {
                            DeviceList(uiState.visibleDevices)
                        }
                    }
                }
            }
        }
    }
}

@StringRes
private fun emptyMessageFor(uiState: DiscoveryUiState): Int = when {
    uiState.isScanning -> R.string.scanning
    uiState.hasScanned -> R.string.no_devices
    else -> R.string.scan_hint
}

@Composable
private fun BlockerMessage(
    blocker: ScanBlocker,
    showAppSettings: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onTurnOnBluetooth: () -> Unit,
    onOpenLocationSettings: () -> Unit,
) {
    when (blocker) {
        ScanBlocker.Unsupported -> CenteredMessage(R.string.bluetooth_unsupported)
        ScanBlocker.PermissionRequired -> CenteredMessage(
            if (BluetoothPermissions.usesLocation) {
                R.string.permission_required_location
            } else {
                R.string.permission_required
            },
        ) {
            Button(onClick = onRequestPermissions) {
                Text(stringResource(R.string.grant_permission))
            }
            // After repeated denials Android stops showing the dialog, so offer another way.
            if (showAppSettings) {
                OutlinedButton(onClick = onOpenAppSettings) {
                    Text(stringResource(R.string.open_settings))
                }
            }
        }
        ScanBlocker.PoweredOff -> CenteredMessage(R.string.bluetooth_off) {
            Button(onClick = onTurnOnBluetooth) {
                Text(stringResource(R.string.turn_on_bluetooth))
            }
        }
        ScanBlocker.LocationOff -> CenteredMessage(R.string.location_off) {
            Button(onClick = onOpenLocationSettings) {
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}

@Composable
private fun CenteredMessage(
    @StringRes message: Int,
    actions: @Composable () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = stringResource(message), textAlign = TextAlign.Center)
            actions()
        }
    }
}

@Composable
private fun ErrorMessage(error: DiscoveryError) {
    Text(
        text = stringResource(
            when (error) {
                DiscoveryError.PermissionDenied -> R.string.error_permission
                DiscoveryError.BluetoothUnavailable -> R.string.error_unavailable
                DiscoveryError.ScanFailed -> R.string.error_scan_failed
            },
        ),
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(16.dp),
    )
}

@Composable
private fun NamedOnlyFilter(selected: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(
        selected = selected,
        onClick = { onChange(!selected) },
        label = { Text(stringResource(R.string.named_only)) },
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun DeviceList(devices: List<DiscoveredDevice>) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(devices, key = { it.address }) { device ->
            DeviceRow(device, Modifier.animateItem())
        }
    }
}

@Composable
private fun DeviceRow(device: DiscoveredDevice, modifier: Modifier = Modifier) {
    val details = buildList {
        // Without a name, the title already shows the manufacturer.
        if (device.name != null) device.manufacturer?.let { add(it) }
        categoryLabel(device.category)?.let { add(stringResource(it)) }
        device.transports.sorted().forEach { add(stringResource(transportLabel(it))) }
        if (device.isPaired) add(stringResource(R.string.paired))
    }
    Column(modifier) {
        ListItem(
            headlineContent = {
                Text(deviceTitle(device))
            },
            supportingContent = {
                Column {
                    Text(device.address)
                    Text(details.joinToString(" · "))
                }
            },
            trailingContent = device.signalDbm?.let { dbm ->
                signalLabel(device.signalStrength)?.let { label ->
                    { Text(stringResource(R.string.signal_with_dbm, stringResource(label), dbm)) }
                }
            },
        )
        HorizontalDivider()
    }
}

@Composable
private fun deviceTitle(device: DiscoveredDevice): String =
    device.name
        ?: device.manufacturer?.let { stringResource(R.string.manufacturer_device, it) }
        ?: stringResource(R.string.unnamed_device)

@StringRes
private fun transportLabel(transport: BluetoothTransport): Int = when (transport) {
    BluetoothTransport.Classic -> R.string.transport_classic
    BluetoothTransport.LowEnergy -> R.string.transport_low_energy
}

@StringRes
private fun signalLabel(strength: SignalStrength): Int? = when (strength) {
    SignalStrength.Strong -> R.string.signal_strong
    SignalStrength.Fair -> R.string.signal_fair
    SignalStrength.Weak -> R.string.signal_weak
    SignalStrength.Unknown -> null
}

@StringRes
private fun categoryLabel(category: DeviceCategory): Int? = when (category) {
    DeviceCategory.Phone -> R.string.category_phone
    DeviceCategory.Computer -> R.string.category_computer
    DeviceCategory.Audio -> R.string.category_audio
    DeviceCategory.Wearable -> R.string.category_wearable
    DeviceCategory.Peripheral -> R.string.category_peripheral
    DeviceCategory.Health -> R.string.category_health
    DeviceCategory.Fitness -> R.string.category_fitness
    DeviceCategory.Sensor -> R.string.category_sensor
    DeviceCategory.Tracker -> R.string.category_tracker
    DeviceCategory.Beacon -> R.string.category_beacon
    DeviceCategory.Unknown -> null
}

@Preview
@Composable
private fun DevicesPreview() {
    PreviewScreen(
        DiscoveryUiState(
            status = BluetoothStatus.Ready,
            hasPermissions = true,
            isScanning = true,
            hasScanned = true,
            devices = listOf(
                DiscoveredDevice(
                    address = "00:11:22:33:44:55",
                    name = "Living room speaker",
                    signalDbm = -52,
                    category = DeviceCategory.Audio,
                    transports = setOf(BluetoothTransport.Classic, BluetoothTransport.LowEnergy),
                    isPaired = true,
                ),
                DiscoveredDevice(
                    address = "66:77:88:99:AA:BB",
                    name = null,
                    signalDbm = -88,
                    category = DeviceCategory.Unknown,
                    transports = setOf(BluetoothTransport.LowEnergy),
                    isPaired = false,
                    manufacturer = "Apple",
                ),
            ),
        ),
    )
}

@Preview
@Composable
private fun PermissionRequiredPreview() {
    PreviewScreen(DiscoveryUiState(status = BluetoothStatus.Ready, permissionsDenied = true))
}

@Composable
private fun PreviewScreen(uiState: DiscoveryUiState) {
    BluetoothTheme {
        DiscoveryScreen(
            uiState = uiState,
            onStartScan = {},
            onStopScan = {},
            onShowNamedOnlyChange = {},
            onRequestPermissions = {},
            onOpenAppSettings = {},
            onTurnOnBluetooth = {},
            onOpenLocationSettings = {},
        )
    }
}
