package com.vartika.sample.bluetooth.domain.model

/** The only failure that [com.vartika.sample.bluetooth.domain.repository.BluetoothRepository] flows throw. */
class DiscoveryException(
    val error: DiscoveryError,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Declared most actionable first, so natural ordering picks the error worth showing. */
enum class DiscoveryError { PermissionDenied, BluetoothUnavailable, ScanFailed }
