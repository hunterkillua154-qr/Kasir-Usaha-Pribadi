package id.kasirzamrud.offline.util

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import id.kasirzamrud.offline.data.local.PosDatabase
import id.kasirzamrud.offline.data.local.entity.ExpenseEntity
import id.kasirzamrud.offline.data.local.entity.StoreSettingsEntity
import id.kasirzamrud.offline.data.local.entity.TransactionWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.Charset
import java.util.UUID

object ExportAndPrinterHelper {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun shareText(context: Context, title: String, content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, title))
        }
    }

    private fun pruneExportCache(exportDir: File) {
        val cutoff = System.currentTimeMillis() - 86_400_000L
        exportDir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }

    /**
     * Menyalin & mengompresi foto galeri (maks 720px, JPEG 82%) ke penyimpanan internal agar ringan di RAM & disk.
     */
    fun copyUriToInternalFile(context: Context, sourceUri: Uri, prefix: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "images").apply { mkdirs() }
            val dest = File(dir, "$prefix-${System.currentTimeMillis()}.jpg")

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }

            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                var sampleSize = 1
                val maxEdge = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxEdge / sampleSize > 720) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, opts)
                }
                if (decoded != null) {
                    val scale = 720f / maxOf(decoded.width, decoded.height).coerceAtLeast(1)
                    val finalBmp = if (scale < 1f) {
                        Bitmap.createScaledBitmap(
                            decoded,
                            (decoded.width * scale).toInt().coerceAtLeast(1),
                            (decoded.height * scale).toInt().coerceAtLeast(1),
                            true
                        ).also {
                            if (it !== decoded) decoded.recycle()
                        }
                    } else decoded

                    FileOutputStream(dest).use { out ->
                        finalBmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    }
                    finalBmp.recycle()
                    return@runCatching Uri.fromFile(dest).toString()
                }
            }

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }

    fun exportTextAsPdfAndShare(
        context: Context,
        fileName: String,
        title: String,
        lines: List<String>
    ) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        pruneExportCache(exportDir)
        val pdfFile = File(exportDir, "$fileName.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 18f
            color = android.graphics.Color.parseColor("#0F5132")
        }
        val bodyPaint = Paint().apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 10.5f
            color = android.graphics.Color.parseColor("#112A1E")
        }

        var y = 48f
        canvas.drawText(title, 36f, y, titlePaint)
        y += 28f

        for (line in lines) {
            if (y > 800f) {
                doc.finishPage(page)
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
            }
            canvas.drawText(line, 36f, y, bodyPaint)
            y += 16f
        }
        doc.finishPage(page)

        FileOutputStream(pdfFile).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Bagikan $title"))
        }
    }

    /**
     * Merender struk ke gambar PNG lokal lalu membagikannya lewat Share Sheet (WhatsApp, dll).
     */
    fun exportReceiptAsImageAndShare(
        context: Context,
        fileName: String,
        receiptText: String
    ) {
        val lines = receiptText.lines()
        val lineHeight = 30
        val width = 580
        val height = (lines.size * lineHeight + 72).coerceAtLeast(320)

        val bitmap = android.graphics.Bitmap.createBitmap(
            width,
            height,
            android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.parseColor("#FAF7F0"))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 20f
            color = android.graphics.Color.parseColor("#112A1E")
        }

        var y = 44f
        for (line in lines) {
            canvas.drawText(line, 28f, y, paint)
            y += lineHeight
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        pruneExportCache(exportDir)
        val imgFile = File(exportDir, "$fileName.png")
        FileOutputStream(imgFile).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 92, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imgFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Bagikan Gambar Struk"))
        }
    }

    fun exportReportCsvAndShare(
        context: Context,
        settings: StoreSettingsEntity,
        periodLabel: String,
        transactions: List<TransactionWithItems>,
        expenses: List<ExpenseEntity>
    ) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        pruneExportCache(exportDir)
        val csvFile = File(exportDir, "Laporan-${System.currentTimeMillis()}.csv")

        val omzet = transactions.sumOf { it.transaction.totalAmount }
        val hpp = transactions.sumOf { it.transaction.totalCost }
        val labaKotor = transactions.sumOf { it.transaction.grossProfit }
        val totalPengeluaran = expenses.sumOf { it.amount }
        val labaBersih = labaKotor - totalPengeluaran

        val sb = StringBuilder()
        sb.appendLine("Toko,${settings.storeName}")
        sb.appendLine("Periode,$periodLabel")
        sb.appendLine("Omzet,$omzet")
        sb.appendLine("HPP,$hpp")
        sb.appendLine("Laba Kotor,$labaKotor")
        sb.appendLine("Total Pengeluaran,$totalPengeluaran")
        sb.appendLine("Laba Bersih,$labaBersih")
        sb.appendLine()
        sb.appendLine("Invoice,Tanggal,Metode,Total,Laba Kotor")
        for (item in transactions) {
            val tx = item.transaction
            sb.appendLine("${tx.invoiceNumber},\"${formatDateTimeId(tx.createdAt)}\",${tx.paymentMethod},${tx.totalAmount},${tx.grossProfit}")
        }
        sb.appendLine()
        sb.appendLine("Pengeluaran,Kategori,Tanggal,Nominal")
        for (exp in expenses) {
            sb.appendLine("\"${exp.title}\",${exp.category},\"${formatDateId(exp.dateMillis)}\",${exp.amount}")
        }

        csvFile.writeText("\uFEFF" + sb.toString(), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Bagikan Laporan CSV"))
        }
    }

    fun isBluetoothEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter?.isEnabled == true
    }

    /**
     * Mengambil daftar printer Bluetooth yang sudah dipasangkan (paired) di perangkat.
     */
    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): List<BluetoothDevice> {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = manager?.adapter
        return adapter?.bondedDevices?.toList().orEmpty()
    }

    /**
     * Mengirim perintah ESC/POS ke printer thermal Bluetooth 58mm.
     */
    @SuppressLint("MissingPermission")
    suspend fun printThermal58mm(
        device: BluetoothDevice,
        receiptText: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()
            socket.outputStream.use { os ->
                // Reset printer ESC @
                os.write(byteArrayOf(0x1B, 0x40))
                os.write(receiptText.toByteArray(Charset.forName("UTF-8")))
                // Feed 3 baris dan potong kertas jika didukung
                os.write(byteArrayOf(0x0A, 0x0A, 0x0A))
                os.flush()
            }
            socket.close()
        }
    }

    /**
     * Backup file database SQLite langsung ke penyimpanan lokal pilihan pengguna.
     */
    suspend fun backupDatabaseToUri(context: Context, db: PosDatabase, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                db.checkpointWal()
                val dbFile = context.getDatabasePath(PosDatabase.DB_NAME)
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    FileInputStream(dbFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: error("Gagal membuka lokasi tujuan backup")
                Unit
            }
        }

    /**
     * Restore database SQLite dari file backup lokal.
     */
    suspend fun restoreDatabaseFromUri(context: Context, sourceUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                PosDatabase.closeAndClearInstance()
                val dbFile = context.getDatabasePath(PosDatabase.DB_NAME)
                val walFile = File(dbFile.path + "-wal")
                val shmFile = File(dbFile.path + "-shm")
                walFile.delete()
                shmFile.delete()

                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(dbFile, false).use { out ->
                        input.copyTo(out)
                    }
                } ?: error("Gagal membaca file backup")
                Unit
            }
        }

    fun relaunchApp(context: Context) {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(context.packageName) ?: return
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(launchIntent)
        Runtime.getRuntime().exit(0)
    }
}
