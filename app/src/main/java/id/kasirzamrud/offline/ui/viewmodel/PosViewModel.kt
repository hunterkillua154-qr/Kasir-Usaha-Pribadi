package id.kasirzamrud.offline.ui.viewmodel

import android.app.Application
import android.bluetooth.BluetoothDevice
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import id.kasirzamrud.offline.data.repository.CartLineDraft
import id.kasirzamrud.offline.data.repository.PosRepository
import id.kasirzamrud.offline.util.ExportAndPrinterHelper
import id.kasirzamrud.offline.util.buildReceiptText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Immutable
data class KasirUiState(
    val cart: List<CartLineDraft> = emptyList(),
    val buyerName: String = "",
    val discountType: String = "nominal",
    val discountInput: String = "",
    val paymentMethod: String = "Tunai",
    val cashInput: String = "",
    val note: String = "",
    val activeHoldId: String? = null,
    val lastCompletedTx: TransactionWithItems? = null
)

@Immutable
data class PosMainState(
    val settings: StoreSettingsEntity = StoreSettingsEntity(),
    val categories: List<CategoryEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val transactions: List<TransactionWithItems> = emptyList(),
    val holdOrders: List<HoldOrderEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val stockMovements: List<StockMovementEntity> = emptyList()
)

class PosViewModel(application: Application) : AndroidViewModel(application) {

    private val db = PosDatabase.getInstance(application)
    val repo = PosRepository(db)

    val mainState: StateFlow<PosMainState> = combine(
        repo.settings,
        repo.categories,
        repo.products,
        repo.transactions,
        repo.holdOrders,
        repo.expenses,
        repo.stockMovements
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        PosMainState(
            settings = (arr[0] as StoreSettingsEntity?) ?: StoreSettingsEntity(),
            categories = arr[1] as List<CategoryEntity>,
            products = arr[2] as List<ProductEntity>,
            transactions = arr[3] as List<TransactionWithItems>,
            holdOrders = arr[4] as List<HoldOrderEntity>,
            expenses = arr[5] as List<ExpenseEntity>,
            stockMovements = arr[6] as List<StockMovementEntity>
        )
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, PosMainState())

    private val _kasir = MutableStateFlow(KasirUiState())
    val kasir: StateFlow<KasirUiState> = _kasir.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repo.ensureDefaultSettings()
        }
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun unlockWithPin(pin: String): Boolean {
        val ok = pin == mainState.value.settings.pinCode
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun lockApp() {
        _isUnlocked.value = false
    }

    fun addToCart(product: ProductEntity) {
        if (product.stock <= 0) {
            _snackbarMessage.value = "Stok ${product.name} habis"
            return
        }
        val cur = _kasir.value.cart.toMutableList()
        val idx = cur.indexOfFirst { it.productId == product.id }
        if (idx >= 0) {
            val item = cur[idx]
            if (item.quantity >= product.stock) {
                _snackbarMessage.value = "Stok maksimal ${product.stock} ${product.unit}"
                return
            }
            cur[idx] = item.copy(quantity = item.quantity + 1)
        } else {
            cur.add(
                CartLineDraft(
                    productId = product.id,
                    name = product.name,
                    unit = product.unit,
                    sellPrice = product.sellPrice,
                    costPrice = product.costPrice,
                    quantity = 1
                )
            )
        }
        _kasir.value = _kasir.value.copy(cart = cur)
    }

    fun scanBarcodeAndAdd(code: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val found = repo.findProductByBarcode(code)
            if (found != null) {
                addToCart(found)
                _snackbarMessage.value = "${found.name} masuk ke keranjang"
            } else {
                _snackbarMessage.value = "Barcode $code tidak ditemukan"
            }
        }
    }

    fun updateCartQty(productId: String, delta: Int) {
        val product = mainState.value.products.find { it.id == productId }
        val next = _kasir.value.cart.mapNotNull { item ->
            if (item.productId != productId) item
            else {
                val qty = item.quantity + delta
                when {
                    qty <= 0 -> null
                    product != null && qty > product.stock -> {
                        _snackbarMessage.value = "Stok tersisa ${product.stock} ${product.unit}"
                        item
                    }
                    else -> item.copy(quantity = qty)
                }
            }
        }
        _kasir.value = _kasir.value.copy(cart = next)
    }

    fun updateCartItemNote(productId: String, note: String) {
        _kasir.value = _kasir.value.copy(
            cart = _kasir.value.cart.map {
                if (it.productId == productId) it.copy(note = note) else it
            }
        )
    }

    fun updateKasirFields(
        buyerName: String? = null,
        discountType: String? = null,
        discountInput: String? = null,
        paymentMethod: String? = null,
        cashInput: String? = null,
        note: String? = null
    ) {
        val c = _kasir.value
        _kasir.value = c.copy(
            buyerName = buyerName ?: c.buyerName,
            discountType = discountType ?: c.discountType,
            discountInput = discountInput ?: c.discountInput,
            paymentMethod = paymentMethod ?: c.paymentMethod,
            cashInput = cashInput ?: c.cashInput,
            note = note ?: c.note
        )
    }

    fun holdCurrentOrder() {
        val c = _kasir.value
        if (c.cart.isEmpty()) return
        val label = if (c.buyerName.isNotBlank()) "Pesanan ${c.buyerName}" else "Pesanan #${mainState.value.holdOrders.size + 1}"
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveHoldOrder(
                label = label,
                buyerName = c.buyerName,
                items = c.cart,
                discountType = c.discountType,
                discountValue = c.discountInput.toLongOrNull() ?: 0L
            )
            _kasir.value = KasirUiState()
            _snackbarMessage.value = "$label disimpan sementara"
        }
    }

    fun resumeHoldOrder(order: HoldOrderEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val items = repo.parseHoldItems(order.itemsJson)
            _kasir.value = KasirUiState(
                cart = items,
                buyerName = order.buyerName,
                discountType = order.discountType,
                discountInput = if (order.discountValue > 0) order.discountValue.toString() else "",
                activeHoldId = order.id
            )
        }
    }

    fun deleteHoldOrder(id: String) {
        viewModelScope.launch(Dispatchers.IO) { repo.deleteHoldOrder(id) }
    }

    fun checkout() {
        val c = _kasir.value
        if (c.cart.isEmpty()) return
        val settingsSnapshot = mainState.value.settings
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.checkoutSale(
                    buyerName = c.buyerName,
                    items = c.cart,
                    discountType = c.discountType,
                    discountValue = c.discountInput.toLongOrNull() ?: 0L,
                    paymentMethod = c.paymentMethod,
                    cashReceived = c.cashInput.toLongOrNull() ?: 0L,
                    note = c.note,
                    settings = settingsSnapshot,
                    resumeHoldId = c.activeHoldId
                )
            }.onSuccess { completed ->
                _kasir.value = KasirUiState(lastCompletedTx = completed)
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal menyimpan transaksi"
            }
        }
    }

    fun dismissReceiptModal() {
        _kasir.value = _kasir.value.copy(lastCompletedTx = null)
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repo.saveProduct(product) }
                .onSuccess { _snackbarMessage.value = "Produk disimpan" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteProduct(product)
            _snackbarMessage.value = "Produk dihapus"
        }
    }

    fun adjustStock(product: ProductEntity, isRestock: Boolean, value: Int, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repo.adjustStock(product, isRestock, value, note) }
                .onSuccess { _snackbarMessage.value = "Stok diperbarui" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun saveCategory(name: String, description: String, existingId: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.saveCategory(
                    CategoryEntity(
                        id = existingId ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        description = description.trim()
                    )
                )
            }.onSuccess { _snackbarMessage.value = "Kategori disimpan" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun deleteCategory(cat: CategoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteCategory(cat)
            _snackbarMessage.value = "Kategori dihapus"
        }
    }

    fun updateSaleCorrection(tx: SaleTransactionEntity, items: List<SaleItemEntity>) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateSaleCorrection(tx, items)
            _snackbarMessage.value = "Transaksi dikoreksi dan stok disesuaikan"
        }
    }

    fun cancelSale(txId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.cancelSale(txId)
            _snackbarMessage.value = "Transaksi dibatalkan dan stok dikembalikan"
        }
    }

    fun saveExpense(expense: ExpenseEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repo.saveExpense(expense) }
                .onSuccess { _snackbarMessage.value = "Pengeluaran dicatat" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteExpense(expense)
            _snackbarMessage.value = "Pengeluaran dihapus"
        }
    }

    fun saveSettings(settings: StoreSettingsEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveSettings(settings)
            _snackbarMessage.value = "Pengaturan disimpan"
        }
    }

    fun loadDemoSeed() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.loadSeedDemoData()
            _snackbarMessage.value = "Data contoh demo berhasil dimuat"
        }
    }

    fun clearAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearAllBusinessData()
            _kasir.value = KasirUiState()
            _snackbarMessage.value = "Seluruh data usaha berhasil dikosongkan"
        }
    }

    fun printToThermalBluetooth(device: BluetoothDevice, fullTx: TransactionWithItems) {
        val settingsSnapshot = mainState.value.settings
        viewModelScope.launch(Dispatchers.IO) {
            val text = buildReceiptText(fullTx, settingsSnapshot)
            ExportAndPrinterHelper.printThermal58mm(device, text)
                .onSuccess { _snackbarMessage.value = "Struk dikirim ke printer 58mm" }
                .onFailure { _snackbarMessage.value = "Gagal mencetak: ${it.message}" }
        }
    }

    fun backupDatabase(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            ExportAndPrinterHelper.backupDatabaseToUri(getApplication(), db, uri)
                .onSuccess { _snackbarMessage.value = "Backup database berhasil disimpan" }
                .onFailure { _snackbarMessage.value = "Backup gagal: ${it.message}" }
        }
    }

    fun restoreDatabase(uri: Uri, onRestored: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            ExportAndPrinterHelper.restoreDatabaseFromUri(getApplication(), uri)
                .onSuccess {
                    _snackbarMessage.value = "Restore berhasil! Memuat ulang aplikasi..."
                    withContext(Dispatchers.Main) {
                        onRestored()
                    }
                }
                .onFailure { _snackbarMessage.value = "Restore gagal: ${it.message}" }
        }
    }
}
