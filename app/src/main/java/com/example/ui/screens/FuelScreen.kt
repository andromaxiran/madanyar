package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.FuelLogEntity
import com.example.data.model.FuelType
import com.example.ui.components.*
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.TimeUtils
import com.example.util.formatDecimal
import com.example.util.parseLocalizedDouble
import com.example.util.toEnglishDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelScreen(
    state: MadanUiState,
    onBack: () -> Unit,
    onSave: (FuelLogEntity) -> Unit,
    onDelete: (FuelLogEntity) -> Unit
) {
    val activeMineId = state.activeMineId
    val p = state.preferences.persianDigits
    val monthPrefix = state.selectedDate.toYearMonthKey()
    var editing by remember { mutableStateOf<FuelLogEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<FuelLogEntity?>(null) }

    val logs = remember(state.fuelLogs, activeMineId) {
        state.fuelLogs.filter { activeMineId == 0L || it.mineId == activeMineId }
    }
    val dayLogs = logs.filter { it.dateJalali == state.dateKey }
    val monthLogs = logs.filter { it.dateJalali.startsWith(monthPrefix) }
    val dayConsumed = dayLogs.sumOf { it.consumedLiters }
    val monthConsumed = monthLogs.sumOf { it.consumedLiters }
    val totalWorkMin = TimeUtils.sumHoursToMinutes(logs) { it.workingHours }
    val totalHours = TimeUtils.minutesToHours(totalWorkMin)
    val totalVol = logs.sumOf { it.operationVolumeM3 }
    val avgLPerHr = if (totalHours > 0) logs.sumOf { it.consumedLiters } / totalHours else 0.0
    val avgLPerM3 = if (totalVol > 0) logs.sumOf { it.consumedLiters } / totalVol else 0.0
    val contractorTotals = remember(monthLogs) {
        monthLogs.groupBy { it.contractorName.ifBlank { "سایر" } }
            .mapValues { (_, list) -> list.sumOf { it.consumedLiters } }
            .entries.sortedByDescending { it.value }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مدیریت سوخت و مخزن", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("ثبت سوخت") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatPill("مصرف روز", "${formatDecimal(dayConsumed, 0, p)} ل", OrangeAccent, Modifier.weight(1f))
                    MiniStatPill("مصرف ماه", "${formatDecimal(monthConsumed, 0, p)} ل", NavyPrimary, Modifier.weight(1f))
                    MiniStatPill("لیتر/ساعت", formatDecimal(avgLPerHr, 1, p), StatusAmber, Modifier.weight(1f))
                    MiniStatPill("لیتر/m³", formatDecimal(avgLPerM3, 2, p), StatusBlue, Modifier.weight(1f))
                }
            }

            if (contractorTotals.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("مصرف ماهانه سوخت به تفکیک پیمانکار ($monthPrefix)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            contractorTotals.forEach { (name, liters) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name, style = MaterialTheme.typography.bodySmall)
                                    Text("${formatDecimal(liters, 0, p)} لیتر", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = StatusAmber)
                                }
                            }
                        }
                    }
                }
            }

            if (logs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.LocalGasStation,
                        title = "رکورد سوختی ثبت نشده است",
                        description = "تحویل و مصرف سوخت ماشین‌آلات، موجودی مخزن و محاسبات خودکار لیتر بر ساعت و مترمکعب را ثبت کنید.",
                        primaryButtonLabel = "ثبت اولین سوخت‌گیری",
                        onPrimaryClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(logs, key = { it.id }) { f ->
                    val lPerHr = if (f.workingHours > 0) f.consumedLiters / f.workingHours else 0.0
                    val lPerM3 = if (f.operationVolumeM3 > 0) f.consumedLiters / f.operationVolumeM3 else 0.0
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusBadge(f.machineCode.ifBlank { "سوخت" }, OnOrangeSoft, StatusAmberSoft)
                                        Text(f.equipmentName.ifBlank { FuelType.fromName(f.fuelType).label }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text("${f.contractorName.ifBlank { "-" }} • ${f.dateJalali} • ${FuelType.fromName(f.fuelType).label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    IconButton(onClick = { editing = f; showEditor = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = NavyPrimary)
                                    }
                                    IconButton(onClick = { deleteTarget = f }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = StatusRed)
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MetricMini("تحویلی", "${formatDecimal(f.deliveredLiters, 0, p)} ل")
                                MetricMini("مصرفی", "${formatDecimal(f.consumedLiters, 0, p)} ل")
                                MetricMini("ل/ساعت", formatDecimal(lPerHr, 1, p))
                                MetricMini("ل/m³", formatDecimal(lPerM3, 2, p))
                                MetricMini("مخزن", "${formatDecimal(f.tankBalanceLiters, 0, p)} ل")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        FuelEditorDialog(
            state = state,
            initial = editing,
            onSave = { onSave(it); showEditor = false },
            onDismiss = { showEditor = false }
        )
    }

    deleteTarget?.let { t ->
        DeleteConfirmDialog(
            title = "حذف رکورد سوخت",
            message = "آیا از حذف سوخت‌گیری دستگاه «${t.machineCode}» مطمئن هستید؟",
            onConfirm = { onDelete(t); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun FuelEditorDialog(
    state: MadanUiState,
    initial: FuelLogEntity?,
    onSave: (FuelLogEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var date by remember { mutableStateOf(initial?.dateJalali ?: state.dateKey) }
    var machineCode by remember { mutableStateOf(initial?.machineCode ?: "") }
    var eqName by remember { mutableStateOf(initial?.equipmentName ?: "") }
    var contractor by remember { mutableStateOf(initial?.contractorName ?: "") }
    var operator by remember { mutableStateOf(initial?.operatorName ?: "") }
    var fuelType by remember { mutableStateOf(FuelType.fromName(initial?.fuelType ?: FuelType.DIESEL.name)) }
    var delivered by remember { mutableStateOf(initial?.deliveredLiters?.takeIf { it > 0 }?.toString() ?: "") }
    var consumed by remember { mutableStateOf(initial?.consumedLiters?.takeIf { it > 0 }?.toString() ?: "") }
    val initSplit = remember(initial) { TimeUtils.splitMinutes(TimeUtils.hoursToMinutes(initial?.workingHours ?: 0.0)) }
    var workHoursText by remember { mutableStateOf(if (initSplit.first > 0 || initSplit.second > 0) initSplit.first.toString() else "") }
    var workMinutesText by remember { mutableStateOf(if (initSplit.second > 0) initSplit.second.toString() else "") }
    var km by remember { mutableStateOf(initial?.odometerKm?.takeIf { it > 0 }?.toString() ?: "") }
    var volume by remember { mutableStateOf(initial?.operationVolumeM3?.takeIf { it > 0 }?.toString() ?: "") }
    var balance by remember { mutableStateOf(initial?.tankBalanceLiters?.takeIf { it > 0 }?.toString() ?: "") }
    var deliveredBy by remember { mutableStateOf(initial?.deliveredBy ?: "") }
    var receivedBy by remember { mutableStateOf(initial?.receivedBy ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().heightIn(max = 690.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (initial == null) "ثبت سوخت‌گیری / مصرف" else "ویرایش رکورد سوخت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = machineCode, onValueChange = { machineCode = it }, label = { Text("کد دستگاه *") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("تاریخ شمسی") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                OutlinedTextField(value = eqName, onValueChange = { eqName = it }, label = { Text("نام دستگاه") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = contractor, onValueChange = { contractor = it }, label = { Text("پیمانکار") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = operator, onValueChange = { operator = it }, label = { Text("اپراتور") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                DropdownStringField(
                    label = "نوع سوخت",
                    selected = fuelType.label,
                    options = FuelType.entries.map { it.label },
                    onSelected = { lbl -> fuelType = FuelType.entries.first { it.label == lbl } }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = delivered, onValueChange = { delivered = it }, label = { Text("تحویلی (لیتر)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = consumed, onValueChange = { consumed = it }, label = { Text("مصرف‌شده (لیتر)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                DurationInputRow(
                    label = "ساعت کارکرد (ساعت و دقیقه)",
                    hoursText = workHoursText,
                    minutesText = workMinutesText,
                    onHoursChange = { workHoursText = it },
                    onMinutesChange = { workMinutesText = it },
                    persianDigits = state.preferences.persianDigits
                )
                OutlinedTextField(value = volume, onValueChange = { volume = it }, label = { Text("حجم عملیات m³") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = km, onValueChange = { km = it }, label = { Text("کیلومتر") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = balance, onValueChange = { balance = it }, label = { Text("موجودی مخزن (ل)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = deliveredBy, onValueChange = { deliveredBy = it }, label = { Text("تحویل‌دهنده") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = receivedBy, onValueChange = { receivedBy = it }, label = { Text("تحویل‌گیرنده") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("انصراف") }
                    Button(
                        onClick = {
                            onSave(
                                FuelLogEntity(
                                    id = initial?.id ?: 0L,
                                    mineId = initial?.mineId ?: state.activeMineId,
                                    dateJalali = date.trim().ifBlank { state.dateKey },
                                    machineCode = machineCode.trim(),
                                    equipmentName = eqName.trim(),
                                    contractorName = contractor.trim(),
                                    operatorName = operator.trim(),
                                    fuelType = fuelType.name,
                                    deliveredLiters = delivered.parseLocalizedDouble(),
                                    consumedLiters = consumed.parseLocalizedDouble(),
                                    workingHours = TimeUtils.minutesToHours(
                                        TimeUtils.toTotalMinutes(
                                            workHoursText.toEnglishDigits().toIntOrNull() ?: 0,
                                            (workMinutesText.toEnglishDigits().toIntOrNull() ?: 0).coerceIn(0, 59)
                                        )
                                    ),
                                    odometerKm = km.parseLocalizedDouble(),
                                    operationVolumeM3 = volume.parseLocalizedDouble(),
                                    tankBalanceLiters = balance.parseLocalizedDouble(),
                                    deliveredBy = deliveredBy.trim(),
                                    receivedBy = receivedBy.trim(),
                                    notes = notes.trim()
                                )
                            )
                        },
                        enabled = machineCode.isNotBlank() || delivered.isNotBlank() || consumed.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("ذخیره") }
                }
            }
        }
    }
}
