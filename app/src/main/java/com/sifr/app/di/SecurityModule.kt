package com.sifr.app.di

import com.sifr.app.core.security.AndroidKeystoreIdentityProvider
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.core.security.IdentityKeyProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    @Provides
    @Singleton
    fun provideIdentityKeyProvider(): IdentityKeyProvider = AndroidKeystoreIdentityProvider()

    @Provides
    @Singleton
    fun provideDeviceIdentityManager(
        identityKeyProvider: IdentityKeyProvider
    ): DeviceIdentityManager = DeviceIdentityManager(identityKeyProvider)
}
