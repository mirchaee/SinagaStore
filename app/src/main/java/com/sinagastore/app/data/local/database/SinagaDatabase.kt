package com.sinagastore.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
import com.sinagastore.app.data.local.entity.AccountEntity
import com.sinagastore.app.data.local.entity.AuditLogEntity
import com.sinagastore.app.data.local.entity.CashMoveEntity
import com.sinagastore.app.data.local.entity.CategoryEntity
import com.sinagastore.app.data.local.entity.DocumentEntity
import com.sinagastore.app.data.local.entity.InspectionEntity
import com.sinagastore.app.data.local.entity.ItemEntity
import com.sinagastore.app.data.local.entity.PackEntity
import com.sinagastore.app.data.local.entity.PartyEntity
import com.sinagastore.app.data.local.entity.PeriodLockEntity
import com.sinagastore.app.data.local.entity.ProductEntity
import com.sinagastore.app.data.local.entity.StockMoveEntity
import com.sinagastore.app.data.local.entity.StoreEntity
import com.sinagastore.app.data.local.entity.UnitEntity
import com.sinagastore.app.data.local.view.BalanceView
import com.sinagastore.app.data.local.view.InventoryView
import com.sinagastore.app.data.local.view.OutstandingView
import com.sinagastore.app.data.local.view.RevenueView

@Database(
    entities = [
        StoreEntity::class,
        CategoryEntity::class,
        UnitEntity::class,
        ProductEntity::class,
        PackEntity::class,
        PartyEntity::class,
        DocumentEntity::class,
        ItemEntity::class,
        StockMoveEntity::class,
        AccountEntity::class,
        CashMoveEntity::class,
        InspectionEntity::class,
        PeriodLockEntity::class,
        AuditLogEntity::class
    ],
    views = [
        RevenueView::class,
        BalanceView::class,
        InventoryView::class,
        OutstandingView::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(DatabaseConverters::class)
abstract class SinagaDatabase : RoomDatabase() {

    abstract fun storeDao(): StoreDao

    abstract fun categoryDao(): CategoryDao

    abstract fun unitDao(): UnitDao

    abstract fun productDao(): ProductDao

    abstract fun packDao(): PackDao

    abstract fun partyDao(): PartyDao

    abstract fun documentDao(): DocumentDao

    abstract fun itemDao(): ItemDao

    abstract fun stockMoveDao(): StockMoveDao

    abstract fun accountDao(): AccountDao

    abstract fun cashMoveDao(): CashMoveDao

    abstract fun inspectionDao(): InspectionDao

    abstract fun periodLockDao(): PeriodLockDao

    abstract fun auditLogDao(): AuditLogDao

    abstract fun reportDao(): ReportDao

    abstract fun dashboardDao(): DashboardDao

    companion object {
        const val DATABASE_NAME = "sinaga_store.db"
    }
}