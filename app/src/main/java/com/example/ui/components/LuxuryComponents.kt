package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalOujPalette
import com.example.util.JalaliCalendar
import com.example.util.PersianUtils

/**
 * Signature Rolls-Royce Charcoal/Marble Luxury Card with 1dp Champagne Gold border.
 */
@Composable
fun LuxuryCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    highlightBorder: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalOujPalette.current
    val borderColor = if (highlightBorder) palette.goldAccent else palette.goldBorder
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = palette.cardSurface),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (palette.isDark) 0.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Two-option Bespoke Segmented Control in Obsidian & Gold.
 */
@Composable
fun LuxurySegmentedToggle(
    firstLabel: String,
    secondLabel: String,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    firstTag: String,
    secondTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalOujPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.goldBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple(0, firstLabel, firstTag),
                Triple(1, secondLabel, secondTag)
            ).forEach { (idx, label, tag) ->
                val selected = selectedIndex == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) palette.goldAccent else Color.Transparent)
                        .clickable { onSelect(idx) }
                        .testTag(tag)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Global Top Bar featuring a subtle Rolls-Royce Starlight Headliner micro-dot Canvas,
 * App Title «پلنر تحصیلی اوج», Jalali Month/Year selector, and Dark/Light theme toggle.
 */
@Composable
fun StarlightTopBar(
    selectedYear: Int,
    selectedMonth: Int,
    isDarkTheme: Boolean,
    onOpenMonthPicker: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val palette = LocalOujPalette.current
    val starPositions = remember {
        listOf(
            Triple(0.06f, 0.25f, 1.3f),
            Triple(0.14f, 0.68f, 0.9f),
            Triple(0.22f, 0.18f, 1.6f),
            Triple(0.31f, 0.55f, 1.0f),
            Triple(0.39f, 0.28f, 0.8f),
            Triple(0.47f, 0.74f, 1.4f),
            Triple(0.54f, 0.22f, 1.1f),
            Triple(0.63f, 0.60f, 1.5f),
            Triple(0.71f, 0.30f, 0.9f),
            Triple(0.79f, 0.72f, 1.2f),
            Triple(0.86f, 0.24f, 1.6f),
            Triple(0.93f, 0.58f, 1.0f),
            Triple(0.18f, 0.82f, 0.8f),
            Triple(0.42f, 0.44f, 0.7f),
            Triple(0.67f, 0.16f, 1.0f),
            Triple(0.89f, 0.80f, 0.9f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.cardSurface,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        // Subtle Starlight Headliner Canvas
        Canvas(
            modifier = Modifier
                .matchParentSize()
        ) {
            val dotColor = palette.starlightDot
            starPositions.forEachIndexed { idx, (fx, fy, radiusDp) ->
                val alpha = if (idx % 3 == 0) 0.75f else if (idx % 2 == 0) 0.45f else 0.28f
                val r = radiusDp.dp.toPx()
                val center = Offset(size.width * fx, size.height * fy)
                if (idx % 4 == 0) {
                    drawCircle(
                        color = dotColor.copy(alpha = alpha * 0.25f),
                        radius = r * 2.6f,
                        center = center
                    )
                }
                drawCircle(
                    color = dotColor.copy(alpha = alpha),
                    radius = r,
                    center = center
                )
            }
            // Bottom bespoke champagne hairline
            drawLine(
                color = palette.dividerHairline,
                start = Offset(0f, size.height - 1f),
                end = Offset(size.width, size.height - 1f),
                strokeWidth = 1.dp.toPx()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // App Title & Subtle Tagline
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "پلنر تحصیلی اوج",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.goldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "آرشیو ${JalaliCalendar.formatMonthYear(selectedYear, selectedMonth)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Jalali Month/Year Selector Pill
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenMonthPicker)
                    .testTag("jalali_month_selector_button"),
                shape = RoundedCornerShape(14.dp),
                color = palette.goldSubtleBg,
                border = BorderStroke(1.dp, palette.goldBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = "انتخاب ماه و سال شمسی",
                        tint = palette.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = JalaliCalendar.formatMonthYear(selectedYear, selectedMonth),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Dark / Light Theme Toggle
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(1.dp, palette.goldBorder, CircleShape)
                    .background(palette.cardSurface.copy(alpha = 0.7f))
                    .testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = if (isDarkTheme) "تغییر به تم روشن مرمر" else "تغییر به تم تاریک اوبسیدین",
                    tint = palette.goldAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Luxury Jalali (Solar Hijri) Month & Year Picker Dialog.
 */
@Composable
fun JalaliMonthPickerDialog(
    currentYear: Int,
    currentMonth: Int,
    onDismiss: () -> Unit,
    onConfirm: (year: Int, month: Int) -> Unit
) {
    val palette = LocalOujPalette.current
    var pickedYear by remember(currentYear) { mutableIntStateOf(currentYear) }
    var pickedMonth by remember(currentMonth) { mutableIntStateOf(currentMonth) }
    val monthNames = remember { JalaliCalendar.allMonthNames() }
    val today = remember { JalaliCalendar.today() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface,
        titleContentColor = palette.goldAccent,
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "انتخاب ماه و سال شمسی",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.goldAccent
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "هر ماه آرشیو مستقل عادت‌ها، مطالعه و آزمون دارد",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Year Selector Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.elevatedSurface)
                        .border(1.dp, palette.goldBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { pickedYear = (pickedYear - 1).coerceAtLeast(1350) },
                        modifier = Modifier.testTag("jalali_prev_year_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "سال قبل",
                            tint = palette.goldAccent
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "سال ${PersianUtils.formatPersianInt(pickedYear)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val leapLabel = if (JalaliCalendar.isJalaliLeapYear(pickedYear)) {
                            "کبیسه (اسفند ۳۰ روزه)"
                        } else {
                            "عادی (اسفند ۲۹ روزه)"
                        }
                        Text(
                            text = leapLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedText
                        )
                    }
                    IconButton(
                        onClick = { pickedYear = (pickedYear + 1).coerceAtMost(1500) },
                        modifier = Modifier.testTag("jalali_next_year_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "سال بعد",
                            tint = palette.goldAccent
                        )
                    }
                }

                // 4x3 Month Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 3) {
                                val m = row * 3 + col + 1
                                val isSelected = pickedMonth == m
                                val daysCount = JalaliCalendar.daysInMonth(pickedYear, m)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { pickedMonth = m }
                                        .testTag("jalali_month_option_$m"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) palette.goldAccent else palette.elevatedSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) palette.goldAccent else palette.goldBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = monthNames[m - 1],
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "${PersianUtils.formatPersianInt(daysCount)} روز",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                            } else {
                                                palette.mutedText
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        onConfirm(today.year, today.month)
                    },
                    modifier = Modifier.testTag("jalali_jump_today_button")
                ) {
                    Text("ماه جاری", color = palette.goldSoft)
                }
                TextButton(onClick = onDismiss) {
                    Text("انصراف", color = palette.mutedText)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(pickedYear, pickedMonth) },
                modifier = Modifier.testTag("jalali_confirm_month_button")
            ) {
                Text("تأیید", color = palette.goldAccent, fontWeight = FontWeight.Bold)
            }
        }
    )
}
