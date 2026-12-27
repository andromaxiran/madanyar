package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.util.JalaliDate
import com.example.util.PersianCalendar
import com.example.util.toPersianDigits

@Composable
fun JalaliDatePickerDialog(
    initialDate: JalaliDate,
    onSelect: (JalaliDate) -> Unit,
    onDismiss: () -> Unit
) {
    var displayYear by remember { mutableIntStateOf(initialDate.year) }
    var displayMonth by remember { mutableIntStateOf(initialDate.month) }
    val today = remember { PersianCalendar.today() }
    val daysCount = PersianCalendar.daysInMonth(displayYear, displayMonth)
    val startOffset = PersianCalendar.firstDayOfMonthOffset(displayYear, displayMonth)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "انتخاب تاریخ شمسی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = {
                        onSelect(today)
                        onDismiss()
                    }) {
                        Text("امروز", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                }

                // Month & year navigation
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = {
                            if (displayMonth == 1) {
                                displayMonth = 12
                                displayYear--
                            } else {
                                displayMonth--
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل")
                        }
                        Text(
                            text = "${PersianCalendar.monthName(displayMonth)} ${displayYear.toPersianDigits()}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = {
                            if (displayMonth == 12) {
                                displayMonth = 1
                                displayYear++
                            } else {
                                displayMonth++
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد")
                        }
                    }
                }

                // Weekday headers (Saturday -> Friday in RTL)
                Row(modifier = Modifier.fillMaxWidth()) {
                    PersianCalendar.weekDayShortNames.forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (d == "ج") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val totalCells = startOffset + daysCount
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    userScrollEnabled = false
                ) {
                    items(totalCells) { cell ->
                        if (cell < startOffset) {
                            Spacer(Modifier.size(40.dp))
                        } else {
                            val day = cell - startOffset + 1
                            val candidate = JalaliDate(displayYear, displayMonth, day)
                            val isSelected = candidate == initialDate
                            val isToday = candidate == today
                            Box(
                                modifier = Modifier
                                    .padding(2.dp)
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.secondary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable {
                                        onSelect(candidate)
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.toPersianDigits(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isSelected -> Color.White
                                        isToday -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("بستن") }
                }
            }
        }
    }
}
