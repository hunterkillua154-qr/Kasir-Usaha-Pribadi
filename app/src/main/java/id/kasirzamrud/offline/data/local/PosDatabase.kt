package id.kasirzamrud.offline.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SimpleSQLiteQuery
import id.kasirzamrud.offline.data.local.dao.CategoryDao
import id.kasirzamrud.offline.data.local.dao.ExpenseDao
import id.kasirzamrud.offline.data.local.dao.HoldOrderDao
import id.kasirzamrud.offline.data.local.dao.ProductDao
import id.kasirzamrud.offline.data.local.dao.SaleDao
import id.kasirzamrud.offline.data.local.dao.SettingsDao
import id.kasirzamrud.offline.data.local.dao.StockMovementDao
import id.kasirzamrud.offline.data.local.entity.CategoryEntity
import id.kasirzamrud.offline.data.local.entity.ExpenseEntity
import id.kasirzamrud.offline.data.local.entity.HoldOrderEntity
import id.kasirzamrud.offline.data.local.entity.ProductEntity
import id.kasirzamrud.offline.data.local.entity.SaleItemEntity
import id.kasirzamrud.offline.data.local.entity.SaleTransactionEntity
import id.kasirzamrud.offline.data.local.entity.StockMovementEntity
import id.kasirzamrud.offline.data.local.entity.StoreSettingsEntity

@Database(
    entities = [
        CategoryEntity::class,
        ProductEntity::class,
        SaleTransactionEntity::class,
        SaleItemEntity::class,
        HoldOrderEntity::class,
        ExpenseEntity::class,
        StockMovementEntity::class,
        StoreSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PosDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun saleDao(): SaleDao
    abstract fun holdOrderDao(): HoldOrderDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun settingsDao(): SettingsDao

    /**
     * Memastikan seluruh jurnal WAL ditulis ke file .db utama sebelum backup disalin.
     */
    fun checkpointWal() {
        openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)"))
            .close()
    }

    companion object {
        const val DB_NAME = "kasir_zamrud_offline.db"

        @Volatile
        private var INSTANCE: PosDatabase? = null

        fun getInstance(context: Context): PosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PosDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun closeAndClearInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
