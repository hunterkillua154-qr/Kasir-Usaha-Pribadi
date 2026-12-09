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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import id.kasirzamrud.offline.ui.components.BentoCard
import id.kasirzamrud.offline.ui.theme.AlertRed
import id.kasirzamrud.offline.ui.theme.ChampagneGold
import id.kasirzamrud.offline.ui.theme.EmeraldPrimary
import id.kasirzamrud.offline.ui.viewmodel.PosViewModel
import id.kasirzamrud.offline.util.ExportAndPrinterHelper
import id.kasirzamrud.offline.util.buildReceiptText
import id.kasirzamrud.offline.util.formatRupiah
import java.util.concurrent.Executors

@Composable
fun KasirScreen(
    viewModel: PosViewModel,
    state: id.kasirzamrud.offline.ui.viewmodel.PosMainState,
    kasir: id.kasirzamrud.offline.ui.viewmodel.KasirUiState
) {
    val context = LocalContext.current
    val isTablet = LocalConfiguration.current.screenWidthDp >= 720
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("semua") }
    var showScanner by remember { mutableStateOf(false) }
    var showHoldDialog by remember { mutableStateOf(false) }
    var showBluetoothPicker by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showScanner = true
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showBluetoothPicker = true
    }

    val filteredProducts = remember(state.products, searchQuery, selectedCategoryId) {
        state.products.filter { p ->
            val matchCat = selectedCategoryId == "semua" || p.categoryId == selectedCategoryId
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() || p.name.lowercase().contains(q) || p.barcode.lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    val subtotal = kasir.cart.sumOf { it.sellPrice * it.quantity }
    val discInput = kasir.discountInput.toLongOrNull() ?: 0L
    val discountAmount = if (kasir.discountType == "persen") {
        (subtotal * discInput.coerceIn(0L, 100L)) / 100L
    } else {
        discInput.coerceIn(0L, subtotal)
    }
    val afterDiscount = (subtotal - discountAmount).coerceAtLeast(0L)
    val taxAmount = if (state.settings.taxEnabled) {
        kotlin.math.round(afterDiscount * state.settings.taxPercent / 100.0).toLong()
    } else 0L
    val totalAmount = afterDiscount + taxAmount
    val cashNum = if (kasir.paymentMethod == "Tunai") (kasir.cashInput.toLongOrNull() ?: 0L) else totalAmount
    val changeAmount = cashNum - totalAmount

    val productPane: @Composable (Modifier) -> Unit = { mod ->
        Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari produk / barcode...") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) showScanner = true else cameraLauncher.launch(Manifest.permission.CAMERA)
                    },
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan")
                }
                OutlinedButton(
                    onClick = { showHoldDialog = true },
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("Tahan (${state.holdOrders.size})")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == "semua",
                        onClick = { selectedCategoryId = "semua" },
                        label = { Text("Semua") }
                    )
                }
                items(state.categories) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(cat.name) }
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredProducts, key = { it.id }) { p ->
                    BentoCard(
                        onClick = if (p.stock > 0) ({ viewModel.addToCart(p) }) else null
                    ) {
                        if (!p.photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = p.photoUri,
                                contentDescription = p.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 2)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatRupiah(p.sellPrice),
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (p.stock == 0) "Habis" else "Stok: ${p.stock} ${p.unit}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (p.stock == 0) AlertRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    val cartPane: @Composable (Modifier) -> Unit = { mod ->
        BentoCard(modifier = mod) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Keranjang (${kasir.cart.sumOf { it.quantity }})", style = MaterialTheme.typography.titleLarge)
                if (kasir.cart.isNotEmpty()) {
                    TextButton(onClick = { viewModel.holdCurrentOrder() }) {
                        Icon(Icons.Rounded.PauseCircle, contentDescription = null)
                        Text(" Simpan Sementara")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTablet) 220.dp else 160.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(kasir.cart, key = { it.productId }) { item ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.SemiBold)
                                Text(formatRupiah(item.sellPrice * item.quantity), color = EmeraldPrimary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.updateCartQty(item.productId, -1) }) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Kurangi")
                                }
                                Text("${item.quantity}", fontWeight = FontWeight.Bold)
                                IconButton(onClick = { viewModel.updateCartQty(item.productId, 1) }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Tambah")
                                }
                            }
                        }
                        OutlinedTextField(
                            value = item.note,
                            onValueChange = { viewModel.updateCartItemNote(item.productId, it) },
                            placeholder = { Text("Catatan item (opsional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ChampagneGold.copy(alpha = 0.35f))

            OutlinedTextField(
                value = kasir.buyerName,
                onValueChange = { viewModel.updateKasirFields(buyerName = it) },
                placeholder = { Text("Nama pembeli (opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = kasir.discountType == "nominal",
                    onClick = { viewModel.updateKasirFields(discountType = "nominal") },
                    label = { Text("Diskon Rp") }
                )
                FilterChip(
                    selected = kasir.discountType == "persen",
                    onClick = { viewModel.updateKasirFields(discountType = "persen") },
                    label = { Text("Diskon %") }
                )
                OutlinedTextField(
                    value = kasir.discountInput,
                    onValueChange = { viewModel.updateKasirFields(discountInput = it) },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            // Rincian Subtotal, Diskon, Pajak
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
                    Text(formatRupiah(subtotal), style = MaterialTheme.typography.bodyMedium)
                }
                if (discountAmount > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Diskon", style = MaterialTheme.typography.bodyMedium, color = AlertRed)
                        Text("-${formatRupiah(discountAmount)}", style = MaterialTheme.typography.bodyMedium, color = AlertRed)
                    }
                }
                if (taxAmount > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${state.settings.taxLabel} (${state.settings.taxPercent.toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                        Text(formatRupiah(taxAmount), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("Tunai", "QRIS", "Transfer", "Lainnya")) { method ->
                    FilterChip(
                        selected = kasir.paymentMethod == method,
                        onClick = { viewModel.updateKasirFields(paymentMethod = method) },
                        label = { Text(method) }
                    )
                }
            }

            if (kasir.paymentMethod == "Tunai") {
                OutlinedTextField(
                    value = kasir.cashInput,
                    onValueChange = { viewModel.updateKasirFields(cashInput = it) },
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
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(4.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(lbl)
                        }
                    }
                }
                Text(
                    text = if (changeAmount >= 0) "Kembalian: ${formatRupiah(changeAmount)}" else "Kurang: ${formatRupiah(-changeAmount)}",
                    fontWeight = FontWeight.Bold,
                    color = if (changeAmount >= 0) EmeraldPrimary else AlertRed
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = { viewModel.checkout() },
                enabled = kasir.cart.isNotEmpty() && (kasir.paymentMethod != "Tunai" || cashNum >= totalAmount),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Bayar ${formatRupiah(totalAmount)}")
            }
        }
    }

    if (isTablet) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            productPane(Modifier.weight(1.2f).fillMaxSize())
            cartPane(Modifier.weight(0.9f))
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            productPane(Modifier.weight(1f).fillMaxWidth())
            cartPane(Modifier.fillMaxWidth())
        }
    }

    // Dialog Kamera Barcode Offline (CameraX + ML Kit Bundled)
    if (showScanner) {
        AlertDialog(
            onDismissRequest = { showScanner = false },
            title = { Text("Scan Barcode Produk") },
            text = {
                OfflineBarcodeCameraView(
                    onDetected = { code ->
                        showScanner = false
                        viewModel.scanBarcodeAndAdd(code)
                    }
                )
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
            title = { Text("Pesanan Disimpan Sementara") },
            text = {
                if (state.holdOrders.isEmpty()) {
                    Text("Belum ada pesanan yang ditahan.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.holdOrders) { order ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(order.label, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    viewModel.resumeHoldOrder(order)
                                    showHoldDialog = false
                                }) { Text("Lanjutkan") }
                                IconButton(onClick = { viewModel.deleteHoldOrder(order.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = AlertRed)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHoldDialog = false }) { Text("Tutup") } }
        )
    }

    // Modal Struk Digital: Bagikan Teks / Gambar PNG / PDF + Cetak Thermal Bluetooth 58mm
    kasir.lastCompletedTx?.let { completed ->
        val receiptText = remember(completed, state.settings) {
            buildReceiptText(completed, state.settings)
        }
        AlertDialog(
            onDismissRequest = { viewModel.dismissReceiptModal() },
            title = { Text("Struk ${completed.transaction.invoiceNumber}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(receiptText, fontFamily = FontFamily.Monospace)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                ExportAndPrinterHelper.shareText(
                                    context,
                                    "Struk ${completed.transaction.invoiceNumber}",
                                    receiptText
                                )
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Text(" Teks")
                        }
                        OutlinedButton(
                            onClick = {
                                ExportAndPrinterHelper.exportReceiptAsImageAndShare(
                                    context,
                                    completed.transaction.invoiceNumber,
                                    receiptText
                                )
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null)
                            Text(" Gambar")
                        }
                        OutlinedButton(
                            onClick = {
                                ExportAndPrinterHelper.exportTextAsPdfAndShare(
                                    context,
                                    completed.transaction.invoiceNumber,
                                    "Struk ${state.settings.storeName}",
                                    receiptText.lines()
                                )
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text("PDF")
                        }
                    }
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val ok = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.BLUETOOTH_CONNECT
                                ) == PackageManager.PERMISSION_GRANTED
                                if (ok) showBluetoothPicker = true
                                else btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            } else {
                                showBluetoothPicker = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null)
                        Text(" Cetak Printer Thermal 58mm")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissReceiptModal() }) { Text("Selesai") }
            }
        )

        if (showBluetoothPicker) {
            val devices = remember { ExportAndPrinterHelper.getPairedDevices(context) }
            AlertDialog(
                onDismissRequest = { showBluetoothPicker = false },
                title = { Text("Pilih Printer Bluetooth 58mm") },
                text = {
                    if (devices.isEmpty()) {
                        Text("Belum ada printer Bluetooth yang dipasangkan di Pengaturan HP.")
                    } else {
                        Column {
                            devices.forEach { dev ->
                                TextButton(onClick = {
                                    showBluetoothPicker = false
                                    viewModel.printToThermalBluetooth(dev, completed)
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
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
fun OfflineBarcodeCameraView(onDetected: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var handled by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                val executor = Executors.newSingleThreadExecutor()
                val scanner = BarcodeScanning.getClient()

                cameraProviderFuture.addListener({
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
                }, ContextCompat.getMainExecutor(context))
                previewView
            }
        )
    }
}
