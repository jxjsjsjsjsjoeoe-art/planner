package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppState
import com.example.ui.components.DailyStudySleepChartCard
import com.example.ui.components.ExamTrendChartCard
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.LocalOujPalette
import com.example.util.JalaliCalendar
import com.example.util.PersianUtils

@Composable
fun ChartsSettingsScreen(
    appState: AppState,
    onSaveGoals: (userName: String, studyGoal: String, testGoal: String) -> Unit,
    onBuildExportJson: () -> String,
    onImportJson: (String) -> Boolean,
    onNotifyMessage: (String) -> Unit
) {
    val palette = LocalOujPalette.current
    val context = LocalContext.current
    val archive = appState.activeArchive
    val daysInMonth = JalaliCalendar.daysInMonth(archive.year, archive.month)

    var userNameInput by remember { mutableStateOf(appState.userName) }
    var studyGoalInput by remember {
        mutableStateOf(PersianUtils.formatPersianDecimal(archive.goals.studyHoursGoal, 0))
    }
    var testGoalInput by remember {
        mutableStateOf(PersianUtils.formatPersianInt(archive.goals.testCountGoal))
    }

    LaunchedEffect(appState.userName, archive.year, archive.month, archive.goals) {
        userNameInput = appState.userName
        studyGoalInput = PersianUtils.formatPersianDecimal(archive.goals.studyHoursGoal, 0)
        testGoalInput = PersianUtils.formatPersianInt(archive.goals.testCountGoal)
    }

    // Zero-permission SAF JSON Export Launcher
    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = onBuildExportJson()
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Output stream unavailable")
        }.onSuccess {
            onNotifyMessage("فایل پشتیبان JSON با موفقیت ذخیره شد.")
        }.onFailure {
            onNotifyMessage("خطا در ذخیره فایل پشتیبان؛ لطفاً دوباره تلاش کنید.")
        }
    }

    // Zero-permission SAF JSON Import Launcher
    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()

        if (raw.isNullOrBlank()) {
            onNotifyMessage("امکان خواندن فایل انتخابی وجود نداشت.")
        } else {
            onImportJson(raw)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Daily Study & Sleep Canvas Chart
            item(key = "study_sleep_chart") {
                DailyStudySleepChartCard(
                    dailyLogs = archive.dailyLogs,
                    daysInMonth = daysInMonth
                )
            }

            // 2. Exam Trend Canvas Chart
            item(key = "exam_trend_chart") {
                ExamTrendChartCard(exams = archive.mockExams)
            }

            // 3. Monthly Goals Editor
            item(key = "monthly_goals_editor") {
                LuxuryCard(
                    modifier = Modifier.testTag("monthly_goals_card"),
                    highlightBorder = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "تنظیمات و اهداف ماهانه",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.goldAccent
                            )
                            Text(
                                text = "برای ${JalaliCalendar.formatMonthYear(archive.year, archive.month)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "تنظیمات اهداف",
                            tint = palette.goldAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = userNameInput,
                        onValueChange = { userNameInput = it },
                        label = { Text("نام دانشجو") },
                        singleLine = true,
                        colors = luxuryFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_user_name_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = studyGoalInput,
                            onValueChange = { studyGoalInput = it },
                            label = { Text("هدف مطالعه (ساعت)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = luxuryFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_study_goal_input")
                        )
                        OutlinedTextField(
                            value = testGoalInput,
                            onValueChange = { testGoalInput = it },
                            label = { Text("هدف تعداد تست") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = luxuryFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_test_goal_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { onSaveGoals(userNameInput, studyGoalInput, testGoalInput) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.goldAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_monthly_goals_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = "ذخیره اهداف", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ذخیره تنظیمات و اهداف", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // 4. Offline JSON Export / Share / Import Backup
            item(key = "json_backup_card") {
                LuxuryCard(modifier = Modifier.testTag("json_backup_card")) {
                    Text(
                        text = "پشتیبان‌گیری و انتقال اطلاعات (JSON)",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.goldAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "تمامی آرشیوهای ماهانه، عادت‌ها، دوره‌ها و کارنامه آزمون‌ها به صورت آفلاین در دستگاه شما ذخیره می‌شوند. می‌توانید خروجی JSON تهیه یا بازیابی کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val fileName = "ouj_backup_${JalaliCalendar.archiveKey(archive.year, archive.month)}.json"
                                exportDocumentLauncher.launch(fileName)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.goldAccent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_json_file_button")
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = "ذخیره JSON", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("خروجی JSON", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = {
                                importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            border = BorderStroke(1.dp, palette.goldAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_json_file_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = "بازیابی JSON",
                                tint = palette.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ورودی JSON", style = MaterialTheme.typography.labelLarge, color = palette.goldAccent)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            val json = onBuildExportJson()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "پشتیبان پلنر تحصیلی اوج")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری نسخه پشتیبان JSON"))
                            }.onFailure {
                                onNotifyMessage("امکان باز کردن منوی اشتراک‌گذاری وجود نداشت.")
                            }
                        },
                        border = BorderStroke(1.dp, palette.goldBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_json_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "اشتراک‌گذاری پشتیبان",
                            tint = palette.goldSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اشتراک‌گذاری مستقیم متن JSON", style = MaterialTheme.typography.labelLarge, color = palette.goldSoft)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
