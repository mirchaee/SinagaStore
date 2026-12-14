package com.sinagastore.app.di

import com.sinagastore.app.data.repository.DashboardRepositoryImpl
import com.sinagastore.app.data.repository.StoreRepositoryImpl
import com.sinagastore.app.domain.repository.DashboardRepository
import com.sinagastore.app.domain.repository.StoreRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindDashboardRepository(
        implementation: DashboardRepositoryImpl
    ): DashboardRepository

    @Binds
    @Singleton
    abstract fun bindStoreRepository(
        implementation: StoreRepositoryImpl
    ): StoreRepository
}