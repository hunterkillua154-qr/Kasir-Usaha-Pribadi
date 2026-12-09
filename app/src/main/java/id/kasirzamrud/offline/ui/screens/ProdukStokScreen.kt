package id.kasirzamrud.offline.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.kasirzamrud.offline.data.local.entity.CategoryEntity
import id.kasirzamrud.offline.data.local.entity.ProductEntity
import id.kasirzamrud.offline.ui.components.BentoCard
import id.kasirzamrud.offline.ui.components.ConfirmDeleteDialog
import id.kasirzamrud.offline.ui.theme.AlertAmber
import id.kasirzamrud.offline.ui.theme.AlertRed
import id.kasirzamrud.offline.ui.theme.EmeraldPrimary
import id.kasirzamrud.offline.ui.viewmodel.PosMainState
import id.kasirzamrud.offline.ui.viewmodel.PosViewModel
import id.kasirzamrud.offline.util.formatDateTimeId
import id.kasirzamrud.offline.util.formatRupiah
import java.util.UUID

@Composable
fun ProdukStokScreen(viewModel: PosViewModel, state: PosMainState) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var filterCatId by remember { mutableStateOf("semua") }
    var historyProductId by remember { mutableStateOf("semua") }

    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showProductForm by remember { mutableStateOf(false) }
    var stockAdjustTarget by remember { mutableStateOf<ProductEntity?>(null) }
    var deletingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    var showCategoryForm by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Produk") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Kategori") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Riwayat Stok") })
        }

        when (tabIndex) {
            0 -> {
                val list = state.products.filter { p ->
                    val matchCat = filterCatId == "semua" || p.categoryId == filterCatId
                    val matchSearch = search.isBlank() || p.name.contains(search, ignoreCase = true) || p.barcode.contains(search, ignoreCase = true)
                    matchCat && matchSearch
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                placeholder = { Text("Cari produk / barcode...") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    editingProduct = null
                                    showProductForm = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Text(" Produk")
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = filterCatId == "semua",
                                    onClick = { filterCatId = "semua" },
                                    label = { Text("Semua") }
                                )
                            }
                            items(state.categories) { cat ->
                                FilterChip(
                                    selected = filterCatId == cat.id,
                                    onClick = { filterCatId = cat.id },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                    }

                    items(list, key = { it.id }) { p ->
                        val catName = state.categories.find { it.id == p.categoryId }?.name ?: "Umum"
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!p.photoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = p.photoUri,
                                        contentDescription = p.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(catName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(p.name, style = MaterialTheme.typography.titleLarge)
                                    Text("Jual: ${formatRupiah(p.sellPrice)} · HPP: ${formatRupiah(p.costPrice)}")
                                    Text(
                                        text = if (p.stock == 0) "Habis (0 ${p.unit})" else "Stok: ${p.stock} ${p.unit}",
                                        fontWeight = FontWeight.SemiBold,
                                        color = when {
                                            p.stock == 0 -> AlertRed
                                            p.stock <= p.minStock -> AlertAmber
                                            else -> EmeraldPrimary
                                        }
                                    )
                                }
                                Row {
                                    OutlinedButton(onClick = { stockAdjustTarget = p }) { Text("Stok") }
                                    IconButton(onClick = {
                                        editingProduct = p
                                        showProductForm = true
                                    }) { Icon(Icons.Rounded.Edit, contentDescription = "Ubah") }
                                    IconButton(onClick = { deletingProduct = p }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = AlertRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = {
                                editingCategory = null
                                showCategoryForm = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Text(" Tambah Kategori")
                        }
                    }
                    items(state.categories, key = { it.id }) { c ->
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.titleLarge)
                                    Text(c.description, style = MaterialTheme.typography.bodyMedium)
                                }
                                Row {
                                    IconButton(onClick = {
                                        editingCategory = c
                                        showCategoryForm = true
                                    }) { Icon(Icons.Rounded.Edit, contentDescription = "Ubah") }
                                    IconButton(onClick = { deletingCategory = c }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = AlertRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val filteredMoves = if (historyProductId == "semua") {
                    state.stockMovements
                } else {
                    state.stockMovements.filter { it.productId == historyProductId }
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = historyProductId == "semua",
                                    onClick = { historyProductId = "semua" },
                                    label = { Text("Semua Produk") }
                                )
                            }
                            items(state.products) { prod ->
                                FilterChip(
                                    selected = historyProductId == prod.id,
                                    onClick = { historyProductId = prod.id },
                                    label = { Text(prod.name) }
                                )
                            }
                        }
                    }
                    items(filteredMoves, key = { it.id }) { m ->
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.productName, fontWeight = FontWeight.SemiBold)
                                    Text("${formatDateTimeId(m.createdAt)} · ${m.note}", style = MaterialTheme.typography.bodyMedium)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (m.delta >= 0) "+${m.delta}" else "${m.delta}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (m.delta >= 0) EmeraldPrimary else AlertRed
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

    if (showProductForm) {
        ProductFormDialog(
            existing = editingProduct,
            categories = state.categories,
            onDismiss = { showProductForm = false },
            onSave = {
                viewModel.saveProduct(it)
                showProductForm = false
            }
        )
    }

    stockAdjustTarget?.let { target ->
        var isRestock by remember { mutableStateOf(true) }
        var qtyText by remember { mutableStateOf("") }
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { stockAdjustTarget = null },
            title = { Text("Atur Stok: ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isRestock, onClick = { isRestock = true }, label = { Text("Restock (+)") })
                        FilterChip(selected = !isRestock, onClick = { isRestock = false }, label = { Text("Stok Akhir") })
                    }
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Jumlah (${target.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Catatan") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val qty = qtyText.toIntOrNull() ?: -1
                    if (qty >= 0) {
                        viewModel.adjustStock(target, isRestock, qty, noteText)
                        stockAdjustTarget = null
                    }
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { stockAdjustTarget = null }) { Text("Batal") } }
        )
    }

    if (showCategoryForm) {
        var name by remember { mutableStateOf(editingCategory?.name ?: "") }
        var desc by remember { mutableStateOf(editingCategory?.description ?: "") }
        AlertDialog(
            onDismissRequest = { showCategoryForm = false },
            title = { Text(if (editingCategory == null) "Tambah Kategori" else "Ubah Kategori") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Kategori") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Keterangan") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveCategory(name, desc, editingCategory?.id)
                        showCategoryForm = false
                    }
                }) { Text("Simpan") }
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
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var categoryId by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var sellPrice by remember { mutableStateOf(existing?.sellPrice?.toString() ?: "") }
    var costPrice by remember { mutableStateOf(existing?.costPrice?.toString() ?: "") }
    var stock by remember { mutableStateOf(existing?.stock?.toString() ?: "10") }
    var minStock by remember { mutableStateOf(existing?.minStock?.toString() ?: "5") }
    var unit by remember { mutableStateOf(existing?.unit ?: "pcs") }
    var barcode by remember { mutableStateOf(existing?.barcode ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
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
                        Text(if (photoUri == null) "Pilih Foto dari Galeri" else "Ganti Foto Produk")
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Produk") })
                if (categories.isNotEmpty()) {
                    Text("Kategori", style = MaterialTheme.typography.bodyMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { cat ->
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
                    onValueChange = { sellPrice = it },
                    label = { Text("Harga Jual (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = costPrice,
                    onValueChange = { costPrice = it },
                    label = { Text("Harga Modal HPP (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it },
                        label = { Text("Stok") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minStock,
                        onValueChange = { minStock = it },
                        label = { Text("Min. Stok") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Satuan") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("Barcode") }, modifier = Modifier.weight(1f))
                }
                errorMsg?.let { Text(it, color = AlertRed) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val sell = sellPrice.toLongOrNull() ?: -1L
                val cost = costPrice.toLongOrNull() ?: 0L
                val st = stock.toIntOrNull() ?: -1
                val minSt = minStock.toIntOrNull() ?: 0
                when {
                    name.isBlank() -> errorMsg = "Nama produk wajib diisi"
                    sell < 0 -> errorMsg = "Harga jual tidak boleh negatif"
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
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
