package com.vartika.sample.bluetooth.data.mapper

import android.bluetooth.BluetoothClass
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
})
