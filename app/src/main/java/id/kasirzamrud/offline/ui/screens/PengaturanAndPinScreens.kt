package id.kasirzamrud.offline.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.kasirzamrud.offline.ui.components.AppIcons
import id.kasirzamrud.offline.ui.components.BentoCard
import id.kasirzamrud.offline.ui.components.ConfirmDeleteDialog
import id.kasirzamrud.offline.ui.theme.ChampagneGold
import id.kasirzamrud.offline.ui.theme.EmeraldPrimary
import id.kasirzamrud.offline.ui.viewmodel.PosMainState
import id.kasirzamrud.offline.ui.viewmodel.PosViewModel
import id.kasirzamrud.offline.util.ExportAndPrinterHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PengaturanScreen(
    viewModel: PosViewModel,
    state: PosMainState,
    bottomPadding: Dp = 112.dp
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val primaryAccent = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    var form by remember { mutableStateOf(state.settings) }
    var taxPercentInput by remember { mutableStateOf(state.settings.taxPercent.toString()) }
    var confirmClearAction by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.settings) {
        form = state.settings
        taxPercentInput = state.settings.taxPercent.let {
            if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
        }
    }

    val logoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val savedPath = ExportAndPrinterHelper.copyUriToInternalFile(context, uri, "logo")
                withContext(Dispatchers.Main) {
                    form = form.copy(logoUri = savedPath ?: uri.toString())
                }
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) viewModel.backupDatabase(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreDatabase(uri) {
                ExportAndPrinterHelper.relaunchApp(context)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pengaturan & Keamanan", style = MaterialTheme.typography.headlineMedium)
                }
                OutlinedButton(
                    onClick = {
                        val nextDark = !state.settings.darkMode
                        val next = form.copy(darkMode = nextDark)
                        form = next
                        viewModel.saveSettings(next)
                    },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = if (state.settings.darkMode) AppIcons.LightMode else AppIcons.DarkMode,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(if (state.settings.darkMode) " Terang" else " Gelap")
                }
            }
        }

        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text("Profil Usaha & Struk", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!form.logoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = form.logoUri,
                            contentDescription = "Logo Toko",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            logoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Text(if (form.logoUri == null) "Pilih Logo Toko" else "Ganti Logo Toko")
                    }
                }
                OutlinedTextField(
                    value = form.storeName,
                    onValueChange = { form = form.copy(storeName = it) },
                    label = { Text("Nama Toko") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.ownerName,
                    onValueChange = { form = form.copy(ownerName = it) },
                    label = { Text("Nama Pemilik") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.address,
                    onValueChange = { form = form.copy(address = it) },
                    label = { Text("Alamat") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.phone,
                    onValueChange = { form = form.copy(phone = it) },
                    label = { Text("Nomor Telepon") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.receiptFooter,
                    onValueChange = { form = form.copy(receiptFooter = it) },
                    label = { Text("Teks Footer Struk") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aktifkan Biaya Layanan / Pajak")
                    Switch(
                        checked = form.taxEnabled,
                        onCheckedChange = { form = form.copy(taxEnabled = it) }
                    )
                }

                if (form.taxEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = form.taxLabel,
                            onValueChange = { form = form.copy(taxLabel = it) },
                            label = { Text("Label Pajak") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = taxPercentInput,
                            onValueChange = { taxPercentInput = it },
                            label = { Text("Persen (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mode Gelap")
                    Switch(
                        checked = state.settings.darkMode,
                        onCheckedChange = { enabled ->
                            val next = form.copy(darkMode = enabled)
                            form = next
                            viewModel.saveSettings(next)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kunci PIN Saat Buka Aplikasi")
                    Switch(
                        checked = form.pinEnabled,
                        onCheckedChange = { form = form.copy(pinEnabled = it) }
                    )
                }

                if (form.pinEnabled) {
                    OutlinedTextField(
                        value = form.pinCode,
                        onValueChange = { if (it.length <= 6) form = form.copy(pinCode = it.filter { ch -> ch.isDigit() }) },
                        label = { Text("PIN (4-6 angka)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        when {
                            form.storeName.isBlank() -> viewModel.showMessage("Nama toko wajib diisi.")
                            form.pinEnabled && form.pinCode.length !in 4..6 -> viewModel.showMessage("PIN harus 4 sampai 6 angka.")
                            else -> {
                                val pct = (taxPercentInput.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
                                viewModel.saveSettings(
                                    form.copy(
                                        storeName = form.storeName.trim(),
                                        ownerName = form.ownerName.trim().ifBlank { "Pemilik Toko" },
                                        taxPercent = pct
                                    )
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                ) {
                    Text("Simpan Pengaturan", color = Color.White)
                }

                if (state.settings.pinEnabled) {
                    OutlinedButton(
                        onClick = { viewModel.lockApp() },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    ) { Text("Kunci Aplikasi Sekarang") }
                }
            }
        }

        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text("Backup, Restore & Data", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { backupLauncher.launch("KasirUsahaPribadi-Backup.db") },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier.weight(1f)
                    ) { Text("Backup .db", color = Color.White) }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore .db") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { confirmClearAction = "seed" },
                        modifier = Modifier.weight(1f)
                    ) { Text("Muat Data Demo") }
                    OutlinedButton(
                        onClick = { confirmClearAction = "empty" },
                        modifier = Modifier.weight(1f)
                    ) { Text("Kosongkan Data", color = errorColor) }
                }
            }
        }

        item {
            var expandedTab by remember { mutableStateOf<String?>("Beranda") }
            val featureGuides = remember {
                listOf(
                    "Beranda" to listOf(
                        "Omzet Penjualan Hari Ini: Total penjualan hari ini beserta jumlah transaksi dan ringkasan laba kotor.",
                        "Laba Kotor & Transaksi Hari Ini: Dihitung otomatis dari selisih harga jual (setelah diskon) dan modal HPP.",
                        "Grafik Penjualan 7 Hari: Ketuk nama hari di bawah grafik untuk melihat omzet dan jumlah transaksi hari itu.",
                        "Produk Terlaris & Perhatian Stok: Menampilkan barang paling laku serta peringatan stok menipis atau habis."
                    ),
                    "Kasir" to listOf(
                        "Keranjang & Catatan Item: Ketuk produk untuk menambah, atur jumlah (+/-), hapus item, dan beri catatan per item.",
                        "Cari & Scan Barcode Offline: Gunakan pencarian teks atau kamera barcode ML Kit tanpa internet.",
                        "Simpan Sementara (Hold Order): Tahan transaksi pembeli yang belum selesai untuk dilanjutkan nanti.",
                        "Diskon, Pajak & Pembayaran: Mendukung diskon Rp/%, pajak opsional, metode Tunai/QRIS/Transfer/Lainnya, tombol nominal cepat, dan hitung kembalian otomatis.",
                        "Struk Digital & Printer 58mm: Nomor otomatis INV-YYYYMMDD-001, bagikan teks/gambar PNG/PDF atau cetak Bluetooth thermal 58mm."
                    ),
                    "Produk" to listOf(
                        "CRUD Produk & Kategori: Tambah, cari, filter kategori, ubah, dan hapus produk beserta foto galeri lokal, HPP, harga jual, satuan, dan batas minimum stok.",
                        "Atur Stok & Label Habis: Tambah stok masuk (restock) atau koreksi manual dengan catatan. Stok 0 otomatis bertanda Habis.",
                        "Riwayat Stok: Mencatat seluruh pergerakan stok dan dapat difilter per produk."
                    ),
                    "Laporan" to listOf(
                        "Periode Laporan: Harian, 7 Hari, Bulanan, dan Rentang Tanggal Kustom.",
                        "Laba Bersih & Rincian: Menampilkan Omzet, HPP, Laba Kotor, Total Pengeluaran, Laba Bersih, rincian metode bayar, dan produk terlaris.",
                        "Struk, Koreksi & Pembatalan Transaksi: Lihat struk lama, ubah item/diskon/pembayaran, atau batalkan transaksi dengan penyesuaian stok otomatis.",
                        "CRUD Pengeluaran & Ekspor: Catat pengeluaran usaha serta ekspor laporan ke CSV atau PDF."
                    ),
                    "Pengaturan" to listOf(
                        "Profil Usaha & Pajak: Atur logo, nama toko, pemilik, alamat, telepon, footer struk, serta pajak/biaya layanan opsional.",
                        "Mode Gelap & Kunci PIN: Ganti tema Terang/Gelap langsung dan aktifkan kunci PIN 4-6 angka tanpa login online.",
                        "Backup, Restore & Kosongkan Data: Simpan dan pulihkan database SQLite lokal (.db), muat data demo, atau kosongkan data."
                    )
                )
            }

            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Panduan Semua Fitur", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { expandedTab = if (expandedTab == "ALL") null else "ALL" },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(if (expandedTab == "ALL") "Tutup Semua" else "Buka Semua")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Ketuk salah satu tab di bawah untuk membaca fungsi lengkap seluruh fitur aplikasi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                featureGuides.forEachIndexed { idx, (tabTitle, bullets) ->
                    val isOpen = expandedTab == "ALL" || expandedTab == tabTitle
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedTab = if (expandedTab == tabTitle) null else tabTitle }
                            .padding(vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. Tab $tabTitle",
                                fontWeight = FontWeight.SemiBold,
                                color = primaryAccent
                            )
                            Icon(
                                imageVector = if (isOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null
                            )
                        }
                        if (isOpen) {
                            Spacer(modifier = Modifier.height(6.dp))
                            bullets.forEach { desc ->
                                Text(
                                    text = "• $desc",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (idx < featureGuides.lastIndex) {
                        HorizontalDivider(color = ChampagneGold.copy(alpha = 0.25f))
                    }
                }
            }
        }
    }

    confirmClearAction?.let { action ->
        ConfirmDeleteDialog(
            title = if (action == "seed") "Muat Data Contoh Demo?" else "Kosongkan Semua Data?",
            message = if (action == "seed")
                "Data contoh demo akan dimuat ke perangkat Anda."
            else
                "Seluruh produk, kategori, transaksi, dan pengeluaran akan dihapus bersih.",
            confirmText = if (action == "seed") "Ya, Muat Demo" else "Ya, Kosongkan",
            onConfirm = {
                if (action == "seed") viewModel.loadDemoSeed()
                else viewModel.clearAllData()
                confirmClearAction = null
            },
            onDismiss = { confirmClearAction = null }
        )
    }
}

@Composable
fun PinLockScreen(
    storeName: String,
    onSubmitPin: (String) -> Boolean
) {
    val errorColor = MaterialTheme.colorScheme.error
    var pin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(storeName, style = MaterialTheme.typography.headlineMedium)
                Text("Masukkan PIN untuk membuka kasir", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 6) {
                            pin = it.filter { ch -> ch.isDigit() }
                            isError = false
                        }
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    label = { Text("Kode PIN") },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                )
                if (isError) {
                    Text("PIN salah, coba lagi.", color = errorColor)
                }
                Button(
                    onClick = {
                        if (!onSubmitPin(pin)) isError = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Buka Aplikasi", color = Color.White)
                }
            }
        }
    }
}
