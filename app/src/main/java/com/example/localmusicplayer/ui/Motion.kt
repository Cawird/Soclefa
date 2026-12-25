package com.example.localmusicplayer.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.localmusicplayer.R
import com.example.localmusicplayer.model.LibrarySource
import com.example.localmusicplayer.ui.icons.AppIcons
import com.example.localmusicplayer.ui.theme.LocalAppSurfaces
import kotlinx.coroutines.launch

object AppMotion {
    val pressSpring = spring<Float>(
        dampingRatio = 0.56f,
        stiffness = Spring.StiffnessMedium,
    )
    val popSpring = spring<Float>(
        dampingRatio = 0.45f,
        stiffness = Spring.StiffnessMediumLow,
    )
    val coverSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessLow,
    )
    val slideSpring = spring<Dp>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow,
    )
}

@Composable
fun rememberPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.92f,
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = AppMotion.pressSpring,
        label = "pressScale",
    )
    return scale
}

@Composable
fun AnimatedPlayPauseIcon(
    isPlaying: Boolean,
    contentDescription: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (fadeIn(tween(130, delayMillis = 35)) + scaleIn(initialScale = 0.72f, animationSpec = tween(150, delayMillis = 25))) togetherWith
                (fadeOut(tween(75)) + scaleOut(targetScale = 0.72f, animationSpec = tween(75)))
        },
        label = "playPauseIcon",
    ) { playing ->
        Icon(
            imageVector = if (playing) AppIcons.Pause else AppIcons.Play,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier,
        )
    }
}

@Composable
fun AnimatedHeartButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
    activeTint: Color = MaterialTheme.colorScheme.primary,
    inactiveTint: Color = MaterialTheme.colorScheme.onBackground,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, pressedScale = 0.82f)
    val popScale = remember { Animatable(1f) }
    val burstProgress = remember { Animatable(0f) }
    var prevFavorite by remember { mutableStateOf(isFavorite) }

    LaunchedEffect(isFavorite) {
        if (isFavorite && !prevFavorite) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            launch {
                popScale.snapTo(0.74f)
                popScale.animateTo(1f, AppMotion.popSpring)
            }
            launch {
                burstProgress.snapTo(0.01f)
                burstProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                burstProgress.snapTo(0f)
            }
        }
        prevFavorite = isFavorite
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = pressScale * popScale.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = {
                    if (isFavorite) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (burstProgress.value > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = burstProgress.value
                val radius = (size.minDimension / 2f) * (0.45f + 0.55f * p)
                drawCircle(
                    color = activeTint.copy(alpha = (1f - p) * 0.65f),
                    radius = radius,
                    style = Stroke(width = (3.dp.toPx() * (1f - p * 0.7f)).coerceAtLeast(0.5f)),
                )
            }
        }
        AnimatedContent(
            targetState = isFavorite,
            transitionSpec = {
                (fadeIn(tween(120)) + scaleIn(initialScale = 0.70f)) togetherWith
                    (fadeOut(tween(100)) + scaleOut(targetScale = 0.70f))
            },
            label = "heartIcon",
        ) { fav ->
            Icon(
                painter = painterResource(
                    if (fav) R.drawable.ic_heart_filled else R.drawable.ic_heart,
                ),
                contentDescription = null,
                tint = if (fav) activeTint else inactiveTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
fun AnimatedSkipButton(
    isNext: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 32.dp,
    tint: Color = MaterialTheme.colorScheme.onBackground,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, pressedScale = 0.84f)
    val nudgeX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val dir = if (isNext) 1f else -1f
    val nudgePx = with(LocalDensity.current) { 7.dp.toPx() }

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        nudgeX.snapTo(0f)
                        nudgeX.animateTo(dir * nudgePx, tween(90, easing = FastOutSlowInEasing))
                        nudgeX.animateTo(0f, AppMotion.pressSpring)
                    }
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isNext) AppIcons.SkipNext else AppIcons.SkipPrevious,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer { translationX = nudgeX.value },
        )
    }
}

@Composable
fun AnimatedLibraryTabBar(
    selectedSource: LibrarySource,
    deviceDescription: String,
    playlistsDescription: String,
    favoritesDescription: String,
    longPressLabel: String,
    onSelect: (LibrarySource) -> Unit,
    onLongClick: (LibrarySource) -> Unit,
    modifier: Modifier = Modifier,
) {
    val surfaces = LocalAppSurfaces.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(12.dp)
    val gap = 8.dp
    val sources = LibrarySource.entries
    val selectedIndex = selectedSource.ordinal

    BoxWithConstraints(modifier = modifier.height(44.dp)) {
        val tabWidth = ((maxWidth - gap * 2) / 3f).coerceAtLeast(0.dp)
        val indicatorOffset by animateDpAsState(
            targetValue = (tabWidth + gap) * selectedIndex,
            animationSpec = AppMotion.slideSpring,
            label = "tabPillOffset",
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(surfaces.surface1, shape),
                )
            }
        }

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .height(44.dp)
                .background(MaterialTheme.colorScheme.primary, shape),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            sources.forEach { source ->
                val selected = source == selectedSource
                val interaction = remember { MutableInteractionSource() }
                val pressScale = rememberPressScale(interaction, pressedScale = 0.90f)
                val iconPop by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1f,
                    animationSpec = AppMotion.popSpring,
                    label = "tabIconScale",
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(200),
                    label = "tabIconTint",
                )
                val cd = when (source) {
                    LibrarySource.DEVICE -> deviceDescription
                    LibrarySource.PLAYLISTS -> playlistsDescription
                    LibrarySource.FAVORITES -> favoritesDescription
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .graphicsLayer {
                            val s = pressScale * iconPop
                            scaleX = s
                            scaleY = s
                        }
                        .clip(shape)
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                            onClick = {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(source)
                            },
                            onLongClickLabel = longPressLabel,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongClick(source)
                            },
                        )
                        .semantics { contentDescription = cd },
                    contentAlignment = Alignment.Center,
                ) {
                    when (source) {
                        LibrarySource.DEVICE -> Icon(
                            painter = painterResource(R.drawable.ic_tracks),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        LibrarySource.PLAYLISTS -> Icon(
                            painter = painterResource(R.drawable.ic_playlists),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        LibrarySource.FAVORITES -> AnimatedContent(
                            targetState = selected,
                            transitionSpec = {
                                (fadeIn(tween(140)) + scaleIn(initialScale = 0.72f)) togetherWith
                                    (fadeOut(tween(100)) + scaleOut(targetScale = 0.72f))
                            },
                            label = "favTabIcon",
                        ) { filled ->
                            Icon(
                                painter = painterResource(
                                    if (filled) R.drawable.ic_heart_filled else R.drawable.ic_heart,
                                ),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}