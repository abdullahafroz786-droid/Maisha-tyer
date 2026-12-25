package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.model.BusinessSettings
import com.example.model.BusinessSnapshot
import com.example.model.BusinessTransaction
import com.example.model.PaymentMethod
import com.example.model.TxType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class PrintLayoutMode(val labelBn: String) {
    A4_INVOICE("A4 ইনভয়েস"),
    THERMAL_80MM("৮০ মি.মি. থার্মাল"),
    CHALLAN_A4("ডেলিভারি চালান (A4)")
}

object PdfPrintHelper {

    fun generateInvoicePdf(
        context: Context,
        tx: BusinessTransaction,
        settings: BusinessSettings,
        mode: PrintLayoutMode
    ): File {
        val doc = PdfDocument()
        val isThermal = mode == PrintLayoutMode.THERMAL_80MM
        val pageWidth = if (isThermal) 226 else 595 // 80mm ≈ 226pt, A4 = 595pt
        val baseHeight = if (isThermal) (360 + tx.items.size * 28) else 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, baseHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 42, 68)
            textSize = if (isThermal) 12f else 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isThermal) Paint.Align.CENTER else Paint.Align.LEFT
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = if (isThermal) 8f else 10.5f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = if (isThermal) 8.5f else 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = if (isThermal) 7.5f else 9f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }

        val pad = if (isThermal) 10f else 36f
        var y = if (isThermal) 20f else 48f
        val xCenter = pageWidth / 2f
        val rightEdge = pageWidth - pad

        if (isThermal) {
            canvas.drawText(settings.businessName, xCenter, y, titlePaint)
            y += 14f
            mutedPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("Phone: ${settings.phone}", xCenter, y, mutedPaint)
            y += 11f
            canvas.drawText(settings.address, xCenter, y, mutedPaint)
            y += 12f
            mutedPaint.textAlign = Paint.Align.LEFT
        } else {
            canvas.drawText(settings.businessName, pad, y, titlePaint)
            y += 16f
            canvas.drawText("${settings.businessNameEn} • Phone: ${settings.phone}", pad, y, mutedPaint)
            y += 13f
            canvas.drawText(settings.address, pad, y, mutedPaint)
            y -= 10f
            boldPaint.textAlign = Paint.Align.RIGHT
            val docLabel = when (mode) {
                PrintLayoutMode.CHALLAN_A4 -> "ডেলিভারি চালান (CHALLAN)"
                else -> TxType.safeValueOf(tx.txType).labelBn + " ইনভয়েস"
            }
            canvas.drawText(docLabel, rightEdge, y, boldPaint)
            y += 14f
            boldPaint.textAlign = Paint.Align.LEFT
            y += 16f
        }

        canvas.drawLine(pad, y, rightEdge, y, linePaint)
        y += if (isThermal) 12f else 18f

        val refNo = if (mode == PrintLayoutMode.CHALLAN_A4 && tx.challanNo.isNotBlank()) tx.challanNo else tx.invoiceNo
        canvas.drawText("নং: $refNo", pad, y, boldPaint)
        y += if (isThermal) 11f else 15f
        canvas.drawText("তারিখ: ${DhakaTime.formatDateTimeBn(tx.epochMillis)}", pad, y, bodyPaint)
        y += if (isThermal) 11f else 15f
        canvas.drawText("ক্রেতা/পক্ষ: ${tx.partyName}", pad, y, bodyPaint)
        y += if (isThermal) 11f else 15f
        canvas.drawText("পেমেন্ট মাধ্যম: ${PaymentMethod.safeValueOf(tx.paymentMethod).labelBn}", pad, y, bodyPaint)
        y += if (isThermal) 10f else 16f

        canvas.drawLine(pad, y, rightEdge, y, linePaint)
        y += if (isThermal) 12f else 16f

        // Table Header
        canvas.drawText("পণ্য", pad, y, boldPaint)
        if (!isThermal) {
            canvas.drawText("পরিমাণ", 320f, y, boldPaint)
            if (mode != PrintLayoutMode.CHALLAN_A4) {
                canvas.drawText("দর", 400f, y, boldPaint)
                boldPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("মোট", rightEdge, y, boldPaint)
                boldPaint.textAlign = Paint.Align.LEFT
            }
        } else {
            boldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("মোট", rightEdge, y, boldPaint)
            boldPaint.textAlign = Paint.Align.LEFT
        }
        y += if (isThermal) 8f else 10f
        canvas.drawLine(pad, y, rightEdge, y, linePaint)
        y += if (isThermal) 12f else 16f

        // Line items
        for (item in tx.items) {
            val itemLabel = item.name.take(if (isThermal) 22 else 42)
            canvas.drawText(itemLabel, pad, y, bodyPaint)
            if (isThermal) {
                y += 10f
                canvas.drawText("${item.quantity} ${item.unit} x ${BdtFormatter.formatPlain(item.unitPrice)}", pad, y, mutedPaint)
                bodyPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(BdtFormatter.format(item.lineTotal), rightEdge, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.LEFT
                y += 14f
            } else {
                canvas.drawText("${item.quantity} ${item.unit}", 320f, y, bodyPaint)
                if (mode != PrintLayoutMode.CHALLAN_A4) {
                    canvas.drawText(BdtFormatter.format(item.unitPrice), 400f, y, bodyPaint)
                    bodyPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(BdtFormatter.format(item.lineTotal), rightEdge, y, bodyPaint)
                    bodyPaint.textAlign = Paint.Align.LEFT
                }
                y += 18f
            }
        }

        canvas.drawLine(pad, y, rightEdge, y, linePaint)
        y += if (isThermal) 14f else 20f

        if (mode != PrintLayoutMode.CHALLAN_A4) {
            fun drawSumRow(label: String, value: String, bold: Boolean = false) {
                val p = if (bold) boldPaint else bodyPaint
                canvas.drawText(label, if (isThermal) pad else 340f, y, p)
                p.textAlign = Paint.Align.RIGHT
                canvas.drawText(value, rightEdge, y, p)
                p.textAlign = Paint.Align.LEFT
                y += if (isThermal) 13f else 17f
            }
            drawSumRow("মোট:", BdtFormatter.format(tx.subtotal))
            if (tx.discount > 0.0) drawSumRow("ছাড়:", "- ${BdtFormatter.format(tx.discount)}")
            drawSumRow("সর্বমোট বিল:", BdtFormatter.format(tx.totalAmount), bold = true)
            drawSumRow("পরিশোধিত:", BdtFormatter.format(tx.paidAmount))
            drawSumRow("বাকি:", BdtFormatter.format(tx.dueAmount), bold = tx.dueAmount > 0.0)
        } else {
            canvas.drawText("মোট পণ্য সংখ্যা: ${tx.items.sumOf { it.quantity }}", pad, y, boldPaint)
            y += 40f
            canvas.drawLine(pad, y, pad + 140f, y, linePaint)
            canvas.drawLine(rightEdge - 140f, y, rightEdge, y, linePaint)
            y += 14f
            canvas.drawText("গ্রহীতার স্বাক্ষর", pad, y, mutedPaint)
            mutedPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("বিক্রেতার স্বাক্ষর", rightEdge, y, mutedPaint)
            mutedPaint.textAlign = Paint.Align.LEFT
        }

        y += 22f
        mutedPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(settings.footerNote, xCenter, y, mutedPaint)

        doc.finishPage(page)

        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, "${refNo}_${mode.name}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun printInvoice(
        context: Context,
        tx: BusinessTransaction,
        settings: BusinessSettings,
        mode: PrintLayoutMode
    ) {
        val file = generateInvoicePdf(context, tx, settings, mode)
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    file.inputStream().use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(if (mode == PrintLayoutMode.THERMAL_80MM) PrintAttributes.MediaSize.ISO_A7 else PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print("Maisha_${tx.invoiceNo}", adapter, attrs)
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "PDF শেয়ার করুন"))
    }

    fun exportBackupJson(context: Context, snapshot: BusinessSnapshot, isDemo: Boolean): File {
        val root = JSONObject().apply {
            put("app", "MAISHA TYRE & BATTERY")
            put("version", 1)
            put("mode", if (isDemo) "DEMO" else "LIVE")
            put("exportedAt", DhakaTime.formatDateTimeBn(System.currentTimeMillis()))
            put("settings", JSONObject().apply {
                put("businessName", snapshot.settings.businessName)
                put("phone", snapshot.settings.phone)
                put("currency", snapshot.settings.currency)
                put("timezone", snapshot.settings.timezone)
                put("costingMethod", snapshot.settings.costingMethod)
            })
            put("productsCount", snapshot.products.size)
            put("products", JSONArray(snapshot.products.map { p ->
                JSONObject().apply {
                    put("sku", p.sku)
                    put("name", p.name)
                    put("category", p.category)
                    put("brand", p.brand)
                    put("sellingPrice", p.sellingPrice)
                    put("purchaseCost", p.purchaseCost)
                    put("currentStock", p.currentStock)
                    put("minStock", p.minStock)
                }
            }))
            put("partiesCount", snapshot.parties.size)
            put("transactionsCount", snapshot.transactions.size)
            put("transactions", JSONArray(snapshot.transactions.map { t ->
                JSONObject().apply {
                    put("invoiceNo", t.invoiceNo)
                    put("txType", t.txType)
                    put("dateKey", t.dateKey)
                    put("partyName", t.partyName)
                    put("totalAmount", t.totalAmount)
                    put("paidAmount", t.paidAmount)
                    put("dueAmount", t.dueAmount)
                }
            }))
            put("expensesCount", snapshot.expenses.size)
            put("auditLogsCount", snapshot.auditLogs.size)
        }
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(dir, "maisha_backup_${DhakaTime.todayKey()}.json")
        file.writeText(root.toString(2))
        return file
    }

    fun shareBackup(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "ব্যাকআপ ফাইল সংরক্ষণ/শেয়ার"))
    }
}
