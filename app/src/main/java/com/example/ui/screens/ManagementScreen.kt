package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.SecurityUtils
import com.example.util.formatDecimal
import com.example.util.parseLocalizedInt
import java.io.File

@Composable
fun ManagementScreen(
    state: MadanUiState,
    onSelectMine: (Long) -> Unit,
    onSaveMine: (MineEntity) -> Unit,
    onDeleteMine: (MineEntity) -> Unit,
    onSaveContractor: (ContractorEntity) -> Unit,
    onDeleteContractor: (ContractorEntity) -> Unit,
    onSaveEquipment: (EquipmentEntity) -> Unit,
    onDeleteEquipment: (EquipmentEntity) -> Unit,
    onSaveUser: (AppUserEntity) -> Unit,
    onDeleteUser: (AppUserEntity) -> Unit,
    onSwitchUser: (AppUserEntity) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetPersianDigits: (Boolean) -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onEnableLockPin: (String) -> Unit,
    onDisableLock: () -> Unit,
    onExportBackup: (onReady: (File) -> Unit) -> Unit,
    onImportBackupUri: (android.net.Uri) -> Unit,
    onShareFile: (File, String, String) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("پیمانکاران", "معدن‌ها", "کاربران و قفل", "بکاپ و راهنما")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                )
            }
        }
        when (selectedTab) {
            0 -> ContractorsTab(state, onSaveContractor, onDeleteContractor)
            1 -> MinesAndEquipmentTab(state, onSelectMine, onSaveMine, onDeleteMine, onSaveEquipment, onDeleteEquipment)
            2 -> UsersSecurityTab(state, onSaveUser, onDeleteUser, onSwitchUser, onSetBiometric, onEnableLockPin, onDisableLock)
            3 -> BackupAndGuideTab(state, onSetDarkMode, onSetPersianDigits, onExportBackup, onImportBackupUri, onShareFile, onLoadSampleData, onClearAllData)
        }
    }
}

@Composable
private fun ContractorsTab(
    state: MadanUiState,
    onSave: (ContractorEntity) -> Unit,
    onDelete: (ContractorEntity) -> Unit
) {
    val p = state.preferences.persianDigits
    val monthPrefix = state.selectedDate.toYearMonthKey()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ContractorEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("شرکت‌های پیمانکار (${state.contractors.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = { editing = null; showAdd = true }, colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent), modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("جدید")
                }
            }
        }
        if (state.contractors.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Business,
                    title = "پیمانکاری ثبت نشده است",
                    description = "شرکت‌های پیمانکار را تعریف کنید تا گزارش عملکرد روزانه و ماهانه هر شرکت به‌صورت جداگانه محاسبه شود."
                )
            }
        } else {
            items(state.contractors, key = { it.id }) { c ->
                val dayHrs = state.machineLogs.filter { it.contractorName == c.companyName && it.dateJalali == state.dateKey }.sumOf { it.workingHours }
                val monthHrs = state.machineLogs.filter { it.contractorName == c.companyName && it.dateJalali.startsWith(monthPrefix) }.sumOf { it.workingHours }
                val monthFuel = state.fuelLogs.filter { it.contractorName == c.companyName && it.dateJalali.startsWith(monthPrefix) }.sumOf { it.consumedLiters }
                val monthDrill = state.boreholes.filter { it.contractorName == c.companyName && it.dateJalali.startsWith(monthPrefix) }.sumOf { it.dailyDrilledMeters }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.companyName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${c.activityType} • مسئول: ${c.managerName} • ${c.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row {
                                IconButton(onClick = { editing = c; showAdd = true }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = NavyPrimary) }
                                IconButton(onClick = { onDelete(c) }) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = StatusRed) }
                            }
                        }
                        if (c.contractInfo.isNotBlank()) Text("قرارداد: ${c.contractInfo}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricMini("کارکرد روز", "${formatDecimal(dayHrs, 1, p)} س")
                            MetricMini("کارکرد ماه", "${formatDecimal(monthHrs, 1, p)} س")
                            MetricMini("حفاری ماه", "${formatDecimal(monthDrill, 1, p)} م")
                            MetricMini("سوخت ماه", "${formatDecimal(monthFuel, 0, p)} ل")
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var company by remember { mutableStateOf(editing?.companyName ?: "") }
        var manager by remember { mutableStateOf(editing?.managerName ?: "") }
        var phone by remember { mutableStateOf(editing?.phone ?: "") }
        var activity by remember { mutableStateOf(editing?.activityType ?: "") }
        var count by remember { mutableStateOf(editing?.personnelCount?.takeIf { it > 0 }?.toString() ?: "") }
        var contract by remember { mutableStateOf(editing?.contractInfo ?: "") }
        var notes by remember { mutableStateOf(editing?.notes ?: "") }
        Dialog(onDismissRequest = { showAdd = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (editing == null) "ثبت شرکت پیمانکار" else "ویرایش پیمانکار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("نام شرکت *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("نام مسئول") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره تماس") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = activity, onValueChange = { activity = it }, label = { Text("نوع فعالیت") }, singleLine = true, modifier = Modifier.weight(1.3f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = count, onValueChange = { count = it }, label = { Text("تعداد پرسنل") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.9f), shape = RoundedCornerShape(12.dp))
                    }
                    OutlinedTextField(value = contract, onValueChange = { contract = it }, label = { Text("مشخصات قرارداد") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("انصراف") }
                        Button(
                            onClick = {
                                onSave(ContractorEntity(id = editing?.id ?: 0L, companyName = company.trim(), managerName = manager.trim(), phone = phone.trim(), activityType = activity.trim(), personnelCount = count.parseLocalizedInt(), contractInfo = contract.trim(), notes = notes.trim()))
                                showAdd = false
                            },
                            enabled = company.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("ذخیره") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinesAndEquipmentTab(
    state: MadanUiState,
    onSelectMine: (Long) -> Unit,
    onSaveMine: (MineEntity) -> Unit,
    onDeleteMine: (MineEntity) -> Unit,
    onSaveEquipment: (EquipmentEntity) -> Unit,
    onDeleteEquipment: (EquipmentEntity) -> Unit
) {
    var showAddMine by remember { mutableStateOf(false) }
    var showAddEq by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("مدیریت چند معدن", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = { showAddMine = true }, colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent), modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("معدن جدید")
                }
            }
        }
        items(state.mines, key = { "m_${it.id}" }) { m ->
            val isActive = m.id == state.activeMineId
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onSelectMine(m.id) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) OrangeAccent else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(m.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            if (isActive) StatusBadge("فعال", Color.White, StatusGreen)
                        }
                        Text("${m.location} • UTM Zone ${m.defaultUtmZone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteMine(m) }) { Icon(Icons.Default.Delete, contentDescription = "حذف معدن", tint = StatusRed) }
                }
            }
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("کاتالوگ ماشین‌آلات (${state.equipment.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { showAddEq = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("افزودن دستگاه") }
            }
        }
        items(state.equipment, key = { "e_${it.id}" }) { eq ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(eq.machineCode, NavyPrimary, NavyContainer)
                            Text(eq.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text("${EquipmentType.fromName(eq.type).label} • ${eq.contractorName} • اپراتور: ${eq.defaultOperator}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteEquipment(eq) }) { Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = StatusRed) }
                }
            }
        }
    }

    if (showAddMine) {
        var name by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var zone by remember { mutableStateOf("40") }
        Dialog(onDismissRequest = { showAddMine = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تعریف معدن جدید", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام معدن *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("محل پروژه") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد پروژه") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = zone, onValueChange = { zone = it }, label = { Text("UTM Zone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showAddMine = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("انصراف") }
                        Button(onClick = { onSaveMine(MineEntity(name = name.trim(), location = loc.trim(), projectCode = code.trim(), defaultUtmZone = zone.parseLocalizedInt().takeIf { it in 1..60 } ?: 40)); showAddMine = false }, enabled = name.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("ذخیره") }
                    }
                }
            }
        }
    }

    if (showAddEq) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(EquipmentType.EXCAVATOR) }
        var contractor by remember { mutableStateOf(state.contractors.firstOrNull()?.companyName ?: "") }
        var op by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAddEq = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ثبت ماشین در کاتالوگ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد *") }, singleLine = true, modifier = Modifier.weight(0.9f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام دستگاه *") }, singleLine = true, modifier = Modifier.weight(1.4f), shape = RoundedCornerShape(12.dp))
                    }
                    DropdownStringField("نوع ماشین", type.label, EquipmentType.entries.map { it.label }, { lbl -> type = EquipmentType.entries.first { it.label == lbl } })
                    OutlinedTextField(value = contractor, onValueChange = { contractor = it }, label = { Text("پیمانکار مالک") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = op, onValueChange = { op = it }, label = { Text("اپراتور پیش‌فرض") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showAddEq = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("انصراف") }
                        Button(onClick = { onSaveEquipment(EquipmentEntity(mineId = state.activeMineId, name = name.trim(), machineCode = code.trim(), type = type.name, contractorName = contractor.trim(), defaultOperator = op.trim())); showAddEq = false }, enabled = code.isNotBlank() && name.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("ذخیره") }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersSecurityTab(
    state: MadanUiState,
    onSaveUser: (AppUserEntity) -> Unit,
    onDeleteUser: (AppUserEntity) -> Unit,
    onSwitchUser: (AppUserEntity) -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onEnableLockPin: (String) -> Unit,
    onDisableLock: () -> Unit
) {
    var showAddUser by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = OrangeAccent)
                        Text("قفل ورود و احراز هویت اثر انگشت", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("فعال بودن اثر انگشت", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = state.preferences.biometricEnabled, onCheckedChange = onSetBiometric)
                    }
                    if (state.preferences.appLockEnabled) {
                        StatusBadge("قفل امنیتی برنامه فعال است", StatusGreen, StatusGreenSoft)
                        OutlinedButton(onClick = onDisableLock, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("غیرفعال کردن قفل برنامه")
                        }
                    } else {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 8) pinInput = it },
                            label = { Text("تعریف پین حداقل ۴ رقمی") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = { onEnableLockPin(pinInput); pinInput = "" },
                            enabled = pinInput.length >= 4,
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("فعال‌سازی قفل پین و اثر انگشت") }
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("کاربران محلی و سطح دسترسی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = { showAddUser = true }, colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent), modifier = Modifier.heightIn(min = 48.dp)) { Text("کاربر جدید") }
            }
        }
        items(state.users, key = { it.id }) { u ->
            val isActive = state.activeUser?.id == u.id
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onSwitchUser(u) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) NavyPrimary else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(u.fullName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            if (isActive) StatusBadge("نشست فعال", Color.White, NavyPrimary)
                        }
                        Text(
                            "${UserRole.fromName(u.role).label} • ${if (u.canAccessBlasting) "مجاز به آتشباری" else "بدون دسترسی آتشباری"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (u.canAccessBlasting) StatusGreen else StatusRed
                        )
                    }
                    IconButton(onClick = { onDeleteUser(u) }) { Icon(Icons.Default.DeleteOutline, contentDescription = "حذف کاربر", tint = StatusRed) }
                }
            }
        }
    }

    if (showAddUser) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(UserRole.SUPERVISOR) }
        var canBlast by remember { mutableStateOf(true) }
        var pin by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAddUser = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تعریف کاربر محلی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام و نام خانوادگی *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    DropdownStringField("نقش کاربری", role.label, UserRole.entries.map { it.label }, { lbl ->
                        role = UserRole.entries.first { it.label == lbl }
                        canBlast = role.canViewBlastingByDefault
                    })
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("مجوز مشاهده اطلاعات حساس آتشباری", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = canBlast, onCheckedChange = { canBlast = it })
                    }
                    OutlinedTextField(value = pin, onValueChange = { if (it.length <= 8) pin = it }, label = { Text("پین اختصاصی (حداقل ۴ رقم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showAddUser = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("انصراف") }
                        Button(onClick = { onSaveUser(AppUserEntity(fullName = name.trim(), role = role.name, canAccessBlasting = canBlast, pinHash = if (pin.length >= 4) SecurityUtils.hashPin(pin) else "")); showAddUser = false }, enabled = name.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("ذخیره") }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupAndGuideTab(
    state: MadanUiState,
    onSetDarkMode: (Boolean) -> Unit,
    onSetPersianDigits: (Boolean) -> Unit,
    onExportBackup: (onReady: (File) -> Unit) -> Unit,
    onImportBackupUri: (android.net.Uri) -> Unit,
    onShareFile: (File, String, String) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportBackupUri(uri)
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تنظیمات نمایش", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("حالت تیره صنعتی (مناسب شیفت شب)")
                        Switch(checked = state.preferences.darkMode, onCheckedChange = onSetDarkMode)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("نمایش اعداد فارسی")
                        Switch(checked = state.preferences.persianDigits, onCheckedChange = onSetPersianDigits)
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("پشتیبان‌گیری، بازیابی و داده‌ها", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onExportBackup { f -> onShareFile(f, "application/json", "ذخیره فایل پشتیبان معدن‌یار") } },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("بکاپ JSON") }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("بازیابی بکاپ") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onLoadSampleData, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("افزودن داده آزمایشی") }
                        OutlinedButton(
                            onClick = { confirmClear = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed),
                            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("پاک کردن همه") }
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("راهنمای سریع استفاده از معدن‌یار", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OrangeAccent)
                    Text("۱. از تب «مدیریت > معدن‌ها» نام معدن، موقعیت و UTM Zone پیش‌فرض را ثبت کنید یا از دکمه «افزودن داده آزمایشی» برای آشنایی سریع استفاده نمایید.", style = MaterialTheme.typography.bodySmall)
                    Text("۲. با تقویم شمسی بالای داشبورد تاریخ کاری را تغییر دهید و از «کپی دیروز» برای ثبت فوق‌سریع کارکرد ماشین‌آلات و حضور و غیاب استفاده کنید.", style = MaterialTheme.typography.bodySmall)
                    Text("۳. در بخش «عملیات > حفاری»، برای هر گمانه می‌توانید چندین بازه لاگ زمین‌شناسی (RQD و بازیابی مغزه) ثبت کنید و نقاط UTM را روی نقشه داخلی ببینید.", style = MaterialTheme.typography.bodySmall)
                    Text("۴. جزئیات حساس آتشباری (خرج، نوع ماده و زمان انفجار) فقط با پین یا اثر انگشت کاربران مجاز نمایش داده می‌شود. (پین نمونه مدیر در داده آزمایشی: 1234)", style = MaterialTheme.typography.bodySmall)
                    Text("۵. در پایان شیفت، در تب «گزارش و خروجی»، امضای دیجیتال را رسم کرده و با یک لمس PDF فارسی راست‌چین یا فایل Excel ده‌شیتی واقعی تولید و در واتساپ/تلگرام ارسال کنید.", style = MaterialTheme.typography.bodySmall)
                    Text("۶. تمام اطلاعات کاملاً آفلاین در دیتابیس داخلی گوشی ذخیره می‌شوند؛ برای انتقال به گوشی دیگر از «بکاپ JSON» استفاده کنید.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (confirmClear) {
        DeleteConfirmDialog(
            title = "پاک کردن تمام اطلاعات",
            message = "تمام رکوردهای معدن، ماشین‌آلات، گمانه‌ها، سوخت، حضور و غیاب و گزارش‌ها حذف خواهد شد. آیا مطمئن هستید؟",
            onConfirm = { onClearAllData(); confirmClear = false },
            onDismiss = { confirmClear = false }
        )
    }
}
