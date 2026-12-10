package id.kasirzamrud.offline.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import id.kasirzamrud.offline.data.local.entity.ProductEntity
import id.kasirzamrud.offline.data.local.entity.TransactionWithItems
import id.kasirzamrud.offline.ui.components.BentoCard
import id.kasirzamrud.offline.ui.components.EmptyStateBento
import id.kasirzamrud.offline.ui.theme.AlertAmber
import id.kasirzamrud.offline.ui.theme.AlertAmberDark
import id.kasirzamrud.offline.ui.theme.ChampagneGold
import id.kasirzamrud.offline.ui.theme.EmeraldDeep
import id.kasirzamrud.offline.ui.theme.EmeraldPrimary
import id.kasirzamrud.offline.ui.theme.LocalIsDarkTheme
import id.kasirzamrud.offline.ui.theme.MintSoft
import id.kasirzamrud.offline.ui.viewmodel.KasirUiState
import id.kasirzamrud.offline.ui.viewmodel.PosMainState
import id.kasirzamrud.offline.ui.viewmodel.PosViewModel
import id.kasirzamrud.offline.util.ExportAndPrinterHelper
import id.kasirzamrud.offline.util.buildReceiptText
import id.kasirzamrud.offline.util.formatRupiah
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

@Composable
fun KasirScreen(
    viewModel: PosViewModel,
    state: PosMainState,
    kasir: KasirUiState,
    bottomPadding: Dp = 112.dp,
    onOpenProduk: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val amberColor = if (isDark) AlertAmberDark else AlertAmber
    val isTablet = LocalConfiguration.current.screenWidthDp >= 720
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("semua") }
    var showScanner by remember { mutableStateOf(false) }
    var manualBarcode by remember { mutableStateOf("") }
    var showHoldDialog by remember { mutableStateOf(false) }
    var expandedNoteProductId by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showScanner = true
        else viewModel.showMessage("Izin kamera ditolak. Gunakan input barcode manual.")
    }

    val filteredProducts = remember(state.products, searchQuery, selectedCategoryId) {
        val q = searchQuery.trim().lowercase()
        state.products.filter { p ->
            val matchCat = selectedCategoryId == "semua" || p.categoryId == selectedCategoryId
            val matchQuery = q.isEmpty() || p.name.lowercase().contains(q) || p.barcode.lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    val cartQtyMap = remember(kasir.cart) {
        kasir.cart.associate { it.productId to it.quantity }
    }
    val totalCartItems = remember(kasir.cart) { kasir.cart.sumOf { it.quantity } }

    val subtotal = remember(kasir.cart) { kasir.cart.sumOf { it.sellPrice * it.quantity } }
    val discInput = kasir.discountInput.toLongOrNull() ?: 0L
    val discountAmount = remember(subtotal, kasir.discountType, discInput) {
        if (subtotal <= 0) 0L
        else if (kasir.discountType == "persen") (subtotal * discInput.coerceIn(0L, 100L)) / 100L
        else discInput.coerceIn(0L, subtotal)
    }
    val afterDiscount = (subtotal - discountAmount).coerceAtLeast(0L)
    val taxAmount = if (state.settings.taxEnabled) {
        kotlin.math.round(afterDiscount * state.settings.taxPercent / 100.0).toLong()
    } else 0L
    val totalAmount = afterDiscount + taxAmount
    val cashNum = if (kasir.paymentMethod == "Tunai") (kasir.cashInput.toLongOrNull() ?: 0L) else totalAmount
    val changeAmount = cashNum - totalAmount

    val headerSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Kasir Penjualan", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Ketuk produk untuk menambahkan ke keranjang belanja",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) showScanner = true else cameraLauncher.launch(Manifest.permission.CAMERA)
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan Barcode", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { showHoldDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tertahan (${state.holdOrders.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    val searchAndCategoryCard: @Composable () -> Unit = {
        BentoCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama produk atau ketik barcode...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == "semua",
                        onClick = { selectedCategoryId = "semua" },
                        label = { Text("Semua (${state.products.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(state.categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
    }

    val cartCard: @Composable () -> Unit = {
        BentoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Keranjang Belanja", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "$totalCartItems item dipilih",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (kasir.cart.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { viewModel.holdCurrentOrder() },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tahan")
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = ChampagneGold.copy(alpha = 0.3f)
            )

            if (kasir.cart.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Receipt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                    Text("Keranjang masih kosong", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Ketuk produk di atas untuk mulai melayani pembeli.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    kasir.cart.forEachIndexed { idx, item ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${formatRupiah(item.sellPrice)} / ${item.unit}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    formatRupiah(item.sellPrice * item.quantity),
                                    fontWeight = FontWeight.Bold,
                                    color = primaryAccent
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f))
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { viewModel.updateCartQty(item.productId, -1) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            "${item.quantity}",
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        IconButton(
                                            onClick = { viewModel.updateCartQty(item.productId, 1) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = {
                                            expandedNoteProductId = if (expandedNoteProductId == item.productId) null else item.productId
                                        }
                                    ) {
                                        Text(if (item.note.isNotBlank()) "Ubah Catatan" else "+ Catatan")
                                    }
                                    IconButton(
                                        onClick = { viewModel.updateCartQty(item.productId, -item.quantity) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus Item", tint = errorColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            if (item.note.isNotBlank() && expandedNoteProductId != item.productId) {
                                Text(
                                    "Catatan: ${item.note}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (expandedNoteProductId == item.productId) {
                                OutlinedTextField(
                                    value = item.note,
                                    onValueChange = { viewModel.updateCartItemNote(item.productId, it) },
                                    placeholder = { Text("Misal: tanpa gula, bungkus kado...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (idx < kasir.cart.lastIndex) {
                            HorizontalDivider(color = ChampagneGold.copy(alpha = 0.2f))
                        }
                    }

                    HorizontalDivider(color = ChampagneGold.copy(alpha = 0.35f))

                    OutlinedTextField(
                        value = kasir.buyerName,
                        onValueChange = { viewModel.updateKasirFields(buyerName = it) },
                        placeholder = { Text("Nama pembeli (opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = kasir.discountType == "nominal",
                            onClick = { viewModel.updateKasirFields(discountType = "nominal") },
                            label = { Text("Diskon Rp") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = kasir.discountType == "persen",
                            onClick = { viewModel.updateKasirFields(discountType = "persen") },
                            label = { Text("%") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                        OutlinedTextField(
                            value = kasir.discountInput,
                            onValueChange = { viewModel.updateKasirFields(discountInput = it.filter { ch -> ch.isDigit() }) },
                            placeholder = { Text(if (kasir.discountType == "persen") "0-100%" else "Nominal") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Ringkasan Subtotal, Diskon, Pajak & Total Bayar
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRupiah(subtotal), style = MaterialTheme.typography.bodyMedium)
                            }
                            if (discountAmount > 0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Diskon", style = MaterialTheme.typography.bodyMedium, color = errorColor)
                                    Text("-${formatRupiah(discountAmount)}", style = MaterialTheme.typography.bodyMedium, color = errorColor)
                                }
                            }
                            if (taxAmount > 0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${state.settings.taxLabel} (${state.settings.taxPercent.toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatRupiah(taxAmount), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = ChampagneGold.copy(alpha = 0.25f))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Bayar", style = MaterialTheme.typography.titleLarge, color = primaryAccent)
                                Text(formatRupiah(totalAmount), style = MaterialTheme.typography.titleLarge, color = primaryAccent)
                            }
                        }
                    }

                    // Metode Pembayaran dalam Grid 2x2 agar semua teks tampil penuh
                    Text("Metode Pembayaran", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Tunai" to "QRIS", "Transfer" to "Lainnya").forEach { (m1, m2) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(m1, m2).forEach { method ->
                                    val selected = kasir.paymentMethod == method
                                    OutlinedButton(
                                        onClick = { viewModel.updateKasirFields(paymentMethod = method) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.background,
                                            contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        ),
                                        border = BorderStroke(1.dp, if (selected) ChampagneGold else ChampagneGold.copy(alpha = 0.35f)),
                                        modifier = Modifier.weight(1f).height(42.dp)
                                    ) {
                                        Text(method, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    if (kasir.paymentMethod == "Tunai") {
                        OutlinedTextField(
                            value = kasir.cashInput,
                            onValueChange = { viewModel.updateKasirFields(cashInput = it.filter { ch -> ch.isDigit() }) },
                            label = { Text("Uang Diterima (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Pas" to totalAmount, "20rb" to 20_000L, "50rb" to 50_000L, "100rb" to 100_000L).forEach { (lbl, amt) ->
                                OutlinedButton(
                                    onClick = { viewModel.updateKasirFields(cashInput = amt.toString()) },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(lbl, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Kembalian", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (changeAmount >= 0) formatRupiah(changeAmount) else "Kurang ${formatRupiah(-changeAmount)}",
                                fontWeight = FontWeight.Bold,
                                color = if (changeAmount >= 0) primaryAccent else errorColor
                            )
                        }
                    }

                    OutlinedTextField(
                        value = kasir.note,
                        onValueChange = { viewModel.updateKasirFields(note = it) },
                        placeholder = { Text("Catatan transaksi (opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { viewModel.checkout() },
                        enabled = kasir.cart.isNotEmpty() && (kasir.paymentMethod != "Tunai" || cashNum >= totalAmount),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text(
                            "Selesaikan Pembayaran · ${formatRupiah(totalAmount)}",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (isTablet) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.weight(1.25f).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                headerSection()
                searchAndCategoryCard()
                if (state.products.isEmpty()) {
                    EmptyStateBento(
                        title = "Katalog Produk Masih Kosong",
                        subtitle = "Tambahkan produk terlebih dahulu di menu Produk.",
                        actionLabel = "Tambah Produk Pertama",
                        onAction = onOpenProduk
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredProducts, key = { it.id }) { p ->
                            val catName = state.categories.find { it.id == p.categoryId }?.name ?: "Umum"
                            KasirProductGridCard(
                                product = p,
                                categoryName = catName,
                                inCartQty = cartQtyMap[p.id] ?: 0,
                                primaryAccent = primaryAccent,
                                errorColor = errorColor,
                                amberColor = amberColor,
                                onTap = { viewModel.addToCart(p) }
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(0.9f)
                    .verticalScroll(rememberScrollState())
            ) {
                cartCard()
            }
        }
    } else {
        val productRows = remember(filteredProducts) { filteredProducts.chunked(2) }
        val cartItemIndex = 2 + (if (kasir.cart.isNotEmpty()) 1 else 0) + maxOf(1, productRows.size)

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { headerSection() }

            if (state.products.isEmpty()) {
                item {
                    EmptyStateBento(
                        title = "Katalog Produk Masih Kosong",
                        subtitle = "Tambahkan produk jualan Anda di menu Produk sebelum mencatat transaksi.",
                        actionLabel = "Tambah Produk Pertama",
                        onAction = onOpenProduk
                    )
                }
            } else {
                item { searchAndCategoryCard() }

                if (kasir.cart.isNotEmpty()) {
                    item {
                        Button(
                            onClick = {
                                scope.launch { listState.animateScrollToItem(cartItemIndex) }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text(
                                "Lihat Keranjang ($totalCartItems item · ${formatRupiah(totalAmount)}) ↓",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (filteredProducts.isEmpty()) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Tidak ada produk yang cocok dengan pencarian Anda.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(productRows) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val first = pair[0]
                            val cat1 = state.categories.find { it.id == first.categoryId }?.name ?: "Umum"
                            Box(modifier = Modifier.weight(1f)) {
                                KasirProductGridCard(
                                    product = first,
                                    categoryName = cat1,
                                    inCartQty = cartQtyMap[first.id] ?: 0,
                                    primaryAccent = primaryAccent,
                                    errorColor = errorColor,
                                    amberColor = amberColor,
                                    onTap = { viewModel.addToCart(first) }
                                )
                            }
                            if (pair.size > 1) {
                                val second = pair[1]
                                val cat2 = state.categories.find { it.id == second.categoryId }?.name ?: "Umum"
                                Box(modifier = Modifier.weight(1f)) {
                                    KasirProductGridCard(
                                        product = second,
                                        categoryName = cat2,
                                        inCartQty = cartQtyMap[second.id] ?: 0,
                                        primaryAccent = primaryAccent,
                                        errorColor = errorColor,
                                        amberColor = amberColor,
                                        onTap = { viewModel.addToCart(second) }
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                item { cartCard() }
            }
        }
    }

    // Dialog Kamera Barcode Offline + Input Manual
    if (showScanner) {
        AlertDialog(
            onDismissRequest = { showScanner = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Scan Barcode Produk (Offline)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OfflineBarcodeCameraView(
                        onDetected = { code ->
                            showScanner = false
                            viewModel.scanBarcodeAndAdd(code)
                        }
                    )
                    Text(
                        "Arahkan kamera ke barcode atau ketik kode barcode di bawah:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualBarcode,
                            onValueChange = { manualBarcode = it },
                            placeholder = { Text("Kode barcode") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (manualBarcode.isNotBlank()) {
                                    viewModel.scanBarcodeAndAdd(manualBarcode)
                                    manualBarcode = ""
                                    showScanner = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Cari", color = Color.White)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showScanner = false }) { Text("Tutup") }
            }
        )
    }

    // Dialog Hold Order
    if (showHoldDialog) {
        AlertDialog(
            onDismissRequest = { showHoldDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Pesanan Disimpan Sementara") },
            text = {
                if (state.holdOrders.isEmpty()) {
                    Text("Belum ada pesanan yang ditahan.")
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.holdOrders, key = { it.id }) { order ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(order.label, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                TextButton(onClick = {
                                    viewModel.resumeHoldOrder(order)
                                    showHoldDialog = false
                                }) { Text("Lanjutkan") }
                                IconButton(onClick = { viewModel.deleteHoldOrder(order.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = errorColor)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHoldDialog = false }) { Text("Tutup") } }
        )
    }

    // Modal Struk Digital
    kasir.lastCompletedTx?.let { completed ->
        ReceiptPreviewDialog(
            txWithItems = completed,
            state = state,
            viewModel = viewModel,
            onDismiss = { viewModel.dismissReceiptModal() }
        )
    }
}

@Composable
private fun KasirProductGridCard(
    product: ProductEntity,
    categoryName: String,
    inCartQty: Int,
    primaryAccent: Color,
    errorColor: Color,
    amberColor: Color,
    onTap: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val outOfStock = product.stock <= 0
    val lowStock = product.stock > 0 && product.stock <= product.minStock

    BentoCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (outOfStock) 0.58f else 1f),
        onClick = if (!outOfStock) onTap else null
    ) {
        if (!product.photoUri.isNullOrBlank()) {
            AsyncImage(
                model = product.photoUri,
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            if (isDark) listOf(Color(0xFF1B3728), Color(0xFF13261C))
                            else listOf(MintSoft, Color(0xFFFAF7F0))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    tint = primaryAccent.copy(alpha = 0.7f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = categoryName,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = product.name,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = ChampagneGold.copy(alpha = 0.25f))
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatRupiah(product.sellPrice),
                    color = primaryAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (outOfStock) "Habis" else "Stok ${product.stock} ${product.unit}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = when {
                        outOfStock -> errorColor
                        lowStock -> amberColor
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (inCartQty > 0) {
                Text(
                    text = "${inCartQty}x",
                    fontWeight = FontWeight.Bold,
                    color = ChampagneGold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun ReceiptPreviewDialog(
    txWithItems: TransactionWithItems,
    state: PosMainState,
    viewModel: PosViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showBluetoothPicker by remember { mutableStateOf(false) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (ExportAndPrinterHelper.isBluetoothEnabled(context)) {
                showBluetoothPicker = true
            } else {
                viewModel.showMessage("Aktifkan Bluetooth HP terlebih dahulu.")
            }
        } else {
            viewModel.showMessage("Izin Bluetooth diperlukan untuk mencetak ke printer 58mm.")
        }
    }

    val receiptText = remember(txWithItems, state.settings) {
        buildReceiptText(txWithItems, state.settings)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Struk ${txWithItems.transaction.invoiceNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = receiptText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            ExportAndPrinterHelper.shareText(
                                context,
                                "Struk ${txWithItems.transaction.invoiceNumber}",
                                receiptText
                            )
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Teks", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            ExportAndPrinterHelper.exportReceiptAsImageAndShare(
                                context,
                                txWithItems.transaction.invoiceNumber,
                                receiptText
                            )
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" PNG", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            ExportAndPrinterHelper.exportTextAsPdfAndShare(
                                context,
                                txWithItems.transaction.invoiceNumber,
                                "Struk ${state.settings.storeName}",
                                receiptText.lines()
                            )
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Text("PDF", fontSize = 12.sp)
                    }
                }
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val ok = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.BLUETOOTH_CONNECT
                            ) == PackageManager.PERMISSION_GRANTED
                            if (ok) {
                                if (ExportAndPrinterHelper.isBluetoothEnabled(context)) showBluetoothPicker = true
                                else viewModel.showMessage("Aktifkan Bluetooth HP terlebih dahulu.")
                            } else {
                                btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            }
                        } else {
                            if (ExportAndPrinterHelper.isBluetoothEnabled(context)) showBluetoothPicker = true
                            else viewModel.showMessage("Aktifkan Bluetooth HP terlebih dahulu.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, tint = Color.White)
                    Text(" Cetak Printer Thermal 58mm", color = Color.White)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Selesai") }
        }
    )

    if (showBluetoothPicker) {
        val devices = remember { ExportAndPrinterHelper.getPairedDevices(context) }
        AlertDialog(
            onDismissRequest = { showBluetoothPicker = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Pilih Printer Bluetooth 58mm") },
            text = {
                if (devices.isEmpty()) {
                    Text("Belum ada printer Bluetooth yang dipasangkan di Pengaturan Bluetooth HP.")
                } else {
                    Column {
                        devices.forEach { dev ->
                            TextButton(onClick = {
                                showBluetoothPicker = false
                                viewModel.printToThermalBluetooth(dev, txWithItems)
                            }) {
                                Text(dev.name ?: dev.address)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBluetoothPicker = false }) { Text("Tutup") }
            }
        )
    }
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
fun OfflineBarcodeCameraView(onDetected: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var handled by remember { mutableStateOf(false) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { scanner.close() }
            runCatching { executor.shutdown() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, ChampagneGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    runCatching {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analyzer = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { analysis ->
                                analysis.setAnalyzer(executor) { imageProxy ->
                                    val mediaImage = imageProxy.image
                                    if (mediaImage != null && !handled) {
                                        val img = InputImage.fromMediaImage(
                                            mediaImage,
                                            imageProxy.imageInfo.rotationDegrees
                                        )
                                        scanner.process(img)
                                            .addOnSuccessListener { barcodes ->
                                                val raw = barcodes.firstOrNull()?.rawValue
                                                if (!raw.isNullOrBlank() && !handled) {
                                                    handled = true
                                                    onDetected(raw)
                                                }
                                            }
                                            .addOnCompleteListener { imageProxy.close() }
                                    } else {
                                        imageProxy.close()
                                    }
                                }
                            }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analyzer
                        )
                    }
                }, ContextCompat.getMainExecutor(context))
                previewView
            }
        )
    }
}
