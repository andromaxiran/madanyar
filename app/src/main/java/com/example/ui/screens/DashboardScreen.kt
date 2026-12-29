package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AttendanceStatus
import com.example.data.model.MineEntity
import com.example.ui.components.*
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.TimeUtils
import com.example.util.formatDecimal
import com.example.util.toPersianDigits

@Composable
fun DashboardScreen(
    state: MadanUiState,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDate: () -> Unit,
    onSelectMine: (Long) -> Unit,
    onNavigateRoute: (String) -> Unit,
    onCopyYesterday: () -> Unit,
    onLoadSampleData: () -> Unit,
    onLockNow: () -> Unit
) {
    val activeMineId = state.activeMineId
    val dateKey = state.dateKey
    val pDigits = state.preferences.persianDigits

    val dayMachines = remember(state.machineLogs, activeMineId, dateKey) {
        state.machineLogs.filter { it.mineId == activeMineId && it.dateJalali == dateKey }
    }
    val dayBoreholes = remember(state.boreholes, activeMineId, dateKey) {
        state.boreholes.filter { it.mineId == activeMineId && it.dateJalali == dateKey }
    }
    val dayFuel = remember(state.fuelLogs, activeMineId, dateKey) {
        state.fuelLogs.filter { it.mineId == activeMineId && it.dateJalali == dateKey }
    }
    val dayAttendance = remember(state.attendanceLogs, activeMineId, dateKey) {
        state.attendanceLogs.filter { it.mineId == activeMineId && it.dateJalali == dateKey }
    }
    val dayBlasting = remember(state.blastingLogs, activeMineId, dateKey) {
        state.blastingLogs.filter { it.mineId == activeMineId && it.dateJalali == dateKey }
    }
    val dayReport = remember(state.dailyReports, activeMineId, dateKey) {
        state.dailyReports.firstOrNull { it.mineId == activeMineId && it.dateJalali == dateKey }
    }

    val activeMachinesCount = dayMachines.map { it.machineCode }.distinct().size
    val totalWorkMinutes = TimeUtils.sumHoursToMinutes(dayMachines) { it.workingHours }
    val totalDownMinutes = TimeUtils.sumHoursToMinutes(dayMachines) { it.downtimeHours }
    val totalWorkHours = TimeUtils.minutesToHours(totalWorkMinutes)
    val totalDrilling = dayBoreholes.sumOf { it.dailyDrilledMeters }
    val totalVolume = dayMachines.sumOf { it.outputCubicMeters } + dayBlasting.sumOf { it.brokenVolumeM3 }
    val totalFuel = dayFuel.sumOf { it.consumedLiters }.takeIf { it > 0 } ?: dayMachines.sumOf { it.fuelConsumedLiters }
    val presentCount = dayAttendance.count {
        it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name
    }
    val absentCount = dayAttendance.count { it.status == AttendanceStatus.ABSENT.name }
    val activeContractors = state.contractors.size

    var showMineMenu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // === HERO BANNER ===
        item {
            val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_mine_hero) else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_mine_hero,
                    contentDescription = "نمای معدن",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    NavyDark.copy(alpha = 0.25f),
                                    NavyPrimary.copy(alpha = 0.78f),
                                    NavyDark.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = OrangeAccent,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "معدن‌یار",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "حالت آفلاین",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (state.preferences.appLockEnabled) {
                            IconButton(onClick = onLockNow) {
                                Icon(Icons.Default.Lock, contentDescription = "قفل امنیتی", tint = Color.White)
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = state.mines.isNotEmpty()) { showMineMenu = true }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.activeMine?.name ?: "هنوز معدنی تعریف نشده است",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.mines.size > 1) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "انتخاب معدن", tint = Color.White)
                                }
                            }
                            DropdownMenu(
                                expanded = showMineMenu,
                                onDismissRequest = { showMineMenu = false }
                            ) {
                                state.mines.forEach { mine: MineEntity ->
                                    DropdownMenuItem(
                                        text = { Text(mine.name, fontWeight = if (mine.id == activeMineId) FontWeight.Bold else FontWeight.Normal) },
                                        leadingIcon = { Icon(Icons.Default.Terrain, contentDescription = null) },
                                        onClick = {
                                            onSelectMine(mine.id)
                                            showMineMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        Text(
                            text = state.activeMine?.location?.ifBlank { "ثبت‌شده در حافظه داخلی دستگاه" }
                                ?: "برای شروع اطلاعات معدن را ثبت کنید یا داده آزمایشی بارگذاری کنید",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        val statusColor = when {
                            dayReport?.isApproved == true -> StatusGreen
                            dayReport != null -> StatusAmber
                            else -> Color.White.copy(alpha = 0.7f)
                        }
                        val statusText = when {
                            dayReport?.isApproved == true -> "گزارش روزانه: تأییدشده و آماده ارسال"
                            dayReport != null -> "گزارش روزانه: پیش‌نویس ثبت‌شده"
                            else -> "گزارش روزانه: هنوز ثبت نشده است"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                            Spacer(Modifier.width(6.dp))
                            Text(statusText, style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }
        }

        // === JALALI DATE BAR ===
        item {
            JalaliDateBar(
                date = state.selectedDate,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onPickDate = onPickDate,
                persianDigits = pDigits
            )
        }

        // === EMPTY STATE WITH SAMPLE DATA OPTION ===
        if (!state.hasAnyData) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Engineering,
                    title = "دیتابیس معدن‌یار آماده ثبت اطلاعات واقعی است",
                    description = "هیچ داده نمایشی در گزارش‌های واقعی قرار داده نشده است. می‌توانید فوراً ثبت اطلاعات معدن خود را آغاز کنید یا برای بررسی سریع فرم‌ها و خروجی PDF/Excel، مجموعه داده آزمایشی را بارگذاری نمایید.",
                    primaryButtonLabel = "افزودن داده آزمایشی",
                    onPrimaryClick = onLoadSampleData,
                    secondaryButtonLabel = "تعریف معدن و تنظیمات",
                    onSecondaryClick = { onNavigateRoute("management") },
                    modifier = Modifier.testTag("empty_dashboard_card")
                )
            }
        }

        // === QUICK ACTIONS STRIP ===
        item {
            SectionHeader("اقدامات سریع سرپرست")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionChip("ثبت ماشین", Icons.Default.Construction, OrangeAccent) { onNavigateRoute("machines") }
                QuickActionChip("گمانه جدید", Icons.Default.Adjust, NavyPrimary) { onNavigateRoute("boreholes") }
                QuickActionChip("ثبت سوخت", Icons.Default.LocalGasStation, StatusAmber) { onNavigateRoute("fuel") }
                QuickActionChip("حضور گروهی", Icons.Default.Groups, StatusGreen) { onNavigateRoute("attendance") }
                QuickActionChip("کپی دیروز", Icons.Default.ContentCopy, StatusBlue, onCopyYesterday)
                QuickActionChip("خروجی PDF", Icons.Default.PictureAsPdf, StatusRed) { onNavigateRoute("reports") }
            }
        }

        // === KPI GRID (2 COLUMNS) ===
        item {
            SectionHeader("خلاصه عملکرد روز", subtitle = state.selectedDate.toDisplay(pDigits))
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "ماشین‌آلات فعال",
                        value = "${activeMachinesCount.let { if (pDigits) it.toPersianDigits() else it.toString() }} دستگاه",
                        subtitle = "${dayMachines.size.let { if (pDigits) it.toPersianDigits() else it.toString() }} رکورد ثبت‌شده",
                        icon = Icons.Default.Construction,
                        tint = NavyPrimary,
                        tintBg = NavyContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("machines") }
                    )
                    KpiMetricCard(
                        title = "مجموع کارکرد ماشین",
                        value = "${TimeUtils.formatDurationHHMM(totalWorkMinutes, pDigits)} ساعت",
                        subtitle = "توقف: ${TimeUtils.formatDurationHHMM(totalDownMinutes, pDigits)}",
                        icon = Icons.Default.Schedule,
                        tint = OrangeAccent,
                        tintBg = OrangeSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("machines") }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "مجموع متراژ حفاری",
                        value = "${formatDecimal(totalDrilling, 1, pDigits)} متر",
                        subtitle = "${dayBoreholes.size.let { if (pDigits) it.toPersianDigits() else it.toString() }} گمانه فعال",
                        icon = Icons.Default.Adjust,
                        tint = StatusBlue,
                        tintBg = StatusBlueSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("boreholes") }
                    )
                    KpiMetricCard(
                        title = "حجم عملیات انجام‌شده",
                        value = "${formatDecimal(totalVolume, 0, pDigits)} m³",
                        subtitle = "ترانشه/خاکبرداری/انفجار",
                        icon = Icons.Default.Landscape,
                        tint = StatusPurple,
                        tintBg = StatusPurpleSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("machines") }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "سوخت مصرفی روز",
                        value = "${formatDecimal(totalFuel, 0, pDigits)} لیتر",
                        subtitle = if (totalWorkHours > 0) "${formatDecimal(totalFuel / totalWorkHours, 1, pDigits)} ل/ساعت" else "ثبت سوخت",
                        icon = Icons.Default.LocalGasStation,
                        tint = StatusAmber,
                        tintBg = StatusAmberSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("fuel") }
                    )
                    KpiMetricCard(
                        title = "نفرات حاضر و غایب",
                        value = "${presentCount.let { if (pDigits) it.toPersianDigits() else it.toString() }} / ${absentCount.let { if (pDigits) it.toPersianDigits() else it.toString() }}",
                        subtitle = "حاضر در برابر غایب",
                        icon = Icons.Default.Groups,
                        tint = StatusGreen,
                        tintBg = StatusGreenSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("attendance") }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "شرکت‌های پیمانکار فعال",
                        value = "${activeContractors.let { if (pDigits) it.toPersianDigits() else it.toString() }} شرکت",
                        subtitle = "مشاهده عملکرد تفکیکی",
                        icon = Icons.Default.Business,
                        tint = SlateMuted,
                        tintBg = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("management") }
                    )
                    KpiMetricCard(
                        title = "وضعیت گزارش روزانه",
                        value = when {
                            dayReport?.isApproved == true -> "تأییدشده"
                            dayReport != null -> "پیش‌نویس"
                            else -> "ثبت نشده"
                        },
                        subtitle = "تولید PDF و Excel",
                        icon = Icons.Default.AssignmentTurnedIn,
                        tint = if (dayReport?.isApproved == true) StatusGreen else OrangeAccent,
                        tintBg = if (dayReport?.isApproved == true) StatusGreenSoft else OrangeSoft,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("reports") }
                    )
                }
            }
        }

        // === DAILY REPORT SHORTCUT BANNER ===
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateRoute("reports") }
                    .testTag("dashboard_export_cta"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "آماده‌سازی گزارش رسمی پایان شیفت",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "ثبت امضای سرپرست، تولید PDF فارسی راست‌چین و فایل Excel ده‌شیتی",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(OrangeAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
