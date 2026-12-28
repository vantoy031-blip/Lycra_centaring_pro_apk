package com.example.report

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.ProductionEntryEntity
import com.example.domain.ColorSpec
import com.example.domain.ConeBagMath
import com.example.domain.DateTimeUtil
import com.example.domain.ProductionCalculationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin offline OOXML (.xlsx) workbook generator with zero heavy dependencies.
 * Exports Individual Entries, Count/Lot/Color/Date Summaries, and Grand Total
 * distinguishing BOTH (A) Sum of Individual Entry Bags and (B) Combined Total Cone Bags.
 */
object ProductionExcelExporter {

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        entries: List<ProductionEntryEntity>,
        filterTitle: String = "All Records"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = buildXlsxBytes(entries, filterTitle)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(bytes)
            } ?: throw IllegalStateException("Cannot open destination file.")
            "Excel workbook exported (${entries.size} entries)."
        }
    }

    suspend fun shareXlsx(
        context: Context,
        entries: List<ProductionEntryEntity>,
        filterTitle: String = "All Records"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = buildXlsxBytes(entries, filterTitle)
            val cacheDir = File(context.cacheDir, "reports").apply { mkdirs() }
            cacheDir.listFiles()
                ?.filter { it.isFile && it.name.startsWith("production_") && System.currentTimeMillis() - it.lastModified() > 86_400_000L }
                ?.forEach { it.delete() }

            val fileName = "production_report_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.xlsx"
            val file = File(cacheDir, fileName)
            FileOutputStream(file).use { it.write(bytes) }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Lycra Centering Pro v03 — Bag-wise Production Report ($filterTitle)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Production Excel Report").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    private fun buildXlsxBytes(
        entries: List<ProductionEntryEntity>,
        filterTitle: String
    ): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun putXml(path: String, xml: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            putXml("[Content_Types].xml", CONTENT_TYPES_XML)
            putXml("_rels/.rels", ROOT_RELS_XML)
            putXml("xl/workbook.xml", WORKBOOK_XML)
            putXml("xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            putXml("xl/styles.xml", STYLES_XML)
            putXml("xl/worksheets/sheet1.xml", buildSheet1Xml(entries, filterTitle))
        }
        return out.toByteArray()
    }

    private fun buildSheet1Xml(
        entries: List<ProductionEntryEntity>,
        filterTitle: String
    ): String {
        val bagWise = ProductionCalculationEngine.aggregateProductionGroups(entries)
        val grandTotals = ProductionCalculationEngine.calculateGrandTotals(bagWise)
        val overall = ProductionSummaryHelper.overall(entries)
        val byCount = ProductionSummaryHelper.byCount(entries)
        val byLot = ProductionSummaryHelper.byLot(entries)
        val byColor = ProductionSummaryHelper.byColor(entries)
        val byDate = ProductionSummaryHelper.byDate(entries)

        val sb = StringBuilder(entries.size * 512 + 4096)
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")

        // Explicit column widths for readable opening in Excel / LibreOffice / Sheets
        sb.append("<cols>")
        val widths = listOf(10, 14, 16, 30, 16, 15, 16, 15, 14, 14, 28)
        widths.forEachIndexed { idx, w ->
            sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols>")
        sb.append("<sheetData>")

        var rowNum = 1
        fun appendRow(cells: List<XCell>) {
            sb.append("""<row r="$rowNum">""")
            cells.forEachIndexed { colIdx, cell ->
                val ref = "${colLetter(colIdx)}$rowNum"
                when (cell) {
                    is XCell.Str -> sb.append("""<c r="$ref" t="inlineStr" s="${cell.style}"><is><t>${esc(cell.value)}</t></is></c>""")
                    is XCell.Num -> sb.append("""<c r="$ref" t="n" s="${cell.style}"><v>${cell.value}</v></c>""")
                }
            }
            sb.append("</row>")
            rowNum++
        }

        // Title block
        appendRow(listOf(XCell.Str("LYCRA CENTERING PRO — VERSION 03  |  BAG-WISE PRODUCTION REPORT", STYLE_TITLE)))
        appendRow(listOf(XCell.Str("Filter: $filterTitle  |  Generated: ${DateTimeUtil.formatDateTime(System.currentTimeMillis())}  |  Rule: ${ConeBagMath.CONES_PER_BAG} Cones = 1 Full Bag (Strict Count + Lot + Color Grouping)", STYLE_SUBTITLE)))
        appendRow(listOf(XCell.Str("Developer: Inaya's Home Software  |  Accurate Production. Smart Calculation. Intelligent Assistance.", STYLE_SUBTITLE)))
        rowNum++ // blank row

        // Grand Total Summary (Strict Physical Group Totals)
        appendRow(listOf(XCell.Str("GRAND TOTAL SUMMARY (STRICT SEPARATE GROUPS)", STYLE_SECTION)))
        appendRow(
            listOf(
                XCell.Str("Metric", STYLE_HEADER),
                XCell.Str("Value", STYLE_HEADER),
                XCell.Str("Notes", STYLE_HEADER)
            )
        )
        appendRow(listOf(XCell.Str("Total Separate Groups", STYLE_CELL), XCell.Num(grandTotals.groupCount.toLong(), STYLE_INT), XCell.Str("Same Count + Lot + Color Combination", STYLE_CELL)))
        appendRow(listOf(XCell.Str("Total Source Entries", STYLE_CELL), XCell.Num(grandTotals.entryCount.toLong(), STYLE_INT), XCell.Str("Verified unique entries", STYLE_CELL)))
        appendRow(listOf(XCell.Str("Total Cones", STYLE_TOTAL_LBL), XCell.Num(grandTotals.totalCones, STYLE_TOTAL_NUM), XCell.Str("Exact integer arithmetic", STYLE_TOTAL_LBL)))
        appendRow(listOf(XCell.Str("Total Full Bags (Strict Sum)", STYLE_TOTAL_LBL), XCell.Num(grandTotals.totalFullBags, STYLE_TOTAL_NUM), XCell.Str("Sum of each separate group's full bags", STYLE_TOTAL_LBL)))
        appendRow(listOf(XCell.Str("Total Remaining Cones", STYLE_TOTAL_LBL), XCell.Num(grandTotals.totalRemainingCones, STYLE_TOTAL_NUM), XCell.Str("Never pooled across different groups", STYLE_TOTAL_LBL)))
        rowNum++

        // Bag-wise Production Report Table
        appendRow(listOf(XCell.Str("BAG-WISE PRODUCTION REPORT (COUNT + LOT + COLOR COMBINATION)", STYLE_SECTION)))
        appendRow(
            listOf(
                XCell.Str("Serial", STYLE_HEADER),
                XCell.Str("Count", STYLE_HEADER),
                XCell.Str("Lot Number", STYLE_HEADER),
                XCell.Str("Color Combination", STYLE_HEADER),
                XCell.Str("Entries", STYLE_HEADER),
                XCell.Str("Total Cones", STYLE_HEADER),
                XCell.Str("Full Bags", STYLE_HEADER),
                XCell.Str("Remaining", STYLE_HEADER),
                XCell.Str("Date Range", STYLE_HEADER)
            )
        )
        bagWise.forEach { g ->
            appendRow(
                listOf(
                    XCell.Num(g.serialNumber.toLong(), STYLE_INT),
                    XCell.Str(g.countLabel, STYLE_CELL),
                    XCell.Str(g.lotLabel, STYLE_CELL),
                    XCell.Str(g.colorDisplay, STYLE_CELL),
                    XCell.Num(g.entryCount.toLong(), STYLE_INT),
                    XCell.Num(g.totalCones, STYLE_INT),
                    XCell.Num(g.fullBags, STYLE_INT),
                    XCell.Num(g.remainingCones, STYLE_INT),
                    XCell.Str(g.dateRangeDisplay, STYLE_CELL)
                )
            )
        }
        appendRow(
            listOf(
                XCell.Str("TOTAL", STYLE_TOTAL_LBL),
                XCell.Str("", STYLE_TOTAL_LBL),
                XCell.Str("", STYLE_TOTAL_LBL),
                XCell.Str("${grandTotals.groupCount} group(s)", STYLE_TOTAL_LBL),
                XCell.Num(grandTotals.entryCount.toLong(), STYLE_TOTAL_NUM),
                XCell.Num(grandTotals.totalCones, STYLE_TOTAL_NUM),
                XCell.Num(grandTotals.totalFullBags, STYLE_TOTAL_NUM),
                XCell.Num(grandTotals.totalRemainingCones, STYLE_TOTAL_NUM),
                XCell.Str("Strict sum", STYLE_TOTAL_LBL)
            )
        )
        rowNum++

        // Individual Entries table
        appendRow(listOf(XCell.Str("INDIVIDUAL PRODUCTION ENTRIES", STYLE_SECTION)))
        appendRow(
            listOf(
                XCell.Str("Serial No.", STYLE_HEADER),
                XCell.Str("Count", STYLE_HEADER),
                XCell.Str("Lot Number", STYLE_HEADER),
                XCell.Str("Cone Tip Color (HEX)", STYLE_HEADER),
                XCell.Str("Total Cones", STYLE_HEADER),
                XCell.Str("Complete Bags", STYLE_HEADER),
                XCell.Str("Remaining Cones", STYLE_HEADER),
                XCell.Str("Entry Date", STYLE_HEADER),
                XCell.Str("Entry Time", STYLE_HEADER),
                XCell.Str("Color Split", STYLE_HEADER),
                XCell.Str("Notes", STYLE_HEADER)
            )
        )
        entries.forEachIndexed { idx, e ->
            val colors = e.colors
            val colorWithHex = if (colors.isEmpty()) "No Color"
            else colors.joinToString(" + ") { "${it.name} (${it.normalizedHex})" }
            val split = if (colors.size > 1) ColorSpec.splitPercentLabel(colors.size) else "100% solid"
            appendRow(
                listOf(
                    XCell.Num((idx + 1).toLong(), STYLE_INT),
                    XCell.Str(e.countSnapshot, STYLE_CELL),
                    XCell.Str(e.lotSnapshot, STYLE_CELL),
                    XCell.Str(colorWithHex, STYLE_CELL),
                    XCell.Num(e.totalCones.toLong(), STYLE_INT),
                    XCell.Num(e.completeBags.toLong(), STYLE_INT),
                    XCell.Num(e.remainingCones.toLong(), STYLE_INT),
                    XCell.Str(e.entryDate, STYLE_CELL),
                    XCell.Str(DateTimeUtil.formatTime(e.entryTimeMs), STYLE_CELL),
                    XCell.Str(split, STYLE_CELL),
                    XCell.Str(e.notes, STYLE_CELL)
                )
            )
        }
        // Table footer total
        appendRow(
            listOf(
                XCell.Str("TOTAL (A)", STYLE_TOTAL_LBL),
                XCell.Str("", STYLE_TOTAL_LBL),
                XCell.Str("", STYLE_TOTAL_LBL),
                XCell.Str("${overall.entryCount} entry(ies)", STYLE_TOTAL_LBL),
                XCell.Num(overall.totalCones, STYLE_TOTAL_NUM),
                XCell.Num(overall.sumOfIndividualBags, STYLE_TOTAL_NUM),
                XCell.Num(overall.sumOfIndividualRemaining, STYLE_TOTAL_NUM),
                XCell.Str("TOTAL (B):", STYLE_TOTAL_LBL),
                XCell.Num(overall.combinedCompleteBags, STYLE_TOTAL_NUM),
                XCell.Num(overall.combinedRemainingCones, STYLE_TOTAL_NUM),
                XCell.Str("Combined bags / rem", STYLE_TOTAL_LBL)
            )
        )
        rowNum++

        fun appendSummarySection(title: String, colLabel: String, items: List<ProductionGroupSummary>) {
            appendRow(listOf(XCell.Str(title, STYLE_SECTION)))
            appendRow(
                listOf(
                    XCell.Str(colLabel, STYLE_HEADER),
                    XCell.Str("Groups", STYLE_HEADER),
                    XCell.Str("Entries", STYLE_HEADER),
                    XCell.Str("Total Cones", STYLE_HEADER),
                    XCell.Str("Full Bags (Strict)", STYLE_HEADER),
                    XCell.Str("Remaining Cones", STYLE_HEADER)
                )
            )
            items.forEach { g ->
                appendRow(
                    listOf(
                        XCell.Str(g.label, STYLE_CELL),
                        XCell.Num(g.groupCount.toLong(), STYLE_INT),
                        XCell.Num(g.totals.entryCount.toLong(), STYLE_INT),
                        XCell.Num(g.totals.totalCones, STYLE_INT),
                        XCell.Num(g.totals.combinedCompleteBags, STYLE_INT),
                        XCell.Num(g.totals.combinedRemainingCones, STYLE_INT)
                    )
                )
            }
            rowNum++
        }

        appendSummarySection("COUNT-WISE SUMMARY", "Count", byCount)
        appendSummarySection("LOT-WISE SUMMARY", "Lot Number", byLot)
        appendSummarySection("COLOR-WISE SUMMARY", "Cone Tip Color", byColor)
        appendSummarySection("DATE-WISE SUMMARY", "Date", byDate)

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private sealed interface XCell {
        data class Str(val value: String, val style: Int) : XCell
        data class Num(val value: Long, val style: Int) : XCell
    }

    private fun colLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.append(('A' + (i % 26)))
            i = (i / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun esc(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') append(ch)
            }
        }
    }

    // Style indices referencing STYLES_XML <cellXfs>
    private const val STYLE_CELL = 0
    private const val STYLE_TITLE = 1
    private const val STYLE_SUBTITLE = 2
    private const val STYLE_SECTION = 3
    private const val STYLE_HEADER = 4
    private const val STYLE_INT = 5
    private const val STYLE_TOTAL_LBL = 6
    private const val STYLE_TOTAL_NUM = 7

    private const val CONTENT_TYPES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
        """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
        """<Default Extension="xml" ContentType="application/xml"/>""" +
        """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
        """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
        """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
        """</Types>"""

    private const val ROOT_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
        """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
        """</Relationships>"""

    private const val WORKBOOK_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""" +
        """<sheets><sheet name="Production Report" sheetId="1" r:id="rId1"/></sheets>""" +
        """</workbook>"""

    private const val WORKBOOK_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
        """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>""" +
        """<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""" +
        """</Relationships>"""

    private const val STYLES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
        """<fonts count="5">""" +
        """<font><sz val="10"/><color rgb="FF0F172A"/><name val="Calibri"/></font>""" +
        """<font><b/><sz val="14"/><color rgb="FF1E40AF"/><name val="Calibri"/></font>""" +
        """<font><i/><sz val="9"/><color rgb="FF475569"/><name val="Calibri"/></font>""" +
        """<font><b/><sz val="11"/><color rgb="FF1E40AF"/><name val="Calibri"/></font>""" +
        """<font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>""" +
        """</fonts>""" +
        """<fills count="5">""" +
        """<fill><patternFill patternType="none"/></fill>""" +
        """<fill><patternFill patternType="gray125"/></fill>""" +
        """<fill><patternFill patternType="solid"><fgColor rgb="FF1E40AF"/></patternFill></fill>""" +
        """<fill><patternFill patternType="solid"><fgColor rgb="FFE8F0FE"/></patternFill></fill>""" +
        """<fill><patternFill patternType="solid"><fgColor rgb="FFFEF3C7"/></patternFill></fill>""" +
        """</fills>""" +
        """<borders count="2">""" +
        """<border><left/><right/><top/><bottom/><diagonal/></border>""" +
        """<border>""" +
        """<left style="thin"><color rgb="FFD0D7E2"/></left>""" +
        """<right style="thin"><color rgb="FFD0D7E2"/></right>""" +
        """<top style="thin"><color rgb="FFD0D7E2"/></top>""" +
        """<bottom style="thin"><color rgb="FFD0D7E2"/></bottom>""" +
        """<diagonal/></border>""" +
        """</borders>""" +
        """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
        """<cellXfs count="8">""" +
        """<xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1"/>""" + // 0 cell
        """<xf numFmtId="0" fontId="1" fillId="3" borderId="0" applyFont="1" applyFill="1"/>""" + // 1 title
        """<xf numFmtId="0" fontId="2" fillId="0" borderId="0" applyFont="1"/>""" + // 2 subtitle
        """<xf numFmtId="0" fontId="3" fillId="3" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>""" + // 3 section
        """<xf numFmtId="0" fontId="4" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>""" + // 4 header
        """<xf numFmtId="3" fontId="0" fillId="0" borderId="1" applyNumberFormat="1" applyBorder="1"/>""" + // 5 int
        """<xf numFmtId="0" fontId="3" fillId="4" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>""" + // 6 total label
        """<xf numFmtId="3" fontId="3" fillId="4" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyNumberFormat="1"/>""" + // 7 total num
        """</cellXfs>""" +
        """</styleSheet>"""
}
