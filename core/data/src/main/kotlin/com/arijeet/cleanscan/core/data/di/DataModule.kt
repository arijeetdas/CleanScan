package com.arijeet.cleanscan.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.room.RoomDatabase
import com.arijeet.cleanscan.core.data.db.CleanScanDatabase
import com.arijeet.cleanscan.core.data.db.dao.DocumentDao
import com.arijeet.cleanscan.core.data.db.dao.TaskDao
import com.arijeet.cleanscan.core.data.repository.DataStorePreferencesRepository
import com.arijeet.cleanscan.core.data.repository.EncryptedSignaturePresetRepository
import com.arijeet.cleanscan.core.data.repository.RoomDocumentRepository
import com.arijeet.cleanscan.core.domain.repository.DocumentRepository
import com.arijeet.cleanscan.core.domain.repository.PreferencesRepository
import com.arijeet.cleanscan.core.domain.repository.SignaturePresetRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataProvidesModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CleanScanDatabase =
        Room.databaseBuilder(
            context,
            CleanScanDatabase::class.java,
            "cleanscan.db",
        )
            // ADR-003: Mandatory WAL mode for concurrent ScannerActivity, PdfStudioActivity & WorkManager access
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .build()

    @Provides
    fun provideDocumentDao(db: CleanScanDatabase): DocumentDao = db.documentDao()

    @Provides
    fun provideTaskDao(db: CleanScanDatabase): TaskDao = db.taskDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("cleanscan_preferences")
        }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindsModule {

    @Binds
    @Singleton
    abstract fun bindDocumentRepository(impl: RoomDocumentRepository): DocumentRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: DataStorePreferencesRepository): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindSignaturePresetRepository(
        impl: EncryptedSignaturePresetRepository,
    ): SignaturePresetRepository
}
