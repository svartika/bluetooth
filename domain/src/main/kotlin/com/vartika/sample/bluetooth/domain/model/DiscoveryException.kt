package com.vartika.sample.bluetooth.domain.model

/** The only failure that [com.vartika.sample.bluetooth.domain.repository.BluetoothRepository] flows throw. */
class DiscoveryException(
    val error: DiscoveryError,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

enum class DiscoveryError { PermissionDenied, BluetoothUnavailable, ScanFailed }
