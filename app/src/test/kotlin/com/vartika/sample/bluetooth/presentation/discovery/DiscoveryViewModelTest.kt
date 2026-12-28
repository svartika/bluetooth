package com.vartika.sample.bluetooth.presentation.discovery

import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import com.vartika.sample.bluetooth.domain.model.DiscoveredDevice
import com.vartika.sample.bluetooth.domain.model.DiscoveryError
import com.vartika.sample.bluetooth.domain.model.DiscoveryException
import com.vartika.sample.bluetooth.domain.repository.BluetoothRepository
import com.vartika.sample.bluetooth.domain.usecase.DiscoverDevicesUseCase
import com.vartika.sample.bluetooth.domain.usecase.ObserveBluetoothStatusUseCase
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoveryViewModelTest : BehaviorSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    Given("permissions have not been granted") {
        val repository = FakeBluetoothRepository()
        val viewModel = viewModel(repository)

        When("a scan is requested") {
            viewModel.startScan()

            Then("no scan starts") {
                repository.activeScans shouldBe 0
            }
            Then("the missing permission is shown as the blocker") {
                viewModel.uiState.value.blocker shouldBe ScanBlocker.PermissionRequired
            }
        }
    }

    Given("the permission dialog is open") {
        val repository = FakeBluetoothRepository()
        val viewModel = viewModel(repository)

        When("the user grants permissions") {
            viewModel.onPermissionsResult(granted = true)

            Then("a scan starts at once") {
                repository.activeScans shouldBe 1
                viewModel.uiState.value.isScanning shouldBe true
            }
            Then("the device found is listed") {
                viewModel.uiState.value.devices shouldContainExactly listOf(DEVICE)
            }
        }
    }

    Given("permissions are missing when the screen opens") {
        val viewModel = viewModel(FakeBluetoothRepository())

        When("they are checked and the user then denies them") {
            viewModel.onPermissionsChecked(granted = false)
            val afterCheck = viewModel.uiState.value
            viewModel.onPermissionsResult(granted = false)
            val afterDenial = viewModel.uiState.value

            Then("the check alone does not count as a denial") {
                afterCheck.permissionsDenied shouldBe false
            }
            Then("the denial is recorded so that settings can be offered") {
                afterDenial.permissionsDenied shouldBe true
            }
        }
    }

    Given("a running scan that the user stops") {
        val repository = FakeBluetoothRepository()
        val viewModel = viewModel(repository)
        viewModel.onPermissionsResult(granted = true)

        When("the scan is stopped") {
            viewModel.stopScan()

            Then("the scan is cancelled") {
                repository.activeScans shouldBe 0
                viewModel.uiState.value.isScanning shouldBe false
            }
            Then("the devices found so far stay listed") {
                viewModel.uiState.value.devices shouldContainExactly listOf(DEVICE)
            }
        }
    }

    Given("a running scan that nobody stops") {
        val repository = FakeBluetoothRepository()
        val viewModel = viewModel(repository)

        When("the scan duration passes") {
            runTest {
                viewModel.onPermissionsResult(granted = true)
                advanceTimeBy(DiscoverDevicesUseCase.SCAN_DURATION + 1.seconds)
            }

            Then("the scan ends by itself") {
                repository.activeScans shouldBe 0
                viewModel.uiState.value.isScanning shouldBe false
            }
        }
    }

    Given("a running scan while Bluetooth is on") {
        val repository = FakeBluetoothRepository()
        val viewModel = viewModel(repository)
        viewModel.onPermissionsResult(granted = true)

        When("Bluetooth is turned off") {
            repository.status.value = BluetoothStatus.PoweredOff

            Then("the scan stops") {
                repository.activeScans shouldBe 0
                viewModel.uiState.value.isScanning shouldBe false
            }
            Then("the powered-off state is shown as the blocker") {
                viewModel.uiState.value.blocker shouldBe ScanBlocker.PoweredOff
            }
        }
    }

    Given("a scan that fails the first time") {
        val repository = FakeBluetoothRepository()
        val viewModel = viewModel(repository)
        repository.failure = DiscoveryException(DiscoveryError.ScanFailed, "boom")

        When("it fails and the user scans again") {
            viewModel.onPermissionsResult(granted = true)
            val afterFailure = viewModel.uiState.value
            repository.failure = null
            viewModel.startScan()
            val afterRetry = viewModel.uiState.value

            Then("the failure is shown without devices") {
                afterFailure.isScanning shouldBe false
                afterFailure.error shouldBe DiscoveryError.ScanFailed
                afterFailure.devices.shouldBeEmpty()
            }
            Then("the next scan clears the failure") {
                afterRetry.isScanning shouldBe true
                afterRetry.error shouldBe null
            }
        }
    }

    Given("a scan that found a named and an unnamed device") {
        val unnamed = DEVICE.copy(address = "B", name = null)
        val repository = FakeBluetoothRepository(listOf(DEVICE, unnamed))
        val viewModel = viewModel(repository)
        viewModel.onPermissionsResult(granted = true)

        When("the user shows named devices only, then all of them again") {
            viewModel.onShowNamedOnlyChange(true)
            val filtered = viewModel.uiState.value
            viewModel.onShowNamedOnlyChange(false)
            val unfiltered = viewModel.uiState.value

            Then("the filter hides the unnamed device") {
                filtered.visibleDevices shouldContainExactly listOf(DEVICE)
            }
            Then("turning it off brings the device back without a new scan") {
                unfiltered.visibleDevices shouldContainExactly listOf(DEVICE, unnamed)
            }
        }
    }
})

private val DEVICE = DiscoveredDevice(
    address = "A",
    name = "Speaker",
    signalDbm = -50,
    category = DeviceCategory.Audio,
    transports = setOf(BluetoothTransport.Classic),
    isPaired = false,
)

private fun viewModel(repository: BluetoothRepository) = DiscoveryViewModel(
    observeBluetoothStatus = ObserveBluetoothStatusUseCase(repository),
    discoverDevices = DiscoverDevicesUseCase(repository),
)

/** Finds [devices], then keeps scanning until cancelled, like a real Low Energy scan. */
private class FakeBluetoothRepository(
    private val devices: List<DiscoveredDevice> = listOf(DEVICE),
) : BluetoothRepository {
    val status = MutableStateFlow(BluetoothStatus.Ready)
    var failure: DiscoveryException? = null
    var activeScans = 0
        private set

    override fun observeStatus(): Flow<BluetoothStatus> = status

    override fun discoverDevices(): Flow<DiscoveredDevice> = flow {
        failure?.let { throw it }
        activeScans++
        try {
            devices.forEach { emit(it) }
            awaitCancellation()
        } finally {
            activeScans--
        }
    }
}
