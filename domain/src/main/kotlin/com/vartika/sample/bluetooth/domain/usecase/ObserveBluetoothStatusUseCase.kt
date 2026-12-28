package com.vartika.sample.bluetooth.domain.usecase

import com.vartika.sample.bluetooth.domain.model.BluetoothStatus
import com.vartika.sample.bluetooth.domain.repository.BluetoothRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveBluetoothStatusUseCase @Inject constructor(
    private val repository: BluetoothRepository,
) {
    operator fun invoke(): Flow<BluetoothStatus> = repository.observeStatus()
}
