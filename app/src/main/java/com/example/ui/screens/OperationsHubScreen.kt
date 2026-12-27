package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SectionHeader
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.toPersianDigits

private data class OpsModuleItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val countText: String,
    val icon: ImageVector,
    val tint: Color,
    val tintBg: Color
)

@Composable
fun OperationsHubScreen(
    state: MadanUiState,
    onNavigate: (String) -> Unit
) {
    val mId = state.activeMineId
    val dateKey = state.dateKey
    val p = state.preferences.persianDigits
    fun fmt(n: Int) = if (p) n.toPersianDigits() else n.toString()

    val modules = listOf(
        OpsModuleItem(
            route = "machines",
            title = "کارکرد ماشین‌آلات و ترانشه",
            subtitle = "۱۰ نوع ماشین، ساعت مفید، توقف، متر طول، مترمکعب، سوخت و عکس",
            countText = "${fmt(state.machineLogs.count { it.mineId == mId && it.dateJalali == dateKey })} امروز",
            icon = Icons.Default.Construction,
            tint = NavyPrimary,
            tintBg = NavyContainer
        ),
        OpsModuleItem(
            route = "boreholes",
            title = "حفاری، گمانه‌ها و لاگ زمین‌شناسی",
            subtitle = "مختصات UTM، عمق تجمعی، قطر، سازند و لاگ چندبازه‌ای RQD و بازیابی",
            countText = "${fmt(state.boreholes.count { it.mineId == mId })} گمانه",
            icon = Icons.Default.Adjust,
            tint = StatusBlue,
            tintBg = StatusBlueSoft
        ),
        OpsModuleItem(
            route = "blasting",
            title = "سنگ‌شکافی و آتشباری",
            subtitle = "بلوک، تعداد چال، متراژ، حجم شکافته‌شده و بخش حساس مجوزدار",
            countText = if (state.canViewSensitiveBlasting) "${fmt(state.blastingLogs.count { it.mineId == mId })} رکورد (باز)" else "حفاظت‌شده با مجوز",
            icon = Icons.Default.WarningAmber,
            tint = StatusRed,
            tintBg = StatusRedSoft
        ),
        OpsModuleItem(
            route = "fuel",
            title = "مدیریت سوخت و مخزن",
            subtitle = "تحویل، مصرف، موجودی مخزن، محاسبه لیتر/ساعت و لیتر/مترمکعب",
            countText = "${fmt(state.fuelLogs.count { it.mineId == mId && it.dateJalali == dateKey })} امروز",
            icon = Icons.Default.LocalGasStation,
            tint = StatusAmber,
            tintBg = StatusAmberSoft
        ),
        OpsModuleItem(
            route = "attendance",
            title = "حضور و غیاب پرسنل",
            subtitle = "ثبت سریع گروهی، ۶ وضعیت حضور و محاسبه نفرات هر پیمانکار",
            countText = "${fmt(state.attendanceLogs.count { it.mineId == mId && it.dateJalali == dateKey })} ثبت امروز",
            icon = Icons.Default.Groups,
            tint = StatusGreen,
            tintBg = StatusGreenSoft
        ),
        OpsModuleItem(
            route = "coordinates",
            title = "مختصات UTM و نقشه عملیات",
            subtitle = "نمودار تعاملی UTM داخلی، تبدیل جغرافیایی، باز کردن در نقشه و خروجی CSV",
            countText = "${fmt(state.coordinatePoints.count { it.mineId == mId })} نقطه",
            icon = Icons.Default.Map,
            tint = StatusPurple,
            tintBg = StatusPurpleSoft
        )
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
                title = "ماژول‌های ثبت عملیات معدن",
                subtitle = "تاریخ فعال: ${state.selectedDate.toDisplay(p)}"
            )
        }
        items(modules) { item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(item.route) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(item.tintBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(item.icon, contentDescription = item.title, tint = item.tint, modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(color = item.tintBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                item.countText,
                                color = item.tint,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
