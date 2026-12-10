package com.getcoffe.app.data.dashboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.text.NumberFormat
import java.util.Locale

object OwnerDashboardExporter {
    private val locale = Locale("id", "ID")

    private fun rupiah(value: Double): String =
        NumberFormat.getCurrencyInstance(locale).format(value)

    private fun paymentLabel(method: String): String =
        when (method.lowercase()) {
            "cash" -> "Tunai"
            "qris" -> "QRIS"
            "debit" -> "Debit"
            else -> method
        }

    private fun reportRows(data: OwnerDashboardData): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val summary = data.summary

        rows += listOf("RINGKASAN HARI INI")
        rows += listOf("Omzet", rupiah(summary.revenue))
        rows += listOf("Jumlah pesanan", summary.orderCount.toString())
        rows += listOf("Rata-rata nilai pesanan", rupiah(summary.averageOrderValue))
        rows += listOf(
            "Rata-rata waktu produksi",
            summary.averageProductionMinutes?.let {
                "%.1f menit".format(locale, it)
            } ?: "Belum tersedia"
        )

        rows += listOf("")
        rows += listOf("MENU TERLARIS")
        rows += listOf("Nama menu", "Jumlah terjual")
        data.bestSelling.forEach {
            rows += listOf(it.name, it.quantity.toString())
        }

        rows += listOf("")
        rows += listOf("JAM RAMAI")
        rows += listOf("Jam", "Jumlah pesanan")
        data.peakHours.forEach {
            rows += listOf(
                "%02d:00-%02d:00".format(
                    locale,
                    it.hour,
                    (it.hour + 1) % 24
                ),
                it.orderCount.toString()
            )
        }

        rows += listOf("")
        rows += listOf("METODE PEMBAYARAN")
        rows += listOf("Metode", "Jumlah transaksi", "Total")
        data.paymentMethods.forEach {
            rows += listOf(
                paymentLabel(it.method),
                it.transactionCount.toString(),
                rupiah(it.amount)
            )
        }

        rows += listOf("")
        rows += listOf("REKAP SHIFT KASIR")
        rows += listOf(
            "ID Kasir",
            "Modal awal",
            "Kas seharusnya",
            "Kas akhir",
            "Dibuka",
            "Ditutup"
        )
        data.shifts.forEach {
            rows += listOf(
                it.cashierId,
                rupiah(it.openingCash),
                it.expectedCash?.let(::rupiah) ?: "Belum dihitung",
                it.closingCash?.let(::rupiah) ?: "Belum ditutup",
                it.openedAt,
                it.closedAt ?: "Masih terbuka"
            )
        }

        return rows
    }

    private fun csvEscape(value: String): String =
        "\"" + value.replace("\"", "\"\"") + "\""

    fun exportCsv(context: Context, uri: Uri, data: OwnerDashboardData) {
        val csv = buildString {
            append('\uFEFF')
            appendLine(csvEscape("Laporan Dashboard Getcoffe"))
            reportRows(data).forEach { row ->
                appendLine(row.joinToString(",") { csvEscape(it) })
            }
        }

        val output = context.contentResolver.openOutputStream(uri)
            ?: error("Tidak dapat membuka file tujuan.")

        output.bufferedWriter(Charsets.UTF_8).use {
            it.write(csv)
        }
    }

    fun exportPdf(context: Context, uri: Uri, data: OwnerDashboardData) {
        val output = context.contentResolver.openOutputStream(uri)
            ?: error("Tidak dapat membuka file tujuan.")

        output.use { stream ->
            val document = PdfDocument()
            try {
                val pageWidth = 595
                val pageHeight = 842
                val left = 40f
                val lineHeight = 20f
                val bottom = 45f

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 18f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 10f
                    typeface = Typeface.DEFAULT
                }

                var pageNumber = 0
                var page: PdfDocument.Page? = null
                var canvas: Canvas? = null
                var y = 0f

                fun startPage() {
                    pageNumber++
                    val info = PdfDocument.PageInfo.Builder(
                        pageWidth,
                        pageHeight,
                        pageNumber
                    ).create()

                    page = document.startPage(info)
                    canvas = page!!.canvas
                    y = 48f

                    if (pageNumber == 1) {
                        canvas!!.drawText(
                            "Laporan Dashboard Getcoffe",
                            left,
                            y,
                            titlePaint
                        )
                        y += 32f
                    } else {
                        canvas!!.drawText(
                            "Laporan Dashboard Getcoffe (lanjutan)",
                            left,
                            y,
                            headingPaint
                        )
                        y += 28f
                    }
                }

                fun finishPage() {
                    page?.let { document.finishPage(it) }
                    page = null
                    canvas = null
                }

                fun drawLine(text: String, heading: Boolean = false) {
                    val paint = if (heading) headingPaint else bodyPaint
                    val maxChars = if (heading) 65 else 90
                    val parts = if (text.isEmpty()) listOf("") else text.chunked(maxChars)

                    parts.forEach { part ->
                        if (y > pageHeight - bottom) {
                            finishPage()
                            startPage()
                        }
                        canvas!!.drawText(part, left, y, paint)
                        y += lineHeight
                    }
                }

                startPage()

                reportRows(data).forEach { row ->
                    val isHeading = row.size == 1 && row[0].isNotEmpty()
                    drawLine(row.joinToString(" | "), isHeading)
                }

                finishPage()
                document.writeTo(stream)
            } finally {
                document.close()
            }
        }
    }
}
