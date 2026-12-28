package com.example.report

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.example.data.local.ProductionEntryEntity
import com.example.domain.ColorSpec
import com.example.domain.ConeBagMath
import com.example.domain.ConeColorItem
import com.example.domain.DateTimeUtil
import com.example.domain.ProductionCalculationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * High-resolution (2400px wide) printable PNG Production Report generator.
 * Renders exact equal-split multi-color Cone Tip swatches and distinguishes
 * (A) Sum of Individual Entry Bags vs (B) Combined Total Cone Bags.
 */
object ProductionReportImageGenerator {

    private const val WIDTH = 2400
    private const val MAX_DISPLAY_ROWS = 48

    suspend fun generateBitmap(
        entries: List<ProductionEntryEntity>,
        filterTitle: String = "All Records"
    ): Bitmap = withContext(Dispatchers.Default) {
        val allGroups = ProductionCalculationEngine.aggregateProductionGroups(entries)
        val grand = ProductionCalculationEngine.calculateGrandTotals(allGroups)
        val visibleGroups = allGroups.take(MAX_DISPLAY_ROWS)
        val hiddenCount = (allGroups.size - visibleGroups.size).coerceAtLeast(0)
        val byColor = ProductionSummaryHelper.byColor(entries).take(10)

        val headerHeight = 260f
        val kpiHeight = 190f
        val tableHeaderH = 68f
        val rowH = 62f
        val rowsBlockH = if (visibleGroups.isEmpty()) 110f else (visibleGroups.size * rowH + if (hiddenCount > 0) 56f else 0f)
        val colorSummaryH = if (byColor.isEmpty()) 0f else (96f + byColor.size * 52f)
        val footerH = 120f
        val height = (headerHeight + kpiHeight + tableHeaderH + rowsBlockH + colorSummaryH + footerH + 140f)
            .toInt()
            .coerceIn(1200, 6200)

        val bitmap = createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cBg = "#F4F6F9".toColorInt()
        val cWhite = "#FFFFFF".toColorInt()
        val cBorder = "#CBD5E1".toColorInt()
        val cBlue = "#1E40AF".toColorInt()
        val cBlueTint = "#E8F0FE".toColorInt()
        val cInk = "#0F172A".toColorInt()
        val cSlate = "#475569".toColorInt()
        val cAlt = "#F8FAFC".toColorInt()
        val cAmber = "#B45309".toColorInt()
        val cAmberBg = "#FEF3C7".toColorInt()
        val cEmerald = "#15803D".toColorInt()
        val cEmeraldBg = "#DCFCE7".toColorInt()

        canvas.drawColor(cBg)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        // Outer sheet
        fill.color = cWhite
        canvas.drawRoundRect(RectF(36f, 36f, WIDTH - 36f, height - 36f), 16f, 16f, fill)
        stroke.color = cBorder
        stroke.strokeWidth = 3f
        canvas.drawRoundRect(RectF(36f, 36f, WIDTH - 36f, height - 36f), 16f, 16f, stroke)

        // Header
        val hdr = RectF(64f, 64f, WIDTH - 64f, 240f)
        fill.color = cBlueTint
        canvas.drawRoundRect(hdr, 12f, 12f, fill)
        stroke.color = cBlue
        stroke.strokeWidth = 2.5f
        canvas.drawRoundRect(hdr, 12f, 12f, stroke)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = cBlue
        textPaint.textSize = 26f
        canvas.drawText("LYCRA CENTERING PRO  •  VERSION 03", 96f, 114f, textPaint)
        textPaint.color = cInk
        textPaint.textSize = 52f
        canvas.drawText("BAG-WISE PRODUCTION REPORT", 96f, 178f, textPaint)
        bodyPaint.color = cSlate
        bodyPaint.textSize = 24f
        canvas.drawText("Filter: $filterTitle   •   Strict Rule: Same Count + Lot + Color (24 Cones = 1 Bag)", 96f, 216f, bodyPaint)

        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.color = cBlue
        textPaint.textSize = 28f
        canvas.drawText("${grand.groupCount} GROUP(S)", WIDTH - 96f, 126f, textPaint)
        bodyPaint.textAlign = Paint.Align.RIGHT
        bodyPaint.color = cSlate
        bodyPaint.textSize = 23f
        canvas.drawText("Generated ${DateTimeUtil.formatDateTime(System.currentTimeMillis())}", WIDTH - 96f, 166f, bodyPaint)
        textPaint.color = cInk
        textPaint.textSize = 24f
        canvas.drawText("Inaya's Home Software", WIDTH - 96f, 210f, textPaint)

        // KPI comparison strip (Total Cones, A Individual Bags, B Combined Bags)
        var y = 268f
        val gap = 24f
        val kpiW = (WIDTH - 128f - gap * 2) / 3f
        fun drawKpi(x: Float, label: String, big: String, sub: String, bg: Int, fg: Int) {
            val rect = RectF(x, y, x + kpiW, y + 162f)
            fill.color = bg
            canvas.drawRoundRect(rect, 12f, 12f, fill)
            stroke.color = fg
            stroke.strokeWidth = 2f
            canvas.drawRoundRect(rect, 12f, 12f, stroke)

            textPaint.textAlign = Paint.Align.LEFT
            textPaint.color = cSlate
            textPaint.textSize = 21f
            canvas.drawText(label, x + 28f, y + 40f, textPaint)

            monoPaint.textAlign = Paint.Align.LEFT
            monoPaint.color = fg
            monoPaint.textSize = 56f
            canvas.drawText(big, x + 28f, y + 106f, monoPaint)

            bodyPaint.textAlign = Paint.Align.LEFT
            bodyPaint.color = cSlate
            bodyPaint.textSize = 22f
            canvas.drawText(sub, x + 28f, y + 140f, bodyPaint)
        }
        drawKpi(64f, "TOTAL CONES (${grand.entryCount} ENTRIES)", "${grand.totalCones}", "Across ${grand.groupCount} strict group(s)", cEmeraldBg, cEmerald)
        drawKpi(64f + kpiW + gap, "FULL BAGS (STRICT SUM)", "${grand.totalFullBags} Bags", "Sum of separate group bags", cBlueTint, cBlue)
        drawKpi(64f + (kpiW + gap) * 2, "REMAINING CONES", "${grand.totalRemainingCones} Cones", "Never cross-group pooled", cAmberBg, cAmber)
        y += 196f

        fun drawSwatch(colors: List<ConeColorItem>, rect: RectF) {
            if (colors.isEmpty()) {
                fill.color = "#CBD5E1".toColorInt()
                canvas.drawRect(rect, fill)
            } else {
                val sw = rect.width() / colors.size
                colors.forEachIndexed { idx, c ->
                    fill.color = runCatching { c.normalizedHex.toColorInt() }.getOrDefault("#64748B".toColorInt())
                    canvas.drawRect(rect.left + idx * sw, rect.top, rect.left + (idx + 1) * sw, rect.bottom, fill)
                    if (idx > 0) {
                        stroke.color = Color.WHITE
                        stroke.strokeWidth = 2.5f
                        canvas.drawLine(rect.left + idx * sw, rect.top, rect.left + idx * sw, rect.bottom, stroke)
                    }
                }
            }
            stroke.color = "#64748B".toColorInt()
            stroke.strokeWidth = 2f
            canvas.drawRect(rect, stroke)
        }

        // Bag-wise Strict Groups table
        val cols = floatArrayOf(82f, 165f, 380f, 600f, 1200f, 1400f, 1590f, 1790f, 1960f)
        fill.color = cBlue
        canvas.drawRoundRect(RectF(64f, y, WIDTH - 64f, y + tableHeaderH), 8f, 8f, fill)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = Color.WHITE
        textPaint.textSize = 22f
        val hy = y + 42f
        canvas.drawText("#", cols[0], hy, textPaint)
        canvas.drawText("COUNT", cols[1], hy, textPaint)
        canvas.drawText("LOT", cols[2], hy, textPaint)
        canvas.drawText("COLOR COMBINATION", cols[3], hy, textPaint)
        canvas.drawText("CONES", cols[4], hy, textPaint)
        canvas.drawText("BAGS", cols[5], hy, textPaint)
        canvas.drawText("REM", cols[6], hy, textPaint)
        canvas.drawText("ENTRIES", cols[7], hy, textPaint)
        canvas.drawText("DATE RANGE", cols[8], hy, textPaint)
        y += tableHeaderH

        if (visibleGroups.isEmpty()) {
            bodyPaint.textAlign = Paint.Align.CENTER
            bodyPaint.color = cSlate
            bodyPaint.textSize = 28f
            canvas.drawText("No production groups match this filter.", WIDTH / 2f, y + 66f, bodyPaint)
            y += 110f
        } else {
            visibleGroups.forEachIndexed { idx, g ->
                if (idx % 2 == 1) {
                    fill.color = cAlt
                    canvas.drawRect(64f, y, WIDTH - 64f, y + rowH, fill)
                }
                stroke.color = "#E2E8F0".toColorInt()
                stroke.strokeWidth = 1.5f
                canvas.drawLine(64f, y + rowH, WIDTH - 64f, y + rowH, stroke)

                val ry = y + 40f
                drawSwatch(g.colors, RectF(cols[3], y + 13f, cols[3] + 124f, y + 49f))

                bodyPaint.textAlign = Paint.Align.LEFT
                bodyPaint.textSize = 23f
                bodyPaint.color = cSlate
                canvas.drawText("${g.serialNumber}", cols[0], ry, bodyPaint)
                textPaint.textSize = 24f
                textPaint.color = cInk
                canvas.drawText(g.countLabel.take(10), cols[1], ry, textPaint)
                canvas.drawText(g.lotLabel.take(10), cols[2], ry, textPaint)
                bodyPaint.color = cInk
                canvas.drawText(g.colorDisplay.take(24), cols[3] + 140f, ry, bodyPaint)

                monoPaint.textSize = 26f
                monoPaint.color = cInk
                canvas.drawText("${g.totalCones}", cols[4], ry, monoPaint)
                monoPaint.color = cBlue
                canvas.drawText("${g.fullBags}", cols[5], ry, monoPaint)
                monoPaint.color = cAmber
                canvas.drawText("${g.remainingCones}", cols[6], ry, monoPaint)
                monoPaint.color = cSlate
                monoPaint.textSize = 23f
                canvas.drawText("${g.entryCount}", cols[7], ry, monoPaint)

                bodyPaint.color = cSlate
                bodyPaint.textSize = 21f
                canvas.drawText(g.dateRangeDisplay.take(22), cols[8], ry, bodyPaint)
                y += rowH
            }
            if (hiddenCount > 0) {
                bodyPaint.textAlign = Paint.Align.CENTER
                bodyPaint.color = cSlate
                bodyPaint.textSize = 22f
                canvas.drawText("+$hiddenCount additional groups included in Excel (.xlsx) & PDF exports.", WIDTH / 2f, y + 36f, bodyPaint)
                y += 56f
            }
        }

        // Color-wise Summary section
        if (byColor.isNotEmpty()) {
            y += 28f
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.color = cBlue
            textPaint.textSize = 26f
            canvas.drawText("COLOR-WISE SUMMARY (EQUAL-SPLIT SWATCHES)", 64f, y + 28f, textPaint)
            y += 44f

            byColor.forEachIndexed { idx, g ->
                if (idx % 2 == 1) {
                    fill.color = cAlt
                    canvas.drawRect(64f, y, WIDTH - 64f, y + 52f, fill)
                }
                drawSwatch(g.colors, RectF(80f, y + 10f, 194f, y + 42f))
                textPaint.color = cInk
                textPaint.textSize = 23f
                canvas.drawText(g.label.take(36), 214f, y + 34f, textPaint)
                monoPaint.textSize = 23f
                monoPaint.color = cInk
                canvas.drawText("${g.totals.totalCones} cones", 1180f, y + 34f, monoPaint)
                monoPaint.color = cBlue
                canvas.drawText("${g.groupCount} grp  •  ${g.totals.combinedCompleteBags} full bag(s)", 1480f, y + 34f, monoPaint)
                monoPaint.color = cAmber
                canvas.drawText("+ ${g.totals.combinedRemainingCones} rem", 1960f, y + 34f, monoPaint)
                y += 52f
            }
        }

        // Footer
        val footerY = height - 68f
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = cSlate
        textPaint.textSize = 21f
        canvas.drawText("Offline Industrial Textile Production Ledger  •  24 Cones = 1 Complete Bag", 72f, footerY, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.color = cBlue
        textPaint.textSize = 25f
        canvas.drawText("Developed by Inaya's Home Software", WIDTH - 72f, footerY, textPaint)

        bitmap
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        label: String = "Production"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safe = label.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val fileName = "LycraProduction_${safe}_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LycraCenteringPro")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create MediaStore entry")
                resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    ?: throw IllegalStateException("Could not open output stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved to Pictures/LycraCenteringPro/$fileName"
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "LycraCenteringPro")
                dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                "Saved to ${file.absolutePath}"
            }
        }
    }

    suspend fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        label: String = "Production"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safe = label.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val file = File(cacheDir, "production_${safe}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Lycra Centering Pro v03 — Bag-wise Production Report Image")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Production Report Image").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
