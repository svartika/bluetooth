package com.vartika.sample.bluetooth.data.mapper

import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import com.vartika.sample.bluetooth.domain.model.BluetoothTransport
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe

class DeviceMapperTest : BehaviorSpec({

    listOf(
        BluetoothClass.Device.Major.PHONE to DeviceCategory.Phone,
        BluetoothClass.Device.Major.AUDIO_VIDEO to DeviceCategory.Audio,
        BluetoothClass.Device.Major.UNCATEGORIZED to DeviceCategory.Unknown,
        null to DeviceCategory.Unknown,
    ).forEach { (majorClass, expected) ->
        Given("a major device class of $majorClass") {
            When("it is mapped to a category") {
                val category = deviceCategoryOf(majorClass)

                Then("the category is $expected") {
                    category shouldBe expected
                }
            }
        }
    }

    val classic = BluetoothTransport.Classic
    val lowEnergy = BluetoothTransport.LowEnergy
    listOf(
        Triple(BluetoothDevice.DEVICE_TYPE_CLASSIC, classic, setOf(classic)),
        Triple(BluetoothDevice.DEVICE_TYPE_LE, classic, setOf(lowEnergy)),
        Triple(BluetoothDevice.DEVICE_TYPE_DUAL, classic, setOf(classic, lowEnergy)),
        Triple(BluetoothDevice.DEVICE_TYPE_UNKNOWN, classic, setOf(classic)),
        Triple(BluetoothDevice.DEVICE_TYPE_UNKNOWN, lowEnergy, setOf(lowEnergy)),
        Triple(BluetoothDevice.DEVICE_TYPE_CLASSIC, lowEnergy, setOf(classic, lowEnergy)),
    ).forEach { (type, foundBy, expected) ->
        Given("a device of type $type found by a $foundBy scan") {
            When("its transports are determined") {
                val transports = transportsOf(type, foundBy)

                Then("they are $expected") {
                    transports shouldBe expected
                }
            }
        }
    }
})
