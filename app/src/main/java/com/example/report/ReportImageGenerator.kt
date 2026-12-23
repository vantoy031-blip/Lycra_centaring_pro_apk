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
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.example.data.local.SessionWithProblems
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.SpindleSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReportImageGenerator {

    private const val WIDTH = 2400

    suspend fun generateReportBitmap(data: SessionWithProblems): Bitmap =
        withContext(Dispatchers.Default) {
            val sideAList = data.sideAProblems
            val sideBList = data.sideBProblems
            val sideALines = wrapSpindleList(sideAList, 112)
            val sideBLines = wrapSpindleList(sideBList, 112)

            // Exact vertical layout computation so problem lists never overflow even if all 528 spindles are marked
            val diagramTop = 462f
            val diagramBottom = 1396f
            val listTop = diagramBottom + 24f
            val lineHeight = 34f
            val listBoxHeight = 42f + 34f + (sideALines.size * lineHeight) + 22f + 34f + (sideBLines.size * lineHeight) + 34f
            val footerHeight = 114f
            val height = (listTop + listBoxHeight + footerHeight).toInt().coerceAtLeast(1720)

            val bitmap = createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Fresh Clean Classic Printable Report Sheet Palette
            val cBg = "#F4F6F9".toColorInt()
            val cWhite = "#FFFFFF".toColorInt()
            val cKeybed = "#E3E8EF".toColorInt()
            val cBorder = "#CBD5E1".toColorInt()
            val cBlue = "#1E40AF".toColorInt()
            val cBlueTint = "#E8F0FE".toColorInt()
            val cInk = "#0F172A".toColorInt()
            val cSlate = "#475569".toColorInt()
            val cEmerald = "#15803D".toColorInt()
            val cEmeraldBg = "#DCFCE7".toColorInt()
            val cAmber = "#B45309".toColorInt()
            val cAmberBg = "#FEF3C7".toColorInt()
            val cCrimson = "#DC2626".toColorInt()
            val cCrimsonLip = "#991B1B".toColorInt()
            val cCrimsonBg = "#FEE2E2".toColorInt()
            val cIvoryLip = "#94A3B8".toColorInt()

            canvas.drawColor(cBg)

            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }

            // Outer classic crisp frame
            fill.color = cWhite
            canvas.drawRoundRect(RectF(36f, 36f, WIDTH - 36f, height - 36f), 16f, 16f, fill)
            stroke.color = cBorder
            stroke.strokeWidth = 3f
            canvas.drawRoundRect(RectF(36f, 36f, WIDTH - 36f, height - 36f), 16f, 16f, stroke)

            // Classic Top Accent Strip
            val headerRect = RectF(64f, 64f, WIDTH - 64f, 234f)
            fill.color = cBlueTint
            canvas.drawRoundRect(headerRect, 12f, 12f, fill)
            stroke.color = cBlue
            stroke.strokeWidth = 2.5f
            canvas.drawRoundRect(headerRect, 12f, 12f, stroke)

            // Left title block
            textPaint.color = cBlue
            textPaint.textSize = 24f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("INDUSTRIAL SPINNING MACHINE INSPECTION REPORT", 104f, 114f, textPaint)

            textPaint.color = cInk
            textPaint.textSize = 58f
            canvas.drawText("LYCRA CENTERING PRO", 104f, 178f, textPaint)

            textPaint.color = cSlate
            textPaint.textSize = 24f
            canvas.drawText(
                "528-Spindle Symmetric Layout  •  Side A (1–264)  |  Side B (265–528)",
                104f,
                212f,
                textPaint
            )

            // Machine Number & Status badge right (auto-scales text so long machine IDs never overlap pill)
            val mcBadge = RectF(WIDTH - 820f, 92f, WIDTH - 96f, 208f)
            fill.color = cWhite
            canvas.drawRoundRect(mcBadge, 10f, 10f, fill)
            stroke.color = cBorder
            stroke.strokeWidth = 2f
            canvas.drawRoundRect(mcBadge, 10f, 10f, stroke)

            textPaint.color = cSlate
            textPaint.textSize = 21f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("MACHINE NUMBER", mcBadge.left + 28f, mcBadge.top + 38f, textPaint)

            val isDone = InspectionStatus.fromStored(data.session.status) == InspectionStatus.COMPLETED
            val pillRect = RectF(mcBadge.right - 208f, mcBadge.top + 34f, mcBadge.right - 24f, mcBadge.top + 84f)
            fill.color = if (isDone) cEmeraldBg else cAmberBg
            canvas.drawRoundRect(pillRect, 8f, 8f, fill)
            stroke.color = if (isDone) cEmerald else cAmber
            canvas.drawRoundRect(pillRect, 8f, 8f, stroke)
            textPaint.color = if (isDone) cEmerald else cAmber
            textPaint.textSize = 22f
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                if (isDone) "COMPLETED" else "IN PROGRESS",
                pillRect.centerX(),
                pillRect.centerY() + 8f,
                textPaint
            )

            val mcLabel = "M/C #${data.session.machineNumber}"
            val maxMcWidth = (pillRect.left - (mcBadge.left + 44f)).coerceAtLeast(160f)
            monoPaint.color = cBlue
            monoPaint.textAlign = Paint.Align.LEFT
            monoPaint.textSize = 48f
            while (monoPaint.textSize > 22f && monoPaint.measureText(mcLabel) > maxMcWidth) {
                monoPaint.textSize -= 2f
            }
            canvas.drawText(mcLabel, mcBadge.left + 28f, mcBadge.top + 90f, monoPaint)

            // Timestamp bar
            val tsRect = RectF(64f, 256f, WIDTH - 64f, 314f)
            fill.color = cBg
            canvas.drawRoundRect(tsRect, 8f, 8f, fill)
            stroke.color = cBorder
            stroke.strokeWidth = 1.5f
            canvas.drawRoundRect(tsRect, 8f, 8f, stroke)

            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = 23f
            textPaint.color = cSlate
            val dateStr = "Date: ${DateTimeUtil.formatDate(data.session.startTimeMs)}"
            val startStr = "Start: ${DateTimeUtil.formatTime(data.session.startTimeMs)}"
            val updStr = "Updated: ${DateTimeUtil.formatTime(data.session.updatedAtMs)}"
            val doneStr = data.session.completedAtMs?.let {
                "Completed: ${DateTimeUtil.formatTime(it)}"
            } ?: "Completed: —"
            canvas.drawText("$dateStr     |     $startStr     |     $updStr     |     $doneStr", 98f, 293f, textPaint)

            // KPI Summary Cards Row
            val kpis = listOf(
                Triple("TOTAL SPINDLES", "${SpindleSpec.TOTAL_SPINDLES}", cInk),
                Triple("SIDE A TOTAL", "${SpindleSpec.SIDE_A_TOTAL}", cInk),
                Triple("SIDE B TOTAL", "${SpindleSpec.SIDE_B_TOTAL}", cInk),
                Triple("PROBLEM SPINDLES", "${data.problemCount}", cCrimson),
                Triple("NORMAL SPINDLES", "${data.normalCount}", cEmerald),
                Triple("SIDE A PROBLEMS", "${sideAList.size}", cCrimson),
                Triple("SIDE B PROBLEMS", "${sideBList.size}", cCrimson)
            )
            val kpiGap = 16f
            val kpiStart = 64f
            val kpiWidth = (WIDTH - 128f - kpiGap * (kpis.size - 1)) / kpis.size
            val kpiTop = 336f
            val kpiBottom = 436f

            kpis.forEachIndexed { idx, (label, value, valueColor) ->
                val left = kpiStart + idx * (kpiWidth + kpiGap)
                val rect = RectF(left, kpiTop, left + kpiWidth, kpiBottom)
                val alertActive = valueColor == cCrimson && value != "0"
                fill.color = if (alertActive) cCrimsonBg else cBg
                canvas.drawRoundRect(rect, 10f, 10f, fill)
                stroke.color = if (alertActive) cCrimson else cBorder
                stroke.strokeWidth = 2f
                canvas.drawRoundRect(rect, 10f, 10f, stroke)

                textPaint.color = cSlate
                textPaint.textSize = 18f
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(label, rect.centerX(), rect.top + 32f, textPaint)

                monoPaint.color = valueColor
                monoPaint.textSize = 44f
                monoPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(value, rect.centerX(), rect.top + 82f, monoPaint)
            }

            // Main Split Spindle Diagram Tray
            val diagramRect = RectF(64f, diagramTop, WIDTH - 64f, diagramBottom)
            fill.color = cKeybed
            canvas.drawRoundRect(diagramRect, 12f, 12f, fill)
            stroke.color = cBorder
            stroke.strokeWidth = 2f
            canvas.drawRoundRect(diagramRect, 12f, 12f, stroke)

            // Center vertical brushed steel machine divider
            val centerX = WIDTH / 2f
            fill.color = cBorder
            canvas.drawRect(centerX - 18f, diagramTop + 10f, centerX + 18f, diagramBottom - 10f, fill)
            fill.color = cSlate
            canvas.drawRect(centerX - 4f, diagramTop + 18f, centerX + 4f, diagramBottom - 18f, fill)

            // Side Headers
            textPaint.textSize = 25f
            textPaint.color = cBlue
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(
                "SIDE A  (SPINDLES 1 – 264)  •  ${sideAList.size} PROBLEM(S)",
                98f,
                diagramTop + 44f,
                textPaint
            )

            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(
                "SIDE B  (SPINDLES 265 – 528)  •  ${sideBList.size} PROBLEM(S)",
                WIDTH - 98f,
                diagramTop + 44f,
                textPaint
            )

            // Exact symmetric grid: 12 columns × 22 rows = 264 spindles per side
            val cols = 12
            val rows = 22
            val gapX = 8f
            val gapY = 6f
            val problemSet = data.problemSet

            fun drawSideGrid(startNum: Int, endNum: Int, gridLeft: Float, gridRight: Float) {
                val totalW = gridRight - gridLeft
                val keyW = (totalW - gapX * (cols - 1)) / cols
                val gridTop = diagramTop + 68f
                val gridBottom = diagramBottom - 22f
                val totalH = gridBottom - gridTop
                val keyH = (totalH - gapY * (rows - 1)) / rows

                val keyRect = RectF()
                val lipRect = RectF()
                monoPaint.textAlign = Paint.Align.CENTER
                monoPaint.textSize = 19f

                for (index in 0..(endNum - startNum)) {
                    val spindle = startNum + index
                    val r = index / cols
                    val c = index % cols
                    val x = gridLeft + c * (keyW + gapX)
                    val y = gridTop + r * (keyH + gapY)
                    val isProb = problemSet.contains(spindle)

                    lipRect.set(x, y + 3f, x + keyW, y + keyH)
                    fill.color = if (isProb) cCrimsonLip else cIvoryLip
                    canvas.drawRoundRect(lipRect, 5f, 5f, fill)

                    keyRect.set(x, y, x + keyW, y + keyH - 3.5f)
                    fill.color = if (isProb) cCrimson else cWhite
                    canvas.drawRoundRect(keyRect, 5f, 5f, fill)
                    if (!isProb) {
                        stroke.color = cBorder
                        stroke.strokeWidth = 1f
                        canvas.drawRoundRect(keyRect, 5f, 5f, stroke)
                    }

                    monoPaint.color = if (isProb) Color.WHITE else cInk
                    canvas.drawText(spindle.toString(), keyRect.centerX(), keyRect.centerY() + 6.5f, monoPaint)
                }
            }

            drawSideGrid(SpindleSpec.SIDE_A_START, SpindleSpec.SIDE_A_END, 94f, centerX - 36f)
            drawSideGrid(SpindleSpec.SIDE_B_START, SpindleSpec.SIDE_B_END, centerX + 36f, WIDTH - 94f)

            // Problem Spindle Numbers Summary Box (guaranteed tall enough for all 528 spindles)
            val listRect = RectF(64f, listTop, WIDTH - 64f, listTop + listBoxHeight)
            fill.color = cBg
            canvas.drawRoundRect(listRect, 12f, 12f, fill)
            stroke.color = cBorder
            stroke.strokeWidth = 2f
            canvas.drawRoundRect(listRect, 12f, 12f, stroke)

            var lineY = listTop + 42f
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = 23f
            textPaint.color = cCrimson
            canvas.drawText("SIDE A PROBLEM SPINDLES (${sideAList.size}):", 98f, lineY, textPaint)

            lineY += 34f
            monoPaint.textAlign = Paint.Align.LEFT
            monoPaint.textSize = 23f
            monoPaint.color = if (sideAList.isEmpty()) cEmerald else cInk
            sideALines.forEach { line ->
                canvas.drawText(line, 98f, lineY, monoPaint)
                lineY += lineHeight
            }

            lineY += 22f
            textPaint.color = cCrimson
            canvas.drawText("SIDE B PROBLEM SPINDLES (${sideBList.size}):", 98f, lineY, textPaint)
            lineY += 34f
            monoPaint.color = if (sideBList.isEmpty()) cEmerald else cInk
            sideBLines.forEach { line ->
                canvas.drawText(line, 98f, lineY, monoPaint)
                lineY += lineHeight
            }

            // Legend + Branding Footer
            val footerTop = listRect.bottom + 14f
            fill.color = cWhite
            canvas.drawRoundRect(RectF(72f, footerTop + 18f, 108f, footerTop + 46f), 4f, 4f, fill)
            stroke.color = cBorder
            stroke.strokeWidth = 1.5f
            canvas.drawRoundRect(RectF(72f, footerTop + 18f, 108f, footerTop + 46f), 4f, 4f, stroke)
            textPaint.color = cSlate
            textPaint.textSize = 22f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Normal Spindle", 120f, footerTop + 40f, textPaint)

            fill.color = cCrimson
            canvas.drawRoundRect(RectF(310f, footerTop + 18f, 346f, footerTop + 46f), 4f, 4f, fill)
            canvas.drawText("Problem Found", 358f, footerTop + 40f, textPaint)

            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.color = cBlue
            textPaint.textSize = 26f
            canvas.drawText("Developed by Inaya's Home Software", WIDTH - 72f, footerTop + 32f, textPaint)
            textPaint.color = cSlate
            textPaint.textSize = 20f
            canvas.drawText(
                "Generated ${DateTimeUtil.formatDateTime(System.currentTimeMillis())}",
                WIDTH - 72f,
                footerTop + 60f,
                textPaint
            )

            bitmap
        }

    private fun wrapSpindleList(numbers: List<Int>, maxCharsPerLine: Int): List<String> {
        if (numbers.isEmpty()) return listOf("None — All spindles centered normally.")
        val lines = mutableListOf<String>()
        val builder = StringBuilder()
        numbers.forEachIndexed { idx, num ->
            val token = if (idx == numbers.lastIndex) num.toString() else "$num, "
            if (builder.isNotEmpty() && builder.length + token.length > maxCharsPerLine) {
                lines.add(builder.toString().trimEnd(',', ' '))
                builder.clear()
            }
            builder.append(token)
        }
        if (builder.isNotEmpty()) lines.add(builder.toString().trimEnd(',', ' '))
        return lines
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        machineNumber: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeMc = machineNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val fileName = "LycraCentering_MC${safeMc}_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/LycraCenteringPro"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create MediaStore entry")

                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                } ?: throw IllegalStateException("Could not open output stream")

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved to Pictures/LycraCenteringPro/$fileName"
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "LycraCenteringPro")
                dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                "Saved to ${file.absolutePath}"
            }
        }
    }

    suspend fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        machineNumber: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val safeMc = machineNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val cacheDir = File(context.cacheDir, "reports").apply { mkdirs() }
            // Prune stale cached reports to keep storage tidy
            cacheDir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(4)
                ?.forEach { runCatching { it.delete() } }

            val file = File(cacheDir, "LycraCentering_MC${safeMc}_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Lycra Centering Report - M/C #$machineNumber")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Lycra Centering Pro Inspection Report for Machine #$machineNumber.\nDeveloped by Inaya's Home Software."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Inspection Report").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
        }
    }
}
