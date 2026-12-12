package id.kasirzamrud.offline.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.kasirzamrud.offline.data.local.entity.ExpenseEntity
import id.kasirzamrud.offline.data.local.entity.TransactionWithItems
import id.kasirzamrud.offline.ui.components.AppIcons
import id.kasirzamrud.offline.ui.components.BentoCard
import id.kasirzamrud.offline.ui.components.ConfirmDeleteDialog
import id.kasirzamrud.offline.ui.components.EmptyStateBento
import id.kasirzamrud.offline.ui.theme.EmeraldPrimary
import id.kasirzamrud.offline.ui.viewmodel.PosMainState
import id.kasirzamrud.offline.ui.viewmodel.PosViewModel
import id.kasirzamrud.offline.util.ExportAndPrinterHelper
import id.kasirzamrud.offline.util.formatDateId
import id.kasirzamrud.offline.util.formatDateTimeId
import id.kasirzamrud.offline.util.formatRupiah
import java.util.Calendar
import java.util.UUID

@Composable
fun LaporanPengeluaranScreen(
    viewModel: PosViewModel,
    state: PosMainState,
    bottomPadding: Dp = 112.dp
) {
    val context = LocalContext.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    var tabIndex by remember { mutableIntStateOf(0) }
    var period by remember { mutableStateOf("minggu") }
    var customStartMillis by remember { mutableLongStateOf(System.currentTimeMillis() - 6 * 86_400_000L) }
    var customEndMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var previewReceiptTx by remember { mutableStateOf<TransactionWithItems?>(null) }
    var editingTx by remember { mutableStateOf<TransactionWithItems?>(null) }
    var cancelTxTarget by remember { mutableStateOf<TransactionWithItems?>(null) }
    var deleteExpTarget by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val range = remember(period, customStartMillis, customEndMillis) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        val todayEnd = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        when (period) {
            "hari" -> cal.timeInMillis to todayEnd
            "minggu" -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis to todayEnd
            }
            "bulan" -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis to todayEnd
            }
            else -> {
                val s = minOf(customStartMillis, customEndMillis)
                val e = maxOf(customStartMillis, customEndMillis) + 86_399_999L
                s to e
            }
        }
    }

    val filteredTx = remember(state.transactions, range) {
        state.transactions.filter { it.transaction.createdAt in range.first..range.second }
    }
    val filteredExp = remember(state.expenses, range) {
        state.expenses.filter { it.dateMillis in range.first..range.second }
    }

    val omzet = remember(filteredTx) { filteredTx.sumOf { it.transaction.totalAmount } }
    val hpp = remember(filteredTx) { filteredTx.sumOf { it.transaction.totalCost } }
    val labaKotor = remember(filteredTx) { filteredTx.sumOf { it.transaction.grossProfit } }
    val totalPengeluaran = remember(filteredExp) { filteredExp.sumOf { it.amount } }
    val labaBersih = labaKotor - totalPengeluaran

    val paymentBreakdown = remember(filteredTx) {
        listOf("Tunai", "QRIS", "Transfer", "Lainnya").map { method ->
            val list = filteredTx.filter { it.transaction.paymentMethod == method }
            Triple(method, list.size, list.sumOf { it.transaction.totalAmount })
        }
    }

    val topProducts = remember(filteredTx) {
        val map = mutableMapOf<String, Pair<String, Int>>()
        filteredTx.forEach { full ->
            full.items.forEach { item ->
                val cur = map[item.productId]
                map[item.productId] = item.productName to ((cur?.second ?: 0) + item.quantity)
            }
        }
        map.values.sortedByDescending { it.second }.take(5)
    }

    val summaryListState = rememberLazyListState()
    val txListState = rememberLazyListState()
    val expListState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Ringkasan") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Transaksi") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Pengeluaran") })
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("hari" to "Hari Ini", "minggu" to "7 Hari", "bulan" to "Bulan Ini", "kustom" to "Kustom")) { (id, lbl) ->
                    FilterChip(
                        selected = period == id,
                        onClick = { period = id },
                        label = { Text(lbl) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            if (period == "kustom") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = customStartMillis }
                            DatePickerDialog(context, { _, y, m, d ->
                                cal.set(y, m, d, 0, 0, 0)
                                customStartMillis = cal.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Dari: ${formatDateId(customStartMillis)}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = customEndMillis }
                            DatePickerDialog(context, { _, y, m, d ->
                                cal.set(y, m, d, 0, 0, 0)
                                customEndMillis = cal.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Sampai: ${formatDateId(customEndMillis)}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }

        Crossfade(
            targetState = tabIndex,
            animationSpec = tween(100),
            label = "laporanTabFade"
        ) { currentSubTab ->
            when (currentSubTab) {
                0 -> LazyColumn(
                    state = summaryListState,
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Laba Bersih", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                formatRupiah(labaBersih),
                                style = MaterialTheme.typography.displaySmall,
                                color = if (labaBersih >= 0) primaryAccent else errorColor
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("Omzet: ${formatRupiah(omzet)} · HPP: ${formatRupiah(hpp)}")
                            Text("Laba Kotor: ${formatRupiah(labaKotor)} · Pengeluaran: ${formatRupiah(totalPengeluaran)}")
                        }
                    }
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Rincian per Metode Pembayaran", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            paymentBreakdown.forEach { (method, count, total) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("$method (${count}x)")
                                    Text(formatRupiah(total), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Produk Terlaris", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            if (topProducts.isEmpty()) {
                                Text("Belum ada penjualan pada rentang ini.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                topProducts.forEach { (name, qty) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${qty}x", fontWeight = FontWeight.SemiBold, color = primaryAccent)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    ExportAndPrinterHelper.exportReportCsvAndShare(
                                        context, state.settings, period, filteredTx, filteredExp
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Ekspor CSV") }
                            Button(
                                onClick = {
                                    val pdfLines = mutableListOf(
                                        "Periode: $period (${formatDateId(range.first)} - ${formatDateId(range.second)})",
                                        "Omzet         : ${formatRupiah(omzet)}",
                                        "HPP           : ${formatRupiah(hpp)}",
                                        "Laba Kotor    : ${formatRupiah(labaKotor)}",
                                        "Pengeluaran   : ${formatRupiah(totalPengeluaran)}",
                                        "Laba Bersih   : ${formatRupiah(labaBersih)}",
                                        "",
                                        "--- Metode Pembayaran ---"
                                    )
                                    paymentBreakdown.forEach { (m, c, t) ->
                                        pdfLines.add("$m (${c}x) : ${formatRupiah(t)}")
                                    }
                                    pdfLines.add("")
                                    pdfLines.add("--- Produk Terlaris ---")
                                    if (topProducts.isEmpty()) pdfLines.add("(Belum ada penjualan)")
                                    else topProducts.forEach { (n, q) -> pdfLines.add("$n : ${q}x") }

                                    ExportAndPrinterHelper.exportTextAsPdfAndShare(
                                        context,
                                        "Laporan-${System.currentTimeMillis()}",
                                        "Laporan ${state.settings.storeName}",
                                        pdfLines
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) { Text("Ekspor PDF", color = Color.White) }
                        }
                    }
                }
                1 -> LazyColumn(
                    state = txListState,
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filteredTx.isEmpty()) {
                        item {
                            EmptyStateBento(
                                title = "Belum Ada Transaksi",
                                subtitle = "Belum ada penjualan tercatat pada periode ini."
                            )
                        }
                    } else {
                        items(filteredTx, key = { it.transaction.id }) { full ->
                            BentoCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(full.transaction.invoiceNumber, fontWeight = FontWeight.Bold, color = primaryAccent)
                                        Text("${formatDateTimeId(full.transaction.createdAt)} · ${full.transaction.paymentMethod}")
                                        if (full.transaction.buyerName.isNotBlank()) {
                                            Text("Pembeli: ${full.transaction.buyerName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("Total: ${formatRupiah(full.transaction.totalAmount)}", fontWeight = FontWeight.SemiBold)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { previewReceiptTx = full }) {
                                            Icon(AppIcons.Receipt, contentDescription = "Lihat Struk", tint = primaryAccent)
                                        }
                                        IconButton(onClick = { editingTx = full }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Koreksi")
                                        }
                                        IconButton(onClick = { cancelTxTarget = full }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Batalkan", tint = errorColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> LazyColumn(
                    state = expListState,
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = {
                                editingExpense = null
                                showExpenseDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                            Text(" Catat Pengeluaran", color = Color.White)
                        }
                    }
                    if (filteredExp.isEmpty()) {
                        item {
                            EmptyStateBento(
                                title = "Belum Ada Pengeluaran",
                                subtitle = "Catat belanja bahan, listrik, atau biaya operasional lain pada periode ini."
                            )
                        }
                    } else {
                        items(filteredExp, key = { it.id }) { exp ->
                            BentoCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exp.title, fontWeight = FontWeight.SemiBold)
                                        Text("${exp.category} · ${formatDateId(exp.dateMillis)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("-${formatRupiah(exp.amount)}", color = errorColor, fontWeight = FontWeight.Bold)
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingExpense = exp
                                            showExpenseDialog = true
                                        }) { Icon(Icons.Rounded.Edit, contentDescription = "Ubah") }
                                        IconButton(onClick = { deleteExpTarget = exp }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = errorColor)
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

    previewReceiptTx?.let { full ->
        ReceiptPreviewDialog(
            txWithItems = full,
            state = state,
            viewModel = viewModel,
            onDismiss = { previewReceiptTx = null }
        )
    }

    // Dialog Koreksi Transaksi
    editingTx?.let { full ->
        var buyer by remember(full) { mutableStateOf(full.transaction.buyerName) }
        var paymentMethod by remember(full) { mutableStateOf(full.transaction.paymentMethod) }
        var discountType by remember(full) { mutableStateOf(full.transaction.discountType) }
        var discountInput by remember(full) {
            mutableStateOf(if (full.transaction.discountValue > 0) full.transaction.discountValue.toString() else "")
        }
        var note by remember(full) { mutableStateOf(full.transaction.note) }
        var items by remember(full) { mutableStateOf(full.items) }

        AlertDialog(
            onDismissRequest = { editingTx = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Koreksi ${full.transaction.invoiceNumber}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = buyer,
                        onValueChange = { buyer = it },
                        label = { Text("Nama Pembeli") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Tunai", "QRIS", "Transfer", "Lainnya")) { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = discountType == "nominal",
                            onClick = { discountType = "nominal" },
                            label = { Text("Rp") }
                        )
                        FilterChip(
                            selected = discountType == "persen",
                            onClick = { discountType = "persen" },
                            label = { Text("%") }
                        )
                        OutlinedTextField(
                            value = discountInput,
                            onValueChange = { discountInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Diskon") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    items.forEach { item ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.productName, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    if (item.quantity > 1) {
                                        items = items.map { if (it.id == item.id) it.copy(quantity = it.quantity - 1) else it }
                                    }
                                }) { Icon(AppIcons.Remove, contentDescription = null) }
                                Text("${item.quantity}")
                                IconButton(onClick = {
                                    items = items.map { if (it.id == item.id) it.copy(quantity = it.quantity + 1) else it }
                                }) { Icon(Icons.Rounded.Add, contentDescription = null) }
                                if (items.size > 1) {
                                    IconButton(onClick = {
                                        items = items.filter { it.id != item.id }
                                    }) { Icon(Icons.Rounded.Delete, contentDescription = "Hapus Item", tint = errorColor) }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedItems = items.map { it.copy(subtotal = it.sellPrice * it.quantity) }
                        val sub = updatedItems.sumOf { it.subtotal }
                        val cost = updatedItems.sumOf { it.costPrice * it.quantity }
                        val discVal = discountInput.toLongOrNull() ?: 0L
                        val disc = if (discountType == "persen") {
                            (sub * discVal.coerceIn(0L, 100L)) / 100L
                        } else {
                            discVal.coerceIn(0L, sub)
                        }
                        val afterDisc = (sub - disc).coerceAtLeast(0L)
                        val tax = kotlin.math.round(afterDisc * full.transaction.taxPercent / 100.0).toLong()
                        val tot = afterDisc + tax
                        val cash = if (paymentMethod == "Tunai") maxOf(full.transaction.cashReceived, tot) else tot
                        val change = if (paymentMethod == "Tunai") (cash - tot).coerceAtLeast(0L) else 0L
                        viewModel.updateSaleCorrection(
                            full.transaction.copy(
                                buyerName = buyer.trim(),
                                paymentMethod = paymentMethod,
                                note = note.trim(),
                                discountType = discountType,
                                discountValue = discVal,
                                subtotal = sub,
                                discountAmount = disc,
                                taxAmount = tax,
                                totalAmount = tot,
                                totalCost = cost,
                                grossProfit = afterDisc - cost,
                                cashReceived = cash,
                                changeAmount = change
                            ),
                            updatedItems
                        )
                        editingTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text("Simpan Koreksi", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { editingTx = null }) { Text("Batal") } }
        )
    }

    if (showExpenseDialog) {
        var title by remember { mutableStateOf(editingExpense?.title ?: "") }
        var category by remember { mutableStateOf(editingExpense?.category ?: "Bahan Baku") }
        var amount by remember { mutableStateOf(editingExpense?.amount?.toString() ?: "") }
        var note by remember { mutableStateOf(editingExpense?.note ?: "") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (editingExpense == null) "Catat Pengeluaran Usaha" else "Ubah Pengeluaran") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; err = null },
                        label = { Text("Nama Pengeluaran") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Kategori") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { ch -> ch.isDigit() }; err = null },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = errorColor, style = MaterialTheme.typography.bodyMedium) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toLongOrNull() ?: 0L
                        when {
                            title.isBlank() -> err = "Nama pengeluaran wajib diisi."
                            amt <= 0 -> err = "Nominal pengeluaran harus lebih dari 0."
                            else -> {
                                viewModel.saveExpense(
                                    ExpenseEntity(
                                        id = editingExpense?.id ?: UUID.randomUUID().toString(),
                                        title = title.trim(),
                                        category = category.trim().ifBlank { "Operasional" },
                                        amount = amt,
                                        dateMillis = editingExpense?.dateMillis ?: System.currentTimeMillis(),
                                        note = note.trim()
                                    )
                                )
                                showExpenseDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text("Simpan", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showExpenseDialog = false }) { Text("Batal") } }
        )
    }

    cancelTxTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Batalkan Transaksi?",
            message = "Transaksi ${target.transaction.invoiceNumber} dihapus dan stok produk dikembalikan otomatis.",
            confirmText = "Ya, Batalkan",
            onConfirm = {
                viewModel.cancelSale(target.transaction.id)
                cancelTxTarget = null
            },
            onDismiss = { cancelTxTarget = null }
        )
    }

    deleteExpTarget?.let { exp ->
        ConfirmDeleteDialog(
            title = "Hapus Pengeluaran?",
            message = "Hapus catatan ${exp.title}?",
            onConfirm = {
                viewModel.deleteExpense(exp)
                deleteExpTarget = null
            },
            onDismiss = { deleteExpTarget = null }
        )
    }
}
