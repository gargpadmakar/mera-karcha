package com.padmakar.merakarcha.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.theme.MotionTokens
import kotlin.math.roundToInt

@Composable
fun BudgetProgressRing(
    progress: Float,
    hasBudget: Boolean,
    isWarning80: Boolean,
    isOver100: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    strokeWidth: Dp = 8.dp
) {
    val colors = MeraTheme.colors
    val clampedTarget = if (hasBudget) progress.coerceIn(0f, 1f) else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = MotionTokens.ChartSweepSpec,
        label = "budget_ring_sweep"
    )

    val ringColors = when {
        !hasBudget -> listOf(colors.borderSubtle, colors.borderSubtle)
        isOver100 -> listOf(colors.danger, colors.warning)
        isWarning80 -> listOf(colors.warning, colors.accentEnd)
        else -> listOf(colors.accentStart, colors.accentEnd)
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = colors.borderSubtle.copy(alpha = 0.7f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (hasBudget && animatedSweep > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(ringColors + ringColors.first()),
                    startAngle = -90f,
                    sweepAngle = animatedSweep * 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val pctText = if (hasBudget) "${(progress * 100f).roundToInt()}%" else "—"
            Text(
                text = pctText,
                style = MaterialTheme.typography.titleMedium,
                color = when {
                    isOver100 -> colors.danger
                    isWarning80 -> colors.warning
                    else -> colors.textPrimary
                }
            )
            Text(
                text = if (hasBudget) "used" else "off",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}
