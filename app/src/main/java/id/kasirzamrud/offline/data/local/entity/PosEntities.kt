package id.kasirzamrud.offline.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Tabel kategori produk.
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Tabel produk usaha pribadi.
 */
@Entity(
    tableName = "products",
    indices = [Index("categoryId"), Index("barcode")]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val categoryId: String,
    val sellPrice: Long,
    val costPrice: Long,
    val stock: Int,
    val minStock: Int = 5,
    val unit: String = "pcs",
    val barcode: String = "",
    val photoUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Header transaksi penjualan. Nama pembeli hanya teks bebas (tanpa tabel pelanggan tetap).
 */
@Entity(tableName = "sale_transactions", indices = [Index("createdAt")])
data class SaleTransactionEntity(
    @PrimaryKey val id: String,
    val invoiceNumber: String,
    val createdAt: Long,
    val buyerName: String = "",
    val subtotal: Long,
    val discountType: String = "nominal", // "nominal" atau "persen"
    val discountValue: Long = 0L,
    val discountAmount: Long = 0L,
    val taxPercent: Double = 0.0,
    val taxAmount: Long = 0L,
    val totalAmount: Long,
    val totalCost: Long,
    val grossProfit: Long,
    val paymentMethod: String, // "Tunai", "QRIS", "Transfer", "Lainnya"
    val cashReceived: Long,
    val changeAmount: Long,
    val note: String = ""
)

/**
 * Rincian item per transaksi penjualan.
 */
@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("transactionId"), Index("productId")]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: String,
    val productId: String,
    val productName: String,
    val unit: String,
    val quantity: Int,
    val sellPrice: Long,
    val costPrice: Long,
    val note: String = "",
    val subtotal: Long
)

data class TransactionWithItems(
    @Embedded val transaction: SaleTransactionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "transactionId"
    )
    val items: List<SaleItemEntity>
)

/**
 * Pesanan disimpan sementara (Hold Order) untuk dilanjutkan nanti.
 */
@Entity(tableName = "hold_orders")
data class HoldOrderEntity(
    @PrimaryKey val id: String,
    val label: String,
    val buyerName: String,
    val itemsJson: String,
    val discountType: String,
    val discountValue: Long,
    val savedAt: Long
)

/**
 * Pengeluaran operasional usaha (belanja bahan, listrik, kemasan, dll).
 */
@Entity(tableName = "expenses", indices = [Index("dateMillis")])
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val amount: Long,
    val dateMillis: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Riwayat pergerakan stok per produk.
 */
@Entity(tableName = "stock_movements", indices = [Index("productId"), Index("createdAt")])
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val productName: String,
    val type: String, // "MASUK", "KELUAR_PENJUALAN", "KOREKSI", "BATAL_TRANSAKSI"
    val delta: Int,
    val stockAfter: Int,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Pengaturan profil usaha tunggal, pajak layanan, PIN opsional, dan tema.
 */
@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val storeName: String = "Atelier & Kedai Zamrud",
    val ownerName: String = "Pemilik Toko",
    val address: String = "Jl. Melati Indah No. 18",
    val phone: String = "0812-3456-7890",
    val logoUri: String? = null,
    val receiptFooter: String = "Terima kasih sudah berbelanja. Semoga hari Anda hangat!",
    val taxEnabled: Boolean = false,
    val taxPercent: Double = 10.0,
    val taxLabel: String = "Biaya Layanan",
    val pinEnabled: Boolean = false,
    val pinCode: String = "1234",
    val darkMode: Boolean = false
)
