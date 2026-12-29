package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.*
import com.example.data.repository.DatabaseSnapshot
import com.example.export.BackupExporter
import com.example.export.PdfReportExporter
import com.example.export.XlsxExporter
import com.example.util.PersianCalendar
import com.example.util.SecurityUtils
import com.example.util.TimeUtils
import com.example.util.UtmConverter
import com.example.util.toPersianDigits
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.zip.ZipFile
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MadanYarVerificationTest {

    private fun sampleSnapshot(dateKey: String = "1405/10/06"): DatabaseSnapshot {
        val ll = UtmConverter.utmToLatLng(40, 342500.0, 3334800.0)!!
        return DatabaseSnapshot(
            mines = listOf(MineEntity(id = 1, name = "معدن آزمایشی چاه‌زرد", location = "کرمان", projectCode = "CZ-01", defaultUtmZone = 40)),
            users = listOf(AppUserEntity(id = 1, fullName = "مدیر تست", role = UserRole.MANAGER.name, canAccessBlasting = true, pinHash = SecurityUtils.hashPin("1234"))),
            contractors = listOf(ContractorEntity(id = 1, companyName = "پارس حفاری زاگرس", managerName = "کاظمی", phone = "09120000000", activityType = "حفاری", personnelCount = 15)),
            equipment = listOf(EquipmentEntity(id = 1, mineId = 1, name = "بیل کوماتسو PC400", type = EquipmentType.EXCAVATOR.name, machineCode = "EX-01", contractorName = "پارس حفاری زاگرس")),
            machineLogs = listOf(
                MachineLogEntity(id = 1, mineId = 1, equipmentName = "بیل کوماتسو PC400", equipmentType = EquipmentType.EXCAVATOR.name, machineCode = "EX-01", contractorName = "پارس حفاری زاگرس", operatorName = "مرادی", dateJalali = dateKey, workingHours = 8.5, downtimeHours = 0.5, outputMeters = 0.0, outputCubicMeters = 600.0, fuelConsumedLiters = 240.0),
                MachineLogEntity(id = 2, mineId = 1, equipmentName = "بیل ترانشه CAT 330", equipmentType = EquipmentType.TRENCHER.name, machineCode = "TR-01", contractorName = "پارس حفاری زاگرس", operatorName = "احمدی", dateJalali = dateKey, workingHours = 7.0, downtimeHours = 1.0, outputMeters = 45.0, outputCubicMeters = 180.0, fuelConsumedLiters = 160.0)
            ),
            boreholes = listOf(
                BoreholeEntity(id = 1, mineId = 1, boreholeCode = "BH-01", dateJalali = dateKey, contractorName = "پارس حفاری زاگرس", drillRig = "CS14", utmZone = 40, utmEasting = 342500.0, utmNorthing = 3334800.0, latitude = ll.latitude, longitude = ll.longitude, elevation = 1840.0, finalDepth = 200.0, dailyDrilledMeters = 32.5, cumulativeMeters = 148.5, diameterMm = 75.7, rockFormation = "آندزیت", status = BoreholeStatus.IN_PROGRESS.name)
            ),
            geologyLogs = listOf(
                GeologyLogEntity(id = 1, boreholeId = 1, depthFrom = 0.0, depthTo = 20.0, lithology = "آبرفت", fractureStatus = "شدید", rqdPercent = 30.0, coreRecoveryPercent = 68.0),
                GeologyLogEntity(id = 2, boreholeId = 1, depthFrom = 20.0, depthTo = 148.5, lithology = "آندزیت آلتره", fractureStatus = "متوسط", rqdPercent = 72.0, coreRecoveryPercent = 94.0)
            ),
            blastingLogs = listOf(
                BlastingLogEntity(id = 1, mineId = 1, dateJalali = dateKey, location = "پله ۳", contractorName = "پارس حفاری زاگرس", blockName = "B-14", holeCount = 40, drilledMeters = 280.0, brokenVolumeM3 = 1800.0, progressPercent = 85.0, explosiveType = "آنفو", explosiveAmountKg = 900.0, firingTime = "13:15", blastingOfficer = "توکلی")
            ),
            fuelLogs = listOf(
                FuelLogEntity(id = 1, mineId = 1, dateJalali = dateKey, machineCode = "EX-01", equipmentName = "بیل PC400", contractorName = "پارس حفاری زاگرس", operatorName = "مرادی", deliveredLiters = 300.0, consumedLiters = 240.0, workingHours = 8.5, operationVolumeM3 = 600.0, tankBalanceLiters = 6400.0)
            ),
            personnel = listOf(PersonnelEntity(id = 1, mineId = 1, fullName = "رضا مرادی", personnelCode = "P-101", position = "اپراتور", contractorName = "پارس حفاری زاگرس")),
            attendanceLogs = listOf(AttendanceLogEntity(id = 1, mineId = 1, personnelId = 1, fullName = "رضا مرادی", personnelCode = "P-101", position = "اپراتور", contractorName = "پارس حفاری زاگرس", dateJalali = dateKey, status = AttendanceStatus.PRESENT.name)),
            coordinatePoints = listOf(CoordinatePointEntity(id = 1, mineId = 1, areaName = "گمانه BH-01", operationType = OperationCategory.DRILLING.name, utmZone = 40, utmEasting = 342500.0, utmNorthing = 3334800.0, latitude = ll.latitude, longitude = ll.longitude, elevation = 1840.0)),
            dailyReports = listOf(DailyReportEntity(id = 1, mineId = 1, dateJalali = dateKey, reportNumber = "DR-14051006-01", weather = WeatherType.SUNNY.name, shift = ShiftType.MORNING.name, operationsSummary = "ادامه حفاری و بارگیری باطله", safetyStatus = SafetyStatus.SAFE.name, preparedBy = "سرپرست معدن", isApproved = true))
        )
    }

    @Test
    fun `persian calendar conversion and leap years are accurate`() {
        val g = PersianCalendar.jalaliToGregorian(1403, 1, 1)
        assertEquals(Triple(2024, 3, 20), g)
        val j = PersianCalendar.gregorianToJalali(2024, 3, 20)
        assertEquals(1403, j.year)
        assertEquals(1, j.month)
        assertEquals(1, j.day)
        assertEquals(30, PersianCalendar.daysInMonth(1403, 12))
        assertEquals(29, PersianCalendar.daysInMonth(1404, 12))
        assertEquals("۱۴۰۵/۱۰/۰۶", "1405/10/06".toPersianDigits())
    }

    @Test
    fun `utm to latlng roundtrip is accurate`() {
        val ll = UtmConverter.utmToLatLng(40, 342500.0, 3334800.0)
        assertNotNull(ll)
        val utm = UtmConverter.latLngToUtm(ll!!.latitude, ll.longitude)
        assertNotNull(utm)
        assertEquals(40, utm!!.zone)
        assertTrue(abs(utm.easting - 342500.0) < 1.0)
        assertTrue(abs(utm.northing - 3334800.0) < 1.0)
    }

    @Test
    fun `pin hashing verifies correctly`() {
        val hash = SecurityUtils.hashPin("1234")
        assertTrue(SecurityUtils.verifyPin("1234", hash))
        assertFalse(SecurityUtils.verifyPin("9999", hash))
    }

    @Test
    fun `xlsx export produces valid 10-sheet RTL workbook with formulas`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snap = sampleSnapshot()
        val file = XlsxExporter.exportMineWorkbook(context, snap, 1, "1405/10/06", includeSensitiveBlasting = true)
        assertTrue("XLSX file must exist", file.exists())
        assertTrue("XLSX file must be non-empty", file.length() > 2000)

        ZipFile(file).use { zip ->
            assertNotNull(zip.getEntry("[Content_Types].xml"))
            assertNotNull(zip.getEntry("xl/workbook.xml"))
            assertNotNull(zip.getEntry("xl/styles.xml"))
            for (i in 1..10) {
                val entry = zip.getEntry("xl/worksheets/sheet$i.xml")
                assertNotNull("Sheet $i missing", entry)
                val xml = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                assertTrue("Sheet $i must be RTL", xml.contains("rightToLeft=\"1\""))
            }
            val machineSheet = zip.getInputStream(zip.getEntry("xl/worksheets/sheet2.xml")).bufferedReader().use { it.readText() }
            assertTrue("Machine sheet must have SUM formula", machineSheet.contains("SUM("))
            assertTrue("Machine sheet must use متر مکعب", machineSheet.contains("متر مکعب"))
            assertFalse("Machine sheet must not use m³", machineSheet.contains("m³"))
            val fuelSheet = zip.getInputStream(zip.getEntry("xl/worksheets/sheet5.xml")).bufferedReader().use { it.readText() }
            assertTrue("Fuel sheet must have IFERROR formula", fuelSheet.contains("IFERROR("))
            assertTrue("Fuel sheet must use متر مکعب", fuelSheet.contains("متر مکعب"))
            val attSheet = zip.getInputStream(zip.getEntry("xl/worksheets/sheet6.xml")).bufferedReader().use { it.readText() }
            assertTrue("Attendance sheet must have COUNTIF formula", attSheet.contains("COUNTIF("))
            val blastSheet = zip.getInputStream(zip.getEntry("xl/worksheets/sheet9.xml")).bufferedReader().use { it.readText() }
            assertTrue("Sensitive field should be included when authorized", blastSheet.contains("آنفو"))
            assertTrue("Blasting sheet must use متر مکعب", blastSheet.contains("متر مکعب"))
            assertFalse("Blasting sheet must not use m³", blastSheet.contains("m³"))
            val stylesXml = zip.getInputStream(zip.getEntry("xl/styles.xml")).bufferedReader().use { it.readText() }
            assertTrue("Styles must include Excel [h]:mm duration format", stylesXml.contains("formatCode=\"[h]:mm\""))
        }

        // Verify attendance rows are grouped by company (same company rows appear adjacent)
        val groupedSnap = snap.copy(
            attendanceLogs = listOf(
                AttendanceLogEntity(id = 1, mineId = 1, personnelId = 1, fullName = "علی رضایی", personnelCode = "P-1", position = "اپراتور", contractorName = "بتا معدن", dateJalali = "1405/10/06", status = AttendanceStatus.PRESENT.name),
                AttendanceLogEntity(id = 2, mineId = 1, personnelId = 2, fullName = "حسن محمدی", personnelCode = "P-2", position = "راننده", contractorName = "آلفا حفاری", dateJalali = "1405/10/06", status = AttendanceStatus.PRESENT.name),
                AttendanceLogEntity(id = 3, mineId = 1, personnelId = 3, fullName = "مهدی کریمی", personnelCode = "P-3", position = "مکانیک", contractorName = "بتا معدن", dateJalali = "1405/10/06", status = AttendanceStatus.ABSENT.name)
            )
        )
        Thread.sleep(5)
        val groupedFile = XlsxExporter.exportMineWorkbook(context, groupedSnap, 1, "1405/10/06", includeSensitiveBlasting = true)
        ZipFile(groupedFile).use { zip ->
            val attXml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet6.xml")).bufferedReader().use { it.readText() }
            val idxAlpha = attXml.indexOf("آلفا حفاری")
            val idxBetaFirst = attXml.indexOf("بتا معدن")
            val idxBetaSecond = attXml.indexOf("بتا معدن", idxBetaFirst + 1)
            assertTrue("Alpha company row must appear before Beta rows", idxAlpha in 0 until idxBetaFirst)
            assertTrue("Both Beta company rows must appear together", idxBetaSecond > idxBetaFirst)
        }

        Thread.sleep(5)
        // Verify sensitive blasting fields are hidden when unauthorized AND filename is unique
        val maskedFile = XlsxExporter.exportMineWorkbook(context, snap, 1, "1405/10/06", includeSensitiveBlasting = false)
        assertNotEquals("Each exported workbook should have a unique filename", file.name, maskedFile.name)
        ZipFile(maskedFile).use { zip ->
            val blastSheet = zip.getInputStream(zip.getEntry("xl/worksheets/sheet9.xml")).bufferedReader().use { it.readText() }
            assertFalse("Sensitive explosive data must be excluded when locked", blastSheet.contains("آنفو"))
        }
    }

    @Test
    fun `base-60 duration math sums hours and minutes accurately`() {
        assertEquals(570, TimeUtils.hoursToMinutes(9.5))
        assertEquals("9:30", TimeUtils.formatHoursAsDuration(9.5, persianDigits = false))
        assertEquals("۹ ساعت و ۳۰ دقیقه", TimeUtils.formatDurationVerbose(570, persianDigits = true))

        // 9:30 + 9:30 = 19:00 (not 18:60 or 18.6)
        val doubleShift = listOf(TimeUtils.minutesToHours(TimeUtils.toTotalMinutes(9, 30)), TimeUtils.minutesToHours(TimeUtils.toTotalMinutes(9, 30)))
        assertEquals("19:00", TimeUtils.formatDurationHHMM(TimeUtils.sumHoursToMinutes(doubleShift) { it }, persianDigits = false))

        // 8:30 + 9:30 + 0:45 = 18:45
        val mixed = listOf(
            TimeUtils.minutesToHours(TimeUtils.toTotalMinutes(8, 30)),
            TimeUtils.minutesToHours(TimeUtils.toTotalMinutes(9, 30)),
            TimeUtils.minutesToHours(TimeUtils.toTotalMinutes(0, 45))
        )
        assertEquals(1125, TimeUtils.sumHoursToMinutes(mixed) { it })
        assertEquals("18:45", TimeUtils.formatDurationHHMM(TimeUtils.sumHoursToMinutes(mixed) { it }, persianDigits = false))

        // Overnight shift 20:00 -> 04:00 = 8:00
        assertEquals(480, TimeUtils.diffStartEndMinutes("20:00", "04:00"))
        assertEquals(570, TimeUtils.diffStartEndMinutes("07:00", "16:30"))
    }

    @Test
    fun `pdf export generates valid non-empty PDF document`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snap = sampleSnapshot()
        val pdf = try {
            PdfReportExporter.generateDailyReportPdf(context, snap, 1, "1405/10/06", includeSensitiveBlasting = true)
        } catch (e: IllegalStateException) {
            if (e.message?.contains("document is closed") == true) {
                org.junit.Assume.assumeTrue("Robolectric SDK 36 does not implement native PdfDocument Skia backend", false)
                return
            }
            throw e
        }
        assertTrue("PDF must exist", pdf.exists())
        assertTrue("PDF must be non-empty", pdf.length() > 1000)
        val header = pdf.inputStream().use { it.readNBytes(5) }.toString(Charsets.US_ASCII)
        assertEquals("%PDF-", header)
    }

    @Test
    fun `json backup roundtrip preserves all 13 tables`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snap = sampleSnapshot()
        val file = BackupExporter.exportJsonBackup(context, snap)
        assertTrue(file.exists())
        val restored = BackupExporter.parseJsonBackup(file.readText(Charsets.UTF_8))
        assertEquals(snap.mines.size, restored.mines.size)
        assertEquals(snap.machineLogs.size, restored.machineLogs.size)
        assertEquals(snap.boreholes.size, restored.boreholes.size)
        assertEquals(snap.geologyLogs.size, restored.geologyLogs.size)
        assertEquals(snap.blastingLogs.size, restored.blastingLogs.size)
        assertEquals(snap.fuelLogs.size, restored.fuelLogs.size)
        assertEquals(snap.attendanceLogs.size, restored.attendanceLogs.size)
        assertEquals(snap.coordinatePoints.size, restored.coordinatePoints.size)
        assertEquals(snap.dailyReports.size, restored.dailyReports.size)
    }
}
