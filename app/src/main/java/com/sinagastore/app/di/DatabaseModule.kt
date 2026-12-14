package com.sinagastore.app.di

import android.content.Context
import androidx.room.Room
import com.sinagastore.app.data.local.dao.AccountDao
import com.sinagastore.app.data.local.dao.AuditLogDao
import com.sinagastore.app.data.local.dao.CashMoveDao
import com.sinagastore.app.data.local.dao.CategoryDao
import com.sinagastore.app.data.local.dao.DashboardDao
import com.sinagastore.app.data.local.dao.DocumentDao
import com.sinagastore.app.data.local.dao.InspectionDao
import com.sinagastore.app.data.local.dao.ItemDao
import com.sinagastore.app.data.local.dao.PackDao
import com.sinagastore.app.data.local.dao.PartyDao
import com.sinagastore.app.data.local.dao.PeriodLockDao
import com.sinagastore.app.data.local.dao.ProductDao
import com.sinagastore.app.data.local.dao.ReportDao
import com.sinagastore.app.data.local.dao.StockMoveDao
import com.sinagastore.app.data.local.dao.StoreDao
import com.sinagastore.app.data.local.dao.UnitDao
import com.sinagastore.app.data.local.database.DatabaseCallback
import com.sinagastore.app.data.local.database.SinagaDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSinagaDatabase(
        @ApplicationContext context: Context,
        callback: DatabaseCallback
    ): SinagaDatabase {
        return Room.databaseBuilder(
            context,
            SinagaDatabase::class.java,
            SinagaDatabase.DATABASE_NAME
        )
            .addCallback(callback)
            .build()
    }

    @Provides
    fun provideStoreDao(
        database: SinagaDatabase
    ): StoreDao = database.storeDao()

    @Provides
    fun provideCategoryDao(
        database: SinagaDatabase
    ): CategoryDao = database.categoryDao()

    @Provides
    fun provideUnitDao(
        database: SinagaDatabase
    ): UnitDao = database.unitDao()

    @Provides
    fun provideProductDao(
        database: SinagaDatabase
    ): ProductDao = database.productDao()

    @Provides
    fun providePackDao(
        database: SinagaDatabase
    ): PackDao = database.packDao()

    @Provides
    fun providePartyDao(
        database: SinagaDatabase
    ): PartyDao = database.partyDao()

    @Provides
    fun provideDocumentDao(
        database: SinagaDatabase
    ): DocumentDao = database.documentDao()

    @Provides
    fun provideItemDao(
        database: SinagaDatabase
    ): ItemDao = database.itemDao()

    @Provides
    fun provideStockMoveDao(
        database: SinagaDatabase
    ): StockMoveDao = database.stockMoveDao()

    @Provides
    fun provideAccountDao(
        database: SinagaDatabase
    ): AccountDao = database.accountDao()

    @Provides
    fun provideCashMoveDao(
        database: SinagaDatabase
    ): CashMoveDao = database.cashMoveDao()

    @Provides
    fun provideInspectionDao(
        database: SinagaDatabase
    ): InspectionDao = database.inspectionDao()

    @Provides
    fun providePeriodLockDao(
        database: SinagaDatabase
    ): PeriodLockDao = database.periodLockDao()

    @Provides
    fun provideAuditLogDao(
        database: SinagaDatabase
    ): AuditLogDao = database.auditLogDao()

    @Provides
    fun provideReportDao(
        database: SinagaDatabase
    ): ReportDao = database.reportDao()

    @Provides
    fun provideDashboardDao(
        database: SinagaDatabase
    ): DashboardDao = database.dashboardDao()
}