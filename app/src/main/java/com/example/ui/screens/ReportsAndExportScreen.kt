package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.DailyReportEntity
import com.example.data.model.SafetyStatus
import com.example.data.model.ShiftType
import com.example.data.model.WeatherType
import com.example.export.PdfReportExporter
import com.example.ui.components.*
import com.example.ui.state.ExportedReportInfo
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.FileHelper
import com.example.util.JalaliDate
import com.example.util.PersianCalendar
import com.example.util.TimeUtils
import com.example.util.formatDecimal
import com.example.util.toPersianDigits
import java.io.File

@Composable
fun ReportsAndExportScreen(
    state: MadanUiState,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDate: () -> Unit,
    onSelectDate: (JalaliDate) -> Unit,
    onSaveReport: (DailyReportEntity) -> Unit,
    onCopyYesterday: () -> Unit,
    onGeneratePdf: (DailyReportEntity, List<String>, onReady: (File) -> Unit) -> Unit,
    onGenerateExcel: (DailyReportEntity, onReady: (File) -> Unit) -> Unit,
    onShareFile: (File, String, String) -> Unit
) {
    val context = LocalContext.current
    val activeMineId = state.activeMineId
    val dateKey = state.dateKey
    val p = state.preferences.persianDigits

    val existing = remember(state.dailyReports, activeMineId, dateKey) {
        state.dailyReports.firstOrNull { it.mineId == activeMineId && it.dateJalali == dateKey }
    }

    var reportNumber by remember(existing, dateKey) { mutableStateOf(existing?.reportNumber ?: "DR-${dateKey.replace("/", "")}-01") }
    var weather by remember(existing) { mutableStateOf(WeatherType.fromName(existing?.weather ?: WeatherType.SUNNY.name)) }
    var shift by remember(existing) { mutableStateOf(ShiftType.fromName(existing?.shift ?: ShiftType.MORNING.name)) }
    var opsSummary by remember(existing, dateKey) { mutableStateOf(existing?.operationsSummary ?: "") }
    var issues by remember(existing, dateKey) { mutableStateOf(existing?.issuesAndDowntime ?: "") }
    var safetyStatus by remember(existing) { mutableStateOf(SafetyStatus.fromName(existing?.safetyStatus ?: SafetyStatus.SAFE.name)) }
    var safetyNotes by remember(existing, dateKey) { mutableStateOf(existing?.safetyNotes ?: "") }
    var supervisorNotes by remember(existing, dateKey) { mutableStateOf(existing?.supervisorNotes ?: "") }
    var preparedBy by remember(existing, state.activeUser) { mutableStateOf(existing?.preparedBy ?: state.activeUser?.fullName ?: "") }
    var photoPaths by remember(existing, dateKey) { mutableStateOf(FileHelper.splitPaths(existing?.photoPaths ?: "")) }
    var signaturePath by remember(existing, dateKey) { mutableStateOf(existing?.signaturePath ?: "") }
    var isApproved by remember(existing, dateKey) { mutableStateOf(existing?.isApproved ?: false) }

    var showSignaturePad by remember { mutableStateOf(false) }
    var readyReportDialog by remember { mutableStateOf<ExportedReportInfo?>(null) }
    var pendingDialogFile by remember { mutableStateOf<File?>(null) }
    var pendingSaveReport by remember { mutableStateOf<ExportedReportInfo?>(null) }

    // Previous days inclusion state for multi-day PDF reports
    var includePrevMode by remember { mutableStateOf(0) } // 0: only today, 1: last 3, 2: last 7, 3: manual
    var manualSelectedDates by remember(activeMineId) { mutableStateOf<Set<String>>(emptySet()) }

    val availablePrevDates = remember(
        state.dailyReports,
        state.machineLogs,
        state.boreholes,
        state.blastingLogs,
        state.fuelLogs,
        state.attendanceLogs,
        activeMineId,
        dateKey
    ) {
        buildSet {
            state.dailyReports.filter { it.mineId == activeMineId && it.dateJalali < dateKey }.forEach { add(it.dateJalali) }
            state.machineLogs.filter { it.mineId == activeMineId && it.dateJalali < dateKey }.forEach { add(it.dateJalali) }
            state.boreholes.filter { it.mineId == activeMineId && it.dateJalali < dateKey }.forEach { add(it.dateJalali) }
            state.blastingLogs.filter { it.mineId == activeMineId && it.dateJalali < dateKey }.forEach { add(it.dateJalali) }
            state.fuelLogs.filter { it.mineId == activeMineId && it.dateJalali < dateKey }.forEach { add(it.dateJalali) }
            state.attendanceLogs.filter { it.mineId == activeMineId && it.dateJalali < dateKey }.forEach { add(it.dateJalali) }
        }.sortedDescending()
    }

    val previousSavedReports = remember(state.dailyReports, activeMineId, dateKey) {
        state.dailyReports
            .filter { it.mineId == activeMineId && it.dateJalali < dateKey }
            .sortedByDescending { it.dateJalali }
    }

    val selectedExtraDates = remember(includePrevMode, availablePrevDates, manualSelectedDates) {
        when (includePrevMode) {
            1 -> availablePrevDates.take(2)
            2 -> availablePrevDates.take(6)
            3 -> manualSelectedDates.filter { it in availablePrevDates }.sortedDescending()
            else -> emptyList()
        }
    }

    LaunchedEffect(pendingDialogFile, state.lastExportedReport) {
        val target = pendingDialogFile ?: return@LaunchedEffect
        val info = state.lastExportedReport
        if (info != null && info.file.absolutePath == target.absolutePath) {
            readyReportDialog = info
            pendingDialogFile = null
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val info = pendingSaveReport
        pendingSaveReport = null
        if (destUri != null && info != null) {
            val ok = FileHelper.copyFileToUri(context, info.file, destUri)
            Toast.makeText(
                context,
                if (ok) "فایل PDF در پوشه انتخابی ذخیره شد." else "خطا در ذخیره فایل PDF.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val saveExcelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { destUri ->
        val info = pendingSaveReport
        pendingSaveReport = null
        if (destUri != null && info != null) {
            val ok = FileHelper.copyFileToUri(context, info.file, destUri)
            Toast.makeText(
                context,
                if (ok) "فایل Excel در پوشه انتخابی ذخیره شد." else "خطا در ذخیره فایل Excel.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun launchSaveToFolder(info: ExportedReportInfo) {
        pendingSaveReport = info
        if (info.isPdf) savePdfLauncher.launch(info.file.name)
        else saveExcelLauncher.launch(info.file.name)
    }

    fun shareReport(info: ExportedReportInfo) {
        val title = if (info.isPdf) "اشتراک‌گذاری گزارش PDF معدن" else "اشتراک‌گذاری فایل Excel معدن"
        FileHelper.shareFile(context, info.file, info.mimeType, title)
    }

    val dayMachines = state.machineLogs.filter { it.mineId == activeMineId && it.dateJalali == dateKey }
    val dayBoreholes = state.boreholes.filter { it.mineId == activeMineId && it.dateJalali == dateKey }
    val dayFuel = state.fuelLogs.filter { it.mineId == activeMineId && it.dateJalali == dateKey }
    val dayBlasting = state.blastingLogs.filter { it.mineId == activeMineId && it.dateJalali == dateKey }

    fun currentEntity(approvedOverride: Boolean = isApproved) = DailyReportEntity(
        id = existing?.id ?: 0L,
        mineId = activeMineId,
        dateJalali = dateKey,
        reportNumber = reportNumber.trim().ifBlank { "DR-${dateKey.replace("/", "")}" },
        weather = weather.name,
        shift = shift.name,
        operationsSummary = opsSummary.trim(),
        issuesAndDowntime = issues.trim(),
        safetyStatus = safetyStatus.name,
        safetyNotes = safetyNotes.trim(),
        supervisorNotes = supervisorNotes.trim(),
        preparedBy = preparedBy.trim(),
        photoPaths = FileHelper.joinPaths(photoPaths),
        signaturePath = signaturePath,
        isApproved = approvedOverride
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "گزارش روزانه و خروجی رسمی",
                subtitle = state.activeMine?.name ?: "انتخاب معدن"
            )
        }
        item {
            JalaliDateBar(state.selectedDate, onPrevDay, onNextDay, onPickDate, p)
        }

        // === EXPORT ACTION CARD ===
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NavyPrimary
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تولید و ارسال گزارش پایان شیفت", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "خروجی واقعی PDF فارسی راست‌چین با فونت Vazirmatn، نمودار پیشرفت، عکس و امضا + فایل Excel ده‌شیتی (XLSX) با فرمول و فیلتر. نسخه فایل به‌صورت خودکار در پوشه Downloads/MadanYar ذخیره می‌شود.",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall
                    )

                    // Multi-day previous report inclusion selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "شامل کردن گزارش‌های روزهای قبل در PDF:",
                                color = Color.White.copy(alpha = 0.92f),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (selectedExtraDates.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = OrangeAccent.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        "${(selectedExtraDates.size + 1).let { if (p) it.toPersianDigits() else it.toString() }} روز",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        val modes = listOf(
                            0 to "فقط امروز",
                            1 to "۳ روز اخیر",
                            2 to "۷ روز اخیر",
                            3 to "انتخاب دستی"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            modes.forEach { (idx, label) ->
                                val selected = includePrevMode == idx
                                FilterChip(
                                    selected = selected,
                                    onClick = { includePrevMode = idx },
                                    label = {
                                        Text(
                                            label,
                                            color = if (selected) NavyPrimary else Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color.White,
                                        containerColor = Color.White.copy(alpha = 0.12f)
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = Color.White.copy(alpha = 0.35f),
                                        selectedBorderColor = Color.White
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("include_prev_mode_$idx")
                                )
                            }
                        }
                        if (includePrevMode == 3) {
                            if (availablePrevDates.isEmpty()) {
                                Text(
                                    "هیچ گزارش یا رکوردی از روزهای قبل ثبت نشده است.",
                                    color = Color.White.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    availablePrevDates.take(15).forEach { d ->
                                        val checked = d in manualSelectedDates
                                        FilterChip(
                                            selected = checked,
                                            onClick = {
                                                manualSelectedDates = if (checked) manualSelectedDates - d else manualSelectedDates + d
                                            },
                                            label = {
                                                Text(
                                                    if (p) d.toPersianDigits() else d,
                                                    color = if (checked) NavyPrimary else Color.White,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            leadingIcon = if (checked) {
                                                { Icon(Icons.Default.Check, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(16.dp)) }
                                            } else null,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = OrangeAccent.copy(alpha = 0.95f),
                                                containerColor = Color.White.copy(alpha = 0.1f)
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = checked,
                                                borderColor = Color.White.copy(alpha = 0.3f),
                                                selectedBorderColor = OrangeAccent
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = OrangeAccent)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onGeneratePdf(currentEntity(), selectedExtraDates) { file -> pendingDialogFile = file }
                            },
                            enabled = !state.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (selectedExtraDates.isEmpty()) "تولید PDF فارسی" else "تولید PDF تجمیعی")
                        }
                        Button(
                            onClick = {
                                onGenerateExcel(currentEntity()) { file -> pendingDialogFile = file }
                            },
                            enabled = !state.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_excel_button")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تولید Excel")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onGeneratePdf(currentEntity(), selectedExtraDates) { file -> PdfReportExporter.printPdfFile(context, file, "گزارش معدن $dateKey") }
                            },
                            enabled = !state.isBusy,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("print_pdf_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("چاپ PDF")
                        }
                        OutlinedButton(
                            onClick = onCopyYesterday,
                            enabled = !state.isBusy,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("کپی دیروز")
                        }
                    }
                }
            }
        }

        // === LAST GENERATED REPORT PERSISTENT CARD ===
        val lastReport = state.lastExportedReport
        if (lastReport != null && lastReport.file.exists()) {
            item {
                LastExportedReportCard(
                    report = lastReport,
                    persianDigits = p,
                    onShare = { shareReport(lastReport) },
                    onOpen = { FileHelper.openFile(context, lastReport.file, lastReport.mimeType) },
                    onSaveToFolder = { launchSaveToFolder(lastReport) },
                    onPrint = {
                        PdfReportExporter.printPdfFile(context, lastReport.file, "گزارش معدن $dateKey")
                    }
                )
            }
        }

        // === PREVIOUS SAVED REPORTS CARD ===
        if (previousSavedReports.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("previous_reports_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                                Text("گزارش‌های ثبت‌شده روزهای قبل", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${previousSavedReports.size.let { if (p) it.toPersianDigits() else it.toString() }} مورد",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        previousSavedReports.take(6).forEach { rep ->
                            val isIncluded = rep.dateJalali in selectedExtraDates
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                if (p) rep.dateJalali.toPersianDigits() else rep.dateJalali,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = (if (rep.isApproved) StatusGreen else StatusAmber).copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    if (rep.isApproved) "تأییدشده" else "پیش‌نویس",
                                                    color = if (rep.isApproved) StatusGreen else StatusAmber,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            rep.reportNumber,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FilterChip(
                                        selected = isIncluded,
                                        onClick = {
                                            val currentSet = if (includePrevMode == 3) manualSelectedDates else selectedExtraDates.toSet()
                                            manualSelectedDates = if (isIncluded) currentSet - rep.dateJalali else currentSet + rep.dateJalali
                                            includePrevMode = 3
                                        },
                                        label = {
                                            Text(
                                                if (isIncluded) "اضافه‌شده" else "افزودن",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                if (isIncluded) Icons.Default.Check else Icons.Default.Add,
                                                contentDescription = if (isIncluded) "حذف از گزارش" else "افزودن به گزارش",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                    IconButton(
                                        onClick = { PersianCalendar.parse(rep.dateJalali)?.let(onSelectDate) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "باز کردن گزارش روز ${rep.dateJalali}",
                                            tint = NavyPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Auto summary chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatPill("ساعت ماشین", TimeUtils.formatDurationHHMM(TimeUtils.sumHoursToMinutes(dayMachines) { it.workingHours }, p), NavyPrimary, Modifier.weight(1f))
                MiniStatPill("حفاری", "${formatDecimal(dayBoreholes.sumOf { it.dailyDrilledMeters }, 1, p)} متر", StatusBlue, Modifier.weight(1f))
                MiniStatPill("حجم عملیات", "${formatDecimal(dayMachines.sumOf { it.outputCubicMeters } + dayBlasting.sumOf { it.brokenVolumeM3 }, 0, p)} متر مکعب", OrangeAccent, Modifier.weight(1f))
                MiniStatPill("سوخت", "${formatDecimal(dayFuel.sumOf { it.consumedLiters }, 0, p)} لیتر", StatusAmber, Modifier.weight(1f))
            }
        }

        // Daily report supervisor form
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("فرم گزارش روزانه سرپرست معدن", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = reportNumber, onValueChange = { reportNumber = it }, label = { Text("شماره گزارش") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownStringField(
                            label = "وضعیت آب‌وهوا",
                            selected = weather.label,
                            options = WeatherType.entries.map { it.label },
                            onSelected = { lbl -> weather = WeatherType.entries.first { it.label == lbl } },
                            modifier = Modifier.weight(1f)
                        )
                        DropdownStringField(
                            label = "شیفت کاری",
                            selected = shift.label,
                            options = ShiftType.entries.map { it.label },
                            onSelected = { lbl -> shift = ShiftType.entries.first { it.label == lbl } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(value = opsSummary, onValueChange = { opsSummary = it }, label = { Text("خلاصه عملیات روز") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), minLines = 3)
                    OutlinedTextField(value = issues, onValueChange = { issues = it }, label = { Text("مشکلات و توقفات") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), minLines = 2)
                    DropdownStringField(
                        label = "وضعیت ایمنی",
                        selected = safetyStatus.label,
                        options = SafetyStatus.entries.map { it.label },
                        onSelected = { lbl -> safetyStatus = SafetyStatus.entries.first { it.label == lbl } }
                    )
                    OutlinedTextField(value = safetyNotes, onValueChange = { safetyNotes = it }, label = { Text("گزارش / یادداشت ایمنی") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = supervisorNotes, onValueChange = { supervisorNotes = it }, label = { Text("توضیحات سرپرست معدن") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), minLines = 2)
                    OutlinedTextField(value = preparedBy, onValueChange = { preparedBy = it }, label = { Text("نام تهیه‌کننده گزارش") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

                    PhotoPickerStrip(
                        title = "تصاویر روزانه عملیات",
                        photoPaths = photoPaths,
                        onAddPath = { photoPaths = photoPaths + it },
                        onRemovePath = { photoPaths = photoPaths - it }
                    )

                    // Digital Signature section
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("امضا و تأیید سرپرست", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                if (signaturePath.isNotBlank() && File(signaturePath).exists()) "امضای دیجیتال ثبت شده است" else "امضایی ثبت نشده است",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (signaturePath.isNotBlank()) StatusGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showSignaturePad = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (signaturePath.isNotBlank()) "تغییر امضا" else "رسم امضا")
                        }
                    }
                    if (signaturePath.isNotBlank() && File(signaturePath).exists()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().height(90.dp)
                        ) {
                            AsyncImage(
                                model = File(signaturePath),
                                contentDescription = "امضای سرپرست",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(8.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("وضعیت تأیید نهایی گزارش", style = MaterialTheme.typography.labelLarge)
                        Switch(checked = isApproved, onCheckedChange = { isApproved = it })
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onSaveReport(currentEntity(false)) },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("ذخیره پیش‌نویس") }
                        Button(
                            onClick = {
                                isApproved = true
                                onSaveReport(currentEntity(true))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تأیید و ثبت")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    readyReportDialog?.let { info ->
        ReportReadyDialog(
            report = info,
            persianDigits = p,
            onShare = { shareReport(info) },
            onOpen = { FileHelper.openFile(context, info.file, info.mimeType) },
            onSaveToFolder = { launchSaveToFolder(info) },
            onPrint = { PdfReportExporter.printPdfFile(context, info.file, "گزارش معدن $dateKey") },
            onDismiss = { readyReportDialog = null }
        )
    }

    if (showSignaturePad) {
        SignaturePadDialog(
            onSave = { bmp ->
                val saved = FileHelper.saveSignatureBitmap(context, bmp, dateKey)
                bmp.recycle()
                if (saved != null) signaturePath = saved
                showSignaturePad = false
            },
            onDismiss = { showSignaturePad = false }
        )
    }
}

@Composable
private fun LastExportedReportCard(
    report: ExportedReportInfo,
    persianDigits: Boolean,
    onShare: () -> Unit,
    onOpen: () -> Unit,
    onSaveToFolder: () -> Unit,
    onPrint: () -> Unit
) {
    val accent = if (report.isPdf) OrangeAccent else StatusGreen
    val typeLabel = if (report.isPdf) "PDF" else "Excel"
    val rawSize = FileHelper.formatFileSize(report.sizeBytes)
    val sizeText = if (persianDigits) rawSize.toPersianDigits() else rawSize

    Surface(
        modifier = Modifier.fillMaxWidth().testTag("last_exported_report_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = if (report.isPdf) Icons.Default.PictureAsPdf else Icons.Default.TableChart,
                        contentDescription = typeLabel,
                        tint = accent,
                        modifier = Modifier.padding(10.dp).size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "آخرین گزارش تولیدشده ($typeLabel)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        report.file.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        sizeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Folder,
                        contentDescription = null,
                        tint = NavyPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "محل ذخیره: ${report.savedLocation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Button(
                onClick = onShare,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("share_last_report_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("اشتراک‌گذاری گزارش", fontWeight = FontWeight.Bold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_last_report_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("باز کردن", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSaveToFolder,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_last_report_button")
                ) {
                    Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ذخیره در پوشه", maxLines = 1)
                }
            }

            if (report.isPdf) {
                OutlinedButton(
                    onClick = onPrint,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("print_last_report_button")
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("چاپ PDF")
                }
            }
        }
    }
}

@Composable
private fun ReportReadyDialog(
    report: ExportedReportInfo,
    persianDigits: Boolean,
    onShare: () -> Unit,
    onOpen: () -> Unit,
    onSaveToFolder: () -> Unit,
    onPrint: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = if (report.isPdf) OrangeAccent else StatusGreen
    val typeLabel = if (report.isPdf) "PDF فارسی" else "Excel (XLSX)"
    val rawSize = FileHelper.formatFileSize(report.sizeBytes)
    val sizeText = if (persianDigits) rawSize.toPersianDigits() else rawSize

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (report.isPdf) Icons.Default.PictureAsPdf else Icons.Default.TableChart,
                contentDescription = typeLabel,
                tint = accent,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                "گزارش $typeLabel آماده است",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "نام فایل: ${report.file.name}\nحجم فایل: $sizeText",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "محل ذخیره:\n${report.savedLocation}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Button(
                    onClick = onShare,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dialog_share_report_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("اشتراک‌گذاری گزارش", fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpen,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialog_open_report_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("باز کردن", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSaveToFolder,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialog_save_report_button")
                    ) {
                        Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ذخیره", maxLines = 1)
                    }
                }
                if (report.isPdf) {
                    OutlinedButton(
                        onClick = onPrint,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dialog_print_report_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("چاپ PDF")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("بستن")
            }
        }
    )
}
