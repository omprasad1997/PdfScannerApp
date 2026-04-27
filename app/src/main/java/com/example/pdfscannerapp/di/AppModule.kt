package com.example.pdfscannerapp.di

import com.example.pdfscannerapp.domain.repository.ScanRepository
import com.pdfscanner.data.repository.ScanRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    /** Bind the concrete [ScanRepositoryImpl] to the domain's [ScanRepository] interface. */
    @Binds
    @Singleton
    abstract fun bindScanRepository(impl: ScanRepositoryImpl): ScanRepository
}
