package com.example.localmusicplayer.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localmusicplayer.R
import com.example.localmusicplayer.playback.EqualizerUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class EqPreset(val nameRes: Int, val curve: List<Float>)

private val EQ_PRESETS = listOf(
    EqPreset(R.string.eq_preset_flat, listOf(0f, 0f, 0f, 0f, 0f)),
    EqPreset(R.string.eq_preset_bass, listOf(0.55f, 0.35f, 0f, -0.05f, 0.1f)),
    EqPreset(R.string.eq_preset_vocal, listOf(-0.15f, 0.1f, 0.45f, 0.3f, -0.1f)),
    EqPreset(R.string.eq_preset_rock, listOf(0.4f, 0.15f, -0.1f, 0.25f, 0.45f)),
    EqPreset(R.string.eq_preset_electro, listOf(0.5f, 0.2f, 0f, 0.25f, 0.5f)),
)

@Composable
fun EqualizerSheetContent(
    state: EqualizerUiState,
    currentTrackTitle: String,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleApplyAll: (Boolean) -> Unit,
    onBandChange: (bandIndex: Int, levelMb: Int) -> Unit,
    onApplyPreset: (IntArray) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.eq_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (state.applyToAll) {
                        stringResource(R.string.eq_scope_all)
                    } else {
                        stringResource(R.string.eq_scope_track, currentTrackTitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = state.enabled,
                enabled = state.isSupported && state.isReady,
                onCheckedChange = onToggleEnabled,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = state.isSupported) { onToggleApplyAll(!state.applyToAll) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = state.applyToAll,
                enabled = state.isSupported,
                onCheckedChange = onToggleApplyAll,
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                    uncheckedColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.eq_apply_all),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            !state.isSupported -> {
                Text(
                    text = stringResource(R.string.eq_unsupported),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 28.dp),
                )
            }

            !state.isReady || state.bands.isEmpty() -> {
                Text(
                    text = stringResource(R.string.eq_wait_playback),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 28.dp),
                )
            }

            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EQ_PRESETS.forEach { (nameRes, curve) ->
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    onApplyPreset(
                                        samplePreset(
                                            curve = curve,
                                            bandCount = state.bands.size,
                                            minMb = state.minLevelMb,
                                            maxMb = state.maxLevelMb,
                                        ),
                                    )
                                }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(nameRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    state.bands.forEach { (index, centerFreqHz, levelMb) ->
                        val db = (levelMb / 100f).roundToInt()
                        val dbLabel = if (db > 0) "+$db" else db.toString()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = dbLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.enabled) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            VerticalBandSlider(
                                valueMb = levelMb,
                                minMb = state.minLevelMb,
                                maxMb = state.maxLevelMb,
                                active = state.enabled,
                                onValueChange = { onBandChange(index, it) },
                                modifier = Modifier.width(42.dp).height(176.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatFreq(centerFreqHz),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = if (state.enabled) 1f else 0.55f,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onReset,
                enabled = state.isReady,
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.eq_reset),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(text = stringResource(R.string.eq_done))
            }
        }
    }
}

@Composable
private fun VerticalBandSlider(
    valueMb: Int,
    minMb: Int,
    maxMb: Int,
    active: Boolean,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val span = (maxMb - minMb).coerceAtLeast(1)
    val targetFraction = ((valueMb - minMb).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }
    val fraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (isDragging) {
            snap()
        } else {
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "eqBandFraction",
    )
    val zeroFraction = ((0 - minMb).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    val currentOnChange = rememberUpdatedState(onValueChange)
    val activeColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (active) 1f else 0.55f)
    val haptic = LocalHapticFeedback.current
    val db = (valueMb / 100f).roundToInt()
    val dbDescription = if (db > 0) "+$db dB" else "$db dB"

    Canvas(
        modifier = modifier
            .semantics {
                stateDescription = dbDescription
                progressBarRangeInfo = ProgressBarRangeInfo(current = fraction, range = 0f..1f)
                setProgress { target ->
                    val clamped = target.coerceIn(0f, 1f)
                    val levelMb = (minMb + (clamped * span))
                        .roundToInt()
                        .coerceIn(minMb, maxMb)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnChange.value(levelMb)
                    true
                }
            }
            .pointerInput(minMb, maxMb) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isDragging = true
                    try {
                        fun dispatch(y: Float) {
                            val fractionFromBottom =
                                (1f - (y / size.height.coerceAtLeast(1))).coerceIn(0f, 1f)
                            val levelMb = (minMb + (fractionFromBottom * span))
                                .roundToInt()
                                .coerceIn(minMb, maxMb)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnChange.value(levelMb)
                        }
                        dispatch(down.position.y)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                change.consume()
                                dispatch(change.position.y)
                            } else {
                                change.consume()
                                break
                            }
                        }
                    } finally {
                        isDragging = false
                    }
                }
            },
    ) {
        val trackWidth = 3.dp.toPx()
        val thumbRadius = 6.dp.toPx()
        val centerX = size.width / 2f
        val usableHeight = (size.height - (thumbRadius * 2f)).coerceAtLeast(1f)
        val thumbY = thumbRadius + ((1f - fraction) * usableHeight)
        val zeroY = thumbRadius + ((1f - zeroFraction) * usableHeight)

        drawRoundRect(
            color = inactiveColor,
            topLeft = Offset(centerX - trackWidth / 2f, thumbRadius),
            size = Size(trackWidth, usableHeight),
            cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
        )
        drawLine(
            color = inactiveColor,
            start = Offset(centerX - 7.dp.toPx(), zeroY),
            end = Offset(centerX + 7.dp.toPx(), zeroY),
            strokeWidth = 1.dp.toPx(),
        )
        val fillTop = minOf(zeroY, thumbY)
        val fillHeight = abs(zeroY - thumbY)
        if (fillHeight > 1f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(centerX - trackWidth / 2f, fillTop),
                size = Size(trackWidth, fillHeight),
                cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
            )
        }
        drawCircle(color = activeColor, radius = thumbRadius, center = Offset(centerX, thumbY))
    }
}

private fun samplePreset(curve: List<Float>, bandCount: Int, minMb: Int, maxMb: Int): IntArray {
    if (bandCount <= 0) return IntArray(0)
    return IntArray(bandCount) { index ->
        val position = if (bandCount == 1) 0f else index.toFloat() / (bandCount - 1)
        val scaled = position * (curve.size - 1)
        val lowIndex = scaled.toInt().coerceIn(0, curve.lastIndex)
        val highIndex = (lowIndex + 1).coerceIn(0, curve.lastIndex)
        val fraction = scaled - lowIndex
        val normalized = curve[lowIndex] + (curve[highIndex] - curve[lowIndex]) * fraction
        val rawMb = if (normalized >= 0f) normalized * maxMb else -normalized * minMb
        rawMb.roundToInt().coerceIn(minMb, maxMb)
    }
}

private fun formatFreq(hz: Int): String = when {
    hz >= 1000 && hz % 1000 == 0 -> "${hz / 1000} kHz"
    hz >= 1000 -> String.format(Locale.ROOT, "%.1f kHz", hz / 1000f)
    else -> "$hz Hz"
}