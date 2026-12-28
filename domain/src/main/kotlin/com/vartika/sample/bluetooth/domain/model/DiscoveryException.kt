package com.vartika.sample.bluetooth.domain.model

import com.vartika.sample.bluetooth.domain.repository.BluetoothRepository

/** The only failure that [BluetoothRepository] flows throw. */
class DiscoveryException(
    val error: DiscoveryError,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Declared most actionable first, so natural ordering picks the error worth showing. */
enum class DiscoveryError { PermissionDenied, BluetoothUnavailable, ScanFailed }
