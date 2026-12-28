package com.vartika.sample.bluetooth.data.mapper

import android.bluetooth.BluetoothClass
import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class DeviceMapperTest : FunSpec({

    listOf(
        BluetoothClass.Device.Major.PHONE to DeviceCategory.Phone,
        BluetoothClass.Device.Major.AUDIO_VIDEO to DeviceCategory.Audio,
        BluetoothClass.Device.Major.UNCATEGORIZED to DeviceCategory.Unknown,
        null to DeviceCategory.Unknown,
    ).forEach { (majorClass, expected) ->
        test("maps major device class $majorClass to $expected") {
            deviceCategoryOf(majorClass) shouldBe expected
        }
    }
})
