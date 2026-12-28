package com.vartika.sample.bluetooth.data.di

import android.bluetooth.BluetoothManager
import android.content.Context
import com.vartika.sample.bluetooth.data.repository.BluetoothRepositoryImpl
import com.vartika.sample.bluetooth.data.source.BluetoothScanDataSource
import com.vartika.sample.bluetooth.data.source.BluetoothStatusDataSource
import com.vartika.sample.bluetooth.data.source.ClassicScanDataSource
import com.vartika.sample.bluetooth.data.source.LowEnergyScanDataSource
import com.vartika.sample.bluetooth.data.source.SystemBluetoothStatusDataSource
import com.vartika.sample.bluetooth.domain.repository.BluetoothRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface BluetoothDataModule {

    @Binds
    @Singleton
    fun bindRepository(impl: BluetoothRepositoryImpl): BluetoothRepository

    @Binds
    fun bindStatusDataSource(impl: SystemBluetoothStatusDataSource): BluetoothStatusDataSource

    // Another way of finding devices only needs another @IntoSet binding.
    @Binds
    @IntoSet
    fun bindClassicScan(impl: ClassicScanDataSource): BluetoothScanDataSource

    @Binds
    @IntoSet
    fun bindLowEnergyScan(impl: LowEnergyScanDataSource): BluetoothScanDataSource

    companion object {
        /** Null on hardware without Bluetooth. */
        @Provides
        fun provideBluetoothManager(@ApplicationContext context: Context): BluetoothManager? =
            context.getSystemService(BluetoothManager::class.java)
    }
}
