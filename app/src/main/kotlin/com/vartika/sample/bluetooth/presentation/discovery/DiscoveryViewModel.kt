package com.vartika.sample.bluetooth.presentation.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import com.vartika.sample.bluetooth.domain.usecase.DiscoverDevicesUseCase
import com.vartika.sample.bluetooth.domain.usecase.ObserveBluetoothStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DiscoveryViewModel @Inject constructor(
    observeBluetoothStatus: ObserveBluetoothStatusUseCase,
    private val discoverDevices: DiscoverDevicesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiscoveryUiState())
    val uiState: StateFlow<DiscoveryUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null

    init {
        viewModelScope.launch {
            observeBluetoothStatus().collect { status ->
                if (status != BluetoothStatus.Ready) stopScan()
                _uiState.update { it.copy(status = status) }
            }
        }
    }

    /** Reports the current grant state, which can change while the app is in the background. */
    fun onPermissionsChecked(granted: Boolean) {
        if (!granted) stopScan()
        _uiState.update {
            it.copy(hasPermissions = granted, permissionsDenied = it.permissionsDenied && !granted)
        }
    }

    /** Reports the user's answer to the permission dialog. */
    fun onPermissionsResult(granted: Boolean) {
        _uiState.update { it.copy(hasPermissions = granted, permissionsDenied = !granted) }
        if (granted) startScan()
    }

    fun startScan() {
        if (!_uiState.value.canScan || _uiState.value.isScanning) return

        _uiState.update {
            it.copy(isScanning = true, hasScanned = true, devices = emptyList(), error = null)
        }
        scanJob = viewModelScope.launch {
            try {
                discoverDevices().collect { devices ->
                    _uiState.update { it.copy(devices = devices) }
                }
                _uiState.update { it.copy(isScanning = false) }
            } catch (e: DiscoveryException) {
                _uiState.update { it.copy(isScanning = false, error = e.error) }
            }
        }
    }

    fun onShowNamedOnlyChange(namedOnly: Boolean) {
        _uiState.update { it.copy(showNamedOnly = namedOnly) }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _uiState.update { it.copy(isScanning = false) }
    }
}
