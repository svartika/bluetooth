# CLAUDE.md

Android app that lists nearby Bluetooth Classic and Low Energy devices. Kotlin, Compose,
Coroutines/Flow, Hilt. One screen, no network, no storage. See `README.md` for how a scan works.

## Commands

| Task | Command |
| --- | --- |
| Full check before finishing a change | `./gradlew test assembleDebug lintDebug` |
| Unit tests | `./gradlew test` |
| One test class in `:domain` | `./gradlew :domain:test --tests '*DiscoverDevicesUseCaseTest'` |
| One test class in `:app` or `:data` | `./gradlew :app:testDebugUnitTest --tests '*DiscoveryViewModelTest'` |
| Install on a device | `./gradlew installDebug` |

Check scanning on a real phone. An emulator only has a simulated radio and cannot see real devices.

## Modules

- `:domain`: models, `BluetoothRepository` interface, use cases. Plain Kotlin and coroutines, with no
  Android or Hilt. Only `javax.inject` annotations are allowed.
- `:data`: `BluetoothRepositoryImpl`, scan and status data sources, mapper, Hilt bindings, and all
  Bluetooth permissions in its manifest. Depends on `:domain`.
- `:app`: Compose UI and `DiscoveryViewModel`. Depends on `:domain`. It depends on `:data` only so
  Hilt can see the bindings, so never import from `:data` in presentation code.

## Rules to keep

**Scanning**
- A scan starts when its flow is collected and stops when the collection is cancelled. Every
  `callbackFlow` must release the radio and its receiver in `awaitClose`, without throwing.
- To add another way of finding devices, implement `BluetoothScanDataSource` and add an `@IntoSet`
  binding. The repository does not change.
- One failing source must not stop the others. Report an error only when all sources fail, and log
  each failure in the repository.
- Take Classic or Low Energy from `transportsOf`, not from which scan found the device.
- Company and service identifiers in `AdvertisementInfo.kt` come from the Bluetooth SIG list. Leave
  out chip makers and formats that several brands share (iBeacon, Swift Pair, Fast Pair).
- `DiscoverDevicesUseCase` owns the time limit, merging by address and sorting.
- A newer sighting must not erase a known name, signal, category or manufacturer (`DiscoveredDevice.mergedWith`).
- Sort by `SignalStrength`, not raw dBm, or the list reorders constantly.
- The scan continues through a rotation but stops in the background.

**Permissions and errors**
- Android 12+ needs `BLUETOOTH_SCAN` and `BLUETOOTH_CONNECT`. Android 11 and lower need fine location
  and location services turned on. Keep the manifest and `BluetoothPermissions` in step.
- `BLUETOOTH_SCAN` uses `neverForLocation`, so Android hides some beacons. Do not derive location
  from scan results while that flag is set.
- Permissions can be revoked during a scan. Handle `SecurityException` in callbacks too, because
  `@SuppressLint("MissingPermission")` hides the lint warning.
- The repository turns scan failures into `DiscoveryException`. No other exception type should reach
  `:domain` or `:app`. Never convert `CancellationException`.

**UI**
- `DiscoveryRoute` connects the ViewModel and system dialogs. `DiscoveryScreen` and everything below
  it take state and callbacks only.
- Signal is shown as `Strong(-48dbm)`. The thresholds live in `SignalStrength.fromDbm`.
- User-visible text goes in `strings.xml`.

## Tests

- Always use Kotest `BehaviorSpec` (`Given` / `When` / `Then`). Do not use `FunSpec` or another style.
- Set up in `Given`, act in `When`, assert in `Then`. The blocks can call suspend functions directly.
- Sibling `When` blocks share what `Given` created, so use one `When` per `Given` or separate state.
- Use `runTest` inside `When` for virtual time only. Store results in variables and assert in `Then`.
- Use `beforeSpec` and `afterSpec` for `Dispatchers.setMain`. `beforeTest` and `afterTest` also run
  for every `Given` and `When`.
- Use small handwritten fakes. There is no mocking library.
- Add or change a test with every behaviour change.

## Before opening a PR

- Detekt and lint must both pass before a PR is opened for review:
  `./gradlew detektMain detektTest lintDebug`. Use these detekt tasks, not plain `detekt`, because the
  `UnnecessaryFullyQualifiedName` rule needs type resolution.
- Fix the findings. Do not add a baseline. Use `@Suppress` only when the code is right as it is, with
  a comment that says why.
- Detekt rules live in `config/detekt/detekt.yml`, which lists only the differences from the defaults.

## Style

- Official Kotlin code style. Comments are short and explain why, not what.
- Do not use fully qualified names in code or KDoc. Import the type and use its short name. If two
  names clash, use an import alias (`import ... as ...`).
- Dependency versions go in `gradle/libs.versions.toml`.
- Update `README.md` when behaviour it describes changes.
