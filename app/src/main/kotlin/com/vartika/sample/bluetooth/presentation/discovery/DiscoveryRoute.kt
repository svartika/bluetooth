package com.vartika.sample.bluetooth.presentation.discovery

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Connects [DiscoveryScreen] to the ViewModel and to the Android system dialogs it needs. */
@Composable
fun DiscoveryRoute(viewModel: DiscoveryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.onPermissionsResult(granted = BluetoothPermissions.areGranted(context))
    }
    // The result is ignored because the status flow reports when Bluetooth turns on.
    val systemScreenLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {}

    LifecycleStartEffect(viewModel) {
        viewModel.onPermissionsChecked(granted = BluetoothPermissions.areGranted(context))
        onStopOrDispose {
            // Keep scanning through a rotation, but not in the background.
            if (activity?.isChangingConfigurations != true) viewModel.stopScan()
        }
    }

    DiscoveryScreen(
        uiState = uiState,
        onStartScan = viewModel::startScan,
        onStopScan = viewModel::stopScan,
        onShowNamedOnlyChange = viewModel::onShowNamedOnlyChange,
        onRequestPermissions = { permissionLauncher.launch(BluetoothPermissions.required) },
        onOpenAppSettings = {
            systemScreenLauncher.launch(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        },
        onTurnOnBluetooth = {
            systemScreenLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        },
        onOpenLocationSettings = {
            systemScreenLauncher.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        },
    )
}
