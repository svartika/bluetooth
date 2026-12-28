package com.vartika.sample.bluetooth.domain.usecase

import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.repository.BluetoothRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Runs one scan of [SCAN_DURATION] and emits the growing list of nearby devices, one entry per
 * address. Named devices come first, then the strongest signals.
 */
class DiscoverDevicesUseCase @Inject constructor(
    private val repository: BluetoothRepository,
) {
    operator fun invoke(): Flow<List<DiscoveredDevice>> =
        repository.discoverDevices()
            .stopAfter(SCAN_DURATION)
            .runningFold(emptyMap<String, DiscoveredDevice>()) { known, sighting ->
                val device = known[sighting.address]?.mergedWith(sighting) ?: sighting
                known + (device.address to device)
            }
            .map { devices -> devices.values.sortedWith(DISPLAY_ORDER) }

    private fun <T> Flow<T>.stopAfter(duration: Duration): Flow<T> {
        val source = this
        return channelFlow {
            withTimeoutOrNull(duration) {
                source.collect { send(it) }
            }
        }
    }

    companion object {
        // Classic discovery takes about 12 seconds. Low Energy scans never end by themselves.
        val SCAN_DURATION = 30.seconds

        // Compares strength in bands rather than raw dBm, which would reorder the list constantly.
        private val DISPLAY_ORDER =
            compareByDescending<DiscoveredDevice> { it.name != null }
                .thenByDescending { it.signalStrength }
                .thenBy { it.name }
                .thenBy { it.address }
    }
}
