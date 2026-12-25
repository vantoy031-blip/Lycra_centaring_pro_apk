package com.example.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.toColorInt
import com.example.data.local.ProductionEntryEntity
import com.example.domain.ColorSpec
import com.example.domain.ConeBagMath
import com.example.domain.ConeColorItem
import com.example.domain.DateTimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Offline multi-page A4 PDF generator using Android's built-in PdfDocument API.
 * Draws exact equal-split multi-color Cone Tip swatches on every entry & summary row.
 */
object ProductionPdfGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 28f
    private const val CONTENT_W = PAGE_W - MARGIN * 2

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        entries: List<ProductionEntryEntity>,
        filterTitle: String = "All Records"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = buildPdfBytes(entries, filterTitle)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(bytes)
            } ?: throw IllegalStateException("Cannot open destination PDF.")
            "PDF report exported (${entries.size} entries)."
        }
    }

    suspend fun sharePdf(
        context: Context,
        entries: List<ProductionEntryEntity>,
        filterTitle: String = "All Records"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = buildPdfBytes(entries, filterTitle)
            val cacheDir = File(context.cacheDir, "reports").apply { mkdirs() }
            cacheDir.listFiles()
                ?.filter { it.isFile && it.name.startsWith("production_") && System.currentTimeMillis() - it.lastModified() > 86_400_000L }
                ?.forEach { it.delete() }

            val fileName = "production_report_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.pdf"
            val file = File(cacheDir, fileName)
            FileOutputStream(file).use { it.write(bytes) }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Lycra Centering Pro v02 — Production Report ($filterTitle)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Production PDF Report").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    private fun buildPdfBytes(
        entries: List<ProductionEntryEntity>,
        filterTitle: String
    ): ByteArray {
        val doc = PdfDocument()
        val cBlue = "#1E40AF".toColorInt()
        val cBlueTint = "#E8F0FE".toColorInt()
        val cInk = "#0F172A".toColorInt()
        val cSlate = "#475569".toColorInt()
        val cLine = "#CBD5E1".toColorInt()
        val cAlt = "#F8FAFC".toColorInt()
        val cAmberBg = "#FEF3C7".toColorInt()
        val cAmber = "#92400E".toColorInt()

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            color = cLine
        }
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = cInk
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            color = cInk
        }
        val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = cInk
        }

        var pageNum = 0
        lateinit var page: PdfDocument.Page
        lateinit var canvas: Canvas
        var y = 0f

        fun drawFooter() {
            stroke.color = cLine
            canvas.drawLine(MARGIN, PAGE_H - 30f, PAGE_W - MARGIN, PAGE_H - 30f, stroke)
            body.textSize = 7.2f
            body.color = cSlate
            body.textAlign = Paint.Align.LEFT
            canvas.drawText("Developed by Inaya's Home Software  •  Lycra Centering Pro v02", MARGIN, PAGE_H - 18f, body)
            body.textAlign = Paint.Align.RIGHT
            canvas.drawText("Page $pageNum  •  24 Cones = 1 Bag", PAGE_W - MARGIN, PAGE_H - 18f, body)
            body.textAlign = Paint.Align.LEFT
        }

        fun startPage(firstPage: Boolean) {
            if (pageNum > 0) {
                drawFooter()
                doc.finishPage(page)
            }
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            if (firstPage) {
                fill.color = cBlueTint
                canvas.drawRoundRect(RectF(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 58f), 6f, 6f, fill)
                stroke.color = cBlue
                canvas.drawRoundRect(RectF(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 58f), 6f, 6f, stroke)

                bold.textSize = 15f
                bold.color = cBlue
                bold.textAlign = Paint.Align.LEFT
                canvas.drawText("LYCRA CENTERING PRO — VERSION 02", MARGIN + 12f, MARGIN + 22f, bold)

                bold.textSize = 9.5f
                bold.color = cInk
                canvas.drawText("CONE PRODUCTION & BAG CALCULATION REPORT", MARGIN + 12f, MARGIN + 37f, bold)

                body.textSize = 7.6f
                body.color = cSlate
                canvas.drawText("Filter: $filterTitle   •   Generated: ${DateTimeUtil.formatDateTime(System.currentTimeMillis())}   •   Rule: ${ConeBagMath.CONES_PER_BAG} cones = 1 bag", MARGIN + 12f, MARGIN + 50f, body)
                y = MARGIN + 70f
            } else {
                bold.textSize = 9f
                bold.color = cBlue
                canvas.drawText("LYCRA CENTERING PRO v02  •  Production Report ($filterTitle) — Cont.", MARGIN, MARGIN + 12f, bold)
                stroke.color = cLine
                canvas.drawLine(MARGIN, MARGIN + 18f, PAGE_W - MARGIN, MARGIN + 18f, stroke)
                y = MARGIN + 28f
            }
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_H - 42f) {
                startPage(firstPage = false)
            }
        }

        fun drawEqualSplitSwatch(colors: List<ConeColorItem>, rect: RectF) {
            if (colors.isEmpty()) {
                fill.color = "#CBD5E1".toColorInt()
                canvas.drawRect(rect, fill)
            } else {
                val segW = rect.width() / colors.size
                colors.forEachIndexed { i, c ->
                    fill.color = runCatching { c.normalizedHex.toColorInt() }.getOrDefault("#64748B".toColorInt())
                    canvas.drawRect(rect.left + i * segW, rect.top, rect.left + (i + 1) * segW, rect.bottom, fill)
                    if (i > 0) {
                        stroke.color = Color.WHITE
                        stroke.strokeWidth = 0.8f
                        canvas.drawLine(rect.left + i * segW, rect.top, rect.left + i * segW, rect.bottom, stroke)
                    }
                }
            }
            stroke.color = "#64748B".toColorInt()
            stroke.strokeWidth = 0.6f
            canvas.drawRect(rect, stroke)
        }

        val overall = ProductionSummaryHelper.overall(entries)
        startPage(firstPage = true)

        // Grand Total comparison KPIs (A vs B)
        val boxGap = 8f
        val boxW = (CONTENT_W - boxGap * 2) / 3f
        fun drawKpiBox(x: Float, title: String, value: String, sub: String, bg: Int, fg: Int) {
            fill.color = bg
            canvas.drawRoundRect(RectF(x, y, x + boxW, y + 48f), 5f, 5f, fill)
            stroke.color = fg
            stroke.strokeWidth = 0.6f
            canvas.drawRoundRect(RectF(x, y, x + boxW, y + 48f), 5f, 5f, stroke)
            bold.textSize = 6.5f
            bold.color = cSlate
            bold.textAlign = Paint.Align.LEFT
            canvas.drawText(title, x + 8f, y + 12f, bold)
            mono.textSize = 14f
            mono.color = fg
            canvas.drawText(value, x + 8f, y + 30f, mono)
            body.textSize = 6.6f
            body.color = cSlate
            canvas.drawText(sub, x + 8f, y + 42f, body)
        }
        drawKpiBox(MARGIN, "TOTAL CONES (${overall.entryCount} ENTRIES)", "${overall.totalCones}", "Universal 24 cones = 1 bag", cAlt, cInk)
        drawKpiBox(MARGIN + boxW + boxGap, "A. SUM OF INDIVIDUAL BAGS", "${overall.sumOfIndividualBags} Bags", "+ ${overall.sumOfIndividualRemaining} rem. cones summed", cBlueTint, cBlue)
        drawKpiBox(MARGIN + (boxW + boxGap) * 2, "B. COMBINED TOTAL CONE BAGS", "${overall.combinedCompleteBags} Bags", "+ ${overall.combinedRemainingCones} rem. cones combined", cAmberBg, cAmber)
        y += 60f

        // Table Header for Entries
        val colX = floatArrayOf(MARGIN, MARGIN + 26f, MARGIN + 80f, MARGIN + 136f, MARGIN + 292f, MARGIN + 340f, MARGIN + 382f, MARGIN + 426f, MARGIN + 484f)
        fun drawEntriesHeader() {
            fill.color = cBlue
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 18f, fill)
            bold.textSize = 6.8f
            bold.color = Color.WHITE
            bold.textAlign = Paint.Align.LEFT
            canvas.drawText("#", colX[0] + 4f, y + 12f, bold)
            canvas.drawText("COUNT", colX[1] + 2f, y + 12f, bold)
            canvas.drawText("LOT", colX[2] + 2f, y + 12f, bold)
            canvas.drawText("CONE TIP COLOR", colX[3] + 2f, y + 12f, bold)
            canvas.drawText("CONES", colX[4] + 2f, y + 12f, bold)
            canvas.drawText("BAGS", colX[5] + 2f, y + 12f, bold)
            canvas.drawText("REM", colX[6] + 2f, y + 12f, bold)
            canvas.drawText("DATE", colX[7] + 2f, y + 12f, bold)
            canvas.drawText("TIME", colX[8] + 2f, y + 12f, bold)
            y += 18f
        }

        bold.textSize = 8.5f
        bold.color = cBlue
        canvas.drawText("INDIVIDUAL PRODUCTION ENTRIES (${entries.size})", MARGIN, y + 10f, bold)
        y += 14f
        drawEntriesHeader()

        if (entries.isEmpty()) {
            body.textSize = 8f
            body.color = cSlate
            canvas.drawText("No production entries match this filter.", MARGIN + 6f, y + 16f, body)
            y += 26f
        } else {
            entries.forEachIndexed { idx, e ->
                if (y + 20f > PAGE_H - 42f) {
                    startPage(firstPage = false)
                    drawEntriesHeader()
                }
                if (idx % 2 == 1) {
                    fill.color = cAlt
                    canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 19f, fill)
                }
                stroke.color = "#E2E8F0".toColorInt()
                canvas.drawLine(MARGIN, y + 19f, PAGE_W - MARGIN, y + 19f, stroke)

                val colors = e.colors
                drawEqualSplitSwatch(colors, RectF(colX[3] + 2f, y + 3.5f, colX[3] + 34f, y + 15.5f))

                body.textSize = 6.9f
                body.color = cInk
                body.textAlign = Paint.Align.LEFT
                canvas.drawText("${idx + 1}", colX[0] + 4f, y + 12.5f, body)
                canvas.drawText(e.countSnapshot.take(10), colX[1] + 2f, y + 12.5f, body)
                canvas.drawText(e.lotSnapshot.take(10), colX[2] + 2f, y + 12.5f, body)
                canvas.drawText(ColorSpec.formatColorNames(colors).take(26), colX[3] + 38f, y + 12.5f, body)

                mono.textSize = 7.2f
                mono.color = cInk
                canvas.drawText("${e.totalCones}", colX[4] + 2f, y + 12.5f, mono)
                mono.color = cBlue
                canvas.drawText("${e.completeBags}", colX[5] + 2f, y + 12.5f, mono)
                mono.color = cAmber
                canvas.drawText("${e.remainingCones}", colX[6] + 2f, y + 12.5f, mono)

                body.color = cSlate
                body.textSize = 6.5f
                canvas.drawText(e.entryDate, colX[7] + 2f, y + 12.5f, body)
                canvas.drawText(DateTimeUtil.formatTime(e.entryTimeMs), colX[8] + 2f, y + 12.5f, body)
                y += 19f
            }
        }
        y += 14f

        fun drawSummaryTable(title: String, colLabel: String, items: List<ProductionGroupSummary>, showSwatches: Boolean = false) {
            if (items.isEmpty()) return
            ensureSpace(56f)
            bold.textSize = 8.5f
            bold.color = cBlue
            canvas.drawText(title, MARGIN, y + 10f, bold)
            y += 14f

            fill.color = "#334155".toColorInt()
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 16f, fill)
            bold.textSize = 6.6f
            bold.color = Color.WHITE
            canvas.drawText(colLabel, MARGIN + 6f, y + 11f, bold)
            canvas.drawText("ENTRIES", MARGIN + 205f, y + 11f, bold)
            canvas.drawText("TOTAL CONES", MARGIN + 255f, y + 11f, bold)
            canvas.drawText("A. INDIV BAGS", MARGIN + 330f, y + 11f, bold)
            canvas.drawText("B. COMBINED BAGS", MARGIN + 420f, y + 11f, bold)
            y += 16f

            items.forEachIndexed { idx, g ->
                ensureSpace(19f)
                if (idx % 2 == 1) {
                    fill.color = cAlt
                    canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 17f, fill)
                }
                stroke.color = "#E2E8F0".toColorInt()
                canvas.drawLine(MARGIN, y + 17f, PAGE_W - MARGIN, y + 17f, stroke)
                val labelX = if (showSwatches) {
                    drawEqualSplitSwatch(g.colors, RectF(MARGIN + 6f, y + 3f, MARGIN + 36f, y + 14f))
                    MARGIN + 42f
                } else MARGIN + 6f

                body.textSize = 7f
                body.color = cInk
                canvas.drawText(g.label.take(30), labelX, y + 11.5f, body)
                mono.textSize = 7f
                mono.color = cInk
                canvas.drawText("${g.totals.entryCount}", MARGIN + 205f, y + 11.5f, mono)
                canvas.drawText("${g.totals.totalCones}", MARGIN + 255f, y + 11.5f, mono)
                mono.color = cBlue
                canvas.drawText("${g.totals.sumOfIndividualBags} (+${g.totals.sumOfIndividualRemaining})", MARGIN + 330f, y + 11.5f, mono)
                mono.color = cAmber
                canvas.drawText("${g.totals.combinedCompleteBags} (+${g.totals.combinedRemainingCones})", MARGIN + 420f, y + 11.5f, mono)
                y += 17f
            }
            y += 12f
        }

        drawSummaryTable("COUNT-WISE SUMMARY", "COUNT", ProductionSummaryHelper.byCount(entries))
        drawSummaryTable("LOT-WISE SUMMARY", "LOT NUMBER", ProductionSummaryHelper.byLot(entries))
        drawSummaryTable("COLOR-WISE SUMMARY", "CONE TIP COLOR", ProductionSummaryHelper.byColor(entries), showSwatches = true)
        drawSummaryTable("DATE-WISE SUMMARY", "DATE", ProductionSummaryHelper.byDate(entries))

        drawFooter()
        doc.finishPage(page)

        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }
}
