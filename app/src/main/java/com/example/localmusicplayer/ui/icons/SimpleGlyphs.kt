package com.example.localmusicplayer.ui.icons

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

@Composable
fun PlusGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2f * density
        val pad = size.minDimension * 0.22f
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawLine(color, Offset(cx, pad), Offset(cx, size.height - pad), stroke, StrokeCap.Round)
        drawLine(color, Offset(pad, cy), Offset(size.width - pad, cy), stroke, StrokeCap.Round)
    }
}

@Composable
fun ActiveBarsGlyph(color: Color, modifier: Modifier = Modifier, isPlaying: Boolean = true) {
    val heights = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "activeBars")
        val first by transition.animateFloat(
            initialValue = 0.30f,
            targetValue = 0.82f,
            animationSpec = infiniteRepeatable(tween(560, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bar1",
        )
        val second by transition.animateFloat(
            initialValue = 0.76f,
            targetValue = 0.34f,
            animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bar2",
        )
        val third by transition.animateFloat(
            initialValue = 0.48f,
            targetValue = 0.94f,
            animationSpec = infiniteRepeatable(tween(640, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bar3",
        )
        floatArrayOf(first, second, third)
    } else {
        floatArrayOf(0.42f, 0.76f, 0.56f)
    }
    Canvas(modifier = modifier) {
        val w = size.width * 0.14f
        val r = CornerRadius(w / 2f, w / 2f)
        val spacing = size.width * 0.28f
        val startX = (size.width - (spacing * 2f + w)) / 2f
        val bottom = size.height * 0.80f
        for (i in heights.indices) {
            val h = size.height * heights[i]
            drawRoundRect(color, Offset(startX + i * spacing, bottom - h), Size(w, h), r)
        }
    }
}

@Composable
fun DotsMenuGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.085f
        val cx = size.width / 2f
        val ys = floatArrayOf(0.28f, 0.50f, 0.72f)
        for (y in ys) {
            drawCircle(color, r, Offset(cx, size.height * y))
        }
    }
}
