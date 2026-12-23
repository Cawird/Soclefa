package com.example.localmusicplayer.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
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
fun ActiveBarsGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width * 0.14f
        val r = CornerRadius(w / 2f, w / 2f)
        val heights = floatArrayOf(0.42f, 0.76f, 0.56f)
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
