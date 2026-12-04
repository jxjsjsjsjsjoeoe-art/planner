package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HabitItem
import com.example.data.MonthlyArchive
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxurySegmentedToggle
import com.example.ui.theme.LocalOujPalette
import com.example.util.JalaliCalendar
import com.example.util.PersianUtils

@Composable
fun HabitsScreen(
    archive: MonthlyArchive,
    defaultTodayDay: Int,
    onToggleHabitDay: (habitId: String, day: Int) -> Unit,
    onRenameHabit: (habitId: String, newTitle: String) -> Unit
) {
    val palette = LocalOujPalette.current
    var viewMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Daily Checklist, 1 = 31-Day Matrix
    var editingHabit by remember { mutableStateOf<HabitItem?>(null) }

    val daysInMonth = JalaliCalendar.daysInMonth(archive.year, archive.month)
    val today = remember { JalaliCalendar.today() }
    val highlightTodayDay = if (today.year == archive.year && today.month == archive.month) {
        today.day.coerceIn(1, daysInMonth)
    } else {
        defaultTodayDay.coerceIn(1, daysInMonth)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LuxurySegmentedToggle(
                firstLabel = "چک‌لیست روزانه",
                secondLabel = "ماتریس ۳۱ روزه",
                selectedIndex = viewMode,
                onSelect = { viewMode = it },
                firstTag = "habits_tab_daily",
                secondTag = "habits_tab_matrix"
            )

            if (viewMode == 0) {
                DailyHabitsChecklistView(
                    archive = archive,
                    activeDay = highlightTodayDay,
                    daysInMonth = daysInMonth,
                    onToggleHabit = { habitId -> onToggleHabitDay(habitId, highlightTodayDay) },
                    onEditHabit = { editingHabit = it }
                )
            } else {
                HabitsMatrix31View(
                    archive = archive,
                    daysInMonth = daysInMonth,
                    highlightTodayDay = highlightTodayDay,
                    onToggleHabitDay = onToggleHabitDay,
                    onEditHabit = { editingHabit = it }
                )
            }
        }
    }

    editingHabit?.let { habit ->
        var text by remember(habit.id) { mutableStateOf(habit.title) }
        AlertDialog(
            onDismissRequest = { editingHabit = null },
            containerColor = palette.cardSurface,
            title = {
                Text(
                    text = "ویرایش عنوان عادت",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.goldAccent
                )
            },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("نام عادت") },
                    singleLine = true,
                    colors = luxuryFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_habit_input")
                )
            },
            dismissButton = {
                TextButton(onClick = { editingHabit = null }) {
                    Text("انصراف", color = palette.mutedText)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameHabit(habit.id, text)
                        editingHabit = null
                    },
                    modifier = Modifier.testTag("confirm_rename_habit_button")
                ) {
                    Text("ذخیره", color = palette.goldAccent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun DailyHabitsChecklistView(
    archive: MonthlyArchive,
    activeDay: Int,
    daysInMonth: Int,
    onToggleHabit: (String) -> Unit,
    onEditHabit: (HabitItem) -> Unit
) {
    val palette = LocalOujPalette.current
    val completedToday = archive.habits.count { activeDay in it.completedDays }
    val totalHabits = archive.habits.size.coerceAtLeast(1)
    val todayRatio = PersianUtils.safeRatio(completedToday.toDouble(), totalHabits.toDouble())
    val todayPercent = PersianUtils.safePercentInt(completedToday.toDouble(), totalHabits.toDouble())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "daily_summary") {
            LuxuryCard(highlightBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "چک‌لیست روز ${PersianUtils.formatPersianInt(activeDay)} ${JalaliCalendar.monthName(archive.month)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.goldAccent
                        )
                        Text(
                            text = "${PersianUtils.formatPersianInt(completedToday)} از ${PersianUtils.formatPersianInt(archive.habits.size)} عادت انجام شده",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText
                        )
                    }
                    Text(
                        text = "${PersianUtils.formatPersianInt(todayPercent)}٪",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (todayPercent >= 80) palette.emerald else palette.goldAccent
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { todayRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = if (todayPercent >= 80) palette.emerald else palette.goldAccent,
                    trackColor = palette.elevatedSurface,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        itemsIndexed(archive.habits, key = { _, item -> item.id }) { index, habit ->
            val checked = activeDay in habit.completedDays
            val streak = habit.bestStreak(daysInMonth)
            val monthPercent = PersianUtils.safePercentInt(
                habit.completedDays.count { it in 1..daysInMonth }.toDouble(),
                daysInMonth.toDouble()
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onToggleHabit(habit.id) }
                    .testTag("daily_habit_row_${index + 1}"),
                shape = RoundedCornerShape(16.dp),
                color = if (checked) palette.goldSubtleBg else palette.cardSurface,
                border = BorderStroke(
                    1.dp,
                    if (checked) palette.goldAccent else palette.goldBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Gold one-tap checkbox (48dp touch area)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleHabit(habit.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (checked) palette.goldAccent else palette.elevatedSurface)
                                .border(
                                    1.5.dp,
                                    if (checked) palette.goldAccent else palette.goldBorder,
                                    RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (checked) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "تکمیل شده",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = PersianUtils.formatPersianInt(index + 1),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (checked) palette.goldSoft else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ماهانه: ${PersianUtils.formatPersianInt(monthPercent)}٪",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedText
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "تداوم",
                                    tint = if (streak > 0) palette.amber else palette.mutedText.copy(alpha = 0.5f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "تداوم ${PersianUtils.formatPersianInt(streak)} روز",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (streak > 0) palette.amber else palette.mutedText
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onEditHabit(habit) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_habit_button_${index + 1}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "ویرایش عادت",
                            tint = palette.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitsMatrix31View(
    archive: MonthlyArchive,
    daysInMonth: Int,
    highlightTodayDay: Int,
    onToggleHabitDay: (habitId: String, day: Int) -> Unit,
    onEditHabit: (HabitItem) -> Unit
) {
    val palette = LocalOujPalette.current
    var selectedWeek by rememberSaveable { mutableIntStateOf(0) } // 0 = All, 1..5 = Weeks 1..5
    val horizontalScrollState = rememberScrollState()

    val weekOptions = remember(daysInMonth) {
        buildList {
            add(0 to "همه (${PersianUtils.formatPersianInt(daysInMonth)} روز)")
            add(1 to "هفته ۱")
            add(2 to "هفته ۲")
            add(3 to "هفته ۳")
            add(4 to "هفته ۴")
            if (daysInMonth > 28) {
                add(5 to "هفته ۵")
            }
        }
    }

    val visibleDays = remember(selectedWeek, daysInMonth) {
        when (selectedWeek) {
            1 -> (1..7).toList()
            2 -> (8..14).toList()
            3 -> (15..21).toList()
            4 -> (22..28).toList()
            5 -> if (daysInMonth >= 29) (29..daysInMonth).toList() else (1..daysInMonth).toList()
            else -> (1..daysInMonth).toList()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Week 1-5 Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            weekOptions.forEach { (weekIdx, label) ->
                val active = selectedWeek == weekIdx
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedWeek = weekIdx }
                        .testTag("matrix_week_chip_$weekIdx"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) palette.goldAccent else palette.cardSurface,
                    border = BorderStroke(1.dp, if (active) palette.goldAccent else palette.goldBorder)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Scrollable 31-Day Matrix Card
        LuxuryCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("habits_31_matrix_card"),
            contentPadding = PaddingValues(10.dp)
        ) {
            // Sticky Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.width(138.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "عادت / درصد و تداوم",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldAccent
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    visibleDays.forEach { day ->
                        val isToday = day == highlightTodayDay
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isToday) palette.goldAccent else palette.elevatedSurface)
                                .border(
                                    1.dp,
                                    if (isToday) palette.goldAccent else palette.goldBorder,
                                    RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = PersianUtils.formatPersianInt(day),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.dividerHairline)

            // Habit Rows
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(archive.habits, key = { _, h -> h.id }) { index, habit ->
                    val percent = PersianUtils.safePercentInt(
                        habit.completedDays.count { it in 1..daysInMonth }.toDouble(),
                        daysInMonth.toDouble()
                    )
                    val streak = habit.bestStreak(daysInMonth)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Leading Habit Info Column
                        Column(
                            modifier = Modifier
                                .width(138.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onEditHabit(habit) }
                                .padding(end = 6.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Text(
                                text = "${PersianUtils.formatPersianInt(index + 1)}. ${habit.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${PersianUtils.formatPersianInt(percent)}٪ • تداوم ${PersianUtils.formatPersianInt(streak)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (percent >= 70) palette.emerald else palette.goldSoft,
                                maxLines = 1
                            )
                        }

                        // Horizontally Scrollable Day Cells (>=44dp visual box, >=48dp touch area)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(horizontalScrollState),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            visibleDays.forEach { day ->
                                val isDone = day in habit.completedDays
                                val isToday = day == highlightTodayDay
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isDone -> palette.goldAccent
                                                isToday -> palette.goldSubtleBg
                                                else -> palette.elevatedSurface
                                            }
                                        )
                                        .border(
                                            width = if (isToday) 1.5.dp else 1.dp,
                                            color = when {
                                                isDone -> palette.goldAccent
                                                isToday -> palette.goldAccent
                                                else -> palette.goldBorder.copy(alpha = 0.45f)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onToggleHabitDay(habit.id, day) }
                                        .testTag("matrix_cell_${habit.id}_$day"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "تکمیل روز ${PersianUtils.formatPersianInt(day)}",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else if (isToday) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(palette.goldAccent.copy(alpha = 0.65f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
