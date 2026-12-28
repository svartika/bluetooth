package com.vartika.sample.bluetooth.data.repository

import com.vartika.sample.bluetooth.data.source.BluetoothScanDataSource
import com.vartika.sample.bluetooth.data.source.BluetoothStatusDataSource
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class BluetoothRepositoryImplTest : FunSpec({

    test("combines sightings from every scan source") {
        runTest {
            val classic = device("A", BluetoothTransport.Classic)
            val lowEnergy = device("B", BluetoothTransport.LowEnergy)

            repository(flowOf(classic), flowOf(lowEnergy)).discoverDevices().toList()
                .shouldContainExactlyInAnyOrder(classic, lowEnergy)
        }
    }

    listOf(
        SecurityException() to DiscoveryError.PermissionDenied,
        IllegalStateException() to DiscoveryError.ScanFailed,
        DiscoveryException(DiscoveryError.BluetoothUnavailable, "off") to
            DiscoveryError.BluetoothUnavailable,
    ).forEach { (cause, expected) ->
        test("reports ${cause::class.simpleName} as $expected") {
            runTest {
                shouldThrow<DiscoveryException> {
                    repository(flow { throw cause }).discoverDevices().toList()
                }.error shouldBe expected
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
