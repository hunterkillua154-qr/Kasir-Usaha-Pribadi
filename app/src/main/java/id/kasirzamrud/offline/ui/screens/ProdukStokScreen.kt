package id.kasirzamrud.offline.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlin.math.roundToLong
import id.kasirzamrud.offline.data.local.entity.CategoryEntity
import id.kasirzamrud.offline.data.local.entity.ProductEntity
import id.kasirzamrud.offline.ui.components.AppIcons
import id.kasirzamrud.offline.ui.components.BentoCard
import id.kasirzamrud.offline.ui.components.ConfirmDeleteDialog
import id.kasirzamrud.offline.ui.components.EmptyStateBento
import id.kasirzamrud.offline.ui.theme.AlertAmber
import id.kasirzamrud.offline.ui.theme.AlertAmberDark
import id.kasirzamrud.offline.ui.theme.ChampagneGold
import id.kasirzamrud.offline.ui.theme.EmeraldPrimary
import id.kasirzamrud.offline.ui.theme.LocalIsDarkTheme
import id.kasirzamrud.offline.ui.viewmodel.PosMainState
import id.kasirzamrud.offline.ui.viewmodel.PosViewModel
import id.kasirzamrud.offline.util.ExportAndPrinterHelper
import id.kasirzamrud.offline.util.formatDateTimeId
import id.kasirzamrud.offline.util.formatRupiah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun ProdukStokScreen(
    viewModel: PosViewModel,
    state: PosMainState,
    bottomPadding: Dp = 112.dp
) {
    val isDark = LocalIsDarkTheme.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val amberColor = if (isDark) AlertAmberDark else AlertAmber

    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var filterCatId by remember { mutableStateOf("semua") }
    var historyProductId by remember { mutableStateOf("semua") }

    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showProductForm by remember { mutableStateOf(false) }
    var prefillName by remember { mutableStateOf<String?>(null) }
    var prefillCostPrice by remember { mutableStateOf<Long?>(null) }
    var prefillSellPrice by remember { mutableStateOf<Long?>(null) }
    var showHppCalculator by remember { mutableStateOf(false) }
    var stockAdjustTarget by remember { mutableStateOf<ProductEntity?>(null) }
    var deletingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    var showCategoryForm by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val categoryNameMap = remember(state.categories) {
        state.categories.associate { it.id to it.name }
    }
    val prodListState = rememberLazyListState()
    val catListState = rememberLazyListState()
    val moveListState = rememberLazyListState()

    val filteredProducts = remember(state.products, search, filterCatId) {
        val q = search.trim()
        state.products.filter { p ->
            val matchCat = filterCatId == "semua" || p.categoryId == filterCatId
            val matchSearch = q.isEmpty() || p.name.contains(q, ignoreCase = true) || p.barcode.contains(q, ignoreCase = true)
            matchCat && matchSearch
        }
    }

    val filteredMoves = remember(state.stockMovements, historyProductId) {
        if (historyProductId == "semua") state.stockMovements
        else state.stockMovements.filter { it.productId == historyProductId }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Produk") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Kategori") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Riwayat Stok") })
        }

        Crossfade(
            targetState = tabIndex,
            animationSpec = tween(100),
            label = "produkTabFade"
        ) { currentSubTab ->
            when (currentSubTab) {
                0 -> {
                    LazyColumn(
                        state = prodListState,
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        editingProduct = null
                                        prefillName = null
                                        prefillCostPrice = null
                                        prefillSellPrice = null
                                        showProductForm = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Produk", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { showHppCalculator = true },
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(AppIcons.Calculate, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hitung HPP", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                placeholder = { Text("Cari produk atau barcode...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (search.isNotEmpty()) {
                                        IconButton(onClick = { search = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                singleLine = true
                            )
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = filterCatId == "semua",
                                    onClick = { filterCatId = "semua" },
                                    label = { Text("Semua") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            items(state.categories, key = { it.id }) { cat ->
                                FilterChip(
                                    selected = filterCatId == cat.id,
                                    onClick = { filterCatId = cat.id },
                                    label = { Text(cat.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    if (filteredProducts.isEmpty()) {
                        item {
                            EmptyStateBento(
                                title = "Belum Ada Produk",
                                subtitle = "Tambahkan produk pertama Anda beserta harga jual, HPP, dan stok awal.",
                                actionLabel = "Tambah Produk",
                                onAction = {
                                    editingProduct = null
                                    prefillCostPrice = null
                                    prefillSellPrice = null
                                    showProductForm = true
                                }
                            )
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { p ->
                            val catName = categoryNameMap[p.categoryId] ?: "Umum"
                            BentoCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!p.photoUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = p.photoUri,
                                            contentDescription = p.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(AppIcons.ShoppingBag, contentDescription = null, tint = primaryAccent)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(catName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(p.name, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            "Jual: ${formatRupiah(p.sellPrice)} · HPP: ${formatRupiah(p.costPrice)}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = if (p.stock == 0) "Habis (0 ${p.unit})" else "Stok: ${p.stock} ${p.unit}",
                                            fontWeight = FontWeight.SemiBold,
                                            color = when {
                                                p.stock == 0 -> errorColor
                                                p.stock <= p.minStock -> amberColor
                                                else -> primaryAccent
                                            }
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    color = ChampagneGold.copy(alpha = 0.25f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { stockAdjustTarget = p },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Atur Stok")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            editingProduct = p
                                            prefillCostPrice = null
                                            prefillSellPrice = null
                                            showProductForm = true
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Ubah", modifier = Modifier.size(16.dp))
                                        Text(" Ubah")
                                    }
                                    OutlinedButton(
                                        onClick = { deletingProduct = p },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = errorColor, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
                1 -> {
                    LazyColumn(
                        state = catListState,
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    item {
                        Button(
                            onClick = {
                                editingCategory = null
                                showCategoryForm = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                            Text(" Tambah Kategori", color = Color.White)
                        }
                    }
                    if (state.categories.isEmpty()) {
                        item {
                            EmptyStateBento(
                                title = "Belum Ada Kategori",
                                subtitle = "Kelompokkan produk agar lebih mudah ditemukan di layar kasir.",
                                actionLabel = "Tambah Kategori",
                                onAction = {
                                    editingCategory = null
                                    showCategoryForm = true
                                }
                            )
                        }
                    } else {
                        items(state.categories, key = { it.id }) { c ->
                            BentoCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.name, style = MaterialTheme.typography.titleLarge)
                                        if (c.description.isNotBlank()) {
                                            Text(
                                                c.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingCategory = c
                                            showCategoryForm = true
                                        }) { Icon(Icons.Rounded.Edit, contentDescription = "Ubah") }
                                        IconButton(onClick = { deletingCategory = c }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = errorColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
                else -> {
                    LazyColumn(
                        state = moveListState,
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = historyProductId == "semua",
                                    onClick = { historyProductId = "semua" },
                                    label = { Text("Semua Produk") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            items(state.products, key = { it.id }) { prod ->
                                FilterChip(
                                    selected = historyProductId == prod.id,
                                    onClick = { historyProductId = prod.id },
                                    label = { Text(prod.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                    if (filteredMoves.isEmpty()) {
                        item {
                            EmptyStateBento(
                                title = "Belum Ada Riwayat Stok",
                                subtitle = "Setiap penjualan, restock, atau pembatalan transaksi akan tercatat di sini."
                            )
                        }
                    } else {
                        items(filteredMoves, key = { it.id }) { m ->
                            BentoCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.productName, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${formatDateTimeId(m.createdAt)} · ${m.note}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (m.delta >= 0) "+${m.delta}" else "${m.delta}",
                                            fontWeight = FontWeight.Bold,
                                            color = if (m.delta >= 0) primaryAccent else errorColor
                                        )
                                        Text("Sisa: ${m.stockAfter}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showProductForm) {
        ProductFormDialog(
            existing = editingProduct,
            categories = state.categories,
            initialName = prefillName,
            initialCostPrice = prefillCostPrice,
            initialSellPrice = prefillSellPrice,
            onDismiss = {
                showProductForm = false
                prefillName = null
                prefillCostPrice = null
                prefillSellPrice = null
            },
            onSave = {
                viewModel.saveProduct(it)
                showProductForm = false
                prefillName = null
                prefillCostPrice = null
                prefillSellPrice = null
            }
        )
    }

    if (showHppCalculator) {
        HppCalculatorDialog(
            onDismiss = { showHppCalculator = false },
            onUseForProduct = { simName, hppPerUnit, suggestedSellPrice ->
                showHppCalculator = false
                editingProduct = null
                prefillName = simName.trim().ifBlank { null }
                prefillCostPrice = hppPerUnit
                prefillSellPrice = suggestedSellPrice
                showProductForm = true
            }
        )
    }

    stockAdjustTarget?.let { target ->
        var isRestock by remember { mutableStateOf(true) }
        var qtyText by remember { mutableStateOf("") }
        var noteText by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { stockAdjustTarget = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Atur Stok: ${target.name}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Stok saat ini: ${target.stock} ${target.unit}", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isRestock, onClick = { isRestock = true }, label = { Text("Restock (+)") })
                        FilterChip(selected = !isRestock, onClick = { isRestock = false }, label = { Text("Stok Akhir") })
                    }
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { ch -> ch.isDigit() }; err = null },
                        label = { Text("Jumlah (${target.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Catatan") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = errorColor, style = MaterialTheme.typography.bodyMedium) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = qtyText.toIntOrNull()
                        if (qty == null || qty < 0) {
                            err = "Masukkan jumlah stok yang valid (0 atau lebih)."
                        } else {
                            viewModel.adjustStock(target, isRestock, qty, noteText)
                            stockAdjustTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text("Simpan", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { stockAdjustTarget = null }) { Text("Batal") } }
        )
    }

    if (showCategoryForm) {
        var name by remember { mutableStateOf(editingCategory?.name ?: "") }
        var desc by remember { mutableStateOf(editingCategory?.description ?: "") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCategoryForm = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (editingCategory == null) "Tambah Kategori" else "Ubah Kategori") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; err = null },
                        label = { Text("Nama Kategori") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Keterangan") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = errorColor, style = MaterialTheme.typography.bodyMedium) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            err = "Nama kategori wajib diisi."
                        } else {
                            viewModel.saveCategory(name, desc, editingCategory?.id)
                            showCategoryForm = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text("Simpan", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showCategoryForm = false }) { Text("Batal") } }
        )
    }

    deletingProduct?.let { p ->
        ConfirmDeleteDialog(
            title = "Hapus Produk?",
            message = "Anda yakin ingin menghapus ${p.name}?",
            onConfirm = {
                viewModel.deleteProduct(p)
                deletingProduct = null
            },
            onDismiss = { deletingProduct = null }
        )
    }

    deletingCategory?.let { c ->
        ConfirmDeleteDialog(
            title = "Hapus Kategori?",
            message = "Kategori ${c.name} akan dihapus.",
            onConfirm = {
                viewModel.deleteCategory(c)
                deletingCategory = null
            },
            onDismiss = { deletingCategory = null }
        )
    }
}

@Composable
private fun ProductFormDialog(
    existing: ProductEntity?,
    categories: List<CategoryEntity>,
    initialName: String? = null,
    initialCostPrice: Long? = null,
    initialSellPrice: Long? = null,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    val context = LocalContext.current
    val errorColor = MaterialTheme.colorScheme.error
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(existing?.name ?: initialName ?: "") }
    var categoryId by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var sellPrice by remember { mutableStateOf(existing?.sellPrice?.toString() ?: initialSellPrice?.toString() ?: "") }
    var costPrice by remember { mutableStateOf(existing?.costPrice?.toString() ?: initialCostPrice?.toString() ?: "") }
    var stock by remember { mutableStateOf(existing?.stock?.toString() ?: "10") }
    var minStock by remember { mutableStateOf(existing?.minStock?.toString() ?: "5") }
    var unit by remember { mutableStateOf(existing?.unit ?: "pcs") }
    var barcode by remember { mutableStateOf(existing?.barcode ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val savedPath = ExportAndPrinterHelper.copyUriToInternalFile(context, uri, "prod")
                withContext(Dispatchers.Main) {
                    photoUri = savedPath ?: uri.toString()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "Tambah Produk" else "Ubah Produk") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Pratinjau Foto",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Text(if (photoUri == null) "Pilih Foto Galeri" else "Ganti Foto")
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Nama Produk") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (categories.isNotEmpty()) {
                    Text("Kategori", style = MaterialTheme.typography.bodyMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = sellPrice,
                    onValueChange = { sellPrice = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                    label = { Text("Harga Jual (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costPrice,
                    onValueChange = { costPrice = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                    label = { Text("Harga Modal HPP (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                        label = { Text("Stok") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minStock,
                        onValueChange = { minStock = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Min. Stok") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Satuan") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("Barcode") }, modifier = Modifier.weight(1f))
                }
                errorMsg?.let { Text(it, color = errorColor) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sell = sellPrice.toLongOrNull() ?: -1L
                    val cost = costPrice.toLongOrNull() ?: 0L
                    val st = stock.toIntOrNull() ?: -1
                    val minSt = minStock.toIntOrNull() ?: 0
                    when {
                        name.isBlank() -> errorMsg = "Nama produk wajib diisi"
                        sell < 0 -> errorMsg = "Harga jual wajib diisi dan tidak negatif"
                        cost < 0 -> errorMsg = "Harga modal tidak boleh negatif"
                        st < 0 -> errorMsg = "Stok tidak boleh minus"
                        else -> onSave(
                            ProductEntity(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                name = name.trim(),
                                categoryId = categoryId.ifBlank { "umum" },
                                sellPrice = sell,
                                costPrice = cost,
                                stock = st,
                                minStock = minSt.coerceAtLeast(0),
                                unit = unit.ifBlank { "pcs" },
                                barcode = barcode.trim(),
                                photoUri = photoUri
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("Simpan", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

private data class HppIngredientDraft(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val buyPrice: String = "",
    val packQty: String = "1",
    val usedQty: String = "1"
)

@Composable
private fun HppCalculatorDialog(
    onDismiss: () -> Unit,
    onUseForProduct: (name: String, hppPerUnit: Long, sellPrice: Long) -> Unit
) {
    val primaryAccent = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    var productLabel by remember { mutableStateOf("") }
    var ingredients by remember {
        mutableStateOf(
            listOf(HppIngredientDraft(name = "Bahan 1"))
        )
    }
    var packagingCost by remember { mutableStateOf("") }
    var operationalCost by remember { mutableStateOf("") }
    var yieldCount by remember { mutableStateOf("1") }
    var marginPercent by remember { mutableStateOf("40") }
    var customSellInput by remember { mutableStateOf("") }

    val ingredientCosts = remember(ingredients) {
        ingredients.map { item ->
            val price = item.buyPrice.toDoubleOrNull() ?: 0.0
            val pack = (item.packQty.replace(',', '.').toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)
            val used = (item.usedQty.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
            ((price / pack) * used).roundToLong().coerceAtLeast(0L)
        }
    }
    val totalIngredients = ingredientCosts.sum()
    val pkgLong = packagingCost.toLongOrNull() ?: 0L
    val opsLong = operationalCost.toLongOrNull() ?: 0L
    val totalBatchModal = totalIngredients + pkgLong + opsLong
    val yieldQty = (yieldCount.toIntOrNull() ?: 1).coerceAtLeast(1)
    val hppPerUnit = (totalBatchModal.toDouble() / yieldQty).roundToLong()

    val marginPct = (marginPercent.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val recommendedSell = (hppPerUnit * (1.0 + marginPct / 100.0)).roundToLong()
    val effectiveSell = customSellInput.toLongOrNull() ?: recommendedSell
    val profitPerUnit = effectiveSell - hppPerUnit
    val actualMarginPct = if (hppPerUnit > 0) (profitPerUnit.toDouble() / hppPerUnit * 100.0) else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text("Kalkulator Simulasi HPP", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Hitung modal bahan, biaya lain, dan tentukan harga jual.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = productLabel,
                    onValueChange = { productLabel = it },
                    label = { Text("Nama Produk (Simulasi)") },
                    placeholder = { Text("Misal: Es Teh Jumbo / Mie Chili Oil") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("1. Rincian Bahan Baku", fontWeight = FontWeight.SemiBold, color = primaryAccent)

                ingredients.forEachIndexed { idx, item ->
                    val itemCost = ingredientCosts.getOrElse(idx) { 0L }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = item.name,
                                    onValueChange = { v ->
                                        ingredients = ingredients.toMutableList().also { list ->
                                            list[idx] = item.copy(name = v)
                                        }
                                    },
                                    label = { Text("Nama Bahan") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                if (ingredients.size > 1) {
                                    IconButton(
                                        onClick = {
                                            ingredients = ingredients.filterIndexed { i, _ -> i != idx }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus Bahan", tint = errorColor)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = item.buyPrice,
                                onValueChange = { v ->
                                    ingredients = ingredients.toMutableList().also { list ->
                                        list[idx] = item.copy(buyPrice = v.filter { ch -> ch.isDigit() })
                                    }
                                },
                                label = { Text("Harga Beli Total (Rp)") },
                                placeholder = { Text("Misal: 15000") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = item.packQty,
                                    onValueChange = { v ->
                                        ingredients = ingredients.toMutableList().also { list ->
                                            list[idx] = item.copy(packQty = v)
                                        }
                                    },
                                    label = { Text("Isi Beli") },
                                    placeholder = { Text("1000") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = item.usedQty,
                                    onValueChange = { v ->
                                        ingredients = ingredients.toMutableList().also { list ->
                                            list[idx] = item.copy(usedQty = v)
                                        }
                                    },
                                    label = { Text("Terpakai") },
                                    placeholder = { Text("50") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                "Biaya bahan: ${formatRupiah(itemCost)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryAccent
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        ingredients = ingredients + HppIngredientDraft(name = "Bahan ${ingredients.size + 1}")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah Bahan")
                }

                HorizontalDivider(color = ChampagneGold.copy(alpha = 0.25f))
                Text("2. Biaya Lainnya & Hasil Produksi", fontWeight = FontWeight.SemiBold, color = primaryAccent)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = packagingCost,
                        onValueChange = { packagingCost = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Kemasan (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = operationalCost,
                        onValueChange = { operationalCost = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Gas/Listrik/Lain") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yieldCount,
                        onValueChange = { yieldCount = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Jadi (Porsi/Unit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = marginPercent,
                        onValueChange = {
                            marginPercent = it
                            customSellInput = ""
                        },
                        label = { Text("Target Untung (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("25", "40", "50", "75", "100").forEach { pct ->
                        item {
                            FilterChip(
                                selected = marginPercent == pct && customSellInput.isEmpty(),
                                onClick = {
                                    marginPercent = pct
                                    customSellInput = ""
                                },
                                label = { Text("+$pct%") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customSellInput,
                    onValueChange = { customSellInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Harga Jual Uji Coba (Rp, opsional)") },
                    placeholder = { Text("Otomatis: ${formatRupiah(recommendedSell)}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Bahan + Biaya Lain")
                            Text(formatRupiah(totalBatchModal), fontWeight = FontWeight.SemiBold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("HPP per Unit ($yieldQty unit)")
                            Text(formatRupiah(hppPerUnit), fontWeight = FontWeight.Bold, color = primaryAccent)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Harga Jual Disarankan")
                            Text(formatRupiah(effectiveSell), fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Estimasi Laba / Unit")
                            Text(
                                "${formatRupiah(profitPerUnit)} (${actualMarginPct.toInt()}%)",
                                fontWeight = FontWeight.Bold,
                                color = if (profitPerUnit >= 0) primaryAccent else errorColor
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onUseForProduct(productLabel, hppPerUnit, effectiveSell) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Pakai ke + Produk", color = Color.White)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        productLabel = ""
                        ingredients = listOf(HppIngredientDraft(name = "Bahan 1"))
                        packagingCost = ""
                        operationalCost = ""
                        yieldCount = "1"
                        marginPercent = "40"
                        customSellInput = ""
                    }
                ) { Text("Reset") }
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        }
    )
}
