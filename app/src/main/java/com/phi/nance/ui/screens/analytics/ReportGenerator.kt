package com.phi.nance.ui.screens.analytics

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.phi.nance.data.datastore.currencySymbol
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Classification
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.usecase.CategorizeExpenseUseCase
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod(val label: String, val days: Int) {
    WEEKLY("Weekly", 7),
    MONTHLY("Monthly", 30),
    YEARLY("Yearly", 365)
}

object ReportGenerator {

    fun generatePdfBytes(
        period: ReportPeriod,
        allTransactions: List<Transaction>,
        currencyCode: String
    ): Pair<ByteArray, String> {
        val curr = currencySymbol(currencyCode)
        val now = System.currentTimeMillis()
        val cutoff = now - period.days.toLong() * 24L * 60L * 60L * 1000L
        val txs = allTransactions.filter { it.timestamp >= cutoff }.sortedByDescending { it.timestamp }

        val expenses = txs.filter { it.type == TransactionType.EXPENSE }
        val income = txs.filter { it.type == TransactionType.INCOME }
        val totalExpense = expenses.sumOf { it.amount }
        val totalIncome = income.sumOf { it.amount }
        val net = totalIncome - totalExpense
        val savingsRate = if (totalIncome > 0) ((net / totalIncome) * 100).toInt().coerceIn(-100, 100) else 0
        val dailyBurn = totalExpense / period.days.coerceAtLeast(1)

        val categorize = CategorizeExpenseUseCase()
        val categorized = categorize.categorizeAll(expenses)
        val usefulSpend = categorized.filter { it.second.classification == Classification.USEFUL }.sumOf { it.first.amount }
        val nonUsefulSpend = categorized.filter { it.second.classification == Classification.NON_USEFUL }.sumOf { it.first.amount }

        val byCategory = expenses.groupBy { Category.fromSlug(it.category) }
            .map { (cat, list) -> Triple(cat.label, list.sumOf { it.amount }, list.size) }
            .sortedByDescending { it.second }

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 11f
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10.5f
            isAntiAlias = true
        }
        val boldBodyPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9.5f
            isAntiAlias = true
        }

        // Header banner
        val headerPaint = Paint().apply { color = Color.rgb(37, 99, 235) }
        canvas.drawRoundRect(RectF(28f, 24f, pageWidth - 28f, 102f), 14f, 14f, headerPaint)
        canvas.drawText("Save.it — ${period.label} Financial Report", 44f, 58f, titlePaint)
        val dateStr = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault()).format(Date(now))
        canvas.drawText("Generated $dateStr · ${txs.size} transactions analyzed", 44f, 82f, subtitlePaint)

        var y = 126f

        // KPI Boxes
        val kpiWidth = (pageWidth - 56f - 24f) / 3f
        val kpis = listOf(
            Triple("Total Income", "$curr${fmt(totalIncome)}", Color.rgb(13, 148, 136)),
            Triple("Total Spent", "$curr${fmt(totalExpense)}", Color.rgb(220, 38, 38)),
            Triple("Savings Rate", "$savingsRate% (${if (net >= 0) "+" else "-"}$curr${fmt(kotlin.math.abs(net))})", Color.rgb(37, 99, 235))
        )
        kpis.forEachIndexed { idx, (label, valText, accent) ->
            val left = 28f + idx * (kpiWidth + 12f)
            val boxPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
            canvas.drawRoundRect(RectF(left, y, left + kpiWidth, y + 60f), 10f, 10f, boxPaint)
            canvas.drawText(label, left + 12f, y + 22f, mutedPaint)
            val valPaint = Paint(boldBodyPaint).apply { color = accent; textSize = 13f }
            canvas.drawText(valText, left + 12f, y + 44f, valPaint)
        }
        y += 82f

        // Visual Bar Graph: Income vs Expenses + Essential vs Non-Essential
        canvas.drawText("Financial Overview & AI Spend Graph", 28f, y, headingPaint)
        y += 14f

        val chartBoxPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        canvas.drawRoundRect(RectF(28f, y, pageWidth - 28f, y + 120f), 10f, 10f, chartBoxPaint)

        val maxVal = maxOf(totalIncome, totalExpense, usefulSpend, nonUsefulSpend, 1.0)
        val graphBars = listOf(
            Triple("Income", totalIncome, Color.rgb(13, 148, 136)),
            Triple("Expenses", totalExpense, Color.rgb(220, 38, 38)),
            Triple("Essential", usefulSpend, Color.rgb(37, 99, 235)),
            Triple("Non-Essential", nonUsefulSpend, Color.rgb(217, 119, 6))
        )
        val maxBarWidth = 260f
        graphBars.forEachIndexed { i, (label, value, barCol) ->
            val rowY = y + 22f + i * 24f
            canvas.drawText(label, 42f, rowY + 4f, boldBodyPaint)
            val trackPaint = Paint().apply { color = Color.rgb(226, 232, 240) }
            canvas.drawRoundRect(RectF(140f, rowY - 7f, 140f + maxBarWidth, rowY + 7f), 6f, 6f, trackPaint)
            val w = ((value / maxVal) * maxBarWidth).toFloat().coerceAtLeast(if (value > 0) 6f else 0f)
            val barPaint = Paint().apply { color = barCol }
            if (w > 0f) {
                canvas.drawRoundRect(RectF(140f, rowY - 7f, 140f + w, rowY + 7f), 6f, 6f, barPaint)
            }
            canvas.drawText("$curr${fmt(value)}", 412f, rowY + 4f, boldBodyPaint)
        }
        y += 140f

        // Category Breakdown Bars
        if (byCategory.isNotEmpty()) {
            canvas.drawText("Category Distribution", 28f, y, headingPaint)
            y += 14f
            val palette = listOf(
                Color.rgb(37, 99, 235),
                Color.rgb(13, 148, 136),
                Color.rgb(245, 158, 11),
                Color.rgb(239, 68, 68),
                Color.rgb(139, 92, 246)
            )
            byCategory.take(6).forEachIndexed { idx, (catName, amt, count) ->
                val pct = if (totalExpense > 0) (amt / totalExpense * 100).toInt() else 0
                canvas.drawText("$catName ($count tx)", 28f, y + 12f, boldBodyPaint)
                canvas.drawText("$curr${fmt(amt)} · $pct%", pageWidth - 130f, y + 12f, bodyPaint)
                val barW = ((amt / totalExpense.coerceAtLeast(1.0)) * (pageWidth - 56f)).toFloat()
                val bgPaint = Paint().apply { color = Color.rgb(226, 232, 240) }
                val fgPaint = Paint().apply { color = palette[idx % palette.size] }
                canvas.drawRoundRect(RectF(28f, y + 18f, pageWidth - 28f, y + 25f), 4f, 4f, bgPaint)
                if (barW > 0f) {
                    canvas.drawRoundRect(RectF(28f, y + 18f, 28f + barW, y + 25f), 4f, 4f, fgPaint)
                }
                y += 34f
            }
            y += 8f
        }

        // Actionable Savings Insights
        canvas.drawText("Savings & Improvement Analysis", 28f, y, headingPaint)
        y += 16f
        val cut20 = nonUsefulSpend * 0.20
        val insightsLines = listOf(
            "• Daily Burn Rate: $curr${fmt(dailyBurn)}/day across ${period.label.lowercase()} window.",
            "• Non-Essential Spend: $curr${fmt(nonUsefulSpend)} — cutting 20% saves $curr${fmt(cut20)} (${curr}${fmt(cut20 * 12)}/yr).",
            if (totalIncome > 0 && savingsRate < 20) "• Savings Alert: Current savings rate is $savingsRate%. Aim for 20%+ ($curr${fmt(totalIncome * 0.2)})."
            else "• Cashflow Status: ${if (net >= 0) "Positive surplus of $curr${fmt(net)}." else "Deficit of $curr${fmt(-net)} — prioritize essentials."}"
        )
        insightsLines.forEach { line ->
            canvas.drawText(line, 28f, y, bodyPaint)
            y += 16f
        }
        y += 12f

        // Transaction Ledger
        if (txs.isNotEmpty()) {
            canvas.drawText("Transactions (${txs.size})", 28f, y, headingPaint)
            y += 16f
            val dateFmt = SimpleDateFormat("dd MMM", Locale.getDefault())
            txs.forEach { tx ->
                if (y > pageHeight - 40f) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 40f
                }
                val d = dateFmt.format(Date(tx.timestamp))
                val sign = if (tx.type == TransactionType.EXPENSE) "-" else "+"
                canvas.drawText(d, 28f, y, mutedPaint)
                canvas.drawText(tx.title.take(28), 80f, y, boldBodyPaint)
                canvas.drawText(Category.fromSlug(tx.category).label, 290f, y, mutedPaint)
                canvas.drawText("$sign$curr${fmt(tx.amount)}", pageWidth - 110f, y, boldBodyPaint)
                y += 16f
            }
        }

        doc.finishPage(page)
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()

        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date(now))
        val fileName = "SaveIt_${period.label}_Report_$stamp.pdf"
        return out.toByteArray() to fileName
    }

    fun savePdfToDownloads(context: Context, fileName: String, pdfBytes: ByteArray): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create file in Downloads")
            resolver.openOutputStream(uri)?.use { it.write(pdfBytes) }
                ?: error("Could not write PDF")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Saved to Downloads/$fileName"
        } else {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { it.write(pdfBytes) }
            "Saved to ${file.absolutePath}"
        }
    }

    fun sharePdfViaGmail(
        context: Context,
        fileName: String,
        pdfBytes: ByteArray,
        period: ReportPeriod,
        summaryBody: String
    ) {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, fileName)
        FileOutputStream(file).use { it.write(pdfBytes) }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Save.it ${period.label} Financial Report")
            putExtra(Intent.EXTRA_TEXT, summaryBody)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val gmailIntent = Intent(baseIntent).apply { setPackage("com.google.android.gm") }
        val chooser = if (gmailIntent.resolveActivity(context.packageManager) != null) {
            gmailIntent
        } else {
            Intent.createChooser(baseIntent, "Send ${period.label} Report")
        }
        context.startActivity(chooser)
    }

    private fun fmt(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v)
}
