package com.vartika.sample.bluetooth.data.repository

import com.vartika.sample.bluetooth.data.source.BluetoothScanDataSource
import com.vartika.sample.bluetooth.data.source.BluetoothStatusDataSource
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList

class BluetoothRepositoryImplTest : BehaviorSpec({

    Given("two scan sources that each find a device") {
        val classic = device("A", BluetoothTransport.Classic)
        val lowEnergy = device("B", BluetoothTransport.LowEnergy)
        val repository = repository(flowOf(classic), flowOf(lowEnergy))

        When("devices are discovered") {
            val sightings = repository.discoverDevices().toList()

            Then("the sightings from both sources are combined") {
                sightings.shouldContainExactlyInAnyOrder(classic, lowEnergy)
            }
        }
    }

    listOf(
        SecurityException() to DiscoveryError.PermissionDenied,
        IllegalStateException() to DiscoveryError.ScanFailed,
        DiscoveryException(DiscoveryError.BluetoothUnavailable, "off") to
            DiscoveryError.BluetoothUnavailable,
    ).forEach { (cause, expected) ->
        Given("a scan source that fails with ${cause::class.simpleName}") {
            val repository = repository(flow { throw cause })

            When("devices are discovered") {
                val failure = runCatching { repository.discoverDevices().toList() }.exceptionOrNull()

                Then("the failure is reported as $expected") {
                    failure.shouldBeInstanceOf<DiscoveryException>().error shouldBe expected
                }
            }
        }
    }
})

private fun repository(vararg scans: Flow<DiscoveredDevice>) = BluetoothRepositoryImpl(
    statusDataSource = object : BluetoothStatusDataSource {
        override fun observe(): Flow<BluetoothStatus> = flowOf(BluetoothStatus.Ready)
    },
    scanDataSources = scans.map { scan ->
        object : BluetoothScanDataSource {
            override fun scan(): Flow<DiscoveredDevice> = scan
        }
    }.toSet(),
)

private fun device(address: String, transport: BluetoothTransport) = DiscoveredDevice(
    address = address,
    name = null,
    signalDbm = null,
    category = DeviceCategory.Unknown,
    transports = setOf(transport),
    isPaired = false,
)
