package com.example.localmusicplayer.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.localmusicplayer.R
import com.example.localmusicplayer.data.AlbumArtLoader
import com.example.localmusicplayer.ui.icons.ActiveBarsGlyph
import com.example.localmusicplayer.ui.theme.LocalAppSurfaces

@Composable
fun TrackNoteGlyph(color: Color, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_tracks),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = modifier,
    )
}

@Composable
fun TrackArtworkBox(
    trackId: String?,
    uri: Uri?,
    isFromSaf: Boolean,
    isActive: Boolean,
    isPlaying: Boolean = false,
    isUnavailable: Boolean = false,
    size: Dp = 48.dp,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    showActiveOverlay: Boolean = false,
    coverVersion: Long = 0L,
    fallbackPainter: Painter? = null,
    highlightFallback: Boolean = false,
) {
    val context = LocalContext.current
    var bitmap by remember(trackId, coverVersion) {
        mutableStateOf(trackId?.let { AlbumArtLoader.getCached(it) })
    }
    LaunchedEffect(trackId, uri, isFromSaf, coverVersion) {
        if (trackId == null || uri == null) {
            bitmap = null
            return@LaunchedEffect
        }
        bitmap = AlbumArtLoader.getCached(trackId)
            ?: if (AlbumArtLoader.hasNoArt(trackId)) null
            else AlbumArtLoader.load(context, trackId, uri, isFromSaf)
    }
    val surfaces = LocalAppSurfaces.current
    val noteColor = when {
        isUnavailable -> MaterialTheme.colorScheme.error
        isActive -> MaterialTheme.colorScheme.onBackground
        else -> surfaces.textSecondary
    }
    val activeOverlayIconColor = if (isUnavailable) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val bgColor = if (bitmap != null) MaterialTheme.colorScheme.surfaceVariant else surfaces.surface1
    Box(
        modifier = Modifier.size(size).clip(shape).background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (fallbackPainter != null) {
            val iconSize = size * 0.44f
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .then(
                        if (highlightFallback) {
                            Modifier.drawBehind {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.24f),
                                    radius = this.size.minDimension * 0.72f,
                                )
                            }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = fallbackPainter,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(noteColor),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            val iconSize = size * 0.44f
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .then(
                        if (highlightFallback) {
                            Modifier.drawBehind {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.24f),
                                    radius = this.size.minDimension * 0.72f,
                                )
                            }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                TrackNoteGlyph(
                    noteColor,
                    Modifier.fillMaxSize(),
                )
            }
        }
        AnimatedVisibility(
            visible = isActive && showActiveOverlay,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center,
            ) {
                ActiveBarsGlyph(
                    color = activeOverlayIconColor,
                    modifier = Modifier.size(size * 0.46f),
                    isPlaying = isPlaying,
                )
            }
        }
    }
}