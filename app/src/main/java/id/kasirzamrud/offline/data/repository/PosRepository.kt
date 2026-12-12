package id.kasirzamrud.offline.data.repository

import androidx.compose.runtime.Immutable
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import id.kasirzamrud.offline.data.local.PosDatabase
import id.kasirzamrud.offline.data.local.entity.CategoryEntity
import id.kasirzamrud.offline.data.local.entity.ExpenseEntity
import id.kasirzamrud.offline.data.local.entity.HoldOrderEntity
import id.kasirzamrud.offline.data.local.entity.ProductEntity
import id.kasirzamrud.offline.data.local.entity.SaleItemEntity
import id.kasirzamrud.offline.data.local.entity.SaleTransactionEntity
import id.kasirzamrud.offline.data.local.entity.StockMovementEntity
import id.kasirzamrud.offline.data.local.entity.StoreSettingsEntity
import id.kasirzamrud.offline.data.local.entity.TransactionWithItems
import id.kasirzamrud.offline.util.todayInvoicePrefix
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Immutable
data class CartLineDraft(
    val productId: String,
    val name: String,
    val unit: String,
    val sellPrice: Long,
    val costPrice: Long,
    val quantity: Int,
    val note: String = ""
)

class PosRepository(private val db: PosDatabase) {

    private val gson = Gson()

    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val products: Flow<List<ProductEntity>> = db.productDao().observeAll()
    val transactions: Flow<List<TransactionWithItems>> = db.saleDao().observeAllWithItems()
    val holdOrders: Flow<List<HoldOrderEntity>> = db.holdOrderDao().observeAll()
    val expenses: Flow<List<ExpenseEntity>> = db.expenseDao().observeAll()
    val stockMovements: Flow<List<StockMovementEntity>> = db.stockMovementDao().observeAll()
    val settings: Flow<StoreSettingsEntity?> = db.settingsDao().observe()

    suspend fun ensureDefaultSettings() {
        if (db.settingsDao().getOnce() == null) {
            db.settingsDao().upsert(StoreSettingsEntity())
        }
    }

    suspend fun saveSettings(settings: StoreSettingsEntity) {
        db.settingsDao().upsert(settings.copy(id = 1))
    }

    suspend fun saveCategory(category: CategoryEntity) {
        require(category.name.isNotBlank()) { "Nama kategori tidak boleh kosong" }
        db.categoryDao().upsert(category)
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        db.categoryDao().delete(category)
    }

    suspend fun saveProduct(product: ProductEntity) {
        require(product.name.isNotBlank()) { "Nama produk wajib diisi" }
        require(product.sellPrice >= 0) { "Harga jual tidak boleh negatif" }
        require(product.costPrice >= 0) { "Harga modal tidak boleh negatif" }
        require(product.stock >= 0) { "Stok tidak boleh minus" }
        db.productDao().upsert(product)
    }

    suspend fun deleteProduct(product: ProductEntity) {
        db.productDao().delete(product)
    }

    suspend fun findProductByBarcode(barcode: String): ProductEntity? {
        return db.productDao().findByBarcode(barcode.trim())
    }

    /**
     * Penambahan stok (restock) atau penyesuaian stok manual dengan catatan.
     */
    suspend fun adjustStock(
        product: ProductEntity,
        isRestock: Boolean,
        value: Int,
        note: String
    ) {
        require(value >= 0) { "Jumlah stok tidak boleh negatif" }
        val now = System.currentTimeMillis()
        val nextStock = if (isRestock) product.stock + value else value
        val delta = nextStock - product.stock
        db.productDao().updateStock(product.id, nextStock, now)
        db.stockMovementDao().insert(
            StockMovementEntity(
                id = UUID.randomUUID().toString(),
                productId = product.id,
                productName = product.name,
                type = if (isRestock) "MASUK" else "KOREKSI",
                delta = delta,
                stockAfter = nextStock,
                note = note.ifBlank { if (isRestock) "Stok masuk" else "Penyesuaian manual" },
                createdAt = now
            )
        )
    }

    suspend fun generateNextInvoiceNumber(): String {
        val prefix = todayInvoicePrefix()
        val existing = db.saleDao().getInvoiceNumbersWithPrefix(prefix)
        val maxSeq = existing.mapNotNull { inv ->
            inv.removePrefix(prefix).toIntOrNull()
        }.maxOrNull() ?: 0
        return prefix + (maxSeq + 1).toString().padStart(3, '0')
    }

    suspend fun checkoutSale(
        buyerName: String,
        items: List<CartLineDraft>,
        discountType: String,
        discountValue: Long,
        paymentMethod: String,
        cashReceived: Long,
        note: String,
        settings: StoreSettingsEntity,
        resumeHoldId: String? = null
    ): TransactionWithItems {
        require(items.isNotEmpty()) { "Keranjang masih kosong" }
        val now = System.currentTimeMillis()
        val txId = UUID.randomUUID().toString()
        val invoice = generateNextInvoiceNumber()

        val subtotal = items.sumOf { it.sellPrice * it.quantity }
        val totalCost = items.sumOf { it.costPrice * it.quantity }
        val discountAmount = if (discountType == "persen") {
            ((subtotal * discountValue.coerceIn(0L, 100L)) / 100L)
        } else {
            discountValue.coerceIn(0L, subtotal)
        }
        val afterDiscount = (subtotal - discountAmount).coerceAtLeast(0L)
        val taxPercent = if (settings.taxEnabled) settings.taxPercent else 0.0
        val taxAmount = if (settings.taxEnabled) kotlin.math.round(afterDiscount * taxPercent / 100.0).toLong() else 0L
        val totalAmount = afterDiscount + taxAmount
        val grossProfit = afterDiscount - totalCost
        val paidCash = if (paymentMethod == "Tunai") cashReceived else totalAmount
        val change = if (paymentMethod == "Tunai") (paidCash - totalAmount).coerceAtLeast(0L) else 0L

        val txEntity = SaleTransactionEntity(
            id = txId,
            invoiceNumber = invoice,
            createdAt = now,
            buyerName = buyerName.trim(),
            subtotal = subtotal,
            discountType = discountType,
            discountValue = discountValue,
            discountAmount = discountAmount,
            taxPercent = taxPercent,
            taxAmount = taxAmount,
            totalAmount = totalAmount,
            totalCost = totalCost,
            grossProfit = grossProfit,
            paymentMethod = paymentMethod,
            cashReceived = paidCash,
            changeAmount = change,
            note = note.trim()
        )

        val itemEntities = items.map {
            SaleItemEntity(
                transactionId = txId,
                productId = it.productId,
                productName = it.name,
                unit = it.unit,
                quantity = it.quantity,
                sellPrice = it.sellPrice,
                costPrice = it.costPrice,
                note = it.note.trim(),
                subtotal = it.sellPrice * it.quantity
            )
        }

        db.saleDao().completeSaleAtomic(
            tx = txEntity,
            items = itemEntities,
            productDao = db.productDao(),
            movementDao = db.stockMovementDao()
        )

        if (!resumeHoldId.isNullOrBlank()) {
            db.holdOrderDao().deleteById(resumeHoldId)
        }

        return TransactionWithItems(txEntity, itemEntities)
    }

    suspend fun updateSaleCorrection(
        updatedTx: SaleTransactionEntity,
        newItems: List<SaleItemEntity>
    ) {
        db.saleDao().updateSaleAndReconcileStock(
            updatedTx = updatedTx,
            newItems = newItems,
            productDao = db.productDao(),
            movementDao = db.stockMovementDao()
        )
    }

    suspend fun cancelSale(txId: String) {
        db.saleDao().cancelSaleAndRestoreStock(
            txId = txId,
            productDao = db.productDao(),
            movementDao = db.stockMovementDao()
        )
    }

    suspend fun saveHoldOrder(
        label: String,
        buyerName: String,
        items: List<CartLineDraft>,
        discountType: String,
        discountValue: Long
    ) {
        val entity = HoldOrderEntity(
            id = UUID.randomUUID().toString(),
            label = label,
            buyerName = buyerName,
            itemsJson = gson.toJson(items),
            discountType = discountType,
            discountValue = discountValue,
            savedAt = System.currentTimeMillis()
        )
        db.holdOrderDao().insert(entity)
    }

    fun parseHoldItems(json: String): List<CartLineDraft> {
        val type = object : TypeToken<List<CartLineDraft>>() {}.type
        return runCatching { gson.fromJson<List<CartLineDraft>>(json, type) }.getOrDefault(emptyList())
    }

    suspend fun deleteHoldOrder(id: String) {
        db.holdOrderDao().deleteById(id)
    }

    suspend fun saveExpense(expense: ExpenseEntity) {
        require(expense.title.isNotBlank()) { "Nama pengeluaran wajib diisi" }
        require(expense.amount > 0) { "Nominal pengeluaran harus lebih dari 0" }
        db.expenseDao().upsert(expense)
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        db.expenseDao().delete(expense)
    }

    /**
     * Mengosongkan seluruh data usaha (produk, kategori, transaksi, hold, stok, pengeluaran) tanpa menghapus profil & tema.
     */
    suspend fun clearAllBusinessData() {
        db.saleDao().deleteAllTransactions()
        db.holdOrderDao().deleteAll()
        db.stockMovementDao().deleteAll()
        db.productDao().deleteAll()
        db.categoryDao().deleteAll()
        db.expenseDao().deleteAll()
    }

    /**
     * Mengisi data contoh demo opsional agar pemilik bisa langsung mencoba aplikasi.
     */
    suspend fun loadSeedDemoData() {
        val now = System.currentTimeMillis()
        val c1 = CategoryEntity("cat-minuman", "Minuman Artisan", "Matcha dan kopi racikan harian", now)
        val c2 = CategoryEntity("cat-kue", "Kue & Pastry", "Kue potong buatan rumahan", now)
        val c3 = CategoryEntity("cat-kriya", "Kriya & Kemasan", "Pouch linen dan bingkisan", now)
        listOf(c1, c2, c3).forEach { db.categoryDao().upsert(it) }

        val p1 = ProductEntity("prod-matcha", "Es Matcha Ceremonial", "cat-minuman", 28000, 12000, 24, 6, "cup", "899100100101", null, now)
        val p2 = ProductEntity("prod-cake", "Kue Pistachio Layer", "cat-kue", 36000, 17000, 11, 5, "porsi", "899100100102", null, now)
        val p3 = ProductEntity("prod-pouch", "Pouch Linen Tali Emas", "cat-kriya", 45000, 22000, 4, 5, "pcs", "899100100103", null, now)
        val p4 = ProductEntity("prod-teh", "Teh Chamomile Toples", "cat-minuman", 54000, 27000, 0, 3, "toples", "899100100106", null, now)
        listOf(p1, p2, p3, p4).forEach { db.productDao().upsert(it) }

        db.expenseDao().upsert(
            ExpenseEntity(
                id = "exp-demo-1",
                title = "Belanja Susu Oat & Matcha",
                category = "Bahan Baku",
                amount = 145000,
                dateMillis = now,
                note = "Supplier pasar pagi",
                createdAt = now
            )
        )

        val prefix = todayInvoicePrefix(now)
        if (db.saleDao().getInvoiceNumbersWithPrefix(prefix).isEmpty()) {
            val txId = "tx-demo-1"
            val tx = SaleTransactionEntity(
                id = txId,
                invoiceNumber = prefix + "001",
                createdAt = now - 3_600_000L,
                buyerName = "Kak Rani",
                subtotal = 92000,
                discountType = "nominal",
                discountValue = 0,
                discountAmount = 0,
                taxPercent = 0.0,
                taxAmount = 0,
                totalAmount = 92000,
                totalCost = 41000,
                grossProfit = 51000,
                paymentMethod = "QRIS",
                cashReceived = 92000,
                changeAmount = 0,
                note = "Contoh transaksi demo"
            )
            val items = listOf(
                SaleItemEntity(
                    transactionId = txId,
                    productId = p1.id,
                    productName = p1.name,
                    unit = p1.unit,
                    quantity = 2,
                    sellPrice = p1.sellPrice,
                    costPrice = p1.costPrice,
                    note = "Es sedikit",
                    subtotal = p1.sellPrice * 2
                ),
                SaleItemEntity(
                    transactionId = txId,
                    productId = p2.id,
                    productName = p2.name,
                    unit = p2.unit,
                    quantity = 1,
                    sellPrice = p2.sellPrice,
                    costPrice = p2.costPrice,
                    note = "",
                    subtotal = p2.sellPrice
                )
            )
            db.saleDao().insertTransaction(tx)
            db.saleDao().insertItems(items)
        }
    }
}
