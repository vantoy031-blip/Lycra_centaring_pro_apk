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
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.graphics.toColorInt
import com.example.data.local.SessionWithProblems
import com.example.domain.CenteringAnalysisEngine
import com.example.domain.CenteringAnalysisEngine.CenteringReportType
import com.example.domain.DateTimeUtil
import com.example.domain.SpindleSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Offline Excel (.xlsx), PDF (.pdf), and PNG (.png) exporter for Centering Analysis Reports.
 * Strictly read-only over saved SessionWithProblems data.
 */
object CenteringAnalysisExporter {

    private data class ExportTable(
        val title: String,
        val subtitle: String,
        val headers: List<String>,
        val rows: List<List<String>>,
        val footnotes: List<String>
    )

    private fun buildTable(
        sessions: List<SessionWithProblems>,
        reportType: CenteringReportType,
        startDate: String?,
        endDate: String?,
        machineFilter: String?,
        sideFilter: String?
    ): ExportTable {
        val dateText = when {
            startDate != null && endDate != null -> "$startDate to $endDate"
            startDate != null -> "From $startDate"
            endDate != null -> "Until $endDate"
            else -> "All Available History"
        }
        val scope = listOfNotNull(
            dateText,
            machineFilter?.let { "Machine: $it" },
            sideFilter?.let { "Side $it" }
        ).joinToString(" • ")

        val history = CenteringAnalysisEngine.getCenteringHistory(sessions, startDate, endDate, machineFilter, sideFilter)
        val commonNote = listOf(
            "528-Spindle Structure: Side A (${SpindleSpec.SIDE_A_START}-${SpindleSpec.SIDE_A_END}, ${SpindleSpec.SIDE_A_TOTAL}) | Side B (${SpindleSpec.SIDE_B_START}-${SpindleSpec.SIDE_B_END}, ${SpindleSpec.SIDE_B_TOTAL}).",
            "Total Problem Records = ${history.totalProblemRecords} | Unique Spindles = ${history.uniqueSpindleNumbers.size} | Repeated Spindles (2+ sessions) = ${history.repeatedSpindleNumbers.size}.",
            "Note: Absence from a newer inspection does not prove a spindle was repaired without verified evidence."
        )

        return when (reportType) {
            CenteringReportType.MACHINE_SUMMARY,
            CenteringReportType.MACHINE_COMPARISON -> {
                val cmp = CenteringAnalysisEngine.compareMachineInspectionHistory(sessions, startDate, endDate, sideFilter)
                val extra = if (cmp.inspectionFrequencyDiffers) {
                    listOf("Caution: Inspection frequencies differ (${cmp.minSessions}-${cmp.maxSessions} sessions). Raw totals alone do not prove worst/best condition.")
                } else emptyList()
                ExportTable(
                    title = if (reportType == CenteringReportType.MACHINE_COMPARISON) "Machine Comparison Report" else "Machine-wise Centering Summary",
                    subtitle = scope,
                    headers = listOf("Rank", "Machine", "Sessions", "Total Rec", "Unique", "Repeat", "Side A", "Side B", "Latest", "Avg/Sess"),
                    rows = cmp.machines.mapIndexed { idx, m ->
                        listOf(
                            "${idx + 1}", m.machineNumber, "${m.totalSessions}",
                            "${m.totalProblemRecords}", "${m.uniqueProblemSpindles}",
                            "${m.repeatedProblemSpindleCount}", "${m.sideAProblemRecords}",
                            "${m.sideBProblemRecords}", "${m.latestProblemCount}",
                            String.format(Locale.US, "%.1f", m.avgProblemsPerSession)
                        )
                    },
                    footnotes = commonNote + extra
                )
            }
            CenteringReportType.SPINDLE_FREQUENCY,
            CenteringReportType.TOP_10_SPINDLES -> {
                val list = if (reportType == CenteringReportType.TOP_10_SPINDLES) {
                    CenteringAnalysisEngine.getTopProblemSpindles(sessions, 10, startDate, endDate, machineFilter, sideFilter)
                } else {
                    CenteringAnalysisEngine.getSpindleProblemFrequency(sessions, startDate, endDate, machineFilter, sideFilter)
                }
                ExportTable(
                    title = if (reportType == CenteringReportType.TOP_10_SPINDLES) "Top 10 Problem Spindle Report" else "Spindle-wise Problem Frequency Report",
                    subtitle = scope,
                    headers = listOf("Rank", "Spindle", "Side", "Count", "Repeated", "In Latest", "Machines", "Dates"),
                    rows = list.mapIndexed { idx, item ->
                        listOf(
                            "${idx + 1}", "${item.spindleNumber}", item.side, "${item.occurrenceCount}",
                            if (item.isRepeated) "Yes" else "No",
                            if (item.presentInLatestSession) "Yes" else "No",
                            item.machines.joinToString(", "),
                            item.dates.take(3).joinToString(", ")
                        )
                    },
                    footnotes = commonNote
                )
            }
            CenteringReportType.REPEATED_SPINDLES -> {
                val list = CenteringAnalysisEngine.getRepeatedProblemSpindles(sessions, startDate, endDate, machineFilter, sideFilter)
                ExportTable(
                    title = "Repeated Problem Spindle Report (2+ Sessions)",
                    subtitle = scope,
                    headers = listOf("Rank", "Spindle", "Side", "Sessions", "In Latest", "Machines", "Dates"),
                    rows = list.mapIndexed { idx, item ->
                        listOf(
                            "${idx + 1}", "${item.spindleNumber}", item.side, "${item.occurrenceCount}",
                            if (item.presentInLatestSession) "Yes" else "Absent*",
                            item.machines.joinToString(", "),
                            item.dates.take(3).joinToString(", ")
                        )
                    },
                    footnotes = commonNote + "*Absent from latest inspection does not prove repair."
                )
            }
            CenteringReportType.SIDE_COMPARISON -> {
                val s = CenteringAnalysisEngine.getSideWiseProblemSummary(sessions, startDate, endDate, machineFilter)
                val pA = s.sideASharePercentOfProblems?.let { CenteringAnalysisEngine.formatPercent(it) } ?: "N/A"
                val pB = s.sideBSharePercentOfProblems?.let { CenteringAnalysisEngine.formatPercent(it) } ?: "N/A"
                ExportTable(
                    title = "Side A vs Side B Centering Report",
                    subtitle = scope,
                    headers = listOf("Side", "Spindle Range", "Capacity", "Problem Records", "Share of Problems", "Verified Rate"),
                    rows = listOf(
                        listOf("Side A", s.sideARange, "${s.sideASpindleCapacity}", "${s.sideAProblemCount}", pA, "N/A (untracked)"),
                        listOf("Side B", s.sideBRange, "${s.sideBSpindleCapacity}", "${s.sideBProblemCount}", pB, "N/A (untracked)")
                    ),
                    footnotes = commonNote + "Percentages reflect share of recorded problems. Verified inspected-spindle rate is unavailable because partial vs full inspected count is not stored."
                )
            }
            CenteringReportType.DATE_WISE -> {
                val rows = CenteringAnalysisEngine.getDateWiseInspectionSummary(sessions, startDate, endDate, machineFilter, sideFilter)
                ExportTable(
                    title = "Date-wise Inspection Report",
                    subtitle = scope,
                    headers = listOf("Date", "Sessions", "Machines", "Total Rec", "Unique", "Side A", "Side B"),
                    rows = rows.map { r ->
                        listOf(
                            r.dateKey, "${r.sessionCount}", r.machines.joinToString(", "),
                            "${r.totalProblemRecords}", "${r.uniqueSpindles}",
                            "${r.sideARecords}", "${r.sideBRecords}"
                        )
                    },
                    footnotes = commonNote
                )
            }
            CenteringReportType.LATEST_INSPECTION -> {
                val latest = CenteringAnalysisEngine.getLatestMachineInspection(history.sessions, machineFilter)
                val rows = if (latest == null) emptyList() else listOf(
                    listOf("Machine", latest.session.machineNumber),
                    listOf("Date & Time", DateTimeUtil.formatDateTime(latest.session.updatedAtMs)),
                    listOf("Status", latest.session.status),
                    listOf("Total Problem Spindles", "${latest.problemCount}"),
                    listOf("Side A (${SpindleSpec.SIDE_A_START}-${SpindleSpec.SIDE_A_END})", "${latest.sideAProblems.size}: ${latest.sideAProblems.joinToString(", ")}"),
                    listOf("Side B (${SpindleSpec.SIDE_B_START}-${SpindleSpec.SIDE_B_END})", "${latest.sideBProblems.size}: ${latest.sideBProblems.joinToString(", ")}")
                )
                ExportTable(
                    title = "Latest Inspection Summary",
                    subtitle = scope,
                    headers = listOf("Metric", "Value"),
                    rows = rows,
                    footnotes = commonNote
                )
            }
        }
    }

    // ---------- PNG ----------
    fun generateBitmap(
        sessions: List<SessionWithProblems>,
        reportType: CenteringReportType,
        startDate: String?,
        endDate: String?,
        machineFilter: String?,
        sideFilter: String?
    ): Bitmap {
        val table = buildTable(sessions, reportType, startDate, endDate, machineFilter, sideFilter)
        val width = 1280
        val rowHeight = 46
        val displayRows = table.rows.take(40)
        val height = (250 + (displayRows.size + 1) * rowHeight + table.footnotes.size * 34 + 80).coerceAtLeast(640)

        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor("#F4F1EA".toColorInt())

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val text = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header banner
        fill.color = "#111C2B".toColorInt()
        canvas.drawRect(0f, 0f, width.toFloat(), 150f, fill)
        fill.color = "#C28B2C".toColorInt()
        canvas.drawRect(0f, 142f, width.toFloat(), 150f, fill)

        text.color = Color.WHITE
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.textSize = 34f
        canvas.drawText(table.title, 48f, 68f, text)
        text.textSize = 20f
        text.typeface = Typeface.DEFAULT
        text.color = "#D8DDE3".toColorInt()
        canvas.drawText("LYCRA CENTERING PRO v03 • ${table.subtitle}", 48f, 108f, text)

        // Table
        val left = 40f
        val right = width - 40f
        val tableW = right - left
        val colCount = table.headers.size.coerceAtLeast(1)
        val colW = tableW / colCount
        var y = 185f

        fill.color = "#172638".toColorInt()
        canvas.drawRect(left, y, right, y + rowHeight, fill)
        text.color = Color.WHITE
        text.textSize = 16f
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        table.headers.forEachIndexed { idx, h ->
            canvas.drawText(h.take(18), left + idx * colW + 10f, y + 29f, text)
        }
        y += rowHeight

        text.typeface = Typeface.DEFAULT
        text.textSize = 15f
        if (displayRows.isEmpty()) {
            fill.color = Color.WHITE
            canvas.drawRect(left, y, right, y + rowHeight, fill)
            text.color = "#6B7280".toColorInt()
            canvas.drawText("No saved Centering Inspection records match this filter.", left + 16f, y + 29f, text)
            y += rowHeight
        } else {
            displayRows.forEachIndexed { rIdx, row ->
                fill.color = if (rIdx % 2 == 0) Color.WHITE else "#ECE8DE".toColorInt()
                canvas.drawRect(left, y, right, y + rowHeight, fill)
                text.color = "#1F2933".toColorInt()
                row.forEachIndexed { cIdx, cell ->
                    val maxLen = if (colCount <= 2) 60 else 20
                    canvas.drawText(cell.take(maxLen), left + cIdx * colW + 10f, y + 29f, text)
                }
                y += rowHeight
            }
        }

        // Footnotes
        y += 28f
        val noteRect = RectF(left, y, right, y + table.footnotes.size * 30f + 26f)
        fill.color = "#E9E3D5".toColorInt()
        canvas.drawRect(noteRect, fill)
        text.color = "#374151".toColorInt()
        text.textSize = 15f
        var ny = y + 28f
        table.footnotes.forEach { fn ->
            canvas.drawText(fn.take(118), left + 16f, ny, text)
            ny += 28f
        }

        text.color = "#6B7280".toColorInt()
        text.textSize = 14f
        canvas.drawText("Developed by Inaya's Home Software • Generated ${DateTimeUtil.formatDateTime(System.currentTimeMillis())}", left, height - 22f, text)
        return bmp
    }

    // ---------- PDF ----------
    suspend fun sharePdf(
        context: Context,
        sessions: List<SessionWithProblems>,
        reportType: CenteringReportType,
        startDate: String?,
        endDate: String?,
        machineFilter: String?,
        sideFilter: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = generateBitmap(sessions, reportType, startDate, endDate, machineFilter, sideFilter)
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create()
            val page = doc.startPage(pageInfo)
            page.canvas.drawBitmap(bmp, 0f, 0f, null)
            doc.finishPage(page)

            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "centering_analysis_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.pdf")
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Centering Analysis Report")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Centering PDF").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }

    // ---------- Excel (.xlsx) ----------
    suspend fun shareXlsx(
        context: Context,
        sessions: List<SessionWithProblems>,
        reportType: CenteringReportType,
        startDate: String?,
        endDate: String?,
        machineFilter: String?,
        sideFilter: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val table = buildTable(sessions, reportType, startDate, endDate, machineFilter, sideFilter)
            val bytes = buildSimpleXlsx(table)
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "centering_analysis_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.xlsx")
            FileOutputStream(file).use { it.write(bytes) }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Centering Analysis — ${table.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Centering Excel").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }

    suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap, tag: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "Lycra_Centering_${tag}_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LycraCenteringPro")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore record.")
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IllegalStateException("Bitmap compression failed.")
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            "Saved PNG to Pictures/LycraCenteringPro"
        }
    }

    suspend fun shareBitmap(context: Context, bitmap: Bitmap, tag: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "centering_${tag}_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Centering Analysis PNG").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }

    private fun xmlEscape(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun colName(index0: Int): String {
        var i = index0 + 1
        val sb = StringBuilder()
        while (i > 0) {
            val rem = (i - 1) % 26
            sb.insert(0, ('A' + rem))
            i = (i - 1) / 26
        }
        return sb.toString()
    }

    private fun buildSimpleXlsx(table: ExportTable): ByteArray {
        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            var r = 1
            fun addTextRow(values: List<String>) {
                append("""<row r="$r">""")
                values.forEachIndexed { idx, v ->
                    append("""<c r="${colName(idx)}$r" t="inlineStr"><is><t>${xmlEscape(v)}</t></is></c>""")
                }
                append("</row>")
                r++
            }
            addTextRow(listOf("LYCRA CENTERING PRO v03 — ${table.title}"))
            addTextRow(listOf(table.subtitle))
            addTextRow(emptyList())
            addTextRow(table.headers)
            table.rows.forEach { addTextRow(it) }
            addTextRow(emptyList())
            table.footnotes.forEach { addTextRow(listOf(it)) }
            append("</sheetData></worksheet>")
        }

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun put(path: String, xml: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""")
            put("_rels/.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
            put("xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Centering Analysis" sheetId="1" r:id="rId1"/></sheets></workbook>""")
            put("xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""")
            put("xl/worksheets/sheet1.xml", sheetXml)
        }
        return out.toByteArray()
    }
}
