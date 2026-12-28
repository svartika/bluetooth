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
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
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
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoveryViewModelTest : FunSpec({

    beforeTest { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterTest { Dispatchers.resetMain() }

    test("does not scan without permissions") {
        runTest {
            val repository = FakeBluetoothRepository()
            val viewModel = viewModel(repository)

            viewModel.startScan()

            repository.activeScans shouldBe 0
            viewModel.uiState.value.blocker shouldBe ScanBlocker.PermissionRequired
        }
    }

    test("scans as soon as the user grants permissions") {
        runTest {
            val repository = FakeBluetoothRepository()
            val viewModel = viewModel(repository)

            viewModel.onPermissionsResult(granted = true)

            repository.activeScans shouldBe 1
            viewModel.uiState.value.isScanning shouldBe true
            viewModel.uiState.value.devices shouldContainExactly listOf(DEVICE)
        }
    }

    test("offers settings only after a denial") {
        runTest {
            val viewModel = viewModel(FakeBluetoothRepository())

            viewModel.onPermissionsChecked(granted = false)
            viewModel.uiState.value.permissionsDenied shouldBe false

            viewModel.onPermissionsResult(granted = false)
            viewModel.uiState.value.permissionsDenied shouldBe true
        }
    }

    test("stopping cancels the scan and keeps the devices found") {
        runTest {
            val repository = FakeBluetoothRepository()
            val viewModel = viewModel(repository)
            viewModel.onPermissionsResult(granted = true)

            viewModel.stopScan()

            repository.activeScans shouldBe 0
            viewModel.uiState.value.isScanning shouldBe false
            viewModel.uiState.value.devices shouldContainExactly listOf(DEVICE)
        }
    }

    test("a scan ends by itself when its time is up") {
        runTest {
            val repository = FakeBluetoothRepository()
            val viewModel = viewModel(repository)
            viewModel.onPermissionsResult(granted = true)

            advanceTimeBy(DiscoverDevicesUseCase.SCAN_DURATION + 1.seconds)

            repository.activeScans shouldBe 0
            viewModel.uiState.value.isScanning shouldBe false
        }
    }

    test("turning Bluetooth off stops the scan") {
        runTest {
            val repository = FakeBluetoothRepository()
            val viewModel = viewModel(repository)
            viewModel.onPermissionsResult(granted = true)

            repository.status.value = BluetoothStatus.PoweredOff

            repository.activeScans shouldBe 0
            viewModel.uiState.value.isScanning shouldBe false
            viewModel.uiState.value.blocker shouldBe ScanBlocker.PoweredOff
        }
    }

    test("shows a failure and clears it on the next scan") {
        runTest {
            val repository = FakeBluetoothRepository()
            val viewModel = viewModel(repository)
            repository.failure = DiscoveryException(DiscoveryError.ScanFailed, "boom")
            viewModel.onPermissionsResult(granted = true)

            viewModel.uiState.value.isScanning shouldBe false
            viewModel.uiState.value.error shouldBe DiscoveryError.ScanFailed
            viewModel.uiState.value.devices.shouldBeEmpty()

            repository.failure = null
            viewModel.startScan()

            viewModel.uiState.value.isScanning shouldBe true
            viewModel.uiState.value.error shouldBe null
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

/** Finds [DEVICE], then keeps scanning until cancelled, like a real Low Energy scan. */
private class FakeBluetoothRepository : BluetoothRepository {
    val status = MutableStateFlow(BluetoothStatus.Ready)
    var failure: DiscoveryException? = null
    var activeScans = 0
        private set

    override fun observeStatus(): Flow<BluetoothStatus> = status

    override fun discoverDevices(): Flow<DiscoveredDevice> = flow {
        failure?.let { throw it }
        activeScans++
        try {
            emit(DEVICE)
            awaitCancellation()
        } finally {
            activeScans--
        }
    }
}
