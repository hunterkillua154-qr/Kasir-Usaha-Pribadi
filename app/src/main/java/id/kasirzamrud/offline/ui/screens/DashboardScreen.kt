package id.kasirzamrud.offline.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.kasirzamrud.offline.ui.components.BentoCard
import id.kasirzamrud.offline.ui.components.CountUpRupiahText
import id.kasirzamrud.offline.ui.components.EmptyStateBento
import id.kasirzamrud.offline.ui.theme.AlertAmber
import id.kasirzamrud.offline.ui.theme.AlertRed
import id.kasirzamrud.offline.ui.theme.ChampagneGold
import id.kasirzamrud.offline.ui.theme.EmeraldDeep
import id.kasirzamrud.offline.ui.theme.EmeraldPrimary
import id.kasirzamrud.offline.ui.theme.MintSoft
import id.kasirzamrud.offline.ui.theme.WarmCreamBg
import id.kasirzamrud.offline.ui.viewmodel.PosMainState
import id.kasirzamrud.offline.util.formatRupiah
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    state: PosMainState,
    onOpenKasir: () -> Unit,
    onOpenProduk: () -> Unit,
    onLoadSeedDemo: () -> Unit
) {
    val todayStats = remember(state.transactions) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfToday = cal.timeInMillis

        val todayTxs = state.transactions.filter { it.transaction.createdAt >= startOfToday }
        val omzet = todayTxs.sumOf { it.transaction.totalAmount }
        val gross = todayTxs.sumOf { it.transaction.grossProfit }
        Triple(omzet, gross, todayTxs.size)
    }

    val chart7Days = remember(state.transactions) {
        val fmt = SimpleDateFormat("EEE", Locale("id", "ID"))
        (6 downTo 0).map { offset ->
            val startCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = startCal.timeInMillis
            val end = start + 86_400_000L
            val total = state.transactions
                .filter { it.transaction.createdAt in start until end }
                .sumOf { it.transaction.totalAmount }
            fmt.format(Date(start)) to total
        }
    }

    val topProducts = remember(state.transactions) {
        val map = mutableMapOf<String, Pair<String, Int>>()
        state.transactions.forEach { full ->
            full.items.forEach { item ->
                val cur = map[item.productId]
                map[item.productId] = item.productName to ((cur?.second ?: 0) + item.quantity)
            }
        }
        map.values.sortedByDescending { it.second }.take(4)
    }

    val lowStockProducts = remember(state.products) {
        state.products.filter { it.stock <= it.minStock }.sortedBy { it.stock }.take(4)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = state.settings.storeName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Halo, ${state.settings.ownerName}",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }

        if (state.products.isEmpty() && state.transactions.isEmpty()) {
            item {
                EmptyStateBento(
                    title = "Toko Siap Digunakan",
                    subtitle = "Belum ada produk atau transaksi. Tambahkan produk atau muat data contoh demo.",
                    actionLabel = "Muat Data Contoh Demo",
                    onAction = onLoadSeedDemo
                )
            }
        } else {
            // Bento 2x1: Kartu Omzet Hari Ini dengan Gradasi Hijau Zamrud
            item {
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    gradientBrush = Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)),
                    onClick = onOpenKasir
                ) {
                    Text(
                        text = "Omzet Penjualan Hari Ini",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MintSoft
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CountUpRupiahText(
                        targetValue = todayStats.first,
                        color = WarmCreamBg
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${todayStats.third} transaksi hari ini",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFF4E7C1)
                        )
                        Button(
                            onClick = onOpenKasir,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold)
                        ) {
                            Text("Buka Kasir", color = EmeraldDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Bento 1x1 + 1x1: Laba Kotor & Jumlah Transaksi
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoCard(
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text("Laba Kotor Hari Ini", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatRupiah(todayStats.second),
                            style = MaterialTheme.typography.titleLarge,
                            color = EmeraldPrimary
                        )
                    }
                    BentoCard(modifier = Modifier.weight(1f)) {
                        Text("Jumlah Transaksi", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${todayStats.third} transaksi",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            }

            // Bento 2x1: Grafik Penjualan 7 Hari
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Grafik Penjualan 7 Hari", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(14.dp))
                    val maxVal = (chart7Days.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val barWidth = size.width / (chart7Days.size * 1.8f)
                        val gap = (size.width - barWidth * chart7Days.size) / (chart7Days.size + 1)
                        chart7Days.forEachIndexed { idx, pair ->
                            val ratio = pair.second.toFloat() / maxVal.toFloat()
                            val barHeight = (size.height * ratio).coerceAtLeast(10f)
                            val x = gap + idx * (barWidth + gap)
                            val y = size.height - barHeight
                            drawRoundRect(
                                color = if (idx == chart7Days.lastIndex) EmeraldPrimary else MintSoft,
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        chart7Days.forEach { (label, _) ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bento 1x1 + 1x1: Produk Terlaris & Stok Menipis
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoCard(modifier = Modifier.weight(1f)) {
                        Text("Produk Terlaris", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (topProducts.isEmpty()) {
                            Text("Belum ada penjualan", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            topProducts.forEach { (name, qty) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(name, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text("${qty}x", fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
                                }
                            }
                        }
                    }

                    BentoCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenProduk
                    ) {
                        Text("Perhatian Stok", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (lowStockProducts.isEmpty()) {
                            Text("Semua stok aman", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            lowStockProducts.forEach { p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(p.name, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(
                                        text = if (p.stock == 0) "Habis" else "${p.stock}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (p.stock == 0) AlertRed else AlertAmber
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
