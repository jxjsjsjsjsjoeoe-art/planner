package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CourseItem
import com.example.data.CourseProgressMode
import com.example.data.ExamScoreType
import com.example.data.ExamStatus
import com.example.data.MockExam
import com.example.data.MonthlyArchive
import com.example.ui.components.EpisodesModalBottomSheet
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxurySegmentedToggle
import com.example.ui.theme.LocalOujPalette
import com.example.util.JalaliCalendar
import com.example.util.PersianUtils

@Composable
fun CoursesExamsScreen(
    archive: MonthlyArchive,
    onAddCourse: (title: String, targetHours: String, mode: CourseProgressMode) -> Unit,
    onUpdateCourse: (id: String, title: String, targetHours: String, studiedHours: String, mode: CourseProgressMode) -> Unit,
    onDeleteCourse: (id: String) -> Unit,
    onToggleCourseProgressMode: (id: String) -> Unit,
    onStartTimerForCourse: (id: String) -> Unit,
    onBulkGenerateEpisodes: (courseId: String, count: String, prefix: String) -> Unit,
    onToggleEpisode: (courseId: String, episodeId: String) -> Unit,
    onRenameEpisode: (courseId: String, episodeId: String, newTitle: String) -> Unit,
    onDeleteEpisode: (courseId: String, episodeId: String) -> Unit,
    onSaveMockExam: (
        existingId: String?,
        name: String,
        date: String,
        scoreType: ExamScoreType,
        target: String,
        actual: String,
        notes: String
    ) -> Unit,
    onDeleteMockExam: (examId: String) -> Unit
) {
    var selectedSegment by rememberSaveable { mutableIntStateOf(0) } // 0 = Courses, 1 = Mock Exams
    var activeEpisodesCourseId by remember { mutableStateOf<String?>(null) }
    var showCourseDialog by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<CourseItem?>(null) }

    var showExamDialog by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<MockExam?>(null) }

    val activeEpisodesCourse = archive.courses.firstOrNull { it.id == activeEpisodesCourseId }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LuxurySegmentedToggle(
                firstLabel = "مدیریت دوره‌ها و دروس",
                secondLabel = "کارنامه آزمون‌ها",
                selectedIndex = selectedSegment,
                onSelect = { selectedSegment = it },
                firstTag = "courses_exams_tab_courses",
                secondTag = "courses_exams_tab_exams"
            )

            if (selectedSegment == 0) {
                CoursesListSection(
                    courses = archive.courses,
                    onAddClick = {
                        editingCourse = null
                        showCourseDialog = true
                    },
                    onEditClick = { course ->
                        editingCourse = course
                        showCourseDialog = true
                    },
                    onDeleteClick = onDeleteCourse,
                    onToggleProgressMode = onToggleCourseProgressMode,
                    onStartTimer = onStartTimerForCourse,
                    onOpenEpisodes = { activeEpisodesCourseId = it.id }
                )
            } else {
                MockExamsSection(
                    exams = archive.mockExams,
                    onAddClick = {
                        editingExam = null
                        showExamDialog = true
                    },
                    onEditClick = { exam ->
                        editingExam = exam
                        showExamDialog = true
                    },
                    onDeleteClick = onDeleteMockExam
                )
            }
        }
    }

    if (activeEpisodesCourse != null) {
        EpisodesModalBottomSheet(
            course = activeEpisodesCourse,
            onDismiss = { activeEpisodesCourseId = null },
            onToggleProgressMode = { onToggleCourseProgressMode(activeEpisodesCourse.id) },
            onBulkGenerate = { count, prefix ->
                onBulkGenerateEpisodes(activeEpisodesCourse.id, count, prefix)
            },
            onToggleEpisode = { epId -> onToggleEpisode(activeEpisodesCourse.id, epId) },
            onRenameEpisode = { epId, title -> onRenameEpisode(activeEpisodesCourse.id, epId, title) },
            onDeleteEpisode = { epId -> onDeleteEpisode(activeEpisodesCourse.id, epId) }
        )
    }

    if (showCourseDialog) {
        CourseEditorDialog(
            existing = editingCourse,
            onDismiss = { showCourseDialog = false },
            onConfirm = { title, target, studied, mode ->
                val ex = editingCourse
                if (ex == null) {
                    onAddCourse(title, target, mode)
                } else {
                    onUpdateCourse(ex.id, title, target, studied, mode)
                }
                showCourseDialog = false
            }
        )
    }

    if (showExamDialog) {
        MockExamEditorDialog(
            existing = editingExam,
            onDismiss = { showExamDialog = false },
            onConfirm = { name, date, type, target, actual, notes ->
                onSaveMockExam(editingExam?.id, name, date, type, target, actual, notes)
                showExamDialog = false
            }
        )
    }
}

@Composable
private fun CoursesListSection(
    courses: List<CourseItem>,
    onAddClick: () -> Unit,
    onEditClick: (CourseItem) -> Unit,
    onDeleteClick: (String) -> Unit,
    onToggleProgressMode: (String) -> Unit,
    onStartTimer: (String) -> Unit,
    onOpenEpisodes: (CourseItem) -> Unit
) {
    val palette = LocalOujPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "add_course_header") {
            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.goldAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_course_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "افزودن دوره جدید", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("افزودن دوره یا درس جدید", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (courses.isEmpty()) {
            item(key = "empty_courses") {
                LuxuryCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = palette.goldAccent,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "هنوز درسی اضافه نشده است",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else {
            items(courses, key = { it.id }) { course ->
                CourseLuxuryCard(
                    course = course,
                    onEdit = { onEditClick(course) },
                    onDelete = { onDeleteClick(course.id) },
                    onToggleProgressMode = { onToggleProgressMode(course.id) },
                    onStartTimer = { onStartTimer(course.id) },
                    onOpenEpisodes = { onOpenEpisodes(course) }
                )
            }
        }
    }
}

@Composable
private fun CourseLuxuryCard(
    course: CourseItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleProgressMode: () -> Unit,
    onStartTimer: () -> Unit,
    onOpenEpisodes: () -> Unit
) {
    val palette = LocalOujPalette.current
    val percentInt = (course.progressRatio * 100f).toInt().coerceIn(0, 100)

    LuxuryCard(modifier = Modifier.testTag("course_card_${course.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Episode Badge (e.g. ۰/۱۰ قسمت)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.goldSubtleBg,
                        border = BorderStroke(1.dp, palette.goldBorder)
                    ) {
                        Text(
                            text = "${PersianUtils.formatPersianInt(course.completedEpisodesCount)}/${PersianUtils.formatPersianInt(course.totalEpisodesCount)} قسمت",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.goldAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Toggleable Progress Basis Pill
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleProgressMode)
                            .testTag("course_mode_toggle_${course.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = palette.elevatedSurface,
                        border = BorderStroke(1.dp, palette.goldBorder)
                    ) {
                        Text(
                            text = "پیشرفت: ${course.progressMode.persianLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "ویرایش دوره",
                        tint = palette.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "حذف دوره",
                        tint = palette.crimson.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Progress Bar + Percentage
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "مطالعه‌شده: ${PersianUtils.formatPersianDecimal(course.studiedHours, 1)} ساعت",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "باقی‌مانده: ${PersianUtils.formatPersianDecimal(course.remainingHours, 1)} ساعت",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText
            )
            Text(
                text = "${PersianUtils.formatPersianInt(percentInt)}٪",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (percentInt >= 100) palette.emerald else palette.goldAccent
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { course.progressRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = if (percentInt >= 100) palette.emerald else palette.goldAccent,
            trackColor = palette.elevatedSurface,
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onStartTimer,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.goldAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("start_timer_course_${course.id}")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "شروع تایمر", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("شروع تایمر", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onOpenEpisodes,
                border = BorderStroke(1.dp, palette.goldAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("open_episodes_${course.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.ListAlt,
                    contentDescription = "سرفصل‌ها",
                    tint = palette.goldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("سرفصل‌ها", style = MaterialTheme.typography.labelLarge, color = palette.goldAccent)
            }
        }
    }
}

@Composable
private fun MockExamsSection(
    exams: List<MockExam>,
    onAddClick: () -> Unit,
    onEditClick: (MockExam) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    val palette = LocalOujPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "add_exam_header") {
            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.goldAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_mock_exam_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "ثبت آزمون جدید", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ثبت کارنامه آزمون جدید", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (exams.isEmpty()) {
            item(key = "empty_exams") {
                LuxuryCard(highlightBorder = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Assignment,
                            contentDescription = null,
                            tint = palette.goldAccent,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "هنوز آزمونی در این ماه ثبت نشده است",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "تراز، درصد یا نمره آزمون‌های آزمایشی خود را ثبت کنید تا اختلاف با هدف و روند پیشرفت ترسیم شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText
                        )
                    }
                }
            }
        } else {
            items(exams, key = { it.id }) { exam ->
                MockExamCard(
                    exam = exam,
                    onEdit = { onEditClick(exam) },
                    onDelete = { onDeleteClick(exam.id) }
                )
            }
        }
    }
}

@Composable
private fun MockExamCard(
    exam: MockExam,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalOujPalette.current
    var notesExpanded by remember(exam.id) { mutableStateOf(false) }

    val (badgeColor, badgeBg) = when (exam.status) {
        ExamStatus.ABOVE_TARGET -> palette.emerald to palette.emeraldBg
        ExamStatus.NEAR_TARGET -> palette.amber to palette.amberBg
        ExamStatus.NEEDS_RECOVERY -> palette.crimson to palette.crimsonBg
    }
    val deltaColor = when {
        exam.delta >= 0.0 -> palette.emerald
        else -> palette.crimson
    }
    val decimals = if (exam.scoreType == ExamScoreType.TARAZ) 0 else 1

    LuxuryCard(modifier = Modifier.testTag("exam_card_${exam.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exam.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = PersianUtils.toPersianDigits(exam.jalaliDate),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.mutedText
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.elevatedSurface,
                        border = BorderStroke(1.dp, palette.goldBorder)
                    ) {
                        Text(
                            text = exam.scoreType.persianLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.goldAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Status Badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeBg,
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = exam.status.persianLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Target vs Actual vs Delta Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("هدف", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                Text(
                    text = PersianUtils.formatPersianDecimal(exam.targetScore, decimals),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("نمره واقعی", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                Text(
                    text = PersianUtils.formatPersianDecimal(exam.actualScore, decimals),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.goldAccent
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("اختلاف", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                Text(
                    text = PersianUtils.formatSignedDelta(exam.delta, decimals),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = deltaColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = palette.dividerHairline)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { notesExpanded = !notesExpanded }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (notesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = "مشاهده یادداشت",
                    tint = palette.goldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (exam.notes.isBlank()) "بدون یادداشت" else "یادداشت و تحلیل آزمون",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.goldAccent
                )
            }

            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = "ویرایش آزمون", tint = palette.mutedText, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف آزمون", tint = palette.crimson.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                }
            }
        }

        AnimatedVisibility(visible = notesExpanded) {
            Text(
                text = exam.notes.ifBlank { "برای ثبت نقاط قوت و ضعف این آزمون، دکمه ویرایش را لمس کنید." },
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun CourseEditorDialog(
    existing: CourseItem?,
    onDismiss: () -> Unit,
    onConfirm: (title: String, target: String, studied: String, mode: CourseProgressMode) -> Unit
) {
    val palette = LocalOujPalette.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var target by remember {
        mutableStateOf(
            if (existing != null) PersianUtils.formatPersianDecimal(existing.targetHours, 1) else "۳۰"
        )
    }
    var studied by remember {
        mutableStateOf(
            if (existing != null) PersianUtils.formatPersianDecimal(existing.studiedHours, 1) else "۰"
        )
    }
    var progressMode by remember { mutableStateOf(existing?.progressMode ?: CourseProgressMode.HOURS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface,
        title = {
            Text(
                text = if (existing == null) "افزودن دوره یا درس جدید" else "ویرایش دوره",
                color = palette.goldAccent
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("نام دوره یا درس") },
                    singleLine = true,
                    colors = luxuryFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("ساعت هدف کل") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = luxuryFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (existing != null) {
                    OutlinedTextField(
                        value = studied,
                        onValueChange = { studied = it },
                        label = { Text("ساعت مطالعه‌شده") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = luxuryFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("مبنای محاسبه پیشرفت:", style = MaterialTheme.typography.labelMedium, color = palette.mutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CourseProgressMode.entries.forEach { mode ->
                        val active = progressMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { progressMode = mode },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) palette.goldAccent else palette.elevatedSurface,
                            border = BorderStroke(1.dp, if (active) palette.goldAccent else palette.goldBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.persianLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = palette.mutedText) }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, target, studied, progressMode) },
                enabled = title.isNotBlank()
            ) {
                Text("ذخیره", color = palette.goldAccent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun MockExamEditorDialog(
    existing: MockExam?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, date: String, type: ExamScoreType, target: String, actual: String, notes: String) -> Unit
) {
    val palette = LocalOujPalette.current
    val defaultDate = remember { JalaliCalendar.formatShortDate(JalaliCalendar.today()) }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var date by remember { mutableStateOf(existing?.jalaliDate ?: defaultDate) }
    var scoreType by remember { mutableStateOf(existing?.scoreType ?: ExamScoreType.TARAZ) }
    var target by remember {
        mutableStateOf(
            if (existing != null) PersianUtils.formatPersianDecimal(existing.targetScore, 1) else ""
        )
    }
    var actual by remember {
        mutableStateOf(
            if (existing != null) PersianUtils.formatPersianDecimal(existing.actualScore, 1) else ""
        )
    }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface,
        title = {
            Text(
                text = if (existing == null) "ثبت آزمون آزمایشی" else "ویرایش آزمون",
                color = palette.goldAccent
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام آزمون") },
                    placeholder = { Text("مثلاً آزمون جامع ۱") },
                    singleLine = true,
                    colors = luxuryFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("تاریخ شمسی") },
                    singleLine = true,
                    colors = luxuryFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("نوع نمره:", style = MaterialTheme.typography.labelMedium, color = palette.mutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExamScoreType.entries.forEach { type ->
                        val active = scoreType == type
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { scoreType = type },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) palette.goldAccent else palette.elevatedSurface,
                            border = BorderStroke(1.dp, if (active) palette.goldAccent else palette.goldBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type.persianLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = { Text("نمره هدف") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = luxuryFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = actual,
                        onValueChange = { actual = it },
                        label = { Text("نمره واقعی") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = luxuryFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت و تحلیل (اختیاری)") },
                    minLines = 2,
                    maxLines = 4,
                    colors = luxuryFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = palette.mutedText) }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, date, scoreType, target, actual, notes) },
                enabled = name.isNotBlank()
            ) {
                Text("ذخیره", color = palette.goldAccent, fontWeight = FontWeight.Bold)
            }
        }
    )
}
