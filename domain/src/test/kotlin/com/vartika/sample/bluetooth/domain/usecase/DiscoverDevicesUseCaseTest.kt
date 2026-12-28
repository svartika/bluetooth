package com.vartika.sample.bluetooth.domain.usecase

import app.cash.turbine.test
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import com.vartika.sample.bluetooth.domain.repository.BluetoothRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverDevicesUseCaseTest : FunSpec({

    test("starts with an empty list and grows as devices are found") {
        runTest {
            useCase(flowOf(device("A"), device("B")))().test {
                awaitItem().shouldBeEmpty()
                awaitItem().map { it.address } shouldContainExactly listOf("A")
                awaitItem().map { it.address } shouldContainExactly listOf("A", "B")
                awaitComplete()
            }
        }
    }

    test("merges sightings of one address without losing known details") {
        runTest {
            val classic = device(
                address = "A",
                name = "Headphones",
                signalDbm = -70,
                category = DeviceCategory.Audio,
                transport = BluetoothTransport.Classic,
            )
            val lowEnergy = device(
                address = "A",
                signalDbm = -50,
                transport = BluetoothTransport.LowEnergy,
            )

            useCase(flowOf(classic, lowEnergy))().last() shouldContainExactly listOf(
                classic.copy(
                    signalDbm = -50,
                    transports = setOf(BluetoothTransport.Classic, BluetoothTransport.LowEnergy),
                ),
            )
        }
    }

    test("lists named devices first, then the strongest signal") {
        runTest {
            val devices = flowOf(
                device("unnamed-strong", signalDbm = -40),
                device("named-weak", name = "Watch", signalDbm = -90),
                device("named-strong", name = "Speaker", signalDbm = -40),
                device("unnamed-unknown"),
            )

            useCase(devices)().last().map { it.address } shouldContainExactly
                listOf("named-strong", "named-weak", "unnamed-strong", "unnamed-unknown")
        }
    }

    test("stops a scan that never ends after the scan duration") {
        runTest {
            val endless = flow {
                emit(device("A"))
                awaitCancellation()
            }

            useCase(endless)().toList().last().map { it.address } shouldContainExactly listOf("A")
            currentTime shouldBe DiscoverDevicesUseCase.SCAN_DURATION.inWholeMilliseconds
        }
    }

    test("passes scan failures to the collector") {
        runTest {
            val failing = flow<DiscoveredDevice> {
                throw DiscoveryException(DiscoveryError.ScanFailed, "boom")
            }

            shouldThrow<DiscoveryException> { useCase(failing)().toList() }
                .error shouldBe DiscoveryError.ScanFailed
        }
    }
})

private fun useCase(sightings: Flow<DiscoveredDevice>) = DiscoverDevicesUseCase(
    object : BluetoothRepository {
        override fun observeStatus(): Flow<BluetoothStatus> = emptyFlow()
        override fun discoverDevices(): Flow<DiscoveredDevice> = sightings
    },
)

private fun device(
    address: String,
    name: String? = null,
    signalDbm: Int? = null,
    category: DeviceCategory = DeviceCategory.Unknown,
    transport: BluetoothTransport = BluetoothTransport.LowEnergy,
) = DiscoveredDevice(
    address = address,
    name = name,
    signalDbm = signalDbm,
    category = category,
    transports = setOf(transport),
    isPaired = false,
)
