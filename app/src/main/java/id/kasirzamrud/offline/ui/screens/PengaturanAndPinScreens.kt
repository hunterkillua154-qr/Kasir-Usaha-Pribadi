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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.kasirzamrud.offline.ui.components.BentoCard
import id.kasirzamrud.offline.ui.theme.AlertRed
import id.kasirzamrud.offline.ui.theme.ChampagneGold
import id.kasirzamrud.offline.ui.theme.EmeraldPrimary
import id.kasirzamrud.offline.ui.viewmodel.PosMainState
import id.kasirzamrud.offline.ui.viewmodel.PosViewModel

@Composable
fun PengaturanScreen(viewModel: PosViewModel, state: PosMainState) {
    var form by remember(state.settings) { mutableStateOf(state.settings) }

    val logoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) form = form.copy(logoUri = uri.toString())
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) viewModel.backupDatabase(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restoreDatabase(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Pengaturan & Keamanan", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text("Profil Usaha & Struk", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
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
                        Text(if (form.logoUri == null) "Pilih Logo Toko dari Galeri" else "Ganti Logo Toko")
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
                            value = form.taxPercent.toString(),
                            onValueChange = {
                                form = form.copy(taxPercent = it.toDoubleOrNull() ?: 0.0)
                            },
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
                        checked = form.darkMode,
                        onCheckedChange = { form = form.copy(darkMode = it) }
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
                        onValueChange = { if (it.length <= 6) form = form.copy(pinCode = it) },
                        label = { Text("PIN (4-6 angka)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = { viewModel.saveSettings(form) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                ) {
                    Text("Simpan Pengaturan")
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
                Text("Backup, Restore & Demo", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { backupLauncher.launch("KasirZamrud-Backup.db") },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier.weight(1f)
                    ) { Text("Backup .db") }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore .db") }
                }
                OutlinedButton(
                    onClick = { viewModel.loadDemoSeed() },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) { Text("Muat Data Contoh Demo") }
            }
        }

        item {
            var expandedTab by remember { mutableStateOf<String?>("Beranda") }
            val featureGuides = remember {
                listOf(
                    "Beranda" to listOf(
                        "Omzet Penjualan Hari Ini: Total penjualan hari ini beserta jumlah transaksi dan ringkasan laba kotor.",
                        "Laba Kotor & Jumlah Transaksi: Dihitung otomatis dari selisih harga jual (setelah diskon) dan modal HPP.",
                        "Grafik Penjualan 7 Hari: Pantau tren penjualan seminggu terakhir langsung dari layar utama.",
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
                        "CRUD Produk & Kategori: Tambah, cari, filter kategori, ubah, dan hapus produk beserta foto galeri, HPP, harga jual, satuan, dan batas minimum stok.",
                        "Atur Stok & Label Habis: Tambah stok masuk (restock) atau koreksi manual dengan catatan. Stok 0 otomatis bertanda Habis.",
                        "Riwayat Stok: Mencatat seluruh pergerakan stok dan dapat difilter per produk."
                    ),
                    "Laporan" to listOf(
                        "Periode Laporan: Harian, 7 Hari, Bulanan, dan Rentang Tanggal Kustom.",
                        "Laba Bersih & Rincian: Menampilkan Omzet, HPP, Laba Kotor, Total Pengeluaran, Laba Bersih, rincian metode bayar, dan produk terlaris.",
                        "Koreksi & Pembatalan Transaksi: Ubah atau batalkan transaksi dengan penyesuaian stok otomatis.",
                        "CRUD Pengeluaran & Ekspor: Catat pengeluaran usaha serta ekspor laporan ke CSV atau PDF."
                    ),
                    "Pengaturan" to listOf(
                        "Profil Usaha & Pajak: Atur logo, nama toko, pemilik, alamat, telepon, footer struk, serta pajak/biaya layanan opsional.",
                        "Mode Gelap & Kunci PIN: Ganti tema Terang/Gelap dan aktifkan kunci PIN 4-6 angka tanpa login online.",
                        "Backup & Restore .db Lokal: Simpan dan pulihkan seluruh database SQLite lokal agar data aman saat berganti HP."
                    )
                )
            }

            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text("Panduan & Penjelasan Semua Fitur", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Ketuk salah satu tab di bawah untuk membaca fungsi lengkap seluruh fitur aplikasi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                featureGuides.forEachIndexed { idx, (tabTitle, bullets) ->
                    val isOpen = expandedTab == tabTitle
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedTab = if (isOpen) null else tabTitle }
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
                                color = EmeraldPrimary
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
}

@Composable
fun PinLockScreen(
    storeName: String,
    onSubmitPin: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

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
                        pin = it
                        isError = false
                    }
                },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                label = { Text("Kode PIN") },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            )
            if (isError) {
                Text("PIN salah, coba lagi.", color = AlertRed)
            }
            Button(
                onClick = {
                    if (!onSubmitPin(pin)) isError = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Buka Aplikasi")
            }
        }
    }
}
