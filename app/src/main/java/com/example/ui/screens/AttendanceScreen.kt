package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AttendanceLogEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.PersonnelEntity
import com.example.data.model.ShiftType
import com.example.ui.components.*
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.formatDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    state: MadanUiState,
    onBack: () -> Unit,
    onSaveAttendance: (AttendanceLogEntity) -> Unit,
    onQuickBulkAttendance: (AttendanceStatus, ShiftType, String, String) -> Unit,
    onSavePersonnel: (PersonnelEntity) -> Unit,
    onDeleteAttendance: (AttendanceLogEntity) -> Unit
) {
    val activeMineId = state.activeMineId
    val p = state.preferences.persianDigits
    val dateKey = state.dateKey
    var showAddPerson by remember { mutableStateOf(false) }
    var selectedShift by remember { mutableStateOf(ShiftType.MORNING) }

    val dayRecords = remember(state.attendanceLogs, activeMineId, dateKey) {
        state.attendanceLogs.filter { (activeMineId == 0L || it.mineId == activeMineId) && it.dateJalali == dateKey }
    }
    val allPersonnel = remember(state.personnel, activeMineId) {
        state.personnel.filter { activeMineId == 0L || it.mineId == activeMineId || it.mineId == 0L }
    }

    val groupedPersonnel = remember(allPersonnel) {
        allPersonnel
            .groupBy { it.contractorName.ifBlank { "کارفرما" } }
            .entries
            .sortedWith(compareBy { if (it.key == "کارفرما") "zzzz" else it.key })
            .map { (company, people) -> company to people.sortedBy { it.fullName } }
    }

    val contractorCounts = remember(dayRecords) {
        dayRecords.groupBy { it.contractorName.ifBlank { "کارفرما" } }
            .mapValues { (_, list) ->
                val pres = list.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
                pres to list.size
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("حضور و غیاب پرسنل", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddPerson = true }) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "افزودن پرسنل")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatPill("حاضر", formatDecimal(dayRecords.count { it.status == AttendanceStatus.PRESENT.name }.toDouble(), 0, p), StatusGreen, Modifier.weight(1f))
                    MiniStatPill("غایب", formatDecimal(dayRecords.count { it.status == AttendanceStatus.ABSENT.name }.toDouble(), 0, p), StatusRed, Modifier.weight(1f))
                    MiniStatPill("تأخیر", formatDecimal(dayRecords.count { it.status == AttendanceStatus.LATE.name }.toDouble(), 0, p), StatusAmber, Modifier.weight(1f))
                    MiniStatPill("سایر", formatDecimal(dayRecords.count { it.status in listOf(AttendanceStatus.LEAVE.name, AttendanceStatus.MISSION.name, AttendanceStatus.HALF_DAY.name) }.toDouble(), 0, p), StatusBlue, Modifier.weight(1f))
                }
            }

            // Quick bulk attendance actions
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ثبت سریع گروهی برای تاریخ $dateKey", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShiftType.entries.forEach { sh ->
                                FilterChip(
                                    selected = selectedShift == sh,
                                    onClick = { selectedShift = sh },
                                    label = { Text(sh.label) }
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onQuickBulkAttendance(AttendanceStatus.PRESENT, selectedShift, "07:00", "16:00") },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("همه حاضر")
                            }
                            OutlinedButton(
                                onClick = { showAddPerson = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("پرسنل جدید")
                            }
                        }
                    }
                }
            }

            if (contractorCounts.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("تعداد نفرات حاضر به تفکیک پیمانکار", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            contractorCounts.forEach { (name, pair) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${formatDecimal(pair.first.toDouble(), 0, p)} از ${formatDecimal(pair.second.toDouble(), 0, p)} نفر",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = StatusGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (allPersonnel.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Groups,
                        title = "لیست پرسنل خالی است",
                        description = "ابتدا نفرات معدن و پیمانکاران را تعریف کنید تا ثبت سریع حضور و غیاب گروهی فعال شود.",
                        primaryButtonLabel = "افزودن اولین پرسنل",
                        onPrimaryClick = { showAddPerson = true }
                    )
                }
            } else {
                groupedPersonnel.forEach { (company, people) ->
                    val companyPresent = people.count { person ->
                        val st = dayRecords.firstOrNull { it.personnelId == person.id }?.status
                        st == AttendanceStatus.PRESENT.name || st == AttendanceStatus.LATE.name
                    }
                    item(key = "company_header_$company") {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = NavyContainer,
                            border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Business, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text(
                                            company,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyPrimary
                                        )
                                        Text(
                                            "حاضر: ${formatDecimal(companyPresent.toDouble(), 0, p)} از ${formatDecimal(people.size.toDouble(), 0, p)} نفر",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusGreen
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        people.forEach { person ->
                                            val existing = dayRecords.firstOrNull { it.personnelId == person.id }
                                            onSaveAttendance(
                                                AttendanceLogEntity(
                                                    id = existing?.id ?: 0L,
                                                    mineId = activeMineId,
                                                    personnelId = person.id,
                                                    fullName = person.fullName,
                                                    personnelCode = person.personnelCode,
                                                    position = person.position,
                                                    contractorName = person.contractorName,
                                                    dateJalali = dateKey,
                                                    shift = selectedShift.name,
                                                    checkIn = "07:00",
                                                    checkOut = "16:00",
                                                    status = AttendanceStatus.PRESENT.name
                                                )
                                            )
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusGreen)
                                    Spacer(Modifier.width(4.dp))
                                    Text("همه حاضر", color = StatusGreen, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    items(people, key = { it.id }) { person ->
                        val existing = dayRecords.firstOrNull { it.personnelId == person.id }
                        val currentStatus = existing?.let { AttendanceStatus.fromName(it.status) }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(person.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${person.personnelCode} • ${person.position.ifBlank { "پرسنل" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (existing != null) {
                                        IconButton(onClick = { onDeleteAttendance(existing) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف ثبت امروز", tint = SlateMuted)
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AttendanceStatus.entries.forEach { st ->
                                        val isSel = currentStatus == st
                                        val chipColor = when (st) {
                                            AttendanceStatus.PRESENT -> StatusGreen
                                            AttendanceStatus.ABSENT -> StatusRed
                                            AttendanceStatus.LATE -> StatusAmber
                                            AttendanceStatus.LEAVE -> StatusBlue
                                            AttendanceStatus.MISSION -> StatusPurple
                                            AttendanceStatus.HALF_DAY -> OrangeAccent
                                        }
                                        FilterChip(
                                            selected = isSel,
                                            onClick = {
                                                onSaveAttendance(
                                                    AttendanceLogEntity(
                                                        id = existing?.id ?: 0L,
                                                        mineId = activeMineId,
                                                        personnelId = person.id,
                                                        fullName = person.fullName,
                                                        personnelCode = person.personnelCode,
                                                        position = person.position,
                                                        contractorName = person.contractorName,
                                                        dateJalali = dateKey,
                                                        shift = selectedShift.name,
                                                        checkIn = if (st == AttendanceStatus.LATE) "08:00" else "07:00",
                                                        checkOut = if (st == AttendanceStatus.HALF_DAY) "12:00" else "16:00",
                                                        status = st.name
                                                    )
                                                )
                                            },
                                            label = { Text(st.label, style = MaterialTheme.typography.labelMedium) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = chipColor,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddPerson) {
        AddPersonnelDialog(
            mineId = activeMineId,
            contractors = state.contractors.map { it.companyName },
            onSave = { onSavePersonnel(it); showAddPerson = false },
            onDismiss = { showAddPerson = false }
        )
    }
}

@Composable
private fun AddPersonnelDialog(
    mineId: Long,
    contractors: List<String>,
    onSave: (PersonnelEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("") }
    var contractor by remember { mutableStateOf(contractors.firstOrNull() ?: "کارفرما") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("افزودن پرسنل جدید", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("نام و نام خانوادگی *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("شماره پرسنلی *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = position, onValueChange = { position = it }, label = { Text("سمت") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                if (contractors.isNotEmpty()) {
                    DropdownStringField(
                        label = "شرکت پیمانکار",
                        selected = contractor,
                        options = contractors + "کارفرما",
                        onSelected = { contractor = it }
                    )
                } else {
                    OutlinedTextField(value = contractor, onValueChange = { contractor = it }, label = { Text("شرکت پیمانکار") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("انصراف") }
                    Button(
                        onClick = {
                            onSave(PersonnelEntity(mineId = mineId, fullName = fullName.trim(), personnelCode = code.trim(), position = position.trim(), contractorName = contractor.trim()))
                        },
                        enabled = fullName.isNotBlank() && code.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("ذخیره") }
                }
            }
        }
    }
}
