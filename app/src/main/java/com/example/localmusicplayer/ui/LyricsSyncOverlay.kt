package com.example.localmusicplayer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localmusicplayer.R
import com.example.localmusicplayer.ui.icons.AppIcons
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

private val SYNC_TAG_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
private val SyncCardShape = RoundedCornerShape(14.dp)

@Composable
fun LyricsSyncOverlay(
    initialRawText: String,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSave: (formattedLrc: String) -> Unit,
    onCancel: () -> Unit,
) {
    BackHandler(onBack = onCancel)

    val parsed = remember(initialRawText) { parseLinesForSync(initialRawText) }
    val lines = parsed.first
    val stamps = remember(initialRawText) {
        mutableStateListOf<Long?>().apply { addAll(parsed.second) }
    }
    var currentIndex by remember(initialRawText) {
        val firstUnstamped = parsed.second.indexOfFirst { it == null }
        mutableIntStateOf(if (firstUnstamped >= 0) firstUnstamped else lines.size)
    }

    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val allStamped = lines.isNotEmpty() && currentIndex >= lines.size

    LaunchedEffect(currentIndex) {
        if (lines.isNotEmpty()) {
            val target = currentIndex.coerceIn(0, lines.lastIndex)
            listState.animateScrollToItem((target - 2).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onCancel) {
                    Text(
                        text = stringResource(R.string.playlist_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.lyrics_sync_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = formatStamp(positionMs),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                TextButton(
                    enabled = lines.isNotEmpty(),
                    onClick = { onSave(buildLrcText(lines, stamps)) },
                ) {
                    Text(
                        text = stringResource(R.string.lyrics_sync_done),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(lines) { index, lineText ->
                    val stamp = stamps.getOrNull(index)
                    val isCurrent = index == currentIndex
                    val borderColor = if (isCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    }
                    val rowBg = if (isCurrent) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    } else {
                        Color.Transparent
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SyncCardShape)
                            .background(rowBg)
                            .border(1.dp, borderColor, SyncCardShape)
                            .clickable {
                                currentIndex = index
                                stamp?.let { onSeekTo((it - 500L).coerceAtLeast(0L)) }
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stamp?.let(::formatStamp) ?: "--:--.--",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = when {
                                isCurrent -> MaterialTheme.colorScheme.primary
                                stamp != null -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                            modifier = Modifier.width(62.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lineText,
                            style = if (isCurrent) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            color = when {
                                isCurrent -> MaterialTheme.colorScheme.onBackground
                                stamp != null -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MiniPlayerProgressRow(
                        positionMsFlow = positionMsFlow,
                        durationMs = durationMs,
                        onSeekTo = onSeekTo,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                onSeekTo(0L)
                                currentIndex = 0
                                if (!isPlaying) onTogglePlayPause()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.lyrics_sync_restart),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable(enabled = currentIndex > 0) {
                                    val previousIndex = (currentIndex - 1).coerceAtLeast(0)
                                    val previousStamp = stamps.getOrNull(previousIndex)
                                    stamps[previousIndex] = null
                                    currentIndex = previousIndex
                                    if (previousStamp != null) {
                                        onSeekTo((previousStamp - 1_500L).coerceAtLeast(0L))
                                    }
                                }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.lyrics_sync_undo),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (currentIndex > 0) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                maxLines = 1,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    CircleShape,
                                )
                                .clickable(onClick = onTogglePlayPause),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) AppIcons.Pause else AppIcons.Play,
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.cd_pause else R.string.cd_play,
                                ),
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Button(
                            enabled = !allStamped && lines.isNotEmpty(),
                            onClick = {
                                if (currentIndex in lines.indices) {
                                    stamps[currentIndex] = positionMs
                                    currentIndex++
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(
                                text = if (allStamped) {
                                    stringResource(R.string.lyrics_sync_all_marked)
                                } else {
                                    stringResource(R.string.lyrics_sync_stamp)
                                },
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseLinesForSync(rawText: String): Pair<List<String>, List<Long?>> {
    val texts = mutableListOf<String>()
    val times = mutableListOf<Long?>()
    for (raw in rawText.removePrefix("\uFEFF").lineSequence()) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) continue
        val firstMatch = SYNC_TAG_REGEX.find(trimmed)
        val cleanText = trimmed.replace(SYNC_TAG_REGEX, "").trim()
        if (cleanText.isEmpty() || (firstMatch == null && cleanText.startsWith("["))) continue
        val milliseconds = firstMatch?.let { match ->
            val minutes = match.groupValues[1].toLongOrNull() ?: 0L
            val seconds = match.groupValues[2].toLongOrNull() ?: 0L
            val fraction = match.groupValues.getOrNull(3).orEmpty()
            val fractionMs = when (fraction.length) {
                1 -> (fraction.toLongOrNull() ?: 0L) * 100L
                2 -> (fraction.toLongOrNull() ?: 0L) * 10L
                3 -> fraction.toLongOrNull() ?: 0L
                else -> 0L
            }
            minutes * 60_000L + seconds * 1_000L + fractionMs
        }
        texts.add(cleanText)
        times.add(milliseconds)
    }
    return texts to times
}

private fun buildLrcText(lines: List<String>, stamps: List<Long?>): String = buildString {
    lines.forEachIndexed { index, line ->
        stamps.getOrNull(index)?.let { append(formatStampTag(it)) }
        appendLine(line)
    }
}.trimEnd()

private fun formatStamp(milliseconds: Long): String {
    val safe = milliseconds.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val centiseconds = (safe % 1000L) / 10L
    return String.format(Locale.ROOT, "%02d:%02d.%02d", minutes, seconds, centiseconds)
}

private fun formatStampTag(milliseconds: Long): String = "[${formatStamp(milliseconds)}]"
