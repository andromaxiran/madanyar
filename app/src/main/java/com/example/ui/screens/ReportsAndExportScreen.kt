package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.DailyReportEntity
import com.example.data.model.SafetyStatus
import com.example.data.model.ShiftType
import com.example.data.model.WeatherType
import com.example.export.PdfReportExporter
import com.example.ui.components.*
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.FileHelper
import com.example.util.formatDecimal
import java.io.File

@Composable
fun ReportsAndExportScreen(
    state: MadanUiState,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDate: () -> Unit,
    onSaveReport: (DailyReportEntity) -> Unit,
    onCopyYesterday: () -> Unit,
    onGeneratePdf: (onReady: (File) -> Unit) -> Unit,
    onGenerateExcel: (onReady: (File) -> Unit) -> Unit,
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
                        "خروجی واقعی PDF فارسی راست‌چین با فونت Vazirmatn، نمودار، عکس و امضا + فایل Excel ده‌شیتی (XLSX) با فرمول و فیلتر.",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (state.isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = OrangeAccent)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onSaveReport(currentEntity())
                                onGeneratePdf { file -> onShareFile(file, "application/pdf", "اشتراک‌گذاری گزارش PDF معدن") }
                            },
                            enabled = !state.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF و اشتراک")
                        }
                        Button(
                            onClick = {
                                onSaveReport(currentEntity())
                                onGenerateExcel { file ->
                                    onShareFile(
                                        file,
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "اشتراک‌گذاری فایل Excel معدن"
                                    )
                                }
                            },
                            enabled = !state.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_excel_button")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Excel (۱۰ شیت)")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onSaveReport(currentEntity())
                                onGeneratePdf { file -> PdfReportExporter.printPdfFile(context, file, "گزارش معدن $dateKey") }
                            },
                            enabled = !state.isBusy,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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

        // Auto summary chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatPill("ساعت ماشین", formatDecimal(dayMachines.sumOf { it.workingHours }, 1, p), NavyPrimary, Modifier.weight(1f))
                MiniStatPill("حفاری", "${formatDecimal(dayBoreholes.sumOf { it.dailyDrilledMeters }, 1, p)}م", StatusBlue, Modifier.weight(1f))
                MiniStatPill("حجم سنگ/خاک", formatDecimal(dayMachines.sumOf { it.outputCubicMeters } + dayBlasting.sumOf { it.brokenVolumeM3 }, 0, p), OrangeAccent, Modifier.weight(1f))
                MiniStatPill("سوخت", "${formatDecimal(dayFuel.sumOf { it.consumedLiters }, 0, p)}ل", StatusAmber, Modifier.weight(1f))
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
