package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DailyLog
import com.example.data.MockExam
import com.example.ui.theme.LocalOujPalette
import com.example.util.PersianUtils
import kotlin.math.ceil
import kotlin.math.max

/**
 * Offline Compose Canvas chart rendering Daily Study Hours (Champagne Gold Bars)
 * and Daily Sleep Hours (Emerald Trend Curve) across the active Jalali month.
 */
@Composable
fun DailyStudySleepChartCard(
    dailyLogs: Map<Int, DailyLog>,
    daysInMonth: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalOujPalette.current
    val safeDays = daysInMonth.coerceIn(29, 31)
    val hasAnyData = dailyLogs.values.any { it.studyHours > 0.0 || it.sleepHours > 0.0 }

    val maxStudy = dailyLogs.values.maxOfOrNull { PersianUtils.sanitizeFinite(it.studyHours) } ?: 0.0
    val maxSleep = dailyLogs.values.maxOfOrNull { PersianUtils.sanitizeFinite(it.sleepHours) } ?: 0.0
    val yMax = max(12.0, ceil(max(maxStudy, maxSleep) / 2.0) * 2.0)

    LuxuryCard(modifier = modifier.testTag("study_sleep_chart_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "روند مطالعه و خواب روزانه",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.goldAccent
                )
                Text(
                    text = "مقایسه ساعات مطالعه و خواب در طول ماه",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
            Icon(
                imageVector = Icons.Filled.BarChart,
                contentDescription = "نمودار مطالعه و خواب",
                tint = palette.goldAccent,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = palette.goldAccent, label = "ساعت مطالعه")
            ChartLegendDot(color = palette.emerald, label = "ساعت خواب")
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!hasAnyData) {
            ChartEmptyPlaceholder(
                text = "با ثبت اولین گزارش روزانه یا پایان تایمر، نمودار مطالعه و خواب این ماه رسم می‌شود."
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Y-axis Persian labels
                Column(
                    modifier = Modifier
                        .height(180.dp)
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = PersianUtils.formatPersianDecimal(yMax, 0),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText
                    )
                    Text(
                        text = PersianUtils.formatPersianDecimal(yMax * 0.5, 0),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText
                    )
                    Text(
                        text = "۰",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(180.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    val topPad = 8.dp.toPx()
                    val bottomPad = 8.dp.toPx()
                    val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)

                    // Horizontal subtle hairlines (0%, 50%, 100%)
                    for (step in 0..2) {
                        val y = topPad + plotH * (step / 2f)
                        drawLine(
                            color = palette.dividerHairline,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val slotW = w / safeDays.toFloat()
                    val barW = (slotW * 0.58f).coerceAtLeast(2.dp.toPx())
                    val sleepPoints = mutableListOf<Offset>()

                    for (day in 1..safeDays) {
                        val log = dailyLogs[day]
                        val centerX = (day - 0.5f) * slotW
                        val study = PersianUtils.sanitizeFinite(log?.studyHours ?: 0.0).coerceAtLeast(0.0)
                        val sleep = PersianUtils.sanitizeFinite(log?.sleepHours ?: 0.0).coerceAtLeast(0.0)

                        // Study Gold Bar
                        if (study > 0.0) {
                            val ratio = PersianUtils.safeRatio(study, yMax)
                            val barH = (plotH * ratio).coerceAtLeast(3.dp.toPx())
                            val topY = topPad + plotH - barH
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(palette.goldSoft, palette.goldAccent),
                                    startY = topY,
                                    endY = topPad + plotH
                                ),
                                topLeft = Offset(centerX - barW / 2f, topY),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                        }

                        // Sleep point
                        if (sleep > 0.0) {
                            val sleepRatio = PersianUtils.safeRatio(sleep, yMax)
                            val y = topPad + plotH * (1f - sleepRatio)
                            sleepPoints.add(Offset(centerX, y))
                        }
                    }

                    // Sleep Emerald Curve
                    if (sleepPoints.size >= 2) {
                        val path = Path().apply {
                            moveTo(sleepPoints.first().x, sleepPoints.first().y)
                            for (i in 1 until sleepPoints.size) {
                                lineTo(sleepPoints[i].x, sleepPoints[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = palette.emerald,
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    sleepPoints.forEach { pt ->
                        drawCircle(
                            color = palette.cardSurface,
                            radius = 4.5.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = palette.emerald,
                            radius = 3.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // X-axis Day Markers (in RTL, day 1 on start or chronological left-to-right matching canvas)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("روز ${PersianUtils.formatPersianInt(safeDays)}", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                Text("روز ۲۰", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                Text("روز ۱۰", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                Text("روز ۱", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
            }
        }
    }
}

/**
 * Offline Compose Canvas chart rendering Mock Exam trajectory (Actual vs. Target Score).
 */
@Composable
fun ExamTrendChartCard(
    exams: List<MockExam>,
    modifier: Modifier = Modifier
) {
    val palette = LocalOujPalette.current

    LuxuryCard(modifier = modifier.testTag("exam_trend_chart_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "روند تراز و نمره آزمون‌ها",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.goldAccent
                )
                Text(
                    text = "مقایسه نمره واقعی با خط هدف در آزمون‌های ماه",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
            Icon(
                imageVector = Icons.Filled.ShowChart,
                contentDescription = "نمودار روند آزمون‌ها",
                tint = palette.goldAccent,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = palette.goldAccent, label = "نمره واقعی")
            ChartLegendDot(color = palette.mutedText, label = "خط هدف")
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (exams.isEmpty()) {
            ChartEmptyPlaceholder(
                text = "هنوز آزمونی ثبت نشده است. از تب «دروس و آزمون» کارنامه آزمون‌های خود را وارد کنید."
            )
        } else {
            val allScores = exams.flatMap {
                listOf(
                    PersianUtils.sanitizeFinite(it.actualScore),
                    PersianUtils.sanitizeFinite(it.targetScore)
                )
            }
            val rawMin = allScores.minOrNull() ?: 0.0
            val rawMax = allScores.maxOrNull() ?: 100.0
            val span = (rawMax - rawMin).let { if (it < 1.0) max(10.0, rawMax * 0.2) else it }
            val minY = (rawMin - span * 0.15).coerceAtLeast(0.0)
            val maxY = rawMax + span * 0.15
            val rangeY = (maxY - minY).coerceAtLeast(1.0)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .height(180.dp)
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = PersianUtils.formatPersianDecimal(maxY, 0),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText
                    )
                    Text(
                        text = PersianUtils.formatPersianDecimal((maxY + minY) / 2.0, 0),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText
                    )
                    Text(
                        text = PersianUtils.formatPersianDecimal(minY, 0),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(180.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    val padX = 14.dp.toPx()
                    val padY = 12.dp.toPx()
                    val plotW = (w - padX * 2f).coerceAtLeast(1f)
                    val plotH = (h - padY * 2f).coerceAtLeast(1f)

                    // Horizontal grid
                    for (step in 0..2) {
                        val y = padY + plotH * (step / 2f)
                        drawLine(
                            color = palette.dividerHairline,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    fun xFor(idx: Int): Float {
                        return if (exams.size == 1) {
                            padX + plotW / 2f
                        } else {
                            padX + plotW * (idx.toFloat() / (exams.size - 1).toFloat())
                        }
                    }

                    fun yFor(score: Double): Float {
                        val norm = PersianUtils.safeDivide(score - minY, rangeY, 0.5).toFloat().coerceIn(0f, 1f)
                        return padY + plotH * (1f - norm)
                    }

                    val targetPts = exams.mapIndexed { i, ex -> Offset(xFor(i), yFor(ex.targetScore)) }
                    val actualPts = exams.mapIndexed { i, ex -> Offset(xFor(i), yFor(ex.actualScore)) }

                    // Dashed Target Path
                    if (targetPts.size >= 2) {
                        val targetPath = Path().apply {
                            moveTo(targetPts.first().x, targetPts.first().y)
                            for (i in 1 until targetPts.size) {
                                lineTo(targetPts[i].x, targetPts[i].y)
                            }
                        }
                        drawPath(
                            path = targetPath,
                            color = palette.mutedText.copy(alpha = 0.65f),
                            style = Stroke(
                                width = 1.8.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                            )
                        )
                    } else if (targetPts.size == 1) {
                        val y = targetPts.first().y
                        drawLine(
                            color = palette.mutedText.copy(alpha = 0.65f),
                            start = Offset(padX, y),
                            end = Offset(w - padX, y),
                            strokeWidth = 1.8.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    }

                    // Gold Area Fill + Actual Curve
                    if (actualPts.size >= 2) {
                        val areaPath = Path().apply {
                            moveTo(actualPts.first().x, padY + plotH)
                            actualPts.forEach { lineTo(it.x, it.y) }
                            lineTo(actualPts.last().x, padY + plotH)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    palette.goldAccent.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                startY = padY,
                                endY = padY + plotH
                            )
                        )

                        val linePath = Path().apply {
                            moveTo(actualPts.first().x, actualPts.first().y)
                            for (i in 1 until actualPts.size) {
                                lineTo(actualPts[i].x, actualPts[i].y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = palette.goldAccent,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Colored Data Nodes (Emerald >= target, Crimson < target)
                    actualPts.forEachIndexed { idx, pt ->
                        val exam = exams[idx]
                        val nodeColor = if (exam.delta >= 0.0) palette.emerald else palette.crimson
                        drawCircle(
                            color = palette.cardSurface,
                            radius = 6.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = nodeColor,
                            radius = 4.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "تعداد آزمون‌های ثبت‌شده این ماه: ${PersianUtils.formatPersianInt(exams.size)}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedText
            )
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = LocalOujPalette.current.mutedText
        )
    }
}

@Composable
private fun ChartEmptyPlaceholder(text: String) {
    val palette = LocalOujPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(palette.elevatedSurface)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText
        )
    }
}
