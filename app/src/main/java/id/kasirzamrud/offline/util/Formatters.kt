package id.kasirzamrud.offline.util

import id.kasirzamrud.offline.data.local.entity.StoreSettingsEntity
import id.kasirzamrud.offline.data.local.entity.TransactionWithItems
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val localeId = Locale("id", "ID")

fun formatRupiah(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(localeId).apply {
        maximumFractionDigits = 0
    }
    val absText = nf.format(kotlin.math.abs(amount))
    return if (amount < 0) "-Rp $absText" else "Rp $absText"
}

fun formatDateTimeId(epochMillis: Long): String {
    return SimpleDateFormat("dd MMM yyyy, HH:mm", localeId).format(Date(epochMillis))
}

fun formatDateId(epochMillis: Long): String {
    return SimpleDateFormat("dd MMM yyyy", localeId).format(Date(epochMillis))
}

fun todayInvoicePrefix(nowMillis: Long = System.currentTimeMillis()): String {
    val ymd = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(nowMillis))
    return "INV-$ymd-"
}

fun buildReceiptText(
    fullTx: TransactionWithItems,
    settings: StoreSettingsEntity
): String {
    val tx = fullTx.transaction
    val garis = "--------------------------------"
    val sb = StringBuilder()
    sb.appendLine(settings.storeName.uppercase(localeId))
    if (settings.address.isNotBlank()) sb.appendLine(settings.address)
    if (settings.phone.isNotBlank()) sb.appendLine("Telp: ${settings.phone}")
    sb.appendLine(garis)
    sb.appendLine("No     : ${tx.invoiceNumber}")
    sb.appendLine("Tanggal: ${formatDateTimeId(tx.createdAt)}")
    if (tx.buyerName.isNotBlank()) sb.appendLine("Pembeli: ${tx.buyerName}")
    sb.appendLine("Bayar  : ${tx.paymentMethod}")
    sb.appendLine(garis)

    for (item in fullTx.items) {
        sb.appendLine(item.productName)
        sb.appendLine("  ${item.quantity} ${item.unit} x ${formatRupiah(item.sellPrice)} = ${formatRupiah(item.subtotal)}")
        if (item.note.isNotBlank()) {
            sb.appendLine("  Catatan: ${item.note}")
        }
    }

    sb.appendLine(garis)
    sb.appendLine("Subtotal  : ${formatRupiah(tx.subtotal)}")
    if (tx.discountAmount > 0) {
        sb.appendLine("Diskon    : -${formatRupiah(tx.discountAmount)}")
    }
    if (tx.taxAmount > 0) {
        sb.appendLine("${settings.taxLabel} (${tx.taxPercent.toInt()}%): ${formatRupiah(tx.taxAmount)}")
    }
    sb.appendLine("TOTAL     : ${formatRupiah(tx.totalAmount)}")
    if (tx.paymentMethod == "Tunai") {
        sb.appendLine("Diterima  : ${formatRupiah(tx.cashReceived)}")
        sb.appendLine("Kembali   : ${formatRupiah(tx.changeAmount)}")
    }
    sb.appendLine(garis)
    if (settings.receiptFooter.isNotBlank()) {
        sb.appendLine(settings.receiptFooter)
    }
    return sb.toString()
}
