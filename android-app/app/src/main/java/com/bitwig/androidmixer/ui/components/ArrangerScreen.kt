package com.bitwig.androidmixer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitwig.androidmixer.model.ArrangerState
import com.bitwig.androidmixer.model.CueMarkerState
import com.bitwig.androidmixer.model.TrackState
import com.bitwig.androidmixer.model.TransportState
import com.bitwig.androidmixer.ui.theme.LocalBitwigColors
import com.bitwig.androidmixer.ui.theme.LocalEInkMode
import com.bitwig.androidmixer.ui.theme.parseHexColor
import com.bitwig.androidmixer.ui.theme.trackAccentColor
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ArrangerScreen(
    arranger: ArrangerState,
    transport: TransportState,
    tracks: List<TrackState>,
    cueMarkers: List<CueMarkerState>,
    selectedTrackIndex: Int,
    onSelectTrack: (Int) -> Unit,
    onSeek: (Double) -> Unit,
    onToggleLoop: () -> Unit,
    onPrevCue: () -> Unit,
    onNextCue: () -> Unit,
    onAddCue: () -> Unit,
    onToggleFollow: () -> Unit,
    onLaunchCueMarker: (Int) -> Unit,
    onReturnAllToArrangement: () -> Unit,
    onReturnTrackToArrangement: (Int) -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val activeTracks = tracks.filter { it.exists }
    val activeCues = cueMarkers.filter { it.exists }.sortedBy { it.position }
    val beatsPerBar = arranger.timeSigNumerator.coerceAtLeast(1)

    var dpPerBeat by remember { mutableFloatStateOf(20f) }
    var scrollBeats by remember { mutableDoubleStateOf(0.0) }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    val vScroll = rememberScrollState()

    val dpPerBeatPx = with(density) { dpPerBeat.dp.toPx() }
    val visibleBeats = if (viewportWidthPx > 0 && dpPerBeatPx > 0f) {
        viewportWidthPx / dpPerBeatPx.toDouble()
    } else {
        16.0
    }

    val maxBeatContent = max(
        256.0,
        max(
            arranger.playPosition + beatsPerBar * 16.0,
            max(
                arranger.loopStart + arranger.loopDuration + beatsPerBar * 8.0,
                (activeCues.maxOfOrNull { it.position } ?: 0.0) + beatsPerBar * 16.0
            )
        )
    )

    // Keep playhead in view when Playback Follow is enabled
    LaunchedEffect(arranger.playPosition, arranger.isPlaybackFollow, visibleBeats) {
        if (arranger.isPlaybackFollow && visibleBeats > 0.0) {
            val leftMargin = visibleBeats * 0.15
            val rightMargin = visibleBeats * 0.75
            if (arranger.playPosition < scrollBeats + leftMargin ||
                arranger.playPosition > scrollBeats + rightMargin
            ) {
                scrollBeats = (arranger.playPosition - visibleBeats * 0.3).coerceAtLeast(0.0)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        // Top Arranger Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = arranger.playPositionFormatted.ifBlank { "1.1.1.00" },
                    color = if (isEInk) colors.text else colors.orange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${arranger.timeSigNumerator}/${arranger.timeSigDenominator}",
                    color = colors.mutedText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            ArrangerToolbarChip(
                icon = Icons.Default.SkipPrevious,
                label = "Cue",
                active = false,
                onClick = onPrevCue
            )
            ArrangerToolbarChip(
                icon = Icons.Default.AddLocationAlt,
                label = "+Cue",
                active = false,
                onClick = onAddCue
            )
            ArrangerToolbarChip(
                icon = Icons.Default.SkipNext,
                label = "Cue",
                active = false,
                onClick = onNextCue
            )
            ArrangerToolbarChip(
                icon = Icons.Default.Loop,
                label = "Loop",
                active = transport.isLoopEnabled,
                activeColor = colors.cyan,
                onClick = onToggleLoop
            )
            ArrangerToolbarChip(
                icon = Icons.Default.MyLocation,
                label = "Follow",
                active = arranger.isPlaybackFollow,
                activeColor = colors.green,
                onClick = onToggleFollow
            )
            ArrangerToolbarChip(
                icon = Icons.Default.ZoomOut,
                label = null,
                active = false,
                onClick = { dpPerBeat = (dpPerBeat * 0.75f).coerceIn(8f, 56f) }
            )
            ArrangerToolbarChip(
                icon = Icons.Default.ZoomIn,
                label = null,
                active = false,
                onClick = { dpPerBeat = (dpPerBeat * 1.33f).coerceIn(8f, 56f) }
            )
            ArrangerToolbarChip(
                icon = Icons.AutoMirrored.Filled.Undo,
                label = "All->Arr",
                active = false,
                onClick = onReturnAllToArrangement
            )
        }

        // Cue Markers Quick Strip
        if (activeCues.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = "Cue Markers",
                    tint = colors.cyan,
                    modifier = Modifier.size(14.dp)
                )
                activeCues.forEach { cue ->
                    val cueColor = if (isEInk) colors.text else parseHexColor(cue.colorHex)
                    val barNum = (cue.position / beatsPerBar).toInt() + 1
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isEInk) colors.surface else colors.surfaceVariant)
                            .border(
                                1.dp,
                                if (isEInk) colors.border else cueColor.copy(alpha = 0.6f),
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { onLaunchCueMarker(cue.index) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(cueColor)
                        )
                        Text(
                            text = cue.name.ifBlank { "Cue ${cue.index + 1}" },
                            color = colors.text,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = "B$barNum",
                            color = colors.mutedText,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        val trackHeaderWidth = 124.dp
        val rulerHeight = 42.dp
        val trackRowHeight = 52.dp

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(8.dp))
        ) {
            // Header Row: Corner + Viewport-sized Timeline Ruler
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rulerHeight)
            ) {
                Box(
                    modifier = Modifier
                        .width(trackHeaderWidth)
                        .fillMaxHeight()
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "TRACKS (${activeTracks.size})",
                        color = colors.mutedText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clipToBounds()
                        .onSizeChanged { viewportWidthPx = it.width }
                        .pointerInput(dpPerBeatPx, maxBeatContent) {
                            detectHorizontalDragGestures { change, dragAmount ->
                                change.consume()
                                val deltaBeats = -dragAmount / dpPerBeatPx
                                scrollBeats = (scrollBeats + deltaBeats).coerceIn(0.0, maxBeatContent)
                            }
                        }
                        .pointerInput(dpPerBeatPx) {
                            detectTapGestures { offset ->
                                val tappedBeat = (scrollBeats + offset.x / dpPerBeatPx).roundToInt().coerceAtLeast(0)
                                onSeek(tappedBeat.toDouble())
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val h = size.height
                        val w = size.width
                        val startBeat = scrollBeats
                        val endBeat = startBeat + (w / dpPerBeatPx)

                        drawRect(
                            color = if (isEInk) Color.White else colors.surfaceVariant,
                            size = size
                        )

                        // Loop range bar
                        val loopStartX = ((arranger.loopStart - startBeat) * dpPerBeatPx).toFloat()
                        val loopWidth = (arranger.loopDuration * dpPerBeatPx).toFloat()
                        if (loopStartX + loopWidth > 0f && loopStartX < w && loopWidth > 1f) {
                            val clampedStart = loopStartX.coerceIn(0f, w)
                            val clampedEnd = (loopStartX + loopWidth).coerceIn(0f, w)
                            val clampedW = (clampedEnd - clampedStart).coerceAtLeast(0f)
                            if (clampedW > 0f) {
                                val loopColor = when {
                                    isEInk && transport.isLoopEnabled -> Color.Black
                                    isEInk -> Color.DarkGray
                                    transport.isLoopEnabled -> colors.cyan
                                    else -> colors.mutedText.copy(alpha = 0.35f)
                                }
                                drawRect(
                                    color = loopColor.copy(alpha = if (transport.isLoopEnabled) 0.25f else 0.1f),
                                    topLeft = Offset(clampedStart, 0f),
                                    size = Size(clampedW, h * 0.28f)
                                )
                                drawRect(
                                    color = loopColor,
                                    topLeft = Offset(clampedStart, 0f),
                                    size = Size(clampedW, 3.dp.toPx())
                                )
                            }
                        }

                        // Visible Bars & Beats
                        val labelEveryBars = when {
                            dpPerBeat < 12f -> 4
                            dpPerBeat < 18f -> 2
                            else -> 1
                        }
                        val firstBeat = floor(startBeat).toInt().coerceAtLeast(0)
                        val lastBeat = ceil(endBeat).toInt().coerceAtLeast(firstBeat)

                        for (beat in firstBeat..lastBeat) {
                            val x = ((beat - startBeat) * dpPerBeatPx).toFloat()
                            if (x < -1f || x > w + 1f) continue
                            val isBar = beat % beatsPerBar == 0
                            if (isBar) {
                                drawLine(
                                    color = colors.border,
                                    start = Offset(x, h * 0.28f),
                                    end = Offset(x, h),
                                    strokeWidth = 1.2.dp.toPx()
                                )
                                val barIndex = beat / beatsPerBar + 1
                                val textX = x + 3.dp.toPx()
                                if ((barIndex - 1) % labelEveryBars == 0 && textX >= 0f && textX < w - 18.dp.toPx()) {
                                    drawText(
                                        textMeasurer = textMeasurer,
                                        text = "$barIndex",
                                        topLeft = Offset(textX, h * 0.34f),
                                        softWrap = false,
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = colors.text,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    )
                                }
                            } else if (dpPerBeat >= 18f) {
                                drawLine(
                                    color = colors.border.copy(alpha = 0.4f),
                                    start = Offset(x, h * 0.7f),
                                    end = Offset(x, h),
                                    strokeWidth = 0.8.dp.toPx()
                                )
                            }
                        }

                        // Cue Marker flags
                        activeCues.forEach { cue ->
                            val cx = ((cue.position - startBeat) * dpPerBeatPx).toFloat()
                            if (cx >= -10f && cx <= w + 10f) {
                                val cueColor = if (isEInk) Color.Black else parseHexColor(cue.colorHex)
                                val flagPath = Path().apply {
                                    moveTo(cx, 0f)
                                    lineTo(cx + 8.dp.toPx(), 0f)
                                    lineTo(cx + 8.dp.toPx(), 10.dp.toPx())
                                    lineTo(cx, 14.dp.toPx())
                                    close()
                                }
                                drawPath(path = flagPath, color = cueColor)
                            }
                        }

                        // Playhead
                        val px = ((arranger.playPosition - startBeat) * dpPerBeatPx).toFloat()
                        if (px >= -8f && px <= w + 8f) {
                            val playheadColor = if (isEInk) Color.Black else colors.orange
                            val headPath = Path().apply {
                                moveTo(px - 5.dp.toPx(), 0f)
                                lineTo(px + 5.dp.toPx(), 0f)
                                lineTo(px, 9.dp.toPx())
                                close()
                            }
                            drawPath(path = headPath, color = playheadColor)
                            drawLine(
                                color = playheadColor,
                                start = Offset(px, 0f),
                                end = Offset(px, h),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colors.border)

            // Body: Track Headers + Viewport-sized Track Lanes
            if (activeTracks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Conecta con Bitwig para visualizar el Arranger",
                        color = colors.mutedText,
                        fontSize = 13.sp
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(vScroll)
                ) {
                    // Left Track Headers Column
                    Column(modifier = Modifier.width(trackHeaderWidth)) {
                        activeTracks.forEach { track ->
                            val trackColor = trackAccentColor(track.colorHex, isEInk, colors.orange)
                            val isSelected = track.index == selectedTrackIndex
                            val playingClip = track.clips.firstOrNull { it.isPlaying }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(trackRowHeight)
                                    .background(
                                        if (isSelected) colors.surfaceVariant else colors.surface
                                    )
                                    .clickable { onSelectTrack(track.index) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(trackColor)
                                    )
                                    Text(
                                        text = track.name.ifBlank { "Track ${track.index + 1}" },
                                        color = colors.text,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MiniStatusBadge("M", track.mute, colors.orange)
                                    MiniStatusBadge("S", track.solo, colors.cyan)
                                    MiniStatusBadge("R", track.arm, colors.red)
                                    Spacer(modifier = Modifier.weight(1f))
                                    if (playingClip != null) {
                                        Text(
                                            text = "Arr ↩",
                                            color = if (isEInk) colors.text else colors.green,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .border(
                                                    1.dp,
                                                    if (isEInk) colors.border else colors.green,
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .clickable { onReturnTrackToArrangement(track.index) }
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        }
                    }

                    // Right Viewport-sized Lanes (pan horizontally with drag)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clipToBounds()
                            .pointerInput(dpPerBeatPx, maxBeatContent) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val deltaBeats = -dragAmount / dpPerBeatPx
                                    scrollBeats = (scrollBeats + deltaBeats).coerceIn(0.0, maxBeatContent)
                                }
                            }
                    ) {
                        activeTracks.forEach { track ->
                            val trackColor = trackAccentColor(track.colorHex, isEInk, colors.orange)
                            val playingClip = track.clips.firstOrNull { it.isPlaying }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(trackRowHeight)
                                    .clickable { onSelectTrack(track.index) }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val h = size.height
                                    val w = size.width
                                    val startBeat = scrollBeats
                                    val endBeat = startBeat + (w / dpPerBeatPx)

                                    // Loop band
                                    val loopStartX = ((arranger.loopStart - startBeat) * dpPerBeatPx).toFloat()
                                    val loopWidth = (arranger.loopDuration * dpPerBeatPx).toFloat()
                                    if (transport.isLoopEnabled && loopStartX + loopWidth > 0f && loopStartX < w && loopWidth > 1f) {
                                        val clampedStart = loopStartX.coerceIn(0f, w)
                                        val clampedEnd = (loopStartX + loopWidth).coerceIn(0f, w)
                                        drawRect(
                                            color = (if (isEInk) Color.Black else colors.cyan).copy(alpha = 0.08f),
                                            topLeft = Offset(clampedStart, 0f),
                                            size = Size((clampedEnd - clampedStart).coerceAtLeast(0f), h)
                                        )
                                    }

                                    // Bar grid lines
                                    val firstBarBeat = (floor(startBeat / beatsPerBar).toInt() * beatsPerBar).coerceAtLeast(0)
                                    val lastBeat = ceil(endBeat).toInt().coerceAtLeast(firstBarBeat)
                                    for (beat in firstBarBeat..lastBeat step beatsPerBar) {
                                        val x = ((beat - startBeat) * dpPerBeatPx).toFloat()
                                        if (x >= 0f && x <= w) {
                                            drawLine(
                                                color = colors.border.copy(alpha = 0.55f),
                                                start = Offset(x, 0f),
                                                end = Offset(x, h),
                                                strokeWidth = 0.8.dp.toPx()
                                            )
                                        }
                                    }

                                    // Cue marker vertical guides
                                    activeCues.forEach { cue ->
                                        val cx = ((cue.position - startBeat) * dpPerBeatPx).toFloat()
                                        if (cx >= 0f && cx <= w) {
                                            val cueColor = if (isEInk) Color.DarkGray else parseHexColor(cue.colorHex)
                                            drawLine(
                                                color = cueColor.copy(alpha = 0.35f),
                                                start = Offset(cx, 0f),
                                                end = Offset(cx, h),
                                                strokeWidth = 1.dp.toPx()
                                            )
                                        }
                                    }

                                    // Playhead & live VU pulse
                                    val px = ((arranger.playPosition - startBeat) * dpPerBeatPx).toFloat()
                                    if (px >= -36.dp.toPx() && px <= w + 36.dp.toPx()) {
                                        val vuWidth = track.vu.coerceIn(0f, 1f) * 36.dp.toPx()
                                        if (vuWidth > 1f) {
                                            val vuLeft = (px - vuWidth).coerceIn(0f, w)
                                            val vuRight = px.coerceIn(0f, w)
                                            if (vuRight > vuLeft) {
                                                drawRect(
                                                    color = trackColor.copy(alpha = if (isEInk) 0.25f else 0.45f),
                                                    topLeft = Offset(vuLeft, h * 0.25f),
                                                    size = Size(vuRight - vuLeft, h * 0.5f)
                                                )
                                            }
                                        }
                                        if (px >= 0f && px <= w) {
                                            val playheadColor = if (isEInk) Color.Black else colors.orange
                                            drawLine(
                                                color = playheadColor,
                                                start = Offset(px, 0f),
                                                end = Offset(px, h),
                                                strokeWidth = 1.8.dp.toPx()
                                            )
                                        }
                                    }
                                }

                                if (playingClip != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(start = 8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isEInk) Color.White else trackColor.copy(alpha = 0.2f)
                                            )
                                            .border(
                                                1.dp,
                                                if (isEInk) Color.Black else trackColor,
                                                RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Launcher: ${playingClip.name.ifBlank { "Clip ${playingClip.scene + 1}" }}",
                                            color = colors.text,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArrangerToolbarChip(
    icon: ImageVector,
    label: String?,
    active: Boolean,
    activeColor: Color? = null,
    onClick: () -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val tint = activeColor ?: colors.orange
    val bg = when {
        active && isEInk -> Color.Black
        active -> tint.copy(alpha = 0.2f)
        else -> colors.surface
    }
    val fg = when {
        active && isEInk -> Color.White
        active -> tint
        else -> colors.text
    }
    val borderColor = if (active && !isEInk) tint else colors.border

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(15.dp)
        )
        if (label != null) {
            Text(
                text = label,
                color = fg,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun MiniStatusBadge(
    letter: String,
    active: Boolean,
    activeColor: Color
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val bg = when {
        active && isEInk -> Color.Black
        active -> activeColor.copy(alpha = 0.25f)
        else -> Color.Transparent
    }
    val fg = when {
        active && isEInk -> Color.White
        active -> activeColor
        else -> colors.mutedText.copy(alpha = 0.5f)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(bg)
            .border(
                0.5.dp,
                if (active) (if (isEInk) Color.Black else activeColor) else colors.border.copy(alpha = 0.4f),
                RoundedCornerShape(3.dp)
            )
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            color = fg,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
