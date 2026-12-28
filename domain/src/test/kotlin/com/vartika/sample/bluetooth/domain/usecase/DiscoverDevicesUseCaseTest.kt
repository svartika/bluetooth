package com.vartika.sample.bluetooth.domain.usecase

import app.cash.turbine.test
import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import com.vartika.sample.bluetooth.domain.repository.BluetoothRepository
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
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
class DiscoverDevicesUseCaseTest : BehaviorSpec({

    Given("a scan that finds two devices one after the other") {
        val discoverDevices = useCase(flowOf(device("A"), device("B")))

        When("the results are collected") {
            val addresses = mutableListOf<List<String>>()
            discoverDevices().test {
                repeat(3) { addresses += awaitItem().map { device -> device.address } }
                awaitComplete()
            }

            Then("the list starts empty") {
                addresses[0].shouldBeEmpty()
            }
            Then("the list grows with each device") {
                addresses[1] shouldContainExactly listOf("A")
                addresses[2] shouldContainExactly listOf("A", "B")
            }
        }
    }

    Given("two sightings of one address that carry different details") {
        val classic = device(
            address = "A",
            name = "Headphones",
            signalDbm = -70,
            category = DeviceCategory.Audio,
            transport = BluetoothTransport.Classic,
        ).copy(manufacturer = "Bose")
        val lowEnergy = device(
            address = "A",
            signalDbm = -50,
            transport = BluetoothTransport.LowEnergy,
        )

        When("the scan completes") {
            val devices = useCase(flowOf(classic, lowEnergy))().last()

            Then("they become one device that keeps every known detail") {
                devices shouldContainExactly listOf(
                    classic.copy(
                        signalDbm = -50,
                        transports = setOf(BluetoothTransport.Classic, BluetoothTransport.LowEnergy),
                    ),
                )
            }
        }
    }

    Given("named and unnamed devices with different signals") {
        val sightings = flowOf(
            device("unnamed-strong", signalDbm = -40),
            device("named-weak", name = "Watch", signalDbm = -90),
            device("named-strong", name = "Speaker", signalDbm = -40),
            device("unnamed-unknown"),
        )

        When("the scan completes") {
            val devices = useCase(sightings)().last()

            Then("named devices come first, then the strongest signal") {
                devices.map { it.address } shouldContainExactly
                    listOf("named-strong", "named-weak", "unnamed-strong", "unnamed-unknown")
            }
        }
    }

    Given("a scan that never ends by itself") {
        val endless = flow {
            emit(device("A"))
            awaitCancellation()
        }

        When("the results are collected") {
            var devices = emptyList<DiscoveredDevice>()
            var elapsedMillis = 0L
            runTest {
                devices = useCase(endless)().toList().last()
                elapsedMillis = currentTime
            }

            Then("it stops after the scan duration") {
                elapsedMillis shouldBe DiscoverDevicesUseCase.SCAN_DURATION.inWholeMilliseconds
            }
            Then("the devices found so far are kept") {
                devices.map { it.address } shouldContainExactly listOf("A")
            }
        }
    }

    Given("a scan that fails") {
        val failing = flow<DiscoveredDevice> {
            throw DiscoveryException(DiscoveryError.ScanFailed, "boom")
        }

        When("the results are collected") {
            val failure = runCatching { useCase(failing)().toList() }.exceptionOrNull()

            Then("the failure reaches the collector") {
                failure.shouldBeInstanceOf<DiscoveryException>().error shouldBe
                    DiscoveryError.ScanFailed
            }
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
