package com.arijeet.cleanscan.core.engine.media.di

import com.arijeet.cleanscan.core.domain.engine.CryptoVault
import com.arijeet.cleanscan.core.domain.engine.ImageEngine
import com.arijeet.cleanscan.core.domain.engine.OcrEngine
import com.arijeet.cleanscan.core.domain.engine.RedactionEngine
import com.arijeet.cleanscan.core.engine.media.AndroidKeystoreCryptoVault
import com.arijeet.cleanscan.core.engine.media.KotlinImageEngine
import com.arijeet.cleanscan.core.engine.media.KotlinRedactionEngine
import com.arijeet.cleanscan.core.engine.media.MlKitOcrEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MediaEngineModule {

    @Binds
    @Singleton
    abstract fun bindImageEngine(impl: KotlinImageEngine): ImageEngine

    @Binds
    @Singleton
    abstract fun bindRedactionEngine(impl: KotlinRedactionEngine): RedactionEngine

    @Binds
    @Singleton
    abstract fun bindOcrEngine(impl: MlKitOcrEngine): OcrEngine

    @Binds
    @Singleton
    abstract fun bindCryptoVault(impl: AndroidKeystoreCryptoVault): CryptoVault
}
