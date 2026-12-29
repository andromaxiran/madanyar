package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.EquipmentType
import com.example.data.model.MachineLogEntity
import com.example.data.model.ShiftType
import com.example.ui.components.*
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.FileHelper
import com.example.util.TimeUtils
import com.example.util.formatDecimal
import com.example.util.parseLocalizedDouble
import com.example.util.toEnglishDigits
import com.example.util.toPersianDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MachinesScreen(
    state: MadanUiState,
    onBack: () -> Unit,
    onSave: (MachineLogEntity) -> Unit,
    onDelete: (MachineLogEntity) -> Unit
) {
    val activeMineId = state.activeMineId
    val p = state.preferences.persianDigits
    var showOnlySelectedDate by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<EquipmentType?>(null) }
    var editingLog by remember { mutableStateOf<MachineLogEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MachineLogEntity?>(null) }

    val filtered = remember(state.machineLogs, activeMineId, state.dateKey, showOnlySelectedDate, search, selectedTypeFilter) {
        state.machineLogs.filter { log ->
            (activeMineId == 0L || log.mineId == activeMineId) &&
                (!showOnlySelectedDate || log.dateJalali == state.dateKey) &&
                (selectedTypeFilter == null || log.equipmentType == selectedTypeFilter!!.name) &&
                (search.isBlank() ||
                    log.equipmentName.contains(search, true) ||
                    log.machineCode.contains(search, true) ||
                    log.contractorName.contains(search, true) ||
                    log.operatorName.contains(search, true))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("کارکرد ماشین‌آلات و ترانشه", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingLog = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = androidx.compose.ui.graphics.Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("ثبت کارکرد جدید") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Search & filters
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("جستجو کد، نام دستگاه، پیمانکار یا اپراتور...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = showOnlySelectedDate,
                        onClick = { showOnlySelectedDate = !showOnlySelectedDate },
                        label = { Text("فقط ${state.dateKey.let { if (p) it.toPersianDigits() else it }}") }
                    )
                    FilterChip(
                        selected = selectedTypeFilter == null,
                        onClick = { selectedTypeFilter = null },
                        label = { Text("همه (${filtered.size.let { if (p) it.toPersianDigits() else it }})") }
                    )
                    EquipmentType.entries.forEach { eqType ->
                        FilterChip(
                            selected = selectedTypeFilter == eqType,
                            onClick = { selectedTypeFilter = if (selectedTypeFilter == eqType) null else eqType },
                            label = { Text(eqType.label) }
                        )
                    }
                }
            }

            // Summary strip
            val totalWorkMin = TimeUtils.sumHoursToMinutes(filtered) { it.workingHours }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatPill("کارکرد", TimeUtils.formatDurationHHMM(totalWorkMin, p), NavyPrimary, Modifier.weight(1f))
                MiniStatPill("متراژ", "${formatDecimal(filtered.sumOf { it.outputMeters }, 0, p)} م", StatusBlue, Modifier.weight(1f))
                MiniStatPill("حجم", "${formatDecimal(filtered.sumOf { it.outputCubicMeters }, 0, p)} m³", OrangeAccent, Modifier.weight(1f))
                MiniStatPill("سوخت", "${formatDecimal(filtered.sumOf { it.fuelConsumedLiters }, 0, p)} ل", StatusAmber, Modifier.weight(1f))
            }
            val monthWorkMin = TimeUtils.sumHoursToMinutes(
                state.machineLogs.filter {
                    (activeMineId == 0L || it.mineId == activeMineId) &&
                        it.dateJalali.startsWith(state.selectedDate.toYearMonthKey())
                }
            ) { it.workingHours }
            val monthLabel = state.selectedDate.toYearMonthKey().let { if (p) it.toPersianDigits() else it }
            Text(
                text = "جمع کارکرد فیلترشده: ${TimeUtils.formatDurationVerbose(totalWorkMin, p)}  •  مجموع ماه ($monthLabel): ${TimeUtils.formatDurationHHMM(monthWorkMin, p)} (${TimeUtils.formatDurationVerbose(monthWorkMin, p)})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 4.dp)
            )

            if (filtered.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.Construction,
                        title = "رکورد کارکردی یافت نشد",
                        description = "برای ثبت کارکرد بیل مکانیکی، بیل ترانشه، لودر، بلدوزر، گریدر، دامپتراک، حفاری یا کمپرسور دکمه زیر را لمس کنید.",
                        primaryButtonLabel = "ثبت کارکرد جدید",
                        onPrimaryClick = { editingLog = null; showEditor = true }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { log ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StatusBadge(log.machineCode, NavyPrimary, NavyContainer)
                                            Text(log.equipmentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            "${EquipmentType.fromName(log.equipmentType).label} • ${log.contractorName.ifBlank { "بدون پیمانکار" }} • ${log.dateJalali.let { if (p) it.toPersianDigits() else it }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingLog = log; showEditor = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = NavyPrimary)
                                        }
                                        IconButton(onClick = { deleteTarget = log }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = StatusRed)
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MetricMini("کارکرد", TimeUtils.formatHoursAsDuration(log.workingHours, p))
                                    MetricMini("توقف", TimeUtils.formatHoursAsDuration(log.downtimeHours, p))
                                    MetricMini("متراژ", "${formatDecimal(log.outputMeters, 1, p)} م")
                                    MetricMini("حجم", "${formatDecimal(log.outputCubicMeters, 0, p)} m³")
                                    MetricMini("سوخت", "${formatDecimal(log.fuelConsumedLiters, 0, p)} ل")
                                }
                                if (log.downtimeReason.isNotBlank() || log.notes.isNotBlank()) {
                                    Text(
                                        text = buildString {
                                            if (log.downtimeReason.isNotBlank()) append("علت توقف: ${log.downtimeReason}  ")
                                            if (log.notes.isNotBlank()) append("توضیح: ${log.notes}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        MachineLogEditorDialog(
            state = state,
            initial = editingLog,
            onSave = {
                onSave(it)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }

    deleteTarget?.let { target ->
        DeleteConfirmDialog(
            title = "حذف رکورد کارکرد",
            message = "آیا از حذف کارکرد دستگاه «${target.machineCode} - ${target.equipmentName}» مطمئن هستید؟",
            onConfirm = { onDelete(target); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun MachineLogEditorDialog(
    state: MadanUiState,
    initial: MachineLogEntity?,
    onSave: (MachineLogEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val eqOptions = state.equipment
    var eqName by remember { mutableStateOf(initial?.equipmentName ?: "") }
    var machineCode by remember { mutableStateOf(initial?.machineCode ?: "") }
    var eqType by remember { mutableStateOf(EquipmentType.fromName(initial?.equipmentType ?: EquipmentType.EXCAVATOR.name)) }
    var contractorName by remember { mutableStateOf(initial?.contractorName ?: "") }
    var operatorName by remember { mutableStateOf(initial?.operatorName ?: "") }
    var dateJalali by remember { mutableStateOf(initial?.dateJalali ?: state.dateKey) }
    var shift by remember { mutableStateOf(ShiftType.fromName(initial?.shift ?: ShiftType.MORNING.name)) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "07:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "16:00") }
    val initWorkSplit = remember(initial) { TimeUtils.splitMinutes(TimeUtils.hoursToMinutes(initial?.workingHours ?: 0.0)) }
    val initDownSplit = remember(initial) { TimeUtils.splitMinutes(TimeUtils.hoursToMinutes(initial?.downtimeHours ?: 0.0)) }
    var workHoursText by remember { mutableStateOf(if (initWorkSplit.first > 0 || initWorkSplit.second > 0) initWorkSplit.first.toString() else "") }
    var workMinutesText by remember { mutableStateOf(if (initWorkSplit.second > 0) initWorkSplit.second.toString() else "") }
    var downHoursText by remember { mutableStateOf(if (initDownSplit.first > 0 || initDownSplit.second > 0) initDownSplit.first.toString() else "") }
    var downMinutesText by remember { mutableStateOf(if (initDownSplit.second > 0) initDownSplit.second.toString() else "") }
    var downtimeReason by remember { mutableStateOf(initial?.downtimeReason ?: "") }
    var outputMeters by remember { mutableStateOf(initial?.outputMeters?.takeIf { it > 0 }?.toString() ?: "") }
    var outputCubicMeters by remember { mutableStateOf(initial?.outputCubicMeters?.takeIf { it > 0 }?.toString() ?: "") }
    var fuel by remember { mutableStateOf(initial?.fuelConsumedLiters?.takeIf { it > 0 }?.toString() ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var photoPaths by remember { mutableStateOf(FileHelper.splitPaths(initial?.photoPaths ?: "")) }

    val contractorNames = state.contractors.map { it.companyName }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) "ثبت کارکرد ماشین‌آلات" else "ویرایش کارکرد ماشین‌آلات",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (eqOptions.isNotEmpty() && initial == null) {
                    DropdownStringField(
                        label = "انتخاب سریع از لیست ماشین‌آلات",
                        selected = eqOptions.firstOrNull { it.machineCode == machineCode }?.let { "${it.machineCode} - ${it.name}" } ?: "انتخاب کنید...",
                        options = eqOptions.map { "${it.machineCode} - ${it.name}" },
                        onSelected = { label ->
                            val picked = eqOptions.firstOrNull { "${it.machineCode} - ${it.name}" == label }
                            if (picked != null) {
                                eqName = picked.name
                                machineCode = picked.machineCode
                                eqType = EquipmentType.fromName(picked.type)
                                contractorName = picked.contractorName
                                operatorName = picked.defaultOperator
                            }
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = machineCode, onValueChange = { machineCode = it },
                        label = { Text("شماره/کد دستگاه *") }, singleLine = true,
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = eqName, onValueChange = { eqName = it },
                        label = { Text("نام دستگاه *") }, singleLine = true,
                        modifier = Modifier.weight(1.4f), shape = RoundedCornerShape(12.dp)
                    )
                }
                DropdownStringField(
                    label = "نوع ماشین",
                    selected = eqType.label,
                    options = EquipmentType.entries.map { it.label },
                    onSelected = { lbl -> eqType = EquipmentType.entries.first { it.label == lbl } }
                )
                if (contractorNames.isNotEmpty()) {
                    DropdownStringField(
                        label = "شرکت مالک / پیمانکار",
                        selected = contractorName.ifBlank { "انتخاب پیمانکار" },
                        options = contractorNames + "کارفرما",
                        onSelected = { contractorName = it }
                    )
                } else {
                    OutlinedTextField(
                        value = contractorName, onValueChange = { contractorName = it },
                        label = { Text("شرکت مالک / پیمانکار") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = operatorName, onValueChange = { operatorName = it },
                        label = { Text("نام اپراتور") }, singleLine = true,
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = dateJalali, onValueChange = { dateJalali = it },
                        label = { Text("تاریخ شمسی") }, singleLine = true,
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)
                    )
                }
                DropdownStringField(
                    label = "شیفت کاری",
                    selected = shift.label,
                    options = ShiftType.entries.map { it.label },
                    onSelected = { lbl -> shift = ShiftType.entries.first { it.label == lbl } }
                )
                val p = state.preferences.persianDigits
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("شروع (ساعت:دقیقه)") }, placeholder = { Text("07:00") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("پایان (ساعت:دقیقه)") }, placeholder = { Text("16:30") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                DurationInputRow(
                    label = "کارکرد مفید (هر ساعت = ۶۰ دقیقه)",
                    hoursText = workHoursText,
                    minutesText = workMinutesText,
                    onHoursChange = { workHoursText = it },
                    onMinutesChange = { workMinutesText = it },
                    persianDigits = p,
                    trailingAction = {
                        TextButton(
                            onClick = {
                                val span = TimeUtils.diffStartEndMinutes(startTime, endTime)
                                if (span != null) {
                                    val downM = TimeUtils.toTotalMinutes(
                                        downHoursText.toEnglishDigits().toIntOrNull() ?: 0,
                                        (downMinutesText.toEnglishDigits().toIntOrNull() ?: 0).coerceIn(0, 59)
                                    )
                                    val net = (span - downM).coerceAtLeast(0)
                                    val (nh, nm) = TimeUtils.splitMinutes(net)
                                    workHoursText = nh.toString()
                                    workMinutesText = nm.toString().padStart(2, '0')
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("محاسبه از شروع/پایان", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                )
                DurationInputRow(
                    label = "مدت توقف",
                    hoursText = downHoursText,
                    minutesText = downMinutesText,
                    onHoursChange = { downHoursText = it },
                    onMinutesChange = { downMinutesText = it },
                    persianDigits = p
                )
                OutlinedTextField(value = downtimeReason, onValueChange = { downtimeReason = it }, label = { Text("علت توقف") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = outputMeters, onValueChange = { outputMeters = it }, label = { Text("متر طول / حفاری") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = outputCubicMeters, onValueChange = { outputCubicMeters = it }, label = { Text("حجم (مترمکعب)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                OutlinedTextField(value = fuel, onValueChange = { fuel = it }, label = { Text("سوخت مصرفی (لیتر)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), minLines = 2)

                PhotoPickerStrip(
                    photoPaths = photoPaths,
                    onAddPath = { photoPaths = photoPaths + it },
                    onRemovePath = { photoPaths = photoPaths - it }
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("انصراف") }
                    Button(
                        onClick = {
                            onSave(
                                MachineLogEntity(
                                    id = initial?.id ?: 0L,
                                    mineId = initial?.mineId ?: state.activeMineId,
                                    equipmentName = eqName.trim().ifBlank { eqType.label },
                                    equipmentType = eqType.name,
                                    machineCode = machineCode.trim().ifBlank { "EQ-00" },
                                    contractorName = contractorName.trim(),
                                    operatorName = operatorName.trim(),
                                    dateJalali = dateJalali.trim().ifBlank { state.dateKey },
                                    shift = shift.name,
                                    startTime = startTime.trim(),
                                    endTime = endTime.trim(),
                                    workingHours = TimeUtils.minutesToHours(
                                        TimeUtils.toTotalMinutes(
                                            workHoursText.toEnglishDigits().toIntOrNull() ?: 0,
                                            (workMinutesText.toEnglishDigits().toIntOrNull() ?: 0).coerceIn(0, 59)
                                        )
                                    ),
                                    downtimeHours = TimeUtils.minutesToHours(
                                        TimeUtils.toTotalMinutes(
                                            downHoursText.toEnglishDigits().toIntOrNull() ?: 0,
                                            (downMinutesText.toEnglishDigits().toIntOrNull() ?: 0).coerceIn(0, 59)
                                        )
                                    ),
                                    downtimeReason = downtimeReason.trim(),
                                    outputMeters = outputMeters.parseLocalizedDouble(),
                                    outputCubicMeters = outputCubicMeters.parseLocalizedDouble(),
                                    fuelConsumedLiters = fuel.parseLocalizedDouble(),
                                    notes = notes.trim(),
                                    photoPaths = FileHelper.joinPaths(photoPaths)
                                )
                            )
                        },
                        enabled = machineCode.isNotBlank() || eqName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("ذخیره") }
                }
            }
        }
    }
}

@Composable
internal fun MiniStatPill(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
internal fun MetricMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
