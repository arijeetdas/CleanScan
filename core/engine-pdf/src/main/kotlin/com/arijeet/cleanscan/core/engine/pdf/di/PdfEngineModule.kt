package com.arijeet.cleanscan.core.engine.pdf.di

import com.arijeet.cleanscan.core.domain.engine.PdfEngine
import com.arijeet.cleanscan.core.engine.pdf.AndroidPdfEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PdfEngineModule {

    @Binds
    @Singleton
    abstract fun bindPdfEngine(impl: AndroidPdfEngine): PdfEngine
}
