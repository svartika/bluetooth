package com.vartika.sample.bluetooth.data.mapper

import com.vartika.sample.bluetooth.domain.model.DeviceCategory
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import java.util.UUID

class AdvertisementInfoTest : BehaviorSpec({

    listOf(
        Example("no useful data", expected = AdvertisementInfo()),
        Example(
            "Apple data",
            companyData = mapOf(0x004C to byteArrayOf(0x10, 0x05)),
            expected = AdvertisementInfo(manufacturer = "Apple"),
        ),
        Example(
            "an iBeacon, which any brand can send under Apple's identifier",
            companyData = mapOf(0x004C to byteArrayOf(0x02, 0x15, 0x00)),
            expected = AdvertisementInfo(category = DeviceCategory.Beacon),
        ),
        Example(
            "Windows data",
            companyData = mapOf(0x0006 to byteArrayOf(0x01, 0x09)),
            expected = AdvertisementInfo(manufacturer = "Microsoft"),
        ),
        Example(
            "Swift Pair, which any brand can send under Microsoft's identifier",
            companyData = mapOf(0x0006 to byteArrayOf(0x03, 0x00)),
            expected = AdvertisementInfo(),
        ),
        Example(
            "an unknown company",
            companyData = mapOf(0xFFFF to byteArrayOf()),
            expected = AdvertisementInfo(),
        ),
        Example(
            "a Tile service",
            services = setOf(0xFEED),
            expected = AdvertisementInfo("Tile", DeviceCategory.Tracker),
        ),
        Example(
            "Garmin data and a heart rate service",
            companyData = mapOf(0x0087 to byteArrayOf()),
            services = setOf(0x180F, 0x180D),
            expected = AdvertisementInfo("Garmin", DeviceCategory.Fitness),
        ),
        Example(
            "Fast Pair, which many brands use",
            services = setOf(0xFE2C),
            expected = AdvertisementInfo(),
        ),
    ).forEach { example ->
        Given("an advertisement with ${example.description}") {
            When("it is read") {
                val info = advertisementInfoOf(example.companyData, example.services)

                Then("the result is ${example.expected}") {
                    info shouldBe example.expected
                }
            }
        }
    }

    listOf(
        "0000180d-0000-1000-8000-00805f9b34fb" to 0x180D,
        "0000feed-0000-1000-8000-00805f9b34fb" to 0xFEED,
        "0001180d-0000-1000-8000-00805f9b34fb" to null,
        "6e400001-b5a3-f393-e0a9-e50e24dcca9e" to null,
    ).forEach { (uuid, expected) ->
        Given("the service UUID $uuid") {
            When("it is shortened") {
                val id = shortServiceIdOf(UUID.fromString(uuid))

                Then("the 16-bit identifier is $expected") {
                    id shouldBe expected
                }
            }
        }
    }
})

private class Example(
    val description: String,
    val companyData: Map<Int, ByteArray> = emptyMap(),
    val services: Set<Int> = emptySet(),
    val expected: AdvertisementInfo,
)
