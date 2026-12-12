package id.kasirzamrud.offline.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirzamrud.offline.ui.components.BentoCard
import id.kasirzamrud.offline.ui.components.CountUpRupiahText
import id.kasirzamrud.offline.ui.components.EmptyStateBento
import id.kasirzamrud.offline.ui.theme.AlertAmber
import id.kasirzamrud.offline.ui.theme.AlertAmberDark
import id.kasirzamrud.offline.ui.theme.ChampagneGold
import id.kasirzamrud.offline.ui.theme.DisplaySerifFamily
import id.kasirzamrud.offline.ui.theme.EmeraldDeep
import id.kasirzamrud.offline.ui.theme.EmeraldPrimary
import id.kasirzamrud.offline.ui.theme.GreetingWarmFamily
import id.kasirzamrud.offline.ui.theme.LocalIsDarkTheme
import id.kasirzamrud.offline.ui.theme.MintSoft
import id.kasirzamrud.offline.ui.theme.StoreTitleFamily
import id.kasirzamrud.offline.ui.theme.WarmCreamBg
import id.kasirzamrud.offline.ui.viewmodel.PosMainState
import id.kasirzamrud.offline.util.formatRupiah
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun aestheticAmpersandText(text: String): AnnotatedString = buildAnnotatedString {
    val parts = text.split("&")
    parts.forEachIndexed { idx, part ->
        append(part)
        if (idx < parts.lastIndex) {
            withStyle(
                SpanStyle(
                    fontFamily = DisplaySerifFamily,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                append("&")
            }
        }
    }
}

@Composable
fun DashboardScreen(
    state: PosMainState,
    bottomPadding: Dp = 112.dp,
    onOpenKasir: () -> Unit,
    onOpenProduk: () -> Unit,
    onLoadSeedDemo: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val amberColor = if (isDark) AlertAmberDark else AlertAmber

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
            val dayTxs = state.transactions.filter { it.transaction.createdAt in start until end }
            Triple(fmt.format(Date(start)), dayTxs.sumOf { it.transaction.totalAmount }, dayTxs.size)
        }
    }

    var selectedDayIndex by remember { mutableIntStateOf(6) }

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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = aestheticAmpersandText(state.settings.storeName),
                    fontFamily = StoreTitleFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    letterSpacing = 0.4.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = aestheticAmpersandText("Halo, ${state.settings.ownerName}"),
                    fontFamily = GreetingWarmFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 25.sp,
                    lineHeight = 31.sp,
                    letterSpacing = (-0.2).sp,
                    color = MaterialTheme.colorScheme.onBackground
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
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BentoCard(modifier = Modifier.weight(1f)) {
                        Text("Transaksi Hari Ini", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${todayStats.third} selesai",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.holdOrders.isNotEmpty()) {
                            Text(
                                text = "${state.holdOrders.size} ditahan",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChampagneGold
                            )
                        }
                    }
                }
            }

            // Bento 2x1: Grafik Penjualan 7 Hari (Interaktif saat diketuk)
            item {
                val activeDay = chart7Days.getOrNull(selectedDayIndex)
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Grafik Penjualan 7 Hari", style = MaterialTheme.typography.titleLarge)
                    }
                    if (activeDay != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${activeDay.first}: ${activeDay.third} transaksi · ${formatRupiah(activeDay.second)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = primaryAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    val maxVal = (chart7Days.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        val barWidth = size.width / (chart7Days.size * 1.8f)
                        val gap = (size.width - barWidth * chart7Days.size) / (chart7Days.size + 1)
                        chart7Days.forEachIndexed { idx, triple ->
                            val ratio = triple.second.toFloat() / maxVal.toFloat()
                            val barHeight = (size.height * ratio).coerceAtLeast(10f)
                            val x = gap + idx * (barWidth + gap)
                            val y = size.height - barHeight
                            val barColor = when {
                                idx == selectedDayIndex -> ChampagneGold
                                idx == chart7Days.lastIndex -> EmeraldPrimary
                                isDark -> Color(0xFF284D38)
                                else -> MintSoft
                            }
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        chart7Days.forEachIndexed { idx, (label, _, _) ->
                            val active = idx == selectedDayIndex
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedDayIndex = idx }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Bento 1x1 + 1x1: Produk Terlaris & Perhatian Stok
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoCard(modifier = Modifier.weight(1f)) {
                        Text("Produk Terlaris", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (topProducts.isEmpty()) {
                            Text(
                                "Belum ada penjualan",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            topProducts.forEach { (name, qty) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        name,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text("${qty}x", fontWeight = FontWeight.SemiBold, color = primaryAccent)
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
                            Text(
                                "Semua stok aman",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            lowStockProducts.forEach { p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        p.name,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = if (p.stock == 0) "Habis" else "${p.stock}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (p.stock == 0) errorColor else amberColor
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
