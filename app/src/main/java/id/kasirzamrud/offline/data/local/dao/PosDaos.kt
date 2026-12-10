package id.kasirzamrud.offline.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import id.kasirzamrud.offline.data.local.entity.CategoryEntity
import id.kasirzamrud.offline.data.local.entity.ExpenseEntity
import id.kasirzamrud.offline.data.local.entity.HoldOrderEntity
import id.kasirzamrud.offline.data.local.entity.ProductEntity
import id.kasirzamrud.offline.data.local.entity.SaleItemEntity
import id.kasirzamrud.offline.data.local.entity.SaleTransactionEntity
import id.kasirzamrud.offline.data.local.entity.StockMovementEntity
import id.kasirzamrud.offline.data.local.entity.StoreSettingsEntity
import id.kasirzamrud.offline.data.local.entity.TransactionWithItems
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("UPDATE products SET stock = :newStock, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun updateStock(productId: String, newStock: Int, updatedAt: Long)

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<StockMovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: StockMovementEntity)

    @Query("DELETE FROM stock_movements")
    suspend fun deleteAll()
}

@Dao
interface SaleDao {
    @Transaction
    @Query("SELECT * FROM sale_transactions ORDER BY createdAt DESC")
    fun observeAllWithItems(): Flow<List<TransactionWithItems>>

    @Transaction
    @Query("SELECT * FROM sale_transactions WHERE id = :id LIMIT 1")
    suspend fun getWithItemsById(id: String): TransactionWithItems?

    @Query("SELECT invoiceNumber FROM sale_transactions WHERE invoiceNumber LIKE :prefix || '%'")
    suspend fun getInvoiceNumbersWithPrefix(prefix: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: SaleTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<SaleItemEntity>)

    @Update
    suspend fun updateTransaction(tx: SaleTransactionEntity)

    @Query("DELETE FROM sale_items WHERE transactionId = :txId")
    suspend fun deleteItemsByTransactionId(txId: String)

    @Query("DELETE FROM sale_transactions WHERE id = :txId")
    suspend fun deleteTransactionById(txId: String)

    @Query("DELETE FROM sale_transactions")
    suspend fun deleteAllTransactions()

    /**
     * Menyimpan transaksi penjualan secara atomik:
     * 1. Simpan header & rincian item
     * 2. Kurangi stok produk (validasi tidak boleh minus)
     * 3. Catat riwayat pergerakan stok
     */
    @Transaction
    suspend fun completeSaleAtomic(
        tx: SaleTransactionEntity,
        items: List<SaleItemEntity>,
        productDao: ProductDao,
        movementDao: StockMovementDao
    ) {
        insertTransaction(tx)
        insertItems(items)

        val now = System.currentTimeMillis()
        for (item in items) {
            val product = productDao.getById(item.productId) ?: continue
            val nextStock = (product.stock - item.quantity).coerceAtLeast(0)
            productDao.updateStock(product.id, nextStock, now)
            movementDao.insert(
                StockMovementEntity(
                    id = UUID.randomUUID().toString(),
                    productId = product.id,
                    productName = product.name,
                    type = "KELUAR_PENJUALAN",
                    delta = -item.quantity,
                    stockAfter = nextStock,
                    note = "Penjualan ${tx.invoiceNumber}",
                    createdAt = now
                )
            )
        }
    }

    /**
     * Membatalkan transaksi secara atomik dan mengembalikan stok produk.
     */
    @Transaction
    suspend fun cancelSaleAndRestoreStock(
        txId: String,
        productDao: ProductDao,
        movementDao: StockMovementDao
    ) {
        val full = getWithItemsById(txId) ?: return
        val now = System.currentTimeMillis()
        for (item in full.items) {
            val product = productDao.getById(item.productId) ?: continue
            val restoredStock = product.stock + item.quantity
            productDao.updateStock(product.id, restoredStock, now)
            movementDao.insert(
                StockMovementEntity(
                    id = UUID.randomUUID().toString(),
                    productId = product.id,
                    productName = product.name,
                    type = "BATAL_TRANSAKSI",
                    delta = item.quantity,
                    stockAfter = restoredStock,
                    note = "Pembatalan ${full.transaction.invoiceNumber}",
                    createdAt = now
                )
            )
        }
        deleteTransactionById(txId)
    }

    /**
     * Mengoreksi transaksi penjualan sekaligus menyesuaikan selisih stok secara atomik.
     */
    @Transaction
    suspend fun updateSaleAndReconcileStock(
        updatedTx: SaleTransactionEntity,
        newItems: List<SaleItemEntity>,
        productDao: ProductDao,
        movementDao: StockMovementDao
    ) {
        val oldFull = getWithItemsById(updatedTx.id)
        val now = System.currentTimeMillis()

        if (oldFull != null) {
            val oldQtyMap = oldFull.items.associate { it.productId to it.quantity }
            val newQtyMap = newItems.associate { it.productId to it.quantity }
            val allProductIds = (oldQtyMap.keys + newQtyMap.keys).distinct()

            for (pid in allProductIds) {
                val oldQty = oldQtyMap[pid] ?: 0
                val newQty = newQtyMap[pid] ?: 0
                val diffSold = newQty - oldQty
                if (diffSold != 0) {
                    val product = productDao.getById(pid) ?: continue
                    val nextStock = (product.stock - diffSold).coerceAtLeast(0)
                    productDao.updateStock(pid, nextStock, now)
                    movementDao.insert(
                        StockMovementEntity(
                            id = UUID.randomUUID().toString(),
                            productId = pid,
                            productName = product.name,
                            type = "KOREKSI",
                            delta = -diffSold,
                            stockAfter = nextStock,
                            note = "Koreksi ${updatedTx.invoiceNumber}",
                            createdAt = now
                        )
                    )
                }
            }
        }

        updateTransaction(updatedTx)
        deleteItemsByTransactionId(updatedTx.id)
        insertItems(newItems.map { it.copy(id = 0, transactionId = updatedTx.id) })
    }
}

@Dao
interface HoldOrderDao {
    @Query("SELECT * FROM hold_orders ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<HoldOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: HoldOrderEntity)

    @Query("DELETE FROM hold_orders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM hold_orders")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM store_settings WHERE id = 1 LIMIT 1")
    fun observe(): Flow<StoreSettingsEntity?>

    @Query("SELECT * FROM store_settings WHERE id = 1 LIMIT 1")
    suspend fun getOnce(): StoreSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: StoreSettingsEntity)
}
