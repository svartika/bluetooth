# Bluetooth Discovery

An Android app that lists nearby Bluetooth Classic and Bluetooth Low Energy devices.

## Layers

| Module | Layer | Contains | Depends on |
| --- | --- | --- | --- |
| `:app` | Presentation | Compose UI, `DiscoveryViewModel`, app entry points | `:domain`, and `:data` only for Hilt wiring |
| `:data` | Data | `BluetoothRepositoryImpl`, Android Bluetooth data sources, Hilt bindings | `:domain` |
| `:domain` | Domain | Models, `BluetoothRepository` interface, use cases | Kotlin and coroutines only |

Dependencies point toward `:domain`. It is a plain Kotlin module, so Android code in it does not
compile. The data layer implements the repository interface that the domain layer owns.

## How a scan works

1. `DiscoveryViewModel` collects `DiscoverDevicesUseCase`.
2. The use case limits the scan to 30 seconds, merges repeated sightings by address and sorts them.
3. `BluetoothRepositoryImpl` runs every bound `BluetoothScanDataSource` at once and turns platform
   errors into `DiscoveryException`. If one source fails, the others continue. The scan fails only
   when every source has failed.
4. Cancelling the collection stops the scan on the radio.

## Limits

- Many Low Energy devices send no name. The app then shows the manufacturer if the advertisement
  identifies it. The known brands are listed in `AdvertisementInfo.kt`.
- Bluetooth discovery uses the Bluetooth radio, not Wi-Fi.
- Classic devices appear only while they are in pairing (discoverable) mode.
- On Android 12 and higher the app declares `neverForLocation`, so Android leaves some beacons out.
  To include them, remove that flag, declare fine location for all versions and request it at runtime.
- Emulators have no real Bluetooth radio, so test on a phone.

## Run

Open the folder in Android Studio and run `app`, or run `./gradlew installDebug`.
Run the unit tests with `./gradlew test`.
