package com.padmakar.merakarcha.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

object MotionTokens {
    val EmphaticEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    val StandardSpring = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow
    )

    val BouncySpring = spring<Float>(
        dampingRatio = 0.66f,
        stiffness = Spring.StiffnessMedium
    )

    val DpBouncySpring = spring<Dp>(
        dampingRatio = 0.66f,
        stiffness = Spring.StiffnessMedium
    )

    val DpIndicatorSpring = spring<Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val SnappySpring = spring<Float>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessHigh
    )

    val OffsetSpring = spring<IntOffset>(
        dampingRatio = 0.74f,
        stiffness = Spring.StiffnessMediumLow
    )

    val SheetSpring = spring<IntOffset>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )

    val ChartSweepSpec: TweenSpec<Float> = tween(
        durationMillis = 820,
        easing = EmphaticEasing
    )

    val CountUpSpec: TweenSpec<Float> = tween(
        durationMillis = 680,
        easing = EmphaticEasing
    )

    val PageFadeThroughSpec: TweenSpec<Float> = tween(
        durationMillis = 240,
        easing = FastOutSlowInEasing
    )

    const val PRESS_SCALE = 0.96f
    const val KEYPAD_PRESS_SCALE = 0.92f
    const val STAGGER_STEP_MS = 28
    const val MAX_STAGGER_ITEMS = 10
}
