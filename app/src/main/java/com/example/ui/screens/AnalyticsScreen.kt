package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceStatus
import com.example.data.model.ShiftType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.PersianCalendar
import com.example.util.TimeUtils
import com.example.util.formatDecimal

private enum class AnalyticsRange(val label: String) {
    DAILY("روزانه"),
    WEEKLY("هفتگی"),
    MONTHLY("ماهانه"),
    CUSTOM("بازه دلخواه")
}

@Composable
fun AnalyticsScreen(state: MadanUiState) {
    val activeMineId = state.activeMineId
    val p = state.preferences.persianDigits
    var range by remember { mutableStateOf(AnalyticsRange.MONTHLY) }
    var customStart by remember { mutableStateOf(PersianCalendar.addDays(state.selectedDate, -14).toKey()) }
    var customEnd by remember { mutableStateOf(state.dateKey) }
    var globalQuery by remember { mutableStateOf("") }

    val (startKey, endKey) = remember(range, state.selectedDate, customStart, customEnd) {
        when (range) {
            AnalyticsRange.DAILY -> state.dateKey to state.dateKey
            AnalyticsRange.WEEKLY -> PersianCalendar.weekRange(state.selectedDate).let { it.first.toKey() to it.second.toKey() }
            AnalyticsRange.MONTHLY -> PersianCalendar.monthRange(state.selectedDate).let { it.first.toKey() to it.second.toKey() }
            AnalyticsRange.CUSTOM -> customStart.trim() to customEnd.trim()
        }
    }

    val mLogs = remember(state.machineLogs, activeMineId, startKey, endKey) {
        state.machineLogs.filter { (activeMineId == 0L || it.mineId == activeMineId) && it.dateJalali in startKey..endKey }
    }
    val boreholes = remember(state.boreholes, activeMineId, startKey, endKey) {
        state.boreholes.filter { (activeMineId == 0L || it.mineId == activeMineId) && it.dateJalali in startKey..endKey }
    }
    val blasting = remember(state.blastingLogs, activeMineId, startKey, endKey) {
        state.blastingLogs.filter { (activeMineId == 0L || it.mineId == activeMineId) && it.dateJalali in startKey..endKey }
    }
    val fuel = remember(state.fuelLogs, activeMineId, startKey, endKey) {
        state.fuelLogs.filter { (activeMineId == 0L || it.mineId == activeMineId) && it.dateJalali in startKey..endKey }
    }
    val att = remember(state.attendanceLogs, activeMineId, startKey, endKey) {
        state.attendanceLogs.filter { (activeMineId == 0L || it.mineId == activeMineId) && it.dateJalali in startKey..endKey }
    }

    val totalWorkMin = TimeUtils.sumHoursToMinutes(mLogs) { it.workingHours }
    val totalDownMin = TimeUtils.sumHoursToMinutes(mLogs) { it.downtimeHours }
    val totalDrill = boreholes.sumOf { it.dailyDrilledMeters }
    val totalVolume = mLogs.sumOf { it.outputCubicMeters } + blasting.sumOf { it.brokenVolumeM3 }
    val totalFuel = fuel.sumOf { it.consumedLiters }.takeIf { it > 0 } ?: mLogs.sumOf { it.fuelConsumedLiters }
    val presentManDays = att.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
    val manHours = presentManDays * 8.0

    val machineBars = remember(mLogs) {
        mLogs.groupBy { it.machineCode }
            .map { (code, list) -> code to TimeUtils.sumHoursToMinutes(list) { it.workingHours }.toDouble() }
            .sortedByDescending { it.second }
            .take(7)
    }
    val contractorBars = remember(mLogs) {
        mLogs.groupBy { it.contractorName.ifBlank { "سایر" } }
            .map { (name, list) -> name to list.sumOf { it.outputCubicMeters } }
            .sortedByDescending { it.second }
            .take(6)
    }
    val shiftBars = remember(mLogs) {
        ShiftType.entries.map { sh -> sh.label to TimeUtils.sumHoursToMinutes(mLogs.filter { it.shift == sh.name }) { it.workingHours }.toDouble() }
    }

    // Global search matches
    val searchHits = remember(globalQuery, state.machineLogs, state.boreholes, state.contractors) {
        val q = globalQuery.trim()
        if (q.isBlank()) emptyList()
        else buildList {
            state.machineLogs.filter { it.dateJalali.contains(q) || it.machineCode.contains(q, true) || it.contractorName.contains(q, true) }
                .take(5).forEach { add("ماشین ${it.machineCode} • ${it.dateJalali} • ${it.contractorName} (${TimeUtils.formatHoursAsDuration(it.workingHours, p)})") }
            state.boreholes.filter { it.boreholeCode.contains(q, true) || it.dateJalali.contains(q) || it.contractorName.contains(q, true) }
                .take(5).forEach { add("گمانه ${it.boreholeCode} • ${it.dateJalali} • عمق تجمعی ${formatDecimal(it.cumulativeMeters, 1, p)} م") }
            state.contractors.filter { it.companyName.contains(q, true) || it.managerName.contains(q, true) }
                .take(3).forEach { add("پیمانکار: ${it.companyName} (${it.activityType})") }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("گزارش‌های تحلیلی و جستجو", subtitle = "بازه: $startKey تا $endKey")
        }

        // Global search
        item {
            OutlinedTextField(
                value = globalQuery,
                onValueChange = { globalQuery = it },
                placeholder = { Text("جستجو بر اساس تاریخ، دستگاه، پیمانکار یا شماره گمانه...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (globalQuery.isNotBlank()) {
                        IconButton(onClick = { globalQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "پاک کردن")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (searchHits.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("نتایج جستجو", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = OrangeAccent)
                        searchHits.forEach { hit ->
                            Text("• $hit", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Time range selector
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsRange.entries.forEach { r ->
                    FilterChip(
                        selected = range == r,
                        onClick = { range = r },
                        label = { Text(r.label) }
                    )
                }
            }
            if (range == AnalyticsRange.CUSTOM) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = customStart, onValueChange = { customStart = it }, label = { Text("از تاریخ") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = customEnd, onValueChange = { customEnd = it }, label = { Text("تا تاریخ") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
        }

        // KPI Summary Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatPill("کارکرد مفید", TimeUtils.formatDurationHHMM(totalWorkMin, p), NavyPrimary, Modifier.weight(1f))
                    MiniStatPill("توقف ماشین", TimeUtils.formatDurationHHMM(totalDownMin, p), StatusRed, Modifier.weight(1f))
                    MiniStatPill("متراژ حفاری", "${formatDecimal(totalDrill, 1, p)} م", StatusBlue, Modifier.weight(1f))
                }
                Text(
                    text = "جمع دقیق ${range.label}: ${TimeUtils.formatDurationVerbose(totalWorkMin, p)} (هر ساعت = ۶۰ دقیقه)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatPill("حجم عملیات", "${formatDecimal(totalVolume, 0, p)} m³", OrangeAccent, Modifier.weight(1f))
                    MiniStatPill("مصرف سوخت", "${formatDecimal(totalFuel, 0, p)} ل", StatusAmber, Modifier.weight(1f))
                    MiniStatPill("نفرساعت", "${formatDecimal(manHours, 0, p)} س", StatusGreen, Modifier.weight(1f))
                }
            }
        }

        if (mLogs.isEmpty() && boreholes.isEmpty() && fuel.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.BarChart,
                    title = "داده‌ای در این بازه زمانی یافت نشد",
                    description = "بازه زمانی دیگری انتخاب کنید یا عملیات روزانه را ثبت نمایید."
                )
            }
        } else {
            item {
                HorizontalBarChartCard(
                    title = "مقایسه ساعات کارکرد ماشین‌آلات (ساعت:دقیقه)",
                    unit = "ساعت",
                    items = machineBars,
                    barColor = OrangeAccent,
                    persianDigits = p,
                    isDurationMinutes = true
                )
            }
            if (contractorBars.isNotEmpty()) {
                item {
                    HorizontalBarChartCard(
                        title = "عملکرد حجمی شرکت‌های پیمانکار",
                        unit = "m³",
                        items = contractorBars,
                        barColor = NavyPrimary,
                        persianDigits = p,
                        isDurationMinutes = false
                    )
                }
            }
            item {
                HorizontalBarChartCard(
                    title = "مقایسه کارکرد بر اساس شیفت کاری (ساعت:دقیقه)",
                    unit = "ساعت",
                    items = shiftBars,
                    barColor = StatusGreen,
                    persianDigits = p,
                    isDurationMinutes = true
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HorizontalBarChartCard(
    title: String,
    unit: String,
    items: List<Pair<String, Double>>,
    barColor: Color,
    persianDigits: Boolean,
    isDurationMinutes: Boolean = false
) {
    val maxVal = (items.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            items.forEach { (label, value) ->
                val valueText = if (isDurationMinutes) {
                    "${TimeUtils.formatDurationHHMM(value.toInt(), persianDigits)} ($unit)"
                } else {
                    "${formatDecimal(value, 1, persianDigits)} $unit"
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(valueText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = barColor)
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        val w = ((value / maxVal) * size.width).toFloat().coerceAtLeast(if (value > 0) 6f else 0f)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(size.width - w, 0f),
                            size = Size(w, size.height),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
            }
        }
    }
}
