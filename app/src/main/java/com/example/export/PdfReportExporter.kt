package com.example.export

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.*
import com.example.data.repository.DatabaseSnapshot
import com.example.util.FileHelper
import com.example.util.TimeUtils
import com.example.util.formatDecimal
import com.example.util.toPersianDigits
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates official A4 multi-page Persian RTL PDF daily reports using native Android PdfDocument
 * and StaticLayout with bundled Vazirmatn typeface for accurate connected Persian typography.
 */
object PdfReportExporter {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 28f
    private const val CONTENT_W = PAGE_W - MARGIN * 2

    private val NAVY = Color.rgb(15, 39, 68)
    private val NAVY_SOFT = Color.rgb(22, 50, 92)
    private val ORANGE = Color.rgb(234, 88, 12)
    private val ORANGE_SOFT = Color.rgb(255, 241, 230)
    private val SLATE = Color.rgb(71, 85, 105)
    private val TEXT_DARK = Color.rgb(15, 23, 42)
    private val BORDER = Color.rgb(203, 213, 225)
    private val ROW_ALT = Color.rgb(244, 246, 249)
    private val GREEN = Color.rgb(5, 150, 105)

    fun generateDailyReportPdf(
        context: Context,
        snapshot: DatabaseSnapshot,
        mineId: Long,
        dateJalali: String,
        includeSensitiveBlasting: Boolean,
        includedDates: List<String> = listOf(dateJalali)
    ): File {
        val mine = snapshot.mines.firstOrNull { it.id == mineId }
        val mineName = mine?.name ?: "معدن"
        val mineLoc = mine?.location ?: ""
        val dates = (includedDates + dateJalali).map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted()
        val datesSet = dates.toSet()
        val isMultiDay = dates.size > 1

        val report = snapshot.dailyReports.firstOrNull { it.mineId == mineId && it.dateJalali == dateJalali }
        val selectedReports = snapshot.dailyReports
            .filter { it.mineId == mineId && it.dateJalali in datesSet }
            .sortedBy { it.dateJalali }
        val mLogs = snapshot.machineLogs.filter { it.mineId == mineId && it.dateJalali in datesSet }
            .sortedWith(compareBy<MachineLogEntity> { it.dateJalali }.thenBy { it.machineCode })
        val boreholes = snapshot.boreholes.filter { it.mineId == mineId && it.dateJalali in datesSet }
            .sortedWith(compareBy<BoreholeEntity> { it.dateJalali }.thenBy { it.boreholeCode })
        val blasting = snapshot.blastingLogs.filter { it.mineId == mineId && it.dateJalali in datesSet }
            .sortedWith(compareBy<BlastingLogEntity> { it.dateJalali }.thenBy { it.blockName })
        val fuel = snapshot.fuelLogs.filter { it.mineId == mineId && it.dateJalali in datesSet }
        val attendance = snapshot.attendanceLogs.filter { it.mineId == mineId && it.dateJalali in datesSet }
        val contractors = snapshot.contractors

        val allMineDates = buildSet {
            snapshot.machineLogs.filter { it.mineId == mineId && it.dateJalali <= dateJalali }.forEach { add(it.dateJalali) }
            snapshot.boreholes.filter { it.mineId == mineId && it.dateJalali <= dateJalali }.forEach { add(it.dateJalali) }
            snapshot.blastingLogs.filter { it.mineId == mineId && it.dateJalali <= dateJalali }.forEach { add(it.dateJalali) }
        }.sorted()
        val trendDates = if (isMultiDay) dates.takeLast(10) else allMineDates.takeLast(7)

        val typeface = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        val doc = PdfDocument()
        var pageIndex = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageIndex).create())
        var canvas = page.canvas
        var y = MARGIN

        val pagesList = mutableListOf<PdfDocument.Page>()

        fun paintText(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = size
            this.color = color
            this.typeface = if (bold) Typeface.create(typeface, Typeface.BOLD) else typeface
        }

        fun drawRtlText(
            text: String,
            x: Float,
            top: Float,
            width: Float,
            paint: TextPaint,
            align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
        ): Float {
            val safe = text.ifBlank { "-" }
            val layout = StaticLayout.Builder.obtain(safe, 0, safe.length, paint, width.toInt().coerceAtLeast(10))
                .setAlignment(align)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(2f, 1.1f)
                .build()
            canvas.save()
            canvas.translate(x, top)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        fun drawMiniHeader() {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY }
            canvas.drawRect(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 26f, p)
            drawRtlText(
                "گزارش روزانه معدن $mineName  |  تاریخ: ${dateJalali.toPersianDigits()}",
                MARGIN + 10f, MARGIN + 6f, CONTENT_W - 20f, paintText(9f, Color.WHITE, true)
            )
            y = MARGIN + 36f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_H - MARGIN - 28f) {
                pagesList.add(page)
                doc.finishPage(page)
                pageIndex++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageIndex).create())
                canvas = page.canvas
                drawMiniHeader()
            }
        }

        fun drawSectionTitle(title: String) {
            ensureSpace(30f)
            val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE }
            canvas.drawRoundRect(PAGE_W - MARGIN - 4f, y + 2f, PAGE_W - MARGIN, y + 18f, 2f, 2f, bar)
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            canvas.drawRoundRect(MARGIN, y, PAGE_W - MARGIN - 8f, y + 21f, 3f, 3f, bg)
            drawRtlText(title, MARGIN + 8f, y + 4f, CONTENT_W - 22f, paintText(10f, NAVY, true))
            y += 27f
        }

        fun drawTable(headers: List<String>, weights: List<Float>, rows: List<List<String>>) {
            if (rows.isEmpty()) {
                ensureSpace(22f)
                drawRtlText("موردی برای این تاریخ ثبت نشده است.", MARGIN + 6f, y, CONTENT_W - 12f, paintText(8.5f, SLATE))
                y += 20f
                return
            }
            val totalW = weights.sum()
            val colWidths = weights.map { (it / totalW) * CONTENT_W }
            val linePaint = Paint().apply { color = BORDER; strokeWidth = 0.6f; style = Paint.Style.STROKE }

            fun drawHeaderRow() {
                ensureSpace(24f)
                val bg = Paint().apply { color = NAVY_SOFT }
                canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 22f, bg)
                var rx = PAGE_W - MARGIN
                headers.forEachIndexed { idx, h ->
                    val cw = colWidths[idx]
                    rx -= cw
                    drawRtlText(h, rx + 3f, y + 5f, cw - 6f, paintText(7.5f, Color.WHITE, true), Layout.Alignment.ALIGN_CENTER)
                    canvas.drawRect(rx, y, rx + cw, y + 22f, linePaint)
                }
                y += 22f
            }

            drawHeaderRow()
            rows.forEachIndexed { rIdx, row ->
                val tp = paintText(7.5f, TEXT_DARK)
                var maxH = 18f
                row.forEachIndexed { cIdx, cellText ->
                    val safe = cellText.ifBlank { "-" }
                    val lay = StaticLayout.Builder.obtain(safe, 0, safe.length, tp, (colWidths[cIdx] - 6f).toInt().coerceAtLeast(10))
                        .setAlignment(Layout.Alignment.ALIGN_CENTER)
                        .setTextDirection(TextDirectionHeuristics.RTL)
                        .build()
                    maxH = maxOf(maxH, lay.height + 8f)
                }
                if (y + maxH > PAGE_H - MARGIN - 28f) {
                    pagesList.add(page)
                    doc.finishPage(page)
                    pageIndex++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageIndex).create())
                    canvas = page.canvas
                    drawMiniHeader()
                    drawHeaderRow()
                }
                if (rIdx % 2 == 1) {
                    val altBg = Paint().apply { color = ROW_ALT }
                    canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + maxH, altBg)
                }
                var rx = PAGE_W - MARGIN
                row.forEachIndexed { cIdx, cellText ->
                    val cw = colWidths[cIdx]
                    rx -= cw
                    drawRtlText(cellText, rx + 3f, y + 4f, cw - 6f, tp, Layout.Alignment.ALIGN_CENTER)
                    canvas.drawRect(rx, y, rx + cw, y + maxH, linePaint)
                }
                y += maxH
            }
            y += 10f
        }

        // === OFFICIAL LETTERHEAD ===
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY }
        canvas.drawRoundRect(MARGIN, y, PAGE_W - MARGIN, y + 76f, 6f, 6f, headerBg)
        val accentStripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE }
        canvas.drawRect(MARGIN, y + 72f, PAGE_W - MARGIN, y + 76f, accentStripe)

        // Mine Logo (right side) — scaled down to crisp print resolution in RGB_565 to keep PDF tiny
        val logoBitmap = decodeForPdf(
            loader = { opts -> BitmapFactory.decodeResource(context.resources, R.drawable.madanyar_icon_fg, opts) },
            maxWidth = 112,
            maxHeight = 112,
            useRgb565 = true
        )
        if (logoBitmap != null) {
            val logoRect = RectF(PAGE_W - MARGIN - 66f, y + 9f, PAGE_W - MARGIN - 10f, y + 65f)
            drawBitmapCenterCrop(canvas, logoBitmap, logoRect)
            logoBitmap.recycle()
        }

        drawRtlText(
            "گزارش رسمی عملیات روزانه معدن",
            MARGIN + 12f, y + 10f, CONTENT_W - 88f, paintText(14f, Color.WHITE, true)
        )
        drawRtlText(
            "$mineName ${if (mineLoc.isNotBlank()) "— $mineLoc" else ""}",
            MARGIN + 12f, y + 32f, CONTENT_W - 88f, paintText(9.5f, Color.rgb(226, 232, 240))
        )
        val repNum = report?.reportNumber?.ifBlank { "DR-${dateJalali.replace("/", "")}" } ?: "DR-${dateJalali.replace("/", "")}"
        val weatherLabel = report?.let { WeatherType.fromName(it.weather).label } ?: "-"
        val shiftLabel = report?.let { ShiftType.fromName(it.shift).label } ?: "-"
        val dateSummaryText = if (isMultiDay) {
            "بازه: ${dates.first().toPersianDigits()} تا ${dates.last().toPersianDigits()} (${dates.size.toPersianDigits()} روز)"
        } else {
            "تاریخ: ${dateJalali.toPersianDigits()}"
        }
        drawRtlText(
            "$dateSummaryText  |  شماره گزارش: ${repNum.toPersianDigits()}  |  آب‌وهوا: $weatherLabel  |  $shiftLabel",
            MARGIN + 12f, y + 50f, CONTENT_W - 88f, paintText(7.8f, Color.rgb(253, 186, 116))
        )
        y += 88f

        // === KPI CARDS ===
        val totalWorkMin = TimeUtils.sumHoursToMinutes(mLogs) { it.workingHours }
        val totalVol = mLogs.sumOf { it.outputCubicMeters }
        val totalDrill = boreholes.sumOf { it.dailyDrilledMeters }
        val totalFuel = fuel.sumOf { it.consumedLiters }.takeIf { it > 0 } ?: mLogs.sumOf { it.fuelConsumedLiters }
        val activeMachines = mLogs.map { it.machineCode }.distinct().size
        val presentCount = attendance.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
        val absentCount = attendance.count { it.status == AttendanceStatus.ABSENT.name }

        val kpis = listOf(
            "ماشین‌آلات فعال" to "${activeMachines.toPersianDigits()} دستگاه",
            "کارکرد مفید" to "${TimeUtils.formatDurationHHMM(totalWorkMin)} ساعت",
            "متراژ حفاری" to "${formatDecimal(totalDrill)} متر",
            "حجم عملیات" to "${formatDecimal(totalVol, 0)} متر مکعب",
            "مصرف سوخت" to "${formatDecimal(totalFuel, 0)} لیتر",
            "حاضر / غایب" to "${presentCount.toPersianDigits()} / ${absentCount.toPersianDigits()} نفر"
        )
        val cardGap = 6f
        val cols = 3
        val cardW = (CONTENT_W - cardGap * (cols - 1)) / cols
        kpis.chunked(cols).forEach { rowItems ->
            ensureSpace(44f)
            rowItems.forEachIndexed { cIdx, (label, value) ->
                val left = PAGE_W - MARGIN - cardW * (cIdx + 1) - cardGap * cIdx
                val rect = RectF(left, y, left + cardW, y + 38f)
                canvas.drawRoundRect(rect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE_SOFT })
                canvas.drawRoundRect(rect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BORDER; style = Paint.Style.STROKE; strokeWidth = 0.6f })
                drawRtlText(label, left + 6f, y + 5f, cardW - 12f, paintText(7.5f, SLATE))
                drawRtlText(value, left + 6f, y + 18f, cardW - 12f, paintText(9.5f, NAVY, true))
            }
            y += 44f
        }
        y += 4f

        // === MULTI-DAY PREVIOUS REPORTS SUMMARY TABLE ===
        if (isMultiDay) {
            drawSectionTitle("خلاصه تجمیعی گزارش‌های روزهای انتخاب‌شده")
            val dayRows = dates.map { d ->
                val dm = snapshot.machineLogs.filter { it.mineId == mineId && it.dateJalali == d }
                val dbh = snapshot.boreholes.filter { it.mineId == mineId && it.dateJalali == d }
                val dbl = snapshot.blastingLogs.filter { it.mineId == mineId && it.dateJalali == d }
                val df = snapshot.fuelLogs.filter { it.mineId == mineId && it.dateJalali == d }
                val da = snapshot.attendanceLogs.filter { it.mineId == mineId && it.dateJalali == d }
                val dr = snapshot.dailyReports.firstOrNull { it.mineId == mineId && it.dateJalali == d }
                val dMin = TimeUtils.sumHoursToMinutes(dm) { it.workingHours }
                val dVol = dm.sumOf { it.outputCubicMeters } + dbl.sumOf { it.brokenVolumeM3 }
                val dDrill = dbh.sumOf { it.dailyDrilledMeters }
                val dFuel = df.sumOf { it.consumedLiters }.takeIf { it > 0 } ?: dm.sumOf { it.fuelConsumedLiters }
                val dPres = da.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
                val dAbs = da.count { it.status == AttendanceStatus.ABSENT.name }
                val statusLbl = when {
                    dr?.isApproved == true -> "تأییدشده"
                    dr != null -> "پیش‌نویس"
                    else -> "بدون فرم"
                }
                listOf(
                    d.toPersianDigits(),
                    TimeUtils.formatDurationHHMM(dMin),
                    formatDecimal(dDrill, 1),
                    formatDecimal(dVol, 0),
                    formatDecimal(dFuel, 0),
                    "${dPres.toPersianDigits()}/${dAbs.toPersianDigits()}",
                    statusLbl
                )
            }
            drawTable(
                headers = listOf("تاریخ", "کارکرد", "حفاری (متر)", "حجم (متر مکعب)", "سوخت (لیتر)", "حاضر/غایب", "وضعیت"),
                weights = listOf(1.1f, 0.9f, 1.0f, 1.25f, 1.0f, 0.9f, 0.95f),
                rows = dayRows
            )
        }

        // === CHART 1: MACHINE WORKING HOURS BAR CHART ===
        if (mLogs.isNotEmpty()) {
            val grouped = mLogs.groupBy { it.machineCode }
                .mapValues { (_, list) -> TimeUtils.sumHoursToMinutes(list) { it.workingHours } }
                .entries.sortedByDescending { it.value }.take(6)
            val maxVal = (grouped.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
            drawSectionTitle("نمودار ساعات کارکرد ماشین‌آلات فعال (ساعت:دقیقه)")
            ensureSpace(grouped.size * 18f + 12f)
            grouped.forEach { (code, mins) ->
                val labelW = 60f
                val valW = 55f
                val barMaxW = CONTENT_W - labelW - valW - 16f
                val barW = ((mins.toFloat() / maxVal.toFloat()) * barMaxW).coerceAtLeast(2f)
                drawRtlText(code, PAGE_W - MARGIN - labelW, y + 2f, labelW, paintText(8f, NAVY, true), Layout.Alignment.ALIGN_CENTER)
                val bgRect = RectF(MARGIN + valW + 8f, y + 3f, PAGE_W - MARGIN - labelW - 8f, y + 13f)
                canvas.drawRoundRect(bgRect, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT })
                val barRect = RectF(PAGE_W - MARGIN - labelW - 8f - barW, y + 3f, PAGE_W - MARGIN - labelW - 8f, y + 13f)
                canvas.drawRoundRect(barRect, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE })
                drawRtlText(TimeUtils.formatDurationHHMM(mins), MARGIN, y + 2f, valW, paintText(7.5f, SLATE), Layout.Alignment.ALIGN_CENTER)
                y += 17f
            }
            y += 8f
        }

        // === CHART 2: DAILY PROGRESS TREND CHART (VOLUME & DRILLING) ===
        if (trendDates.size >= 2) {
            val blueColor = Color.rgb(37, 99, 235)
            val trendPoints = trendDates.map { d ->
                val vol = snapshot.machineLogs.filter { it.mineId == mineId && it.dateJalali == d }.sumOf { it.outputCubicMeters } +
                    snapshot.blastingLogs.filter { it.mineId == mineId && it.dateJalali == d }.sumOf { it.brokenVolumeM3 }
                val drill = snapshot.boreholes.filter { it.mineId == mineId && it.dateJalali == d }.sumOf { it.dailyDrilledMeters }
                Triple(d.takeLast(5), vol, drill)
            }
            val maxVol = (trendPoints.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(1.0)
            val maxDrill = (trendPoints.maxOfOrNull { it.third } ?: 0.0).coerceAtLeast(1.0)
            drawSectionTitle("نمودار روند پیشرفت روزانه (حجم متر مکعب و متراژ حفاری)")
            val chartH = 112f
            ensureSpace(chartH + 26f)
            val chartTop = y + 14f
            val chartBottom = chartTop + 72f
            // Subtle baseline & gridlines
            val gridP = Paint().apply { color = BORDER; strokeWidth = 0.6f }
            canvas.drawLine(MARGIN + 8f, chartBottom, PAGE_W - MARGIN - 8f, chartBottom, gridP)
            canvas.drawLine(MARGIN + 8f, chartTop + 36f, PAGE_W - MARGIN - 8f, chartTop + 36f, Paint().apply { color = ROW_ALT; strokeWidth = 0.7f })
            // Legend
            canvas.drawRoundRect(RectF(PAGE_W - MARGIN - 16f, y + 2f, PAGE_W - MARGIN - 6f, y + 10f), 2f, 2f, Paint().apply { color = ORANGE })
            drawRtlText("حجم (متر مکعب)", PAGE_W - MARGIN - 102f, y, 82f, paintText(7f, SLATE))
            canvas.drawRoundRect(RectF(PAGE_W - MARGIN - 122f, y + 2f, PAGE_W - MARGIN - 112f, y + 10f), 2f, 2f, Paint().apply { color = blueColor })
            drawRtlText("حفاری (متر)", PAGE_W - MARGIN - 190f, y, 64f, paintText(7f, SLATE))

            val slotW = (CONTENT_W - 20f) / trendPoints.size.coerceAtLeast(1)
            val barW = (slotW * 0.28f).coerceIn(6f, 20f)
            trendPoints.forEachIndexed { idx, (shortDate, vol, drill) ->
                val cx = PAGE_W - MARGIN - 10f - slotW * idx - slotW / 2f
                val vh = ((vol / maxVol) * 62f).toFloat().coerceAtLeast(if (vol > 0) 3f else 0f)
                val dh = ((drill / maxDrill) * 62f).toFloat().coerceAtLeast(if (drill > 0) 3f else 0f)
                // Volume bar (right of pair)
                if (vh > 0f) {
                    canvas.drawRoundRect(RectF(cx + 1.5f, chartBottom - vh, cx + 1.5f + barW, chartBottom), 2f, 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE })
                }
                // Drill bar (left of pair)
                if (dh > 0f) {
                    canvas.drawRoundRect(RectF(cx - 1.5f - barW, chartBottom - dh, cx - 1.5f, chartBottom), 2f, 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blueColor })
                }
                // Numeric top label for volume
                if (vol > 0) {
                    drawRtlText(formatDecimal(vol, 0), cx - slotW / 2f, chartBottom - vh - 11f, slotW, paintText(6.2f, NAVY), Layout.Alignment.ALIGN_CENTER)
                }
                drawRtlText(shortDate.toPersianDigits(), cx - slotW / 2f, chartBottom + 4f, slotW, paintText(6.8f, SLATE), Layout.Alignment.ALIGN_CENTER)
            }
            y = chartBottom + 24f
        }

        // === CHART 3: BLASTING / BLOCK PROGRESS PERCENTAGE BARS ===
        if (blasting.isNotEmpty()) {
            val blocks = blasting.take(8)
            drawSectionTitle("نمودار درصد پیشرفت عملیات سنگ‌شکافی و بلوک‌ها")
            ensureSpace(blocks.size * 19f + 12f)
            blocks.forEach { b ->
                val pct = b.progressPercent.coerceIn(0.0, 100.0)
                val labelW = 105f
                val valW = 42f
                val barMaxW = CONTENT_W - labelW - valW - 14f
                val fillW = ((pct / 100.0) * barMaxW).toFloat().coerceAtLeast(2f)
                val barColor = if (pct >= 85) GREEN else if (pct >= 50) ORANGE else Color.rgb(37, 99, 235)
                val lbl = "${b.blockName}${if (isMultiDay) " (${b.dateJalali.takeLast(5)})" else ""}"
                drawRtlText(lbl, PAGE_W - MARGIN - labelW, y + 1f, labelW, paintText(7.5f, NAVY, true))
                val track = RectF(MARGIN + valW + 8f, y + 3f, PAGE_W - MARGIN - labelW - 6f, y + 13f)
                canvas.drawRoundRect(track, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT })
                canvas.drawRoundRect(RectF(track.right - fillW, track.top, track.right, track.bottom), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColor })
                drawRtlText("${formatDecimal(pct, 0)}٪", MARGIN, y + 1f, valW, paintText(7.5f, barColor, true), Layout.Alignment.ALIGN_CENTER)
                y += 18f
            }
            y += 8f
        }

        // === CHART 4: CONTRACTOR VOLUME COMPARISON ===
        val contractorVols = mLogs.groupBy { it.contractorName.ifBlank { "کارفرما" } }
            .mapValues { (_, list) -> list.sumOf { it.outputCubicMeters } }
            .filter { it.value > 0 }
            .entries.sortedByDescending { it.value }.take(6)
        if (contractorVols.isNotEmpty()) {
            val maxC = (contractorVols.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(1.0)
            drawSectionTitle("نمودار حجم عملیات به تفکیک پیمانکار (متر مکعب)")
            ensureSpace(contractorVols.size * 18f + 12f)
            contractorVols.forEach { (name, vol) ->
                val labelW = 115f
                val valW = 82f
                val barMaxW = CONTENT_W - labelW - valW - 14f
                val barW = ((vol / maxC) * barMaxW).toFloat().coerceAtLeast(3f)
                drawRtlText(name, PAGE_W - MARGIN - labelW, y + 1f, labelW, paintText(7.5f, NAVY, true))
                val bgRect = RectF(MARGIN + valW + 8f, y + 3f, PAGE_W - MARGIN - labelW - 6f, y + 13f)
                canvas.drawRoundRect(bgRect, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT })
                canvas.drawRoundRect(RectF(bgRect.right - barW, bgRect.top, bgRect.right, bgRect.bottom), 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY_SOFT })
                drawRtlText("${formatDecimal(vol, 0)} متر مکعب", MARGIN, y + 1f, valW, paintText(7f, SLATE), Layout.Alignment.ALIGN_CENTER)
                y += 18f
            }
            y += 8f
        }

        // === MACHINE LOGS TABLE ===
        drawSectionTitle("عملکرد ماشین‌آلات و تجهیزات")
        drawTable(
            headers = if (isMultiDay) {
                listOf("تاریخ", "کد / نام دستگاه", "نوع", "پیمانکار", "کارکرد", "توقف", "متراژ", "حجم (متر مکعب)", "سوخت")
            } else {
                listOf("کد", "نام دستگاه", "نوع", "پیمانکار", "کارکرد", "توقف", "متراژ", "حجم (متر مکعب)", "سوخت")
            },
            weights = listOf(0.85f, 1.65f, 1.15f, 1.5f, 0.8f, 0.7f, 0.75f, 1.05f, 0.75f),
            rows = mLogs.map {
                listOf(
                    if (isMultiDay) it.dateJalali.takeLast(5).toPersianDigits() else it.machineCode,
                    if (isMultiDay) "${it.machineCode} ${it.equipmentName}" else it.equipmentName,
                    EquipmentType.fromName(it.equipmentType).label,
                    it.contractorName.ifBlank { "کارفرما" },
                    TimeUtils.formatHoursAsDuration(it.workingHours),
                    TimeUtils.formatHoursAsDuration(it.downtimeHours),
                    formatDecimal(it.outputMeters, 0),
                    formatDecimal(it.outputCubicMeters, 0),
                    formatDecimal(it.fuelConsumedLiters, 0)
                )
            }
        )

        // === BOREHOLES ===
        if (boreholes.isNotEmpty()) {
            drawSectionTitle("عملیات حفاری و گمانه‌ها")
            drawTable(
                headers = listOf("گمانه", "پیمانکار", "متراژ روز", "تجمعی", "عمق هدف", "سازند", "وضعیت"),
                weights = listOf(0.9f, 1.5f, 0.9f, 0.9f, 0.9f, 1.8f, 1.1f),
                rows = boreholes.map {
                    listOf(
                        if (isMultiDay) "${it.boreholeCode}\n${it.dateJalali.takeLast(5).toPersianDigits()}" else it.boreholeCode,
                        it.contractorName, formatDecimal(it.dailyDrilledMeters),
                        formatDecimal(it.cumulativeMeters), formatDecimal(it.finalDepth),
                        it.rockFormation, BoreholeStatus.fromName(it.status).label
                    )
                }
            )
        }

        // === BLASTING ===
        if (blasting.isNotEmpty()) {
            drawSectionTitle("سنگ‌شکافی و آتشباری")
            val headers = if (includeSensitiveBlasting) {
                listOf("بلوک", "محل", "چال", "متراژ", "حجم (متر مکعب)", "پیشرفت", "ماده/خرج (مجاز)")
            } else {
                listOf("بلوک", "محل", "چال", "متراژ", "حجم (متر مکعب)", "پیشرفت", "پیمانکار")
            }
            drawTable(
                headers = headers,
                weights = listOf(0.9f, 1.4f, 0.65f, 0.85f, 1.1f, 0.8f, 1.45f),
                rows = blasting.map {
                    listOf(
                        if (isMultiDay) "${it.blockName}\n${it.dateJalali.takeLast(5).toPersianDigits()}" else it.blockName,
                        it.location, it.holeCount.toPersianDigits(),
                        formatDecimal(it.drilledMeters, 0), formatDecimal(it.brokenVolumeM3, 0),
                        "${formatDecimal(it.progressPercent, 0)}٪",
                        if (includeSensitiveBlasting) "${it.explosiveType} (${formatDecimal(it.explosiveAmountKg, 0)} kg)" else it.contractorName
                    )
                }
            )
        }

        // === ATTENDANCE (CHART + GROUPED BY COMPANY) ===
        if (attendance.isNotEmpty()) {
            drawSectionTitle("خلاصه حضور و غیاب پرسنل (به تفکیک شرکت)")

            // Stacked composition bar chart
            val totalAtt = attendance.size.coerceAtLeast(1)
            val cPresent = attendance.count { it.status == AttendanceStatus.PRESENT.name }
            val cLate = attendance.count { it.status == AttendanceStatus.LATE.name }
            val cAbsent = attendance.count { it.status == AttendanceStatus.ABSENT.name }
            val cOther = attendance.size - cPresent - cLate - cAbsent
            ensureSpace(34f)
            val segs = listOf(
                Triple("حاضر", cPresent, GREEN),
                Triple("تأخیر", cLate, Color.rgb(217, 119, 6)),
                Triple("غایب", cAbsent, Color.rgb(220, 38, 38)),
                Triple("سایر", cOther, Color.rgb(37, 99, 235))
            ).filter { it.second > 0 }
            var cursorRight = PAGE_W - MARGIN
            val barH = 11f
            segs.forEach { (_, cnt, col) ->
                val sw = (cnt.toFloat() / totalAtt.toFloat()) * CONTENT_W
                canvas.drawRect(RectF(cursorRight - sw, y, cursorRight, y + barH), Paint().apply { color = col })
                cursorRight -= sw
            }
            val legendText = segs.joinToString("   |   ") { (lbl, cnt, _) ->
                "$lbl: ${cnt.toPersianDigits()} (${((cnt * 100) / totalAtt).toPersianDigits()}٪)"
            }
            drawRtlText(legendText, MARGIN, y + barH + 3f, CONTENT_W, paintText(7.2f, SLATE, true), Layout.Alignment.ALIGN_CENTER)
            y += barH + 19f

            // Group personnel by contractor company so colleagues sit together
            val groupedByCompany = attendance
                .groupBy { it.contractorName.ifBlank { "کارفرما" } }
                .entries
                .sortedWith(compareBy { if (it.key == "کارفرما") "zzzz" else it.key })

            groupedByCompany.forEach { (company, people) ->
                val sortedPeople = people.sortedWith(compareBy<AttendanceLogEntity> { it.dateJalali }.thenBy { it.fullName })
                val cPres = sortedPeople.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
                val cAbs = sortedPeople.count { it.status == AttendanceStatus.ABSENT.name }
                ensureSpace(44f)
                val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 232, 240) }
                canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 18f), 3f, 3f, band)
                drawRtlText(
                    "شرکت: $company   —   کل: ${sortedPeople.size.toPersianDigits()}  |  حاضر: ${cPres.toPersianDigits()}  |  غایب: ${cAbs.toPersianDigits()}",
                    MARGIN + 8f, y + 3f, CONTENT_W - 16f, paintText(8f, NAVY, true)
                )
                y += 20f
                drawTable(
                    headers = if (isMultiDay) {
                        listOf("تاریخ", "نام و نام خانوادگی", "کد", "سمت", "ورود/خروج", "وضعیت")
                    } else {
                        listOf("نام و نام خانوادگی", "کد", "سمت", "ورود/خروج", "وضعیت")
                    },
                    weights = if (isMultiDay) {
                        listOf(0.85f, 1.8f, 0.85f, 1.35f, 1.05f, 0.9f)
                    } else {
                        listOf(2.0f, 0.9f, 1.5f, 1.15f, 0.95f)
                    },
                    rows = sortedPeople.map {
                        if (isMultiDay) {
                            listOf(
                                it.dateJalali.takeLast(5).toPersianDigits(),
                                it.fullName, it.personnelCode, it.position,
                                "${it.checkIn} - ${it.checkOut}".toPersianDigits(), AttendanceStatus.fromName(it.status).label
                            )
                        } else {
                            listOf(
                                it.fullName, it.personnelCode, it.position,
                                "${it.checkIn} - ${it.checkOut}".toPersianDigits(), AttendanceStatus.fromName(it.status).label
                            )
                        }
                    }
                )
            }
        }

        // === CONTRACTORS ===
        if (contractors.isNotEmpty()) {
            drawSectionTitle("شرکت‌های پیمانکار فعال")
            drawTable(
                headers = listOf("نام شرکت", "مسئول", "فعالیت", "ساعت ماشین", "حجم (متر مکعب)"),
                weights = listOf(1.8f, 1.2f, 1.7f, 0.9f, 1.1f),
                rows = contractors.map { c ->
                    val cm = mLogs.filter { it.contractorName == c.companyName }
                    val cWorkMin = TimeUtils.sumHoursToMinutes(cm) { it.workingHours }
                    listOf(c.companyName, c.managerName, c.activityType, TimeUtils.formatDurationHHMM(cWorkMin), formatDecimal(cm.sumOf { it.outputCubicMeters }, 0))
                }
            )
        }

        // === SUPERVISOR NOTES & SAFETY (CURRENT + SELECTED PREVIOUS DAYS) ===
        val notesReports = if (isMultiDay) selectedReports else listOfNotNull(report)
        if (notesReports.isNotEmpty()) {
            drawSectionTitle(if (isMultiDay) "خلاصه عملیات، ایمنی و توضیحات سرپرست (بازه انتخاب‌شده)" else "خلاصه عملیات، ایمنی و توضیحات سرپرست")
            notesReports.forEach { rep ->
                val notesBlock = buildString {
                    if (isMultiDay) appendLine("تاریخ: ${rep.dateJalali.toPersianDigits()}  |  شماره گزارش: ${rep.reportNumber.toPersianDigits()}  |  تهیه‌کننده: ${rep.preparedBy.ifBlank { "-" }}")
                    if (rep.operationsSummary.isNotBlank()) appendLine("خلاصه عملیات: ${rep.operationsSummary}")
                    if (rep.issuesAndDowntime.isNotBlank()) appendLine("مشکلات و توقفات: ${rep.issuesAndDowntime}")
                    appendLine("وضعیت ایمنی: ${SafetyStatus.fromName(rep.safetyStatus).label} ${if (rep.safetyNotes.isNotBlank()) "- ${rep.safetyNotes}" else ""}")
                    if (rep.supervisorNotes.isNotBlank()) append("توضیحات سرپرست: ${rep.supervisorNotes}")
                }
                ensureSpace(64f)
                val boxTop = y
                val textH = drawRtlText(notesBlock.trim(), MARGIN + 10f, y + 8f, CONTENT_W - 20f, paintText(8.3f, TEXT_DARK))
                canvas.drawRoundRect(
                    RectF(MARGIN, boxTop, PAGE_W - MARGIN, boxTop + textH + 16f), 4f, 4f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BORDER; style = Paint.Style.STROKE; strokeWidth = 0.7f }
                )
                y += textH + 22f
            }
            y += 4f
        }

        // === OPERATION PHOTOS ===
        val allPhotos = (FileHelper.splitPaths(report?.photoPaths ?: "") +
            mLogs.flatMap { FileHelper.splitPaths(it.photoPaths) } +
            blasting.flatMap { FileHelper.splitPaths(it.photoPaths) }).distinct().take(4)
            .filter { File(it).exists() }
        if (allPhotos.isNotEmpty()) {
            drawSectionTitle("تصاویر عملیات روزانه")
            val thumbW = (CONTENT_W - 12f) / 2f
            val thumbH = 115f
            allPhotos.chunked(2).forEach { pair ->
                ensureSpace(thumbH + 12f)
                pair.forEachIndexed { i, path ->
                    val bmp = decodeForPdf(
                        loader = { opts -> BitmapFactory.decodeFile(path, opts) },
                        maxWidth = 380,
                        maxHeight = 190,
                        useRgb565 = true
                    )
                    if (bmp != null) {
                        val left = PAGE_W - MARGIN - thumbW * (i + 1) - (i * 12f)
                        val rect = RectF(left, y, left + thumbW, y + thumbH)
                        drawBitmapCenterCrop(canvas, bmp, rect)
                        canvas.drawRect(rect, Paint().apply { color = BORDER; style = Paint.Style.STROKE })
                        bmp.recycle()
                    }
                }
                y += thumbH + 10f
            }
        }

        // === SIGNATURE SECTION ===
        ensureSpace(95f)
        val sigBoxTop = y + 4f
        canvas.drawRoundRect(
            RectF(MARGIN, sigBoxTop, PAGE_W - MARGIN, sigBoxTop + 82f), 5f, 5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
        )
        canvas.drawRoundRect(
            RectF(MARGIN, sigBoxTop, PAGE_W - MARGIN, sigBoxTop + 82f), 5f, 5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BORDER; style = Paint.Style.STROKE }
        )
        val statusText = if (report?.isApproved == true) "وضعیت: تأییدشده توسط سرپرست" else "وضعیت: در انتظار تأیید نهایی"
        drawRtlText("تهیه‌کننده: ${report?.preparedBy?.ifBlank { "-" } ?: "-"}", MARGIN + CONTENT_W / 2f, sigBoxTop + 10f, CONTENT_W / 2f - 14f, paintText(9f, NAVY, true))
        drawRtlText(statusText, MARGIN + CONTENT_W / 2f, sigBoxTop + 30f, CONTENT_W / 2f - 14f, paintText(8.5f, if (report?.isApproved == true) GREEN else SLATE, true))
        drawRtlText("امضا و تأیید سرپرست معدن", MARGIN + 12f, sigBoxTop + 10f, CONTENT_W / 2f - 20f, paintText(8f, SLATE), Layout.Alignment.ALIGN_CENTER)

        val sigPath = report?.signaturePath ?: ""
        if (sigPath.isNotBlank() && File(sigPath).exists()) {
            val sigRaw = decodeForPdf(
                loader = { opts -> BitmapFactory.decodeFile(sigPath, opts) },
                maxWidth = 260,
                maxHeight = 68,
                useRgb565 = false
            )
            if (sigRaw != null) {
                val flatSig = flattenOnBackground(sigRaw, ROW_ALT)
                sigRaw.recycle()
                canvas.drawBitmap(
                    flatSig,
                    null,
                    fitRect(flatSig.width, flatSig.height, RectF(MARGIN + 36f, sigBoxTop + 26f, MARGIN + CONTENT_W / 2f - 36f, sigBoxTop + 74f)),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                flatSig.recycle()
            }
        } else {
            val lineP = Paint().apply { color = SLATE; strokeWidth = 0.8f; pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f) }
            canvas.drawLine(MARGIN + 40f, sigBoxTop + 64f, MARGIN + CONTENT_W / 2f - 40f, sigBoxTop + 64f, lineP)
        }

        // Draw clean footer on final page (no creator/app attribution)
        val totalFooterY = PAGE_H - MARGIN - 12f
        drawRtlText(
            "گزارش عملیات معدن $mineName  |  صفحه ${pageIndex.toPersianDigits()}",
            MARGIN, totalFooterY, CONTENT_W, paintText(7.5f, SLATE), Layout.Alignment.ALIGN_CENTER
        )
        doc.finishPage(page)

        val cleanDate = dateJalali.replace("/", "-")
        val stamp = SimpleDateFormat("HHmmss_SSS", Locale.US).format(Date())
        val outFile = File(FileHelper.exportsDir(context), "MadanYar_DailyReport_${cleanDate}_$stamp.pdf")
        try {
            FileOutputStream(outFile).use { doc.writeTo(it) }
        } finally {
            runCatching { doc.close() }
        }
        return outFile
    }

    private fun decodeForPdf(
        loader: (BitmapFactory.Options) -> Bitmap?,
        maxWidth: Int,
        maxHeight: Int,
        useRgb565: Boolean
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        loader(bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidth && bounds.outHeight / (sample * 2) >= maxHeight) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = if (useRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        val decoded = loader(opts) ?: return null
        val scale = minOf(
            maxWidth.toFloat() / decoded.width.toFloat(),
            maxHeight.toFloat() / decoded.height.toFloat(),
            1f
        )
        if (scale >= 0.99f) return decoded
        val tw = (decoded.width * scale).toInt().coerceAtLeast(1)
        val th = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, tw, th, true)
        if (scaled != decoded) decoded.recycle()
        return scaled
    }

    private fun flattenOnBackground(src: Bitmap, bgColor: Int): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.RGB_565)
        val c = Canvas(out)
        c.drawColor(bgColor)
        c.drawBitmap(src, 0f, 0f, null)
        return out
    }

    private fun drawBitmapCenterCrop(canvas: Canvas, bmp: Bitmap, dst: RectF) {
        val dstRatio = dst.width() / dst.height().coerceAtLeast(1f)
        val srcRatio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bmp.height * dstRatio).toInt().coerceAtMost(bmp.width)
            val left = (bmp.width - cropW) / 2
            Rect(left, 0, left + cropW, bmp.height)
        } else {
            val cropH = (bmp.width / dstRatio).toInt().coerceAtMost(bmp.height)
            val top = (bmp.height - cropH) / 2
            Rect(0, top, bmp.width, top + cropH)
        }
        canvas.drawBitmap(bmp, srcRect, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun fitRect(srcW: Int, srcH: Int, bounds: RectF): RectF {
        if (srcW <= 0 || srcH <= 0) return bounds
        val scale = minOf(bounds.width() / srcW.toFloat(), bounds.height() / srcH.toFloat())
        val dw = srcW * scale
        val dh = srcH * scale
        val left = bounds.centerX() - dw / 2f
        val top = bounds.centerY() - dh / 2f
        return RectF(left, top, left + dw, top + dh)
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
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
                    val fd = destination?.fileDescriptor ?: run {
                        callback?.onWriteFailed("خروجی چاپ در دسترس نیست")
                        return
                    }
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(fd).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
    }
}
