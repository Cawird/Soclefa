package com.example.localmusicplayer.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

@Composable
fun SortDirectionArrow(ascending: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.7f * density
        val cx = size.width / 2f
        val top = size.height * 0.18f
        val bot = size.height * 0.82f
        drawLine(color, Offset(cx, top), Offset(cx, bot), stroke, StrokeCap.Round)
        val wing = size.width * 0.26f
        if (ascending) {
            drawLine(color, Offset(cx - wing, top + wing), Offset(cx, top), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx + wing, top + wing), Offset(cx, top), stroke, StrokeCap.Round)
        } else {
            drawLine(color, Offset(cx - wing, bot - wing), Offset(cx, bot), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx + wing, bot - wing), Offset(cx, bot), stroke, StrokeCap.Round)
        }
    }
}
