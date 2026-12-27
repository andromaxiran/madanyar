package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CoordinatePointEntity
import com.example.data.model.OperationCategory
import com.example.ui.components.*
import com.example.ui.state.MadanUiState
import com.example.ui.theme.*
import com.example.util.FileHelper
import com.example.util.formatDecimal
import com.example.util.parseLocalizedDouble
import com.example.util.parseLocalizedInt
import kotlin.math.hypot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoordinatesMapScreen(
    state: MadanUiState,
    onBack: () -> Unit,
    onSave: (CoordinatePointEntity) -> Unit,
    onDelete: (CoordinatePointEntity) -> Unit,
    onExportCsv: () -> Unit
) {
    val context = LocalContext.current
    val p = state.preferences.persianDigits
    val activeMineId = state.activeMineId
    val points = remember(state.coordinatePoints, activeMineId) {
        state.coordinatePoints.filter { activeMineId == 0L || it.mineId == activeMineId }
    }
    var selectedPoint by remember(points) { mutableStateOf(points.firstOrNull()) }
    var editing by remember { mutableStateOf<CoordinatePointEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<CoordinatePointEntity?>(null) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مختصات UTM و نقشه عملیات", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    IconButton(onClick = onExportCsv) {
                        Icon(Icons.Default.FileDownload, contentDescription = "خروجی CSV")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.AddLocationAlt, contentDescription = null) },
                text = { Text("ثبت نقطه") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Interactive offline UTM plot canvas
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = NavyDark,
                    border = BorderStroke(1.dp, NavyLight)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("نمودار تعاملی UTM (آفلاین)", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row {
                                IconButton(onClick = { zoom = (zoom * 1.25f).coerceAtMost(4f) }) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = "بزرگ‌نمایی", tint = Color.White)
                                }
                                IconButton(onClick = { zoom = 1f; pan = Offset.Zero }) {
                                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "بازنشانی نما", tint = Color.White)
                                }
                            }
                        }

                        if (points.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("برای نمایش نقاط روی نمودار UTM حداقل یک نقطه ثبت کنید.", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            val minE = points.minOf { it.utmEasting }
                            val maxE = points.maxOf { it.utmEasting }.let { if (it - minE < 50) minE + 500 else it }
                            val minN = points.minOf { it.utmNorthing }
                            val maxN = points.maxOf { it.utmNorthing }.let { if (it - minN < 50) minN + 500 else it }
                            val padE = (maxE - minE) * 0.15
                            val padN = (maxN - minN) * 0.15
                            val rangeE = (maxE - minE + 2 * padE).coerceAtLeast(1.0)
                            val rangeN = (maxN - minN + 2 * padN).coerceAtLeast(1.0)

                            var canvasSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize(1, 1)) }

                            fun project(pt: CoordinatePointEntity, w: Float, h: Float): Offset {
                                val nx = ((pt.utmEasting - (minE - padE)) / rangeE).toFloat()
                                val ny = 1f - ((pt.utmNorthing - (minN - padN)) / rangeN).toFloat()
                                val cx = w / 2f
                                val cy = h / 2f
                                return Offset(
                                    x = (nx * w - cx) * zoom + cx + pan.x,
                                    y = (ny * h - cy) * zoom + cy + pan.y
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0A192F))
                                    .pointerInput(points, zoom, pan) {
                                        detectTransformGestures { _, panChange, zoomChange, _ ->
                                            zoom = (zoom * zoomChange).coerceIn(0.6f, 5f)
                                            pan += panChange
                                        }
                                    }
                                    .pointerInput(points, zoom, pan) {
                                        detectTapGestures { tap ->
                                            val nearest = points.minByOrNull { pt ->
                                                val pos = project(pt, size.width.toFloat(), size.height.toFloat())
                                                hypot(pos.x - tap.x, pos.y - tap.y)
                                            }
                                            if (nearest != null) {
                                                val pos = project(nearest, size.width.toFloat(), size.height.toFloat())
                                                if (hypot(pos.x - tap.x, pos.y - tap.y) < 60f) {
                                                    selectedPoint = nearest
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    canvasSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())
                                    val gridColor = Color.White.copy(alpha = 0.12f)
                                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                    for (i in 1..4) {
                                        val gx = size.width * (i / 5f)
                                        val gy = size.height * (i / 5f)
                                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f, pathEffect = dash)
                                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f, pathEffect = dash)
                                    }
                                    points.forEach { pt ->
                                        val pos = project(pt, size.width, size.height)
                                        val catColor = categoryColor(OperationCategory.fromName(pt.operationType))
                                        val isSel = selectedPoint?.id == pt.id
                                        if (isSel) {
                                            drawCircle(catColor.copy(alpha = 0.35f), radius = 20f, center = pos)
                                        }
                                        drawCircle(catColor, radius = if (isSel) 10f else 7f, center = pos)
                                        drawCircle(Color.White, radius = if (isSel) 4f else 2.5f, center = pos)
                                    }
                                }
                                Text(
                                    "شمال ↑   (لمس نقطه برای جزئیات)",
                                    color = Color.White.copy(alpha = 0.65f),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                                )
                            }
                        }

                        selectedPoint?.let { sp ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.1f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sp.areaName, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(
                                            "E: ${formatDecimal(sp.utmEasting, 0, p)}  |  N: ${formatDecimal(sp.utmNorthing, 0, p)}  |  Z: ${sp.utmZone}N",
                                            color = Color.White.copy(alpha = 0.85f),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        if (sp.latitude != 0.0 && sp.longitude != 0.0) {
                                            Text(
                                                "Lat: ${formatDecimal(sp.latitude, 5, false)} , Lng: ${formatDecimal(sp.longitude, 5, false)}",
                                                color = OrangeBright,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                    if (sp.latitude != 0.0 && sp.longitude != 0.0) {
                                        Button(
                                            onClick = { FileHelper.openInMaps(context, sp.latitude, sp.longitude, sp.areaName) },
                                            colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("نقشه")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (points.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Map,
                        title = "نقطه مختصاتی ثبت نشده است",
                        description = "مختصات UTM گمانه‌ها، ترانشه‌ها، بلوک‌های آتشباری و جاده‌ها را ثبت کنید تا روی نمودار و نقشه گوشی نمایش داده شوند.",
                        primaryButtonLabel = "ثبت اولین نقطه",
                        onPrimaryClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(points, key = { it.id }) { pt ->
                    val cat = OperationCategory.fromName(pt.operationType)
                    val color = categoryColor(cat)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPoint = pt },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (selectedPoint?.id == pt.id) 1.5.dp else 1.dp,
                            if (selectedPoint?.id == pt.id) color else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(cat.label, Color.White, color)
                                    Text(pt.areaName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("UTM ${pt.utmZone}N  |  E ${formatDecimal(pt.utmEasting, 0, p)}  |  N ${formatDecimal(pt.utmNorthing, 0, p)}  |  ارتفاع ${formatDecimal(pt.elevation, 0, p)}م", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row {
                                if (pt.latitude != 0.0 && pt.longitude != 0.0) {
                                    IconButton(onClick = { FileHelper.openInMaps(context, pt.latitude, pt.longitude, pt.areaName) }) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = "باز کردن در نقشه", tint = StatusGreen)
                                    }
                                }
                                IconButton(onClick = { editing = pt; showEditor = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = NavyPrimary)
                                }
                                IconButton(onClick = { deleteTarget = pt }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = StatusRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        CoordinateEditorDialog(
            state = state,
            initial = editing,
            onSave = { onSave(it); showEditor = false },
            onDismiss = { showEditor = false }
        )
    }

    deleteTarget?.let { t ->
        DeleteConfirmDialog(
            title = "حذف نقطه مختصات",
            message = "آیا از حذف نقطه «${t.areaName}» مطمئن هستید؟",
            onConfirm = { onDelete(t); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

private fun categoryColor(cat: OperationCategory): Color = when (cat) {
    OperationCategory.DRILLING -> StatusBlue
    OperationCategory.TRENCHING -> OrangeAccent
    OperationCategory.ROAD_BUILDING -> StatusAmber
    OperationCategory.BLASTING -> StatusRed
    OperationCategory.EXCAVATION -> StatusPurple
    OperationCategory.SURVEY -> StatusGreen
}

@Composable
private fun CoordinateEditorDialog(
    state: MadanUiState,
    initial: CoordinatePointEntity?,
    onSave: (CoordinatePointEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var areaName by remember { mutableStateOf(initial?.areaName ?: "") }
    var opType by remember { mutableStateOf(OperationCategory.fromName(initial?.operationType ?: OperationCategory.DRILLING.name)) }
    var refCode by remember { mutableStateOf(initial?.referenceCode ?: "") }
    var zone by remember { mutableStateOf((initial?.utmZone ?: state.activeMine?.defaultUtmZone ?: 40).toString()) }
    var easting by remember { mutableStateOf(initial?.utmEasting?.takeIf { it > 0 }?.toString() ?: "") }
    var northing by remember { mutableStateOf(initial?.utmNorthing?.takeIf { it > 0 }?.toString() ?: "") }
    var lat by remember { mutableStateOf(initial?.latitude?.takeIf { it != 0.0 }?.toString() ?: "") }
    var lng by remember { mutableStateOf(initial?.longitude?.takeIf { it != 0.0 }?.toString() ?: "") }
    var elevation by remember { mutableStateOf(initial?.elevation?.takeIf { it > 0 }?.toString() ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().heightIn(max = 650.dp)) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (initial == null) "ثبت مختصات نقطه عملیاتی" else "ویرایش مختصات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = areaName, onValueChange = { areaName = it }, label = { Text("نام محدوده *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownStringField(
                        label = "نوع عملیات",
                        selected = opType.label,
                        options = OperationCategory.entries.map { it.label },
                        onSelected = { lbl -> opType = OperationCategory.entries.first { it.label == lbl } },
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(value = refCode, onValueChange = { refCode = it }, label = { Text("کد گمانه/ترانشه") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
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
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("انصراف") }
                    Button(
                        onClick = {
                            onSave(
                                CoordinatePointEntity(
                                    id = initial?.id ?: 0L,
                                    mineId = initial?.mineId ?: state.activeMineId,
                                    areaName = areaName.trim(),
                                    operationType = opType.name,
                                    referenceCode = refCode.trim(),
                                    utmZone = zone.parseLocalizedInt().takeIf { it in 1..60 } ?: 40,
                                    utmEasting = easting.parseLocalizedDouble(),
                                    utmNorthing = northing.parseLocalizedDouble(),
                                    latitude = lat.parseLocalizedDouble(),
                                    longitude = lng.parseLocalizedDouble(),
                                    elevation = elevation.parseLocalizedDouble(),
                                    notes = notes.trim(),
                                    dateJalali = initial?.dateJalali ?: state.dateKey
                                )
                            )
                        },
                        enabled = areaName.isNotBlank() && ((easting.isNotBlank() && northing.isNotBlank()) || (lat.isNotBlank() && lng.isNotBlank())),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("ذخیره") }
                }
            }
        }
    }
}
