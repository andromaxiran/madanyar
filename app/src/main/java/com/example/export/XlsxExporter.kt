package com.example.export

import android.content.Context
import com.example.data.model.*
import com.example.data.repository.DatabaseSnapshot
import com.example.util.FileHelper
import com.example.util.PersianCalendar
import com.example.util.TimeUtils
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin OOXML (.xlsx) workbook generator producing 10 formatted, RTL Persian sheets
 * with real Excel formulas (SUM, AVERAGE, COUNTIF, IFERROR), auto-filters, and styling.
 */
object XlsxExporter {

    private sealed class XCell {
        data class Text(val value: String, val style: Int = 2) : XCell()
        data class Num(val value: Double, val style: Int = 3) : XCell()
        data class Duration(val excelDays: Double, val style: Int = 11) : XCell()
        data class IntVal(val value: Int, val style: Int = 4) : XCell()
        data class Formula(val expr: String, val style: Int = 6) : XCell()
    }

    private data class SheetDef(
        val name: String,
        val colWidths: List<Double>,
        val rows: List<List<XCell>>,
        val headerRowIndex: Int = 2, // 1-based Excel row for autoFilter
        val autoFilterCols: Int = colWidths.size
    )

    fun exportMineWorkbook(
        context: Context,
        snapshot: DatabaseSnapshot,
        mineId: Long,
        dateJalali: String,
        includeSensitiveBlasting: Boolean
    ): File {
        val mine = snapshot.mines.firstOrNull { it.id == mineId }
        val mineName = mine?.name ?: "معدن"
        val monthPrefix = dateJalali.take(7) // YYYY/MM

        val mLogs = snapshot.machineLogs.filter { it.mineId == mineId }
        val mLogsDay = mLogs.filter { it.dateJalali == dateJalali }
        val bHoles = snapshot.boreholes.filter { it.mineId == mineId }
        val bhMap = bHoles.associateBy { it.id }
        val geoLogs = snapshot.geologyLogs.filter { bhMap.containsKey(it.boreholeId) }
        val blastLogs = snapshot.blastingLogs.filter { it.mineId == mineId }
        val fuelLogs = snapshot.fuelLogs.filter { it.mineId == mineId }
        val attLogs = snapshot.attendanceLogs.filter { it.mineId == mineId }
        val attDay = attLogs.filter { it.dateJalali == dateJalali }
        val report = snapshot.dailyReports.firstOrNull { it.mineId == mineId && it.dateJalali == dateJalali }

        val sheets = listOf(
            buildDailyReportSheet(mineName, dateJalali, report, mLogsDay, bHoles.filter { it.dateJalali == dateJalali }, fuelLogs.filter { it.dateJalali == dateJalali }, attDay),
            buildMachineLogsSheet(mLogs),
            buildBoreholesSheet(bHoles),
            buildGeologyLogsSheet(geoLogs, bhMap),
            buildFuelSheet(fuelLogs),
            buildAttendanceSheet(attLogs),
            buildContractorsSheet(snapshot.contractors, mLogs, fuelLogs, bHoles, attLogs),
            buildTrenchAndRoadSheet(mLogs),
            buildBlastingSheet(blastLogs, includeSensitiveBlasting),
            buildMonthlySummarySheet(monthPrefix, mLogs, bHoles, fuelLogs, blastLogs, attLogs)
        )

        val cleanDate = dateJalali.replace("/", "-")
        val stamp = SimpleDateFormat("HHmmss_SSS", Locale.US).format(Date())
        val outFile = File(FileHelper.exportsDir(context), "MadanYar_Report_${cleanDate}_$stamp.xlsx")
        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", buildContentTypes(sheets.size))
            writeZipEntry(zip, "_rels/.rels", buildRootRels())
            writeZipEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheets.map { it.name }))
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRels(sheets.size))
            writeZipEntry(zip, "xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { idx, sheet ->
                writeZipEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", buildSheetXml(sheet))
            }
        }
        return outFile
    }

    private fun hdr(text: String) = XCell.Text(text, style = 1)
    private fun titleRow(text: String, cols: Int): List<XCell> =
        listOf(XCell.Text(text, style = 7)) + List((cols - 1).coerceAtLeast(0)) { XCell.Text("", style = 7) }
    private fun txt(v: String, alt: Boolean = false) = XCell.Text(v, style = if (alt) 8 else 2)
    private fun num(v: Double, alt: Boolean = false) = XCell.Num(v, style = if (alt) 9 else 3)
    private fun durHours(hours: Double, alt: Boolean = false) =
        XCell.Duration(TimeUtils.hoursToMinutes(hours) / 1440.0, style = if (alt) 12 else 11)
    private fun durMinutes(minutes: Int, alt: Boolean = false) =
        XCell.Duration(minutes.coerceAtLeast(0) / 1440.0, style = if (alt) 12 else 11)
    private fun intC(v: Int, alt: Boolean = false) = XCell.IntVal(v, style = if (alt) 10 else 4)
    private fun totLabel(v: String) = XCell.Text(v, style = 5)
    private fun totFormula(expr: String) = XCell.Formula(expr, style = 6)
    private fun totDurationFormula(expr: String) = XCell.Formula(expr, style = 13)

    private fun buildDailyReportSheet(
        mineName: String,
        dateJalali: String,
        report: DailyReportEntity?,
        mLogsDay: List<MachineLogEntity>,
        bhDay: List<BoreholeEntity>,
        fuelDay: List<FuelLogEntity>,
        attDay: List<AttendanceLogEntity>
    ): SheetDef {
        val rows = mutableListOf<List<XCell>>()
        rows.add(titleRow("گزارش روزانه معدن: $mineName | تاریخ: $dateJalali", 3))
        rows.add(listOf(hdr("شاخص / عنوان"), hdr("مقدار"), hdr("توضیحات")))
        rows.add(listOf(txt("نام معدن"), txt(mineName), txt(report?.reportNumber ?: "ثبت نشده")))
        rows.add(listOf(txt("تاریخ شمسی", true), txt(dateJalali, true), txt(PersianCalendar.parse(dateJalali)?.toLongDisplay() ?: "", true)))
        rows.add(listOf(txt("وضعیت آب‌وهوا"), txt(report?.let { WeatherType.fromName(it.weather).label } ?: "-"), txt("")))
        rows.add(listOf(txt("شیفت کاری", true), txt(report?.let { ShiftType.fromName(it.shift).label } ?: "-", true), txt("", true)))
        rows.add(listOf(txt("ماشین‌آلات فعال (روز)"), intC(mLogsDay.map { it.machineCode }.distinct().size), txt("رکوردهای ثبت‌شده: ${mLogsDay.size}")))
        rows.add(listOf(txt("مجموع ساعت کارکرد مفید", true), durMinutes(TimeUtils.sumHoursToMinutes(mLogsDay) { it.workingHours }, true), txt("ساعت:دقیقه (مبنای ۶۰)", true)))
        rows.add(listOf(txt("مجموع ساعت توقف"), durMinutes(TimeUtils.sumHoursToMinutes(mLogsDay) { it.downtimeHours }), txt("ساعت:دقیقه (مبنای ۶۰)")))
        rows.add(listOf(txt("مجموع حجم عملیات (متر مکعب)", true), num(mLogsDay.sumOf { it.outputCubicMeters }, true), txt("متر مکعب", true)))
        rows.add(listOf(txt("مجموع متراژ ترانشه/راهسازی"), num(mLogsDay.sumOf { it.outputMeters }), txt("متر طول")))
        rows.add(listOf(txt("مجموع متراژ حفاری روزانه", true), num(bhDay.sumOf { it.dailyDrilledMeters }, true), txt("متر", true)))
        rows.add(listOf(txt("مصرف سوخت روز (لیتر)"), num(fuelDay.sumOf { it.consumedLiters }.takeIf { it > 0 } ?: mLogsDay.sumOf { it.fuelConsumedLiters }), txt("لیتر")))
        rows.add(listOf(txt("تعداد نفرات حاضر", true), intC(attDay.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }, true), txt("نفر", true)))
        rows.add(listOf(txt("تعداد نفرات غایب"), intC(attDay.count { it.status == AttendanceStatus.ABSENT.name }), txt("نفر")))
        rows.add(listOf(txt("وضعیت ایمنی", true), txt(report?.let { SafetyStatus.fromName(it.safetyStatus).label } ?: "نامشخص", true), txt(report?.safetyNotes ?: "", true)))
        rows.add(listOf(txt("خلاصه عملیات"), txt(report?.operationsSummary ?: "-"), txt("")))
        rows.add(listOf(txt("مشکلات و توقفات", true), txt(report?.issuesAndDowntime ?: "-", true), txt("", true)))
        rows.add(listOf(txt("توضیحات سرپرست"), txt(report?.supervisorNotes ?: "-"), txt("")))
        rows.add(listOf(txt("تهیه‌کننده گزارش", true), txt(report?.preparedBy ?: "-", true), txt(if (report?.isApproved == true) "تأیید‌شده" else "در انتظار تأیید", true)))
        return SheetDef("گزارش روزانه", listOf(28.0, 22.0, 42.0), rows, headerRowIndex = 2, autoFilterCols = 3)
    }

    private fun buildMachineLogsSheet(logs: List<MachineLogEntity>): SheetDef {
        val headers = listOf(
            "تاریخ", "شیفت", "کد دستگاه", "نام دستگاه", "نوع ماشین", "پیمانکار", "اپراتور",
            "ساعت شروع", "ساعت پایان", "کارکرد مفید (ساعت)", "توقف (ساعت)", "علت توقف",
            "متراژ (متر)", "حجم (متر مکعب)", "سوخت (لیتر)", "توضیحات"
        )
        val rows = mutableListOf<List<XCell>>()
        rows.add(titleRow("ثبت کارکرد روزانه ماشین‌آلات و تجهیزات", headers.size))
        rows.add(headers.map { hdr(it) })
        logs.forEachIndexed { i, l ->
            val alt = i % 2 == 1
            rows.add(listOf(
                txt(l.dateJalali, alt), txt(ShiftType.fromName(l.shift).label, alt), txt(l.machineCode, alt),
                txt(l.equipmentName, alt), txt(EquipmentType.fromName(l.equipmentType).label, alt),
                txt(l.contractorName, alt), txt(l.operatorName, alt), txt(l.startTime, alt), txt(l.endTime, alt),
                durHours(l.workingHours, alt), durHours(l.downtimeHours, alt), txt(l.downtimeReason, alt),
                num(l.outputMeters, alt), num(l.outputCubicMeters, alt), num(l.fuelConsumedLiters, alt), txt(l.notes, alt)
            ))
        }
        if (logs.isNotEmpty()) {
            val endR = logs.size + 2
            rows.add(listOf(
                totLabel("جمع کل"), totLabel(""), totLabel(""), totLabel("${logs.size} رکورد"),
                totLabel(""), totLabel(""), totLabel(""), totLabel(""), totLabel(""),
                totDurationFormula("SUM(J3:J$endR)"), totDurationFormula("SUM(K3:K$endR)"), totLabel(""),
                totFormula("SUM(M3:M$endR)"), totFormula("SUM(N3:N$endR)"), totFormula("SUM(O3:O$endR)"), totLabel("")
            ))
        }
        return SheetDef(
            "کارکرد ماشین‌آلات",
            listOf(12.0, 12.0, 11.0, 22.0, 16.0, 22.0, 16.0, 10.0, 10.0, 15.0, 12.0, 20.0, 13.0, 14.0, 13.0, 26.0),
            rows
        )
    }

    private fun buildBoreholesSheet(boreholes: List<BoreholeEntity>): SheetDef {
        val headers = listOf(
            "شماره گمانه", "نوع", "تاریخ", "پیمانکار", "دستگاه حفاری", "اپراتور",
            "Zone", "Easting", "Northing", "عرض جغرافیایی", "طول جغرافیایی", "ارتفاع",
            "عمق نهایی", "متراژ روزانه", "متراژ تجمعی", "قطر (mm)", "سنگ و سازند", "وضعیت"
        )
        val rows = mutableListOf<List<XCell>>()
        rows.add(titleRow("عملیات حفاری و مشخصات گمانه‌ها", headers.size))
        rows.add(headers.map { hdr(it) })
        boreholes.forEachIndexed { i, b ->
            val alt = i % 2 == 1
            rows.add(listOf(
                txt(b.boreholeCode, alt), txt(b.boreholeType, alt), txt(b.dateJalali, alt),
                txt(b.contractorName, alt), txt(b.drillRig, alt), txt(b.operatorName, alt),
                intC(b.utmZone, alt), num(b.utmEasting, alt), num(b.utmNorthing, alt),
                num(b.latitude, alt), num(b.longitude, alt), num(b.elevation, alt),
                num(b.finalDepth, alt), num(b.dailyDrilledMeters, alt), num(b.cumulativeMeters, alt),
                num(b.diameterMm, alt), txt(b.rockFormation, alt), txt(BoreholeStatus.fromName(b.status).label, alt)
            ))
        }
        if (boreholes.isNotEmpty()) {
            val endR = boreholes.size + 2
            rows.add(listOf(
                totLabel("جمع / میانگین"), totLabel(""), totLabel(""), totLabel(""), totLabel(""), totLabel(""),
                totLabel(""), totLabel(""), totLabel(""), totLabel(""), totLabel(""), totLabel(""),
                totFormula("SUM(M3:M$endR)"), totFormula("SUM(N3:N$endR)"), totFormula("SUM(O3:O$endR)"),
                totFormula("AVERAGE(P3:P$endR)"), totLabel(""), totLabel("")
            ))
        }
        return SheetDef(
            "حفاری و گمانه‌ها",
            listOf(13.0, 15.0, 12.0, 20.0, 15.0, 14.0, 8.0, 13.0, 14.0, 13.0, 13.0, 11.0, 12.0, 13.0, 13.0, 10.0, 28.0, 14.0),
            rows
        )
    }

    private fun buildGeologyLogsSheet(logs: List<GeologyLogEntity>, bhMap: Map<Long, BoreholeEntity>): SheetDef {
        val headers = listOf("شماره گمانه", "عمق از (متر)", "عمق تا (متر)", "ضخامت بازه", "لیتولوژی", "وضعیت شکستگی", "RQD (%)", "بازیابی مغزه (%)", "فایل لاگ", "توضیحات")
        val rows = mutableListOf<List<XCell>>()
        rows.add(titleRow("لاگ زمین‌شناسی چندبازه‌ای گمانه‌ها", headers.size))
        rows.add(headers.map { hdr(it) })
        logs.forEachIndexed { i, g ->
            val alt = i % 2 == 1
            val rNum = i + 3
            rows.add(listOf(
                txt(bhMap[g.boreholeId]?.boreholeCode ?: "-", alt),
                num(g.depthFrom, alt), num(g.depthTo, alt),
                XCell.Formula("C$rNum-B$rNum", style = if (alt) 9 else 3),
                txt(g.lithology, alt), txt(g.fractureStatus, alt),
                num(g.rqdPercent, alt), num(g.coreRecoveryPercent, alt),
                txt(g.logFileNote, alt), txt(g.description, alt)
            ))
        }
        if (logs.isNotEmpty()) {
            val endR = logs.size + 2
            rows.add(listOf(
                totLabel("جمع / میانگین"), totLabel(""), totLabel(""),
                totFormula("SUM(D3:D$endR)"), totLabel(""), totLabel(""),
                totFormula("AVERAGE(G3:G$endR)"), totFormula("AVERAGE(H3:H$endR)"), totLabel(""), totLabel("")
            ))
        }
        return SheetDef("لاگ زمین‌شناسی", listOf(13.0, 12.0, 12.0, 12.0, 28.0, 18.0, 11.0, 14.0, 16.0, 30.0), rows)
    }

    private fun buildFuelSheet(logs: List<FuelLogEntity>): SheetDef {
        val headers = listOf(
            "تاریخ", "کد دستگاه", "نام دستگاه", "پیمانکار", "اپراتور", "نوع سوخت",
            "تحویلی (لیتر)", "مصرفی (لیتر)", "ساعت کارکرد", "لیتر بر ساعت", "حجم عملیات (متر مکعب)",
            "لیتر بر متر مکعب", "کیلومتر", "موجودی مخزن", "تحویل‌دهنده", "تحویل‌گیرنده"
        )
        val rows = mutableListOf<List<XCell>>()
        rows.add(titleRow("مدیریت سوخت ماشین‌آلات و پیمانکاران", headers.size))
        rows.add(headers.map { hdr(it) })
        logs.forEachIndexed { i, f ->
            val alt = i % 2 == 1
            val r = i + 3
            rows.add(listOf(
                txt(f.dateJalali, alt), txt(f.machineCode, alt), txt(f.equipmentName, alt),
                txt(f.contractorName, alt), txt(f.operatorName, alt), txt(FuelType.fromName(f.fuelType).label, alt),
                num(f.deliveredLiters, alt), num(f.consumedLiters, alt), durHours(f.workingHours, alt),
                XCell.Formula("IFERROR(H$r/(I$r*24),0)", style = if (alt) 9 else 3),
                num(f.operationVolumeM3, alt),
                XCell.Formula("IFERROR(H$r/K$r,0)", style = if (alt) 9 else 3),
                num(f.odometerKm, alt), num(f.tankBalanceLiters, alt),
                txt(f.deliveredBy, alt), txt(f.receivedBy, alt)
            ))
        }
        if (logs.isNotEmpty()) {
            val endR = logs.size + 2
            rows.add(listOf(
                totLabel("جمع / میانگین"), totLabel(""), totLabel(""), totLabel(""), totLabel(""), totLabel(""),
                totFormula("SUM(G3:G$endR)"), totFormula("SUM(H3:H$endR)"), totDurationFormula("SUM(I3:I$endR)"),
                totFormula("IFERROR(H${endR + 1}/(I${endR + 1}*24),0)"), totFormula("SUM(K3:K$endR)"),
                totFormula("IFERROR(H${endR + 1}/K${endR + 1},0)"), totLabel(""), totLabel(""), totLabel(""), totLabel("")
            ))
        }
        return SheetDef(
            "سوخت",
            listOf(12.0, 11.0, 20.0, 20.0, 14.0, 13.0, 13.0, 13.0, 12.0, 12.0, 14.0, 12.0, 11.0, 14.0, 14.0, 14.0),
            rows
        )
    }

    private fun buildAttendanceSheet(logs: List<AttendanceLogEntity>): SheetDef {
        val headers = listOf("تاریخ", "نام و نام خانوادگی", "شماره پرسنلی", "سمت", "پیمانکار", "شیفت", "ورود", "خروج", "وضعیت حضور")
        val rows = mutableListOf<List<XCell>>()
        rows.add(titleRow("حضور و غیاب پرسنل معدن", headers.size))
        rows.add(headers.map { hdr(it) })
        val grouped = logs.sortedWith(
            compareBy<AttendanceLogEntity> { it.dateJalali }
                .thenBy { it.contractorName.ifBlank { "کارفرما" } }
                .thenBy { it.fullName }
        )
        grouped.forEachIndexed { i, a ->
            val alt = i % 2 == 1
            rows.add(listOf(
                txt(a.dateJalali, alt), txt(a.fullName, alt), txt(a.personnelCode, alt),
                txt(a.position, alt), txt(a.contractorName.ifBlank { "کارفرما" }, alt), txt(ShiftType.fromName(a.shift).label, alt),
                txt(a.checkIn, alt), txt(a.checkOut, alt), txt(AttendanceStatus.fromName(a.status).label, alt)
            ))
        }
        if (logs.isNotEmpty()) {
            val endR = logs.size + 2
            rows.add(listOf(totLabel("تعداد حاضر"), totFormula("COUNTIF(I3:I$endR,\"حاضر\")"), totLabel("غایب"), totFormula("COUNTIF(I3:I$endR,\"غایب\")"), totLabel("مرخصی"), totFormula("COUNTIF(I3:I$endR,\"مرخصی\")"), totLabel("تأخیر"), totFormula("COUNTIF(I3:I$endR,\"تأخیر\")"), totLabel("")))
        }
        return SheetDef("حضور و غیاب", listOf(12.0, 22.0, 13.0, 18.0, 22.0, 12.0, 10.0, 10.0, 13.0), rows)
    }

    private fun buildContractorsSheet(
        contractors: List<ContractorEntity>,
        mLogs: List<MachineLogEntity>,
        fuelLogs: List<FuelLogEntity>,
        boreholes: List<BoreholeEntity>,
        attLogs: List<AttendanceLogEntity>
    ): SheetDef {
        val headers = listOf(
            "نام شرکت", "مسئول", "شماره تماس", "نوع فعالیت", "تعداد پرسنل", "قرارداد",
            "ساعات کارکرد ماشین", "حجم عملیات (متر مکعب)", "متراژ حفاری (متر)", "مصرف سوخت (لیتر)", "حضور ثبت‌شده"
        )
        val rows = mutableListOf<List<XCell>>()
        rows.add(titleRow("عملکرد شرکت‌های پیمانکار", headers.size))
        rows.add(headers.map { hdr(it) })
        contractors.forEachIndexed { i, c ->
            val alt = i % 2 == 1
            val workMin = TimeUtils.sumHoursToMinutes(mLogs.filter { it.contractorName == c.companyName }) { it.workingHours }
            val vol = mLogs.filter { it.contractorName == c.companyName }.sumOf { it.outputCubicMeters }
            val drill = boreholes.filter { it.contractorName == c.companyName }.sumOf { it.dailyDrilledMeters }
            val fuel = fuelLogs.filter { it.contractorName == c.companyName }.sumOf { it.consumedLiters }
            val pres = attLogs.count { it.contractorName == c.companyName && it.status == AttendanceStatus.PRESENT.name }
            rows.add(listOf(
                txt(c.companyName, alt), txt(c.managerName, alt), txt(c.phone, alt), txt(c.activityType, alt),
                intC(c.personnelCount, alt), txt(c.contractInfo, alt), durMinutes(workMin, alt), num(vol, alt),
                num(drill, alt), num(fuel, alt), intC(pres, alt)
            ))
        }
        return SheetDef("پیمانکاران", listOf(24.0, 16.0, 14.0, 22.0, 11.0, 24.0, 16.0, 14.0, 14.0, 14.0, 12.0), rows)
    }

    private fun buildTrenchAndRoadSheet(mLogs: List<MachineLogEntity>): SheetDef {
        val filtered = mLogs.filter {
            it.equipmentType == EquipmentType.TRENCHER.name ||
                it.equipmentType == EquipmentType.GRADER.name ||
                it.equipmentType == EquipmentType.BULLDOZER.name ||
                it.equipmentType == EquipmentType.ROAD_MACHINERY.name ||
                it.outputMeters > 0
        }
        val headers = listOf("تاریخ", "کد دستگاه", "نام دستگاه", "نوع عملیات", "پیمانکار", "ساعت کارکرد", "متر طول", "متر مکعب", "سوخت (لیتر)", "توضیحات")
        val rows = mutableListOf<List<XCell>>()
        rows.add(titleRow("عملیات ترانشه‌زنی و راهسازی", headers.size))
        rows.add(headers.map { hdr(it) })
        filtered.forEachIndexed { i, l ->
            val alt = i % 2 == 1
            rows.add(listOf(
                txt(l.dateJalali, alt), txt(l.machineCode, alt), txt(l.equipmentName, alt),
                txt(EquipmentType.fromName(l.equipmentType).label, alt), txt(l.contractorName, alt),
                durHours(l.workingHours, alt), num(l.outputMeters, alt), num(l.outputCubicMeters, alt),
                num(l.fuelConsumedLiters, alt), txt(l.notes, alt)
            ))
        }
        if (filtered.isNotEmpty()) {
            val endR = filtered.size + 2
            rows.add(listOf(
                totLabel("جمع کل"), totLabel(""), totLabel(""), totLabel(""), totLabel(""),
                totDurationFormula("SUM(F3:F$endR)"), totFormula("SUM(G3:G$endR)"), totFormula("SUM(H3:H$endR)"),
                totFormula("SUM(I3:I$endR)"), totLabel("")
            ))
        }
        return SheetDef("ترانشه و راهسازی", listOf(12.0, 11.0, 22.0, 17.0, 22.0, 13.0, 12.0, 13.0, 13.0, 26.0), rows)
    }

    private fun buildBlastingSheet(logs: List<BlastingLogEntity>, includeSensitive: Boolean): SheetDef {
        val baseHeaders = mutableListOf("تاریخ", "محل عملیات", "بلوک", "پیمانکار", "تعداد چال", "متراژ چال (متر)", "حجم شکافته‌شده (متر مکعب)", "پیشرفت (%)")
        if (includeSensitive) {
            baseHeaders.addAll(listOf("نوع ماده", "مقدار خرج (kg)", "زمان انفجار", "مسئول آتشباری"))
        }
        baseHeaders.add("توضیحات")
        val rows = mutableListOf<List<XCell>>()
        val title = if (includeSensitive) "عملیات سنگ‌شکافی و آتشباری (دسترسی مجاز)" else "عملیات سنگ‌شکافی (اطلاعات حساس پنهان است)"
        rows.add(titleRow(title, baseHeaders.size))
        rows.add(baseHeaders.map { hdr(it) })
        logs.forEachIndexed { i, b ->
            val alt = i % 2 == 1
            val r = mutableListOf<XCell>(
                txt(b.dateJalali, alt), txt(b.location, alt), txt(b.blockName, alt), txt(b.contractorName, alt),
                intC(b.holeCount, alt), num(b.drilledMeters, alt), num(b.brokenVolumeM3, alt), num(b.progressPercent, alt)
            )
            if (includeSensitive) {
                r.addAll(listOf(txt(b.explosiveType, alt), num(b.explosiveAmountKg, alt), txt(b.firingTime, alt), txt(b.blastingOfficer, alt)))
            }
            r.add(txt(b.notes, alt))
            rows.add(r)
        }
        if (logs.isNotEmpty()) {
            val endR = logs.size + 2
            val totRow = mutableListOf<XCell>(
                totLabel("جمع / میانگین"), totLabel(""), totLabel(""), totLabel(""),
                totFormula("SUM(E3:E$endR)"), totFormula("SUM(F3:F$endR)"), totFormula("SUM(G3:G$endR)"),
                totFormula("AVERAGE(H3:H$endR)")
            )
            if (includeSensitive) {
                totRow.addAll(listOf(totLabel(""), totFormula("SUM(J3:J$endR)"), totLabel(""), totLabel("")))
            }
            totRow.add(totLabel(""))
            rows.add(totRow)
        }
        val widths = if (includeSensitive) {
            listOf(12.0, 20.0, 12.0, 22.0, 11.0, 13.0, 16.0, 12.0, 18.0, 13.0, 11.0, 20.0, 26.0)
        } else {
            listOf(12.0, 20.0, 12.0, 22.0, 11.0, 13.0, 16.0, 12.0, 28.0)
        }
        return SheetDef("سنگ‌شکافی", widths, rows)
    }

    private fun buildMonthlySummarySheet(
        monthPrefix: String,
        mLogs: List<MachineLogEntity>,
        boreholes: List<BoreholeEntity>,
        fuelLogs: List<FuelLogEntity>,
        blastLogs: List<BlastingLogEntity>,
        attLogs: List<AttendanceLogEntity>
    ): SheetDef {
        val mm = mLogs.filter { it.dateJalali.startsWith(monthPrefix) }
        val mb = boreholes.filter { it.dateJalali.startsWith(monthPrefix) }
        val mf = fuelLogs.filter { it.dateJalali.startsWith(monthPrefix) }
        val mbl = blastLogs.filter { it.dateJalali.startsWith(monthPrefix) }
        val ma = attLogs.filter { it.dateJalali.startsWith(monthPrefix) }

        val rows = mutableListOf<List<XCell>>()
        rows.add(titleRow("گزارش ماهانه و آمار تجمعی ($monthPrefix)", 3))
        rows.add(listOf(hdr("شاخص عملکرد"), hdr("مقدار ماهانه"), hdr("واحد")))
        val monthWorkMin = TimeUtils.sumHoursToMinutes(mm) { it.workingHours }
        val monthDownMin = TimeUtils.sumHoursToMinutes(mm) { it.downtimeHours }
        rows.add(listOf(txt("کل ساعات کارکرد مفید ماشین‌آلات", false), durMinutes(monthWorkMin, false), txt("ساعت:دقیقه (مبنای ۶۰)", false)))
        rows.add(listOf(txt("کل ساعات توقف ماشین‌آلات", true), durMinutes(monthDownMin, true), txt("ساعت:دقیقه (مبنای ۶۰)", true)))
        val metrics = listOf(
            Triple("کل حجم عملیات ماشین‌آلات", mm.sumOf { it.outputCubicMeters }, "متر مکعب"),
            Triple("کل متراژ ترانشه و راهسازی", mm.sumOf { it.outputMeters }, "متر"),
            Triple("کل متراژ حفاری گمانه‌ها", mb.sumOf { it.dailyDrilledMeters }, "متر"),
            Triple("حجم سنگ شکافته‌شده", mbl.sumOf { it.brokenVolumeM3 }, "متر مکعب"),
            Triple("کل سوخت تحویلی", mf.sumOf { it.deliveredLiters }, "لیتر"),
            Triple("کل سوخت مصرفی", mf.sumOf { it.consumedLiters }.takeIf { it > 0 } ?: mm.sumOf { it.fuelConsumedLiters }, "لیتر"),
            Triple("نفر-روز حاضر", ma.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }.toDouble(), "نفر-روز"),
            Triple("نفر-روز غایب", ma.count { it.status == AttendanceStatus.ABSENT.name }.toDouble(), "نفر-روز")
        )
        metrics.forEachIndexed { idx, (label, value, unit) ->
            val alt = idx % 2 == 1
            rows.add(listOf(txt(label, alt), num(value, alt), txt(unit, alt)))
        }
        return SheetDef("گزارش ماهانه و آمار تجمعی", listOf(34.0, 18.0, 20.0), rows, headerRowIndex = 2, autoFilterCols = 3)
    }

    private fun colName(index0: Int): String {
        var n = index0 + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A' + rem))
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun xmlEsc(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun buildSheetXml(sheet: SheetDef): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        sb.append("<sheetViews><sheetView workbookViewId=\"0\" rightToLeft=\"1\"/></sheetViews>")
        sb.append("<cols>")
        sheet.colWidths.forEachIndexed { i, w ->
            sb.append("<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"${String.format(Locale.US, "%.1f", w)}\" customWidth=\"1\"/>")
        }
        sb.append("</cols><sheetData>")
        sheet.rows.forEachIndexed { rIdx, cells ->
            val rowNum = rIdx + 1
            val ht = if (rIdx == 0) " ht=\"28\" customHeight=\"1\"" else if (rIdx == 1) " ht=\"24\" customHeight=\"1\"" else " ht=\"20\" customHeight=\"1\""
            sb.append("<row r=\"$rowNum\"$ht>")
            cells.forEachIndexed { cIdx, cell ->
                val ref = "${colName(cIdx)}$rowNum"
                when (cell) {
                    is XCell.Text -> sb.append("<c r=\"$ref\" s=\"${cell.style}\" t=\"inlineStr\"><is><t>${xmlEsc(cell.value)}</t></is></c>")
                    is XCell.Num -> sb.append("<c r=\"$ref\" s=\"${cell.style}\"><v>${String.format(Locale.US, "%.2f", cell.value)}</v></c>")
                    is XCell.Duration -> sb.append("<c r=\"$ref\" s=\"${cell.style}\"><v>${String.format(Locale.US, "%.8f", cell.excelDays)}</v></c>")
                    is XCell.IntVal -> sb.append("<c r=\"$ref\" s=\"${cell.style}\"><v>${cell.value}</v></c>")
                    is XCell.Formula -> sb.append("<c r=\"$ref\" s=\"${cell.style}\"><f>${xmlEsc(cell.expr)}</f></c>")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData>")
        if (sheet.rows.size > sheet.headerRowIndex) {
            val lastCol = colName((sheet.autoFilterCols - 1).coerceAtLeast(0))
            sb.append("<autoFilter ref=\"A${sheet.headerRowIndex}:${lastCol}${sheet.rows.size}\"/>")
        }
        if (sheet.colWidths.size > 1) {
            val lastCol = colName(sheet.colWidths.size - 1)
            sb.append("<mergeCells count=\"1\"><mergeCell ref=\"A1:${lastCol}1\"/></mergeCells>")
        }
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun buildContentTypes(sheetCount: Int): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
        append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
        append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
        append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
        append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
        for (i in 1..sheetCount) {
            append("<Override PartName=\"/xl/worksheets/sheet$i.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>")
        }
        append("</Types>")
    }

    private fun buildRootRels(): String =
        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
            "</Relationships>"

    private fun buildWorkbookXml(sheetNames: List<String>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>")
        sheetNames.forEachIndexed { idx, name ->
            val safe = name.take(31)
            append("<sheet name=\"${xmlEsc(safe)}\" sheetId=\"${idx + 1}\" r:id=\"rId${idx + 1}\"/>")
        }
        append("</sheets></workbook>")
    }

    private fun buildWorkbookRels(sheetCount: Int): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
        for (i in 1..sheetCount) {
            append("<Relationship Id=\"rId$i\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet$i.xml\"/>")
        }
        append("<Relationship Id=\"rId${sheetCount + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
        append("</Relationships>")
    }

    private fun buildStylesXml(): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        append("<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"[h]:mm\"/></numFmts>")
        append("<fonts count=\"4\">")
        append("<font><sz val=\"10\"/><color rgb=\"FF1E293B\"/><name val=\"Tahoma\"/></font>")
        append("<font><b/><sz val=\"10\"/><color rgb=\"FFFFFFFF\"/><name val=\"Tahoma\"/></font>")
        append("<font><b/><sz val=\"10\"/><color rgb=\"FF0F2744\"/><name val=\"Tahoma\"/></font>")
        append("<font><b/><sz val=\"12\"/><color rgb=\"FFFFFFFF\"/><name val=\"Tahoma\"/></font>")
        append("</fonts>")
        append("<fills count=\"6\">")
        append("<fill><patternFill patternType=\"none\"/></fill>")
        append("<fill><patternFill patternType=\"gray125\"/></fill>")
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF0F2744\"/></patternFill></fill>")
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFEA580C\"/></patternFill></fill>")
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFFF1E6\"/></patternFill></fill>")
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFF4F6F9\"/></patternFill></fill>")
        append("</fills>")
        append("<borders count=\"2\">")
        append("<border><left/><right/><top/><bottom/><diagonal/></border>")
        append("<border><left style=\"thin\"><color rgb=\"FFCBD5E1\"/></left><right style=\"thin\"><color rgb=\"FFCBD5E1\"/></right><top style=\"thin\"><color rgb=\"FFCBD5E1\"/></top><bottom style=\"thin\"><color rgb=\"FFCBD5E1\"/></bottom><diagonal/></border>")
        append("</borders>")
        append("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>")
        append("<cellXfs count=\"14\">")
        append("<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>") // 0 default
        append("<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\"/></xf>") // 1 header
        append("<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"right\" vertical=\"center\" wrapText=\"1\" readingOrder=\"2\"/></xf>") // 2 text
        append("<xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>") // 3 num
        append("<xf numFmtId=\"3\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>") // 4 int
        append("<xf numFmtId=\"0\" fontId=\"2\" fillId=\"4\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>") // 5 total label
        append("<xf numFmtId=\"4\" fontId=\"2\" fillId=\"4\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>") // 6 total formula
        append("<xf numFmtId=\"0\" fontId=\"3\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"right\" vertical=\"center\" readingOrder=\"2\"/></xf>") // 7 banner title
        append("<xf numFmtId=\"0\" fontId=\"0\" fillId=\"5\" borderId=\"1\" xfId=\"0\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"right\" vertical=\"center\" wrapText=\"1\" readingOrder=\"2\"/></xf>") // 8 alt text
        append("<xf numFmtId=\"4\" fontId=\"0\" fillId=\"5\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>") // 9 alt num
        append("<xf numFmtId=\"3\" fontId=\"0\" fillId=\"5\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>") // 10 alt int
        append("<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>") // 11 duration [h]:mm
        append("<xf numFmtId=\"164\" fontId=\"0\" fillId=\"5\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>") // 12 alt duration [h]:mm
        append("<xf numFmtId=\"164\" fontId=\"2\" fillId=\"4\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>") // 13 total duration [h]:mm
        append("</cellXfs></styleSheet>")
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }
}
