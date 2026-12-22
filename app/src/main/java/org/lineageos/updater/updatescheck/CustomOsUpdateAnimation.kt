/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.updater.updatescheck

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val CustomCobalt = Color(0xFF1B6EF3)
private val CustomCyan = Color(0xFF38BDF8)

/**
 * CustomOS 17 animated emblem matching the bootanimation aesthetic:
 * glowing orbital ring, open "C" arc, and pulsing four-point sparkle.
 */
@Composable
fun CustomOsUpdateAnimation(
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val primaryAccent = if (isError) {
        scheme.error
    } else {
        lerp(scheme.primary, CustomCobalt, 0.45f)
    }
    val secondaryAccent = if (isError) {
        scheme.tertiary
    } else {
        lerp(scheme.tertiary, CustomCyan, 0.55f)
    }
    val trackColor = if (isError) {
        scheme.errorContainer.copy(alpha = 0.55f)
    } else {
        scheme.primaryContainer.copy(alpha = 0.55f)
    }

    val transition = rememberInfiniteTransition(label = "CustomOsUpdaterAnim")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isError) 4800 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbitAngle",
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val counterOrbit by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "counterOrbit",
    )

    Canvas(modifier = modifier) {
        val minDim = size.minDimension
        val center = Offset(size.width / 2f, size.height / 2f)

        // 1. Soft breathing ambient aurora glow
        val haloRadius = minDim * (0.43f + 0.045f * pulse)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryAccent.copy(alpha = 0.22f + 0.10f * pulse),
                    secondaryAccent.copy(alpha = 0.10f),
                    Color.Transparent,
                ),
                center = center,
                radius = haloRadius,
            ),
            radius = haloRadius,
            center = center,
        )

        // 2. Subtle outer track ring
        val outerRadius = minDim * 0.39f
        val outerStroke = minDim * 0.022f
        drawCircle(
            color = trackColor,
            radius = outerRadius,
            center = center,
            style = Stroke(width = outerStroke),
        )

        if (!isError) {
            // 3. Rotating bootanimation-style cobalt-to-cyan orbital sweep + leading comet dot
            rotate(degrees = orbitAngle, pivot = center) {
                val sweepBrush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.55f to Color.Transparent,
                        0.82f to primaryAccent.copy(alpha = 0.70f),
                        1.00f to secondaryAccent,
                    ),
                    center = center,
                )
                drawArc(
                    brush = sweepBrush,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = outerStroke * 1.45f, cap = StrokeCap.Round),
                )
            }

            // Leading orbital glow dot on the outer ring
            val rad = (orbitAngle * PI / 180.0)
            val dotPos = Offset(
                x = center.x + (outerRadius * cos(rad)).toFloat(),
                y = center.y + (outerRadius * sin(rad)).toFloat(),
            )
            drawCircle(
                color = secondaryAccent.copy(alpha = 0.35f),
                radius = minDim * 0.048f,
                center = dotPos,
            )
            drawCircle(
                color = secondaryAccent,
                radius = minDim * 0.024f,
                center = dotPos,
            )

            // Secondary subtle counter-rotating inner orbital arc
            val midRadius = minDim * 0.31f
            rotate(degrees = counterOrbit, pivot = center) {
                drawArc(
                    color = primaryAccent.copy(alpha = 0.28f),
                    startAngle = 20f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - midRadius, center.y - midRadius),
                    size = Size(midRadius * 2f, midRadius * 2f),
                    style = Stroke(width = minDim * 0.016f, cap = StrokeCap.Round),
                )
            }
        }

        // 4. Core CustomOS "C" emblem arc (open on the right)
        val cRadius = minDim * 0.22f
        val cStroke = minDim * 0.068f
        val sweepDelta = if (isError) 0f else (pulse - 0.5f) * 16f
        val cSweep = 266f + sweepDelta
        val cStart = 47f - sweepDelta / 2f
        val cBrush = Brush.linearGradient(
            colors = listOf(primaryAccent, secondaryAccent),
            start = Offset(center.x - cRadius, center.y - cRadius),
            end = Offset(center.x + cRadius, center.y + cRadius),
        )
        drawArc(
            brush = cBrush,
            startAngle = cStart,
            sweepAngle = cSweep,
            useCenter = false,
            topLeft = Offset(center.x - cRadius, center.y - cRadius),
            size = Size(cRadius * 2f, cRadius * 2f),
            style = Stroke(width = cStroke, cap = StrokeCap.Round),
        )

        if (!isError) {
            // 5. Four-point CustomOS ✦ sparkle sitting in the opening of the C
            val sparkleCenter = Offset(
                x = center.x + cRadius * 0.82f,
                y = center.y,
            )
            val sparkleSize = minDim * (0.088f + 0.022f * pulse)
            rotate(degrees = (pulse - 0.5f) * 18f, pivot = sparkleCenter) {
                drawFourPointSparkle(
                    center = sparkleCenter,
                    radius = sparkleSize,
                    color = secondaryAccent,
                )
            }
        } else {
            // Error indicator: clean exclamation bar + dot inside the C
            val barWidth = minDim * 0.044f
            drawLine(
                color = primaryAccent,
                start = Offset(center.x + cRadius * 0.15f, center.y - minDim * 0.085f),
                end = Offset(center.x + cRadius * 0.15f, center.y + minDim * 0.015f),
                strokeWidth = barWidth,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = primaryAccent,
                radius = barWidth * 0.58f,
                center = Offset(center.x + cRadius * 0.15f, center.y + minDim * 0.075f),
            )
        }
    }
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.24f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.35f, center.y - inner * 0.35f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.35f, center.y + inner * 0.35f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.35f, center.y + inner * 0.35f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.35f, center.y - inner * 0.35f, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}
