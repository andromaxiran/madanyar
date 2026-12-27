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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.BoreholeEntity
import com.example.data.model.BoreholeStatus
import com.example.data.model.GeologyLogEntity
import com.example.ui.components.*
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.FileHelper
import com.example.util.formatDecimal
import com.example.util.parseLocalizedDouble
import com.example.util.parseLocalizedInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoreholesScreen(
    state: MadanUiState,
    onBack: () -> Unit,
    onSaveBorehole: (BoreholeEntity) -> Unit,
    onDeleteBorehole: (BoreholeEntity) -> Unit,
    onSaveGeoLog: (GeologyLogEntity) -> Unit,
    onDeleteGeoLog: (GeologyLogEntity) -> Unit
) {
    val context = LocalContext.current
    val p = state.preferences.persianDigits
    val activeMineId = state.activeMineId
    var search by remember { mutableStateOf("") }
    var editingBh by remember { mutableStateOf<BoreholeEntity?>(null) }
    var showBhEditor by remember { mutableStateOf(false) }
    var selectedBhForGeo by remember { mutableStateOf<BoreholeEntity?>(null) }
    var deleteBh by remember { mutableStateOf<BoreholeEntity?>(null) }

    val boreholes = remember(state.boreholes, activeMineId, search) {
        state.boreholes.filter { bh ->
            (activeMineId == 0L || bh.mineId == activeMineId) &&
                (search.isBlank() || bh.boreholeCode.contains(search, true) || bh.rockFormation.contains(search, true) || bh.contractorName.contains(search, true))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("حفاری، گمانه‌ها و لاگ زمین‌شناسی", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editingBh = null; showBhEditor = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("ثبت گمانه") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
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
                    placeholder = { Text("جستجو شماره گمانه، سازند یا پیمانکار...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatPill("تعداد گمانه", formatDecimal(boreholes.size.toDouble(), 0, p), NavyPrimary, Modifier.weight(1f))
                    MiniStatPill("متراژ روزانه", "${formatDecimal(boreholes.sumOf { it.dailyDrilledMeters }, 1, p)} م", StatusBlue, Modifier.weight(1f))
                    MiniStatPill("متراژ تجمعی", "${formatDecimal(boreholes.sumOf { it.cumulativeMeters }, 1, p)} م", OrangeAccent, Modifier.weight(1f))
                }
            }

            if (boreholes.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.Adjust,
                        title = "گمانه‌ای ثبت نشده است",
                        description = "گمانه‌ها را با مختصات UTM، عمق روزانه/تجمعی و بازه‌های چندگانه لاگ زمین‌شناسی (RQD و بازیابی مغزه) ثبت کنید.",
                        primaryButtonLabel = "ثبت اولین گمانه",
                        onPrimaryClick = { editingBh = null; showBhEditor = true }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(boreholes, key = { it.id }) { bh ->
                        val bhLogs = state.geologyLogs.filter { it.boreholeId == bh.id }
                        val status = BoreholeStatus.fromName(bh.status)
                        val (stColor, stBg) = when (status) {
                            BoreholeStatus.COMPLETED -> StatusGreen to StatusGreenSoft
                            BoreholeStatus.IN_PROGRESS -> StatusBlue to StatusBlueSoft
                            BoreholeStatus.PAUSED -> StatusRed to StatusRedSoft
                            BoreholeStatus.PLANNED -> StatusAmber to StatusAmberSoft
                        }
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
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusBadge(bh.boreholeCode, Color.White, NavyPrimary)
                                        StatusBadge(status.label, stColor, stBg)
                                    }
                                    Row {
                                        if (bh.latitude != 0.0 && bh.longitude != 0.0) {
                                            IconButton(onClick = { FileHelper.openInMaps(context, bh.latitude, bh.longitude, bh.boreholeCode) }) {
                                                Icon(Icons.Default.LocationOn, contentDescription = "نمایش در نقشه", tint = StatusGreen)
                                            }
                                        }
                                        IconButton(onClick = { editingBh = bh; showBhEditor = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = NavyPrimary)
                                        }
                                        IconButton(onClick = { deleteBh = bh }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = StatusRed)
                                        }
                                    }
                                }
                                Text("${bh.boreholeType} • ${bh.contractorName.ifBlank { "بدون پیمانکار" }} • دکل: ${bh.drillRig.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MetricMini("عمق هدف", "${formatDecimal(bh.finalDepth, 1, p)} م")
                                    MetricMini("روزانه", "${formatDecimal(bh.dailyDrilledMeters, 1, p)} م")
                                    MetricMini("تجمعی", "${formatDecimal(bh.cumulativeMeters, 1, p)} م")
                                    MetricMini("قطر", "${formatDecimal(bh.diameterMm, 1, p)} mm")
                                }
                                Text(
                                    "UTM (${bh.utmZone}N): E ${formatDecimal(bh.utmEasting, 0, p)}  |  N ${formatDecimal(bh.utmNorthing, 0, p)}  |  ارتفاع ${formatDecimal(bh.elevation, 0, p)}م",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                                if (bh.rockFormation.isNotBlank()) {
                                    Text("سازند: ${bh.rockFormation}", style = MaterialTheme.typography.bodySmall)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val avgRqd = if (bhLogs.isNotEmpty()) bhLogs.map { it.rqdPercent }.average() else 0.0
                                    Text(
                                        "بازه‌های لاگ: ${formatDecimal(bhLogs.size.toDouble(), 0, p)}  •  میانگین RQD: ${formatDecimal(avgRqd, 0, p)}٪",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FilledTonalButton(
                                        onClick = { selectedBhForGeo = bh },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("مدیریت لاگ")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBhEditor) {
        BoreholeEditorDialog(
            state = state,
            initial = editingBh,
            onSave = { onSaveBorehole(it); showBhEditor = false },
            onDismiss = { showBhEditor = false }
        )
    }

    selectedBhForGeo?.let { bh ->
        GeologyLogsDialog(
            borehole = bh,
            logs = state.geologyLogs.filter { it.boreholeId == bh.id },
            persianDigits = p,
            onSaveLog = onSaveGeoLog,
            onDeleteLog = onDeleteGeoLog,
            onDismiss = { selectedBhForGeo = null }
        )
    }

    deleteBh?.let { bh ->
        DeleteConfirmDialog(
            title = "حذف گمانه",
            message = "با حذف گمانه «${bh.boreholeCode}» تمام بازه‌های لاگ زمین‌شناسی مرتبط نیز حذف می‌شود. ادامه می‌دهید؟",
            onConfirm = { onDeleteBorehole(bh); deleteBh = null },
            onDismiss = { deleteBh = null }
        )
    }
}

@Composable
private fun BoreholeEditorDialog(
    state: MadanUiState,
    initial: BoreholeEntity?,
    onSave: (BoreholeEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf(initial?.boreholeCode ?: "") }
    var type by remember { mutableStateOf(initial?.boreholeType ?: "مغزه‌گیری (DD)") }
    var date by remember { mutableStateOf(initial?.dateJalali ?: state.dateKey) }
    var contractor by remember { mutableStateOf(initial?.contractorName ?: "") }
    var rig by remember { mutableStateOf(initial?.drillRig ?: "") }
    var operator by remember { mutableStateOf(initial?.operatorName ?: "") }
    var zone by remember { mutableStateOf((initial?.utmZone ?: state.activeMine?.defaultUtmZone ?: 40).toString()) }
    var easting by remember { mutableStateOf(initial?.utmEasting?.takeIf { it > 0 }?.toString() ?: "") }
    var northing by remember { mutableStateOf(initial?.utmNorthing?.takeIf { it > 0 }?.toString() ?: "") }
    var lat by remember { mutableStateOf(initial?.latitude?.takeIf { it != 0.0 }?.toString() ?: "") }
    var lng by remember { mutableStateOf(initial?.longitude?.takeIf { it != 0.0 }?.toString() ?: "") }
    var elevation by remember { mutableStateOf(initial?.elevation?.takeIf { it > 0 }?.toString() ?: "") }
    var finalDepth by remember { mutableStateOf(initial?.finalDepth?.takeIf { it > 0 }?.toString() ?: "") }
    var daily by remember { mutableStateOf(initial?.dailyDrilledMeters?.takeIf { it > 0 }?.toString() ?: "") }
    var cumulative by remember { mutableStateOf(initial?.cumulativeMeters?.takeIf { it > 0 }?.toString() ?: "") }
    var diameter by remember { mutableStateOf(initial?.diameterMm?.takeIf { it > 0 }?.toString() ?: "") }
    var formation by remember { mutableStateOf(initial?.rockFormation ?: "") }
    var status by remember { mutableStateOf(BoreholeStatus.fromName(initial?.status ?: BoreholeStatus.IN_PROGRESS.name)) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().heightIn(max = 700.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (initial == null) "ثبت گمانه جدید" else "ویرایش گمانه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("شماره گمانه *") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("تاریخ شمسی") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                DropdownStringField(
                    label = "نوع گمانه",
                    selected = type,
                    options = listOf("مغزه‌گیری (DD)", "پودری (RC)", "ژئوتکنیک", "پیزومتری / آب‌شناسی", "اکتشافی ترکیبی"),
                    onSelected = { type = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = contractor, onValueChange = { contractor = it }, label = { Text("شرکت پیمانکار") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = rig, onValueChange = { rig = it }, label = { Text("دستگاه حفاری") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                OutlinedTextField(value = operator, onValueChange = { operator = it }, label = { Text("اپراتور دستگاه") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

                Text("مختصات UTM (تبدیل خودکار به جغرافیایی)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = zone, onValueChange = { zone = it }, label = { Text("Zone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.7f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = easting, onValueChange = { easting = it }, label = { Text("Easting") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1.2f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = northing, onValueChange = { northing = it }, label = { Text("Northing") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1.3f), shape = RoundedCornerShape(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lat, onValueChange = { lat = it }, label = { Text("عرض (Lat)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = lng, onValueChange = { lng = it }, label = { Text("طول (Lng)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = elevation, onValueChange = { elevation = it }, label = { Text("ارتفاع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.9f), shape = RoundedCornerShape(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = finalDepth, onValueChange = { finalDepth = it }, label = { Text("عمق نهایی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = daily, onValueChange = { daily = it }, label = { Text("متراژ روزانه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = cumulative, onValueChange = { cumulative = it }, label = { Text("متراژ تجمعی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = diameter, onValueChange = { diameter = it }, label = { Text("قطر (mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.9f), shape = RoundedCornerShape(12.dp))
                    DropdownStringField(
                        label = "وضعیت",
                        selected = status.label,
                        options = BoreholeStatus.entries.map { it.label },
                        onSelected = { lbl -> status = BoreholeStatus.entries.first { it.label == lbl } },
                        modifier = Modifier.weight(1.3f)
                    )
                }
                OutlinedTextField(value = formation, onValueChange = { formation = it }, label = { Text("نوع سنگ و سازند") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), minLines = 2)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("انصراف") }
                    Button(
                        onClick = {
                            onSave(
                                BoreholeEntity(
                                    id = initial?.id ?: 0L,
                                    mineId = initial?.mineId ?: state.activeMineId,
                                    boreholeCode = code.trim(),
                                    boreholeType = type,
                                    dateJalali = date.trim().ifBlank { state.dateKey },
                                    contractorName = contractor.trim(),
                                    drillRig = rig.trim(),
                                    operatorName = operator.trim(),
                                    utmZone = zone.parseLocalizedInt().takeIf { it in 1..60 } ?: 40,
                                    utmEasting = easting.parseLocalizedDouble(),
                                    utmNorthing = northing.parseLocalizedDouble(),
                                    latitude = lat.parseLocalizedDouble(),
                                    longitude = lng.parseLocalizedDouble(),
                                    elevation = elevation.parseLocalizedDouble(),
                                    finalDepth = finalDepth.parseLocalizedDouble(),
                                    dailyDrilledMeters = daily.parseLocalizedDouble(),
                                    cumulativeMeters = cumulative.parseLocalizedDouble(),
                                    diameterMm = diameter.parseLocalizedDouble(),
                                    rockFormation = formation.trim(),
                                    status = status.name,
                                    notes = notes.trim()
                                )
                            )
                        },
                        enabled = code.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("ذخیره") }
                }
            }
        }
    }
}

@Composable
private fun GeologyLogsDialog(
    borehole: BoreholeEntity,
    logs: List<GeologyLogEntity>,
    persianDigits: Boolean,
    onSaveLog: (GeologyLogEntity) -> Unit,
    onDeleteLog: (GeologyLogEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var depthFrom by remember { mutableStateOf(logs.maxOfOrNull { it.depthTo }?.toString() ?: "0") }
    var depthTo by remember { mutableStateOf("") }
    var lithology by remember { mutableStateOf("") }
    var fracture by remember { mutableStateOf("متوسط") }
    var rqd by remember { mutableStateOf("") }
    var recovery by remember { mutableStateOf("") }
    var fileNote by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var corePhotos by remember { mutableStateOf<List<String>>(emptyList()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().heightIn(max = 720.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("لاگ زمین‌شناسی گمانه ${borehole.boreholeCode}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (logs.isEmpty()) {
                    Text("هنوز بازه‌ای برای این گمانه ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    logs.sortedBy { it.depthFrom }.forEach { g ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${formatDecimal(g.depthFrom, 1, persianDigits)} تا ${formatDecimal(g.depthTo, 1, persianDigits)} متر  •  ${g.lithology}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "شکستگی: ${g.fractureStatus} | RQD: ${formatDecimal(g.rqdPercent, 0, persianDigits)}٪ | بازیابی: ${formatDecimal(g.coreRecoveryPercent, 0, persianDigits)}٪",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (g.description.isNotBlank() || g.logFileNote.isNotBlank()) {
                                        Text("${g.logFileNote} ${g.description}".trim(), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                IconButton(onClick = { onDeleteLog(g) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف بازه", tint = StatusRed)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text("افزودن بازه عمقی جدید", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OrangeAccent)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = depthFrom, onValueChange = { depthFrom = it }, label = { Text("از عمق (م)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = depthTo, onValueChange = { depthTo = it }, label = { Text("تا عمق (م) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                OutlinedTextField(value = lithology, onValueChange = { lithology = it }, label = { Text("لیتولوژی *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                DropdownStringField(
                    label = "وضعیت شکستگی",
                    selected = fracture,
                    options = listOf("بسیار کم / سالم", "کم", "متوسط", "زیاد", "شدیداً خردشده / گسلی"),
                    onSelected = { fracture = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rqd, onValueChange = { rqd = it }, label = { Text("RQD (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = recovery, onValueChange = { recovery = it }, label = { Text("بازیابی مغزه (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                OutlinedTextField(value = fileNote, onValueChange = { fileNote = it }, label = { Text("نام/کد فایل لاگ (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات زمین‌شناسی") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), minLines = 2)
                PhotoPickerStrip(
                    title = "عکس مغزه",
                    photoPaths = corePhotos,
                    onAddPath = { corePhotos = corePhotos + it },
                    onRemovePath = { corePhotos = corePhotos - it }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("بستن") }
                    Button(
                        onClick = {
                            onSaveLog(
                                GeologyLogEntity(
                                    boreholeId = borehole.id,
                                    depthFrom = depthFrom.parseLocalizedDouble(),
                                    depthTo = depthTo.parseLocalizedDouble(),
                                    lithology = lithology.trim(),
                                    fractureStatus = fracture,
                                    rqdPercent = rqd.parseLocalizedDouble().coerceIn(0.0, 100.0),
                                    coreRecoveryPercent = recovery.parseLocalizedDouble().coerceIn(0.0, 100.0),
                                    description = description.trim(),
                                    corePhotoPaths = FileHelper.joinPaths(corePhotos),
                                    logFileNote = fileNote.trim()
                                )
                            )
                            depthFrom = depthTo
                            depthTo = ""
                            lithology = ""
                            rqd = ""
                            recovery = ""
                            fileNote = ""
                            description = ""
                            corePhotos = emptyList()
                        },
                        enabled = depthTo.isNotBlank() && lithology.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("افزودن بازه") }
                }
            }
        }
    }
}
