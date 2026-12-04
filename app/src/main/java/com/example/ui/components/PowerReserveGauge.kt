package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalOujPalette
import com.example.util.PersianUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Bespoke Rolls-Royce Power Reserve semi-circular dial gauge built with Compose Canvas.
 * Renders watchmaker tick marks, brushed gold sweep arc, tapered needle, and Persian metrics.
 */
@Composable
fun PowerReserveGaugeCard(
    userName: String,
    progressRatio: Float,
    studiedHours: Double,
    goalHours: Double,
    modifier: Modifier = Modifier
) {
    val palette = LocalOujPalette.current
    val safeRatio = PersianUtils.sanitizeFiniteFloat(progressRatio, 0f).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = safeRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "power_reserve_sweep"
    )
    val percentInt = PersianUtils.safePercentInt(studiedHours, goalHours)
    val remainingHours = (PersianUtils.sanitizeFinite(goalHours) - PersianUtils.sanitizeFinite(studiedHours))
        .coerceAtLeast(0.0)

    LuxuryCard(
        modifier = modifier.testTag("power_reserve_gauge_card"),
        highlightBorder = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ذخیره توان ماهانه",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.goldAccent
                )
                Text(
                    text = "خوش آمدید، $userName",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
            Text(
                text = "POWER RESERVE",
                style = MaterialTheme.typography.labelSmall,
                color = palette.goldAccent.copy(alpha = 0.65f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                val strokeWidth = 14.dp.toPx()
                val horizontalPadding = 24.dp.toPx()
                val maxRadiusByWidth = (size.width - horizontalPadding * 2f) / 2f
                val maxRadiusByHeight = size.height - 26.dp.toPx()
                val radius = min(maxRadiusByWidth, maxRadiusByHeight).coerceAtLeast(40f)

                val center = Offset(size.width / 2f, size.height - 16.dp.toPx())
                val arcTopLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)

                // Subtle outer bezel ring
                val bezelRadius = radius + 11.dp.toPx()
                drawArc(
                    color = palette.goldBorder,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(center.x - bezelRadius, center.y - bezelRadius),
                    size = Size(bezelRadius * 2f, bezelRadius * 2f),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Track arc
                drawArc(
                    color = palette.elevatedSurface,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Active brushed champagne gold arc
                val sweepDegrees = (180f * animatedRatio).coerceIn(0f, 180f)
                if (sweepDegrees > 0.5f) {
                    drawArc(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.goldAccent.copy(alpha = 0.72f),
                                palette.goldAccent,
                                palette.goldSoft
                            ),
                            startX = center.x - radius,
                            endX = center.x + radius
                        ),
                        startAngle = 180f,
                        sweepAngle = sweepDegrees,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                // Horological tick marks inside the dial
                val totalTicks = 20
                for (i in 0..totalTicks) {
                    val fraction = i.toFloat() / totalTicks.toFloat()
                    val angleDeg = 180.0 + 180.0 * fraction
                    val angleRad = angleDeg * PI / 180.0
                    val isMajor = i % 5 == 0
                    val outerTickR = radius - strokeWidth * 0.75f
                    val innerTickR = outerTickR - (if (isMajor) 12.dp.toPx() else 6.dp.toPx())

                    val start = Offset(
                        x = center.x + (outerTickR * cos(angleRad)).toFloat(),
                        y = center.y + (outerTickR * sin(angleRad)).toFloat()
                    )
                    val end = Offset(
                        x = center.x + (innerTickR * cos(angleRad)).toFloat(),
                        y = center.y + (innerTickR * sin(angleRad)).toFloat()
                    )
                    drawLine(
                        color = if (fraction <= animatedRatio + 0.001f) {
                            palette.goldAccent
                        } else {
                            palette.mutedText.copy(alpha = if (isMajor) 0.55f else 0.28f)
                        },
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Tapered watch needle
                val needleAngleRad = (180.0 + 180.0 * animatedRatio) * PI / 180.0
                val needleLen = radius - strokeWidth - 10.dp.toPx()
                val needleTip = Offset(
                    x = center.x + (needleLen * cos(needleAngleRad)).toFloat(),
                    y = center.y + (needleLen * sin(needleAngleRad)).toFloat()
                )
                drawLine(
                    color = palette.goldSoft,
                    start = center,
                    end = needleTip,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Jewel pivot hub
                drawCircle(
                    color = palette.goldAccent,
                    radius = 7.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = palette.cardSurface,
                    radius = 3.dp.toPx(),
                    center = center
                )
            }

            // Center percentage readout sitting gracefully above pivot
            Column(
                modifier = Modifier.padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${PersianUtils.formatPersianInt(percentInt)}٪",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.goldAccent
                )
                Text(
                    text = "تحقق هدف ماهانه",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "مطالعه ثبت‌شده",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText
                )
                Text(
                    text = "${PersianUtils.formatPersianDecimal(studiedHours, 1)} از ${PersianUtils.formatPersianDecimal(goalHours, 0)} ساعت",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "باقی‌مانده تا اوج",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText
                )
                Text(
                    text = "${PersianUtils.formatPersianDecimal(remainingHours, 1)} ساعت",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (remainingHours <= 0.01) palette.emerald else palette.goldAccent
                )
            }
        }
    }
}
