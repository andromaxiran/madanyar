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
import com.example.data.model.BlastingLogEntity
import com.example.ui.components.*
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.FileHelper
import com.example.util.formatDecimal
import com.example.util.parseLocalizedDouble
import com.example.util.parseLocalizedInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlastingScreen(
    state: MadanUiState,
    onBack: () -> Unit,
    onSave: (BlastingLogEntity) -> Unit,
    onDelete: (BlastingLogEntity) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onBiometricUnlock: () -> Unit,
    onLockBlasting: () -> Unit
) {
    val activeMineId = state.activeMineId
    val p = state.preferences.persianDigits
    val unlocked = state.canViewSensitiveBlasting
    var showAuth by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<BlastingLogEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<BlastingLogEntity?>(null) }

    val logs = remember(state.blastingLogs, activeMineId) {
        state.blastingLogs.filter { activeMineId == 0L || it.mineId == activeMineId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("سنگ‌شکافی و آتشباری", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    if (unlocked) {
                        IconButton(onClick = onLockBlasting) {
                            Icon(Icons.Default.LockOpen, contentDescription = "قفل مجدد بخش حساس", tint = StatusGreen)
                        }
                    } else {
                        IconButton(onClick = { showAuth = true }) {
                            Icon(Icons.Default.Lock, contentDescription = "بازگشایی بخش حساس", tint = StatusRed)
                        }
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
                text = { Text("ثبت عملیات") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Security banner for sensitive blasting execution fields
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (unlocked) StatusGreenSoft else StatusRedSoft,
                border = BorderStroke(1.dp, if (unlocked) StatusGreen.copy(alpha = 0.4f) else StatusRed.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            if (unlocked) Icons.Default.VerifiedUser else Icons.Default.Security,
                            contentDescription = null,
                            tint = if (unlocked) StatusGreen else StatusRed
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                if (unlocked) "دسترسی مجاز به اطلاعات حساس آتشباری فعال است" else "اطلاعات حساس اجرای آتشباری قفل است",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (unlocked) StatusGreen else StatusRed
                            )
                            Text(
                                if (unlocked) "جزئیات خرج، زمان انفجار و مسئول ایمنی نمایش داده می‌شود." else "برای مشاهده جزئیات ماده منفجره و زمان انفجار احراز هویت کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NavyDark
                            )
                        }
                    }
                    if (!unlocked) {
                        Button(
                            onClick = { showAuth = true },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("بازگشایی")
                        }
                    }
                }
            }

            if (logs.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.WarningAmber,
                        title = "عملیات سنگ‌شکافی ثبت نشده است",
                        description = "بلوک عملیاتی، تعداد چال، متراژ حفاری چال‌ها، حجم سنگ شکافته‌شده و میزان پیشرفت را ثبت کنید.",
                        primaryButtonLabel = "ثبت عملیات جدید",
                        onPrimaryClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(logs, key = { it.id }) { b ->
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
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StatusBadge(b.blockName.ifBlank { "بلوک" }, Color.White, StatusRed)
                                            Text(b.location, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        Text("${b.contractorName.ifBlank { "بدون پیمانکار" }} • ${b.dateJalali}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row {
                                        IconButton(onClick = { editing = b; showEditor = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = NavyPrimary)
                                        }
                                        IconButton(onClick = { deleteTarget = b }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = StatusRed)
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MetricMini("تعداد چال", formatDecimal(b.holeCount.toDouble(), 0, p))
                                    MetricMini("متراژ چال", "${formatDecimal(b.drilledMeters, 0, p)} م")
                                    MetricMini("حجم سنگ", "${formatDecimal(b.brokenVolumeM3, 0, p)} m³")
                                    MetricMini("پیشرفت", "${formatDecimal(b.progressPercent, 0, p)}٪")
                                }
                                LinearProgressIndicator(
                                    progress = { (b.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp),
                                    color = OrangeAccent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                if (unlocked && (b.explosiveType.isNotBlank() || b.explosiveAmountKg > 0)) {
                                    Surface(
                                        color = StatusAmberSoft,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("جزئیات حساس آتشباری (مجوزدار)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = OnOrangeSoft)
                                            Text("ماده: ${b.explosiveType} • مقدار: ${formatDecimal(b.explosiveAmountKg, 1, p)} کیلوگرم • زمان: ${b.firingTime}", style = MaterialTheme.typography.bodySmall, color = NavyDark)
                                            if (b.blastingOfficer.isNotBlank()) Text("مسئول: ${b.blastingOfficer}", style = MaterialTheme.typography.bodySmall, color = NavyDark)
                                            if (b.safetyPerimeterNote.isNotBlank()) Text("حریم ایمنی: ${b.safetyPerimeterNote}", style = MaterialTheme.typography.bodySmall, color = NavyDark)
                                        }
                                    }
                                } else if (!unlocked && (b.explosiveType.isNotBlank() || b.explosiveAmountKg > 0)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = StatusRed, modifier = Modifier.size(16.dp))
                                        Text("جزئیات اجرای آتشباری پنهان است (نیاز به مجوز)", style = MaterialTheme.typography.labelSmall, color = StatusRed)
                                    }
                                }
                                if (b.notes.isNotBlank()) Text(b.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAuth) {
        PinAuthDialog(
            title = "احراز هویت بخش حساس آتشباری",
            subtitle = "پین کاربر دارای مجوز آتشباری یا اثر انگشت را وارد کنید.",
            biometricEnabled = state.preferences.biometricEnabled,
            onVerifyPin = { pin ->
                val ok = onVerifyPin(pin)
                if (ok) showAuth = false
                ok
            },
            onBiometricSuccess = {
                onBiometricUnlock()
                showAuth = false
            },
            onDismiss = { showAuth = false }
        )
    }

    if (showEditor) {
        BlastingEditorDialog(
            state = state,
            initial = editing,
            canEditSensitive = unlocked,
            onSave = { onSave(it); showEditor = false },
            onDismiss = { showEditor = false }
        )
    }

    deleteTarget?.let { target ->
        DeleteConfirmDialog(
            title = "حذف گزارش سنگ‌شکافی",
            message = "آیا از حذف عملیات بلوک «${target.blockName}» مطمئن هستید؟",
            onConfirm = { onDelete(target); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun BlastingEditorDialog(
    state: MadanUiState,
    initial: BlastingLogEntity?,
    canEditSensitive: Boolean,
    onSave: (BlastingLogEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var date by remember { mutableStateOf(initial?.dateJalali ?: state.dateKey) }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var contractor by remember { mutableStateOf(initial?.contractorName ?: "") }
    var blockName by remember { mutableStateOf(initial?.blockName ?: "") }
    var holeCount by remember { mutableStateOf(initial?.holeCount?.takeIf { it > 0 }?.toString() ?: "") }
    var drilledMeters by remember { mutableStateOf(initial?.drilledMeters?.takeIf { it > 0 }?.toString() ?: "") }
    var volume by remember { mutableStateOf(initial?.brokenVolumeM3?.takeIf { it > 0 }?.toString() ?: "") }
    var progress by remember { mutableStateOf(initial?.progressPercent?.takeIf { it > 0 }?.toString() ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var photoPaths by remember { mutableStateOf(FileHelper.splitPaths(initial?.photoPaths ?: "")) }

    var explosiveType by remember { mutableStateOf(initial?.explosiveType ?: "") }
    var explosiveAmount by remember { mutableStateOf(initial?.explosiveAmountKg?.takeIf { it > 0 }?.toString() ?: "") }
    var firingTime by remember { mutableStateOf(initial?.firingTime ?: "") }
    var officer by remember { mutableStateOf(initial?.blastingOfficer ?: "") }
    var perimeter by remember { mutableStateOf(initial?.safetyPerimeterNote ?: "") }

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
                Text(if (initial == null) "ثبت سنگ‌شکافی و آتشباری" else "ویرایش عملیات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = blockName, onValueChange = { blockName = it }, label = { Text("بلوک عملیاتی *") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("تاریخ شمسی") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("محل عملیات *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = contractor, onValueChange = { contractor = it }, label = { Text("شرکت پیمانکار") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = holeCount, onValueChange = { holeCount = it }, label = { Text("تعداد چال") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = drilledMeters, onValueChange = { drilledMeters = it }, label = { Text("متراژ چال (م)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = volume, onValueChange = { volume = it }, label = { Text("حجم سنگ (m³)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = progress, onValueChange = { progress = it }, label = { Text("پیشرفت (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }

                if (canEditSensitive) {
                    HorizontalDivider()
                    Text("اطلاعات حساس اجرای آتشباری (دسترسی مجاز)", style = MaterialTheme.typography.labelLarge, color = StatusRed, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = explosiveType, onValueChange = { explosiveType = it }, label = { Text("نوع ماده منفجره / خرج") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = explosiveAmount, onValueChange = { explosiveAmount = it }, label = { Text("مقدار (کیلوگرم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = firingTime, onValueChange = { firingTime = it }, label = { Text("زمان انفجار") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                    OutlinedTextField(value = officer, onValueChange = { officer = it }, label = { Text("مسئول آتشباری / شماره مجوز") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = perimeter, onValueChange = { perimeter = it }, label = { Text("یادداشت حریم ایمنی") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                }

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
                                BlastingLogEntity(
                                    id = initial?.id ?: 0L,
                                    mineId = initial?.mineId ?: state.activeMineId,
                                    dateJalali = date.trim().ifBlank { state.dateKey },
                                    location = location.trim(),
                                    contractorName = contractor.trim(),
                                    blockName = blockName.trim(),
                                    holeCount = holeCount.parseLocalizedInt(),
                                    drilledMeters = drilledMeters.parseLocalizedDouble(),
                                    brokenVolumeM3 = volume.parseLocalizedDouble(),
                                    progressPercent = progress.parseLocalizedDouble().coerceIn(0.0, 100.0),
                                    notes = notes.trim(),
                                    photoPaths = FileHelper.joinPaths(photoPaths),
                                    explosiveType = if (canEditSensitive) explosiveType.trim() else initial?.explosiveType ?: "",
                                    explosiveAmountKg = if (canEditSensitive) explosiveAmount.parseLocalizedDouble() else initial?.explosiveAmountKg ?: 0.0,
                                    firingTime = if (canEditSensitive) firingTime.trim() else initial?.firingTime ?: "",
                                    blastingOfficer = if (canEditSensitive) officer.trim() else initial?.blastingOfficer ?: "",
                                    safetyPerimeterNote = if (canEditSensitive) perimeter.trim() else initial?.safetyPerimeterNote ?: ""
                                )
                            )
                        },
                        enabled = blockName.isNotBlank() || location.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("ذخیره") }
                }
            }
        }
    }
}
