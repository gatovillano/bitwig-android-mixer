package com.bitwig.androidmixer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitwig.androidmixer.model.FxTrackState
import com.bitwig.androidmixer.model.MasterState
import com.bitwig.androidmixer.model.TrackState
import com.bitwig.androidmixer.ui.theme.LocalBitwigColors
import com.bitwig.androidmixer.ui.theme.LocalEInkMode
import com.bitwig.androidmixer.ui.theme.trackAccentColor

private const val ZERO_DB_VALUE = 0.7937f

@Composable
fun MixerScreen(
    tracks: List<TrackState>,
    fxTracks: List<FxTrackState>,
    master: MasterState,
    crossfade: Float,
    selectedTrackIndex: Int,
    onSelectTrack: (Int) -> Unit,
    onVolumeChange: (Int, Float) -> Unit,
    onPanChange: (Int, Float) -> Unit,
    onMuteChange: (Int, Boolean) -> Unit,
    onSoloChange: (Int, Boolean) -> Unit,
    onArmChange: (Int, Boolean) -> Unit,
    onToggleGroupExpand: (Int) -> Unit,
    onTrackCrossfadeMode: (Int, String) -> Unit,
    onCrossfadeChange: (Float) -> Unit,
    onFxVolumeChange: (Int, Float) -> Unit,
    onFxPanChange: (Int, Float) -> Unit,
    onFxMuteChange: (Int, Boolean) -> Unit,
    onFxSoloChange: (Int, Boolean) -> Unit,
    onScrollBank: (String) -> Unit
) {
    val activeTracks = tracks.filter { it.exists }
    val activeFx = fxTracks.filter { it.exists }
    var fineMode by remember { mutableStateOf(false) }
    var showCrossfader by remember { mutableStateOf(false) }
    var showFx by remember { mutableStateOf(true) }
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Header: Fine Mode, FX toggle, Crossfader toggle, Bank scroll
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderChip(
                    label = if (fineMode) "FINO ON" else "FINO",
                    active = fineMode,
                    activeColor = colors.cyan,
                    onClick = { fineMode = !fineMode }
                )
                HeaderChip(
                    label = "FX (${activeFx.size})",
                    active = showFx,
                    activeColor = colors.orange,
                    onClick = { showFx = !showFx }
                )
                HeaderChip(
                    label = "A|B",
                    active = showCrossfader,
                    activeColor = colors.yellow,
                    onClick = { showCrossfader = !showCrossfader }
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onScrollBank("prev") }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Banco anterior", tint = colors.text)
                }
                Text("${activeTracks.size}ch", color = colors.mutedText, fontSize = 11.sp)
                IconButton(onClick = { onScrollBank("next") }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Siguiente banco", tint = colors.text)
                }
            }
        }

        if (showCrossfader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("A", color = colors.orange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                if (isEInk) {
                    StepButton(label = "-", onClick = { onCrossfadeChange((crossfade - 0.05f).coerceIn(0f, 1f)) })
                }
                Slider(
                    value = crossfade,
                    onValueChange = onCrossfadeChange,
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = colors.yellow,
                        activeTrackColor = colors.yellow,
                        inactiveTrackColor = colors.surfaceVariant
                    )
                )
                if (isEInk) {
                    StepButton(label = "+", onClick = { onCrossfadeChange((crossfade + 0.05f).coerceIn(0f, 1f)) })
                }
                Text("B", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LazyRow(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activeTracks, key = { "t_${it.index}" }) { track ->
                    ChannelStrip(
                        name = track.name.ifBlank { "Track ${track.index + 1}" },
                        accentColor = trackAccentColor(track.colorHex, isEInk, colors.orange),
                        volume = track.volume,
                        volumeDisplay = track.volumeDisplay,
                        pan = track.pan,
                        vu = track.vu,
                        mute = track.mute,
                        solo = track.solo,
                        arm = track.arm,
                        isGroup = track.isGroup,
                        isGroupExpanded = track.isGroupExpanded,
                        crossfadeMode = track.crossfadeMode,
                        showCrossfadeBadge = showCrossfader,
                        isMaster = false,
                        isFx = false,
                        isSelected = track.index == selectedTrackIndex,
                        fineMode = fineMode,
                        onSelect = { onSelectTrack(track.index) },
                        onVolumeChange = { onVolumeChange(track.index, it) },
                        onPanChange = { onPanChange(track.index, it) },
                        onMuteToggle = { onMuteChange(track.index, !track.mute) },
                        onSoloToggle = { onSoloChange(track.index, !track.solo) },
                        onArmToggle = { onArmChange(track.index, !track.arm) },
                        onGroupToggle = { onToggleGroupExpand(track.index) },
                        onCycleCrossfade = {
                            val next = when (track.crossfadeMode) {
                                "A" -> "AB"
                                "AB" -> "B"
                                else -> "A"
                            }
                            onTrackCrossfadeMode(track.index, next)
                        }
                    )
                }

                if (showFx) {
                    items(activeFx, key = { "fx_${it.index}" }) { fx ->
                        ChannelStrip(
                            name = fx.name.ifBlank { "FX ${fx.index + 1}" },
                            accentColor = trackAccentColor(fx.colorHex, isEInk, colors.cyan),
                            volume = fx.volume,
                            volumeDisplay = fx.volumeDisplay,
                            pan = fx.pan,
                            vu = fx.vu,
                            mute = fx.mute,
                            solo = fx.solo,
                            arm = false,
                            isGroup = false,
                            isGroupExpanded = false,
                            crossfadeMode = "AB",
                            showCrossfadeBadge = false,
                            isMaster = false,
                            isFx = true,
                            isSelected = false,
                            fineMode = fineMode,
                            onSelect = {},
                            onVolumeChange = { onFxVolumeChange(fx.index, it) },
                            onPanChange = { onFxPanChange(fx.index, it) },
                            onMuteToggle = { onFxMuteChange(fx.index, !fx.mute) },
                            onSoloToggle = { onFxSoloChange(fx.index, !fx.solo) },
                            onArmToggle = {},
                            onGroupToggle = {},
                            onCycleCrossfade = {}
                        )
                    }
                }
            }

            // Pinned Master Strip
            ChannelStrip(
                name = "MASTER",
                accentColor = colors.orange,
                volume = master.volume,
                volumeDisplay = master.volumeDisplay,
                pan = master.pan,
                vu = master.vu,
                mute = master.mute,
                solo = false,
                arm = false,
                isGroup = false,
                isGroupExpanded = false,
                crossfadeMode = "AB",
                showCrossfadeBadge = false,
                isMaster = true,
                isFx = false,
                isSelected = false,
                fineMode = fineMode,
                onSelect = {},
                onVolumeChange = { onVolumeChange(-1, it) },
                onPanChange = { onPanChange(-1, it) },
                onMuteToggle = { onMuteChange(-1, !master.mute) },
                onSoloToggle = {},
                onArmToggle = {},
                onGroupToggle = {},
                onCycleCrossfade = {}
            )
        }
    }
}

@Composable
private fun HeaderChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val bg = when {
        isEInk && active -> colors.text
        isEInk -> colors.surface
        active -> activeColor.copy(alpha = 0.25f)
        else -> colors.surfaceVariant
    }
    val textColor = when {
        isEInk && active -> colors.surface
        isEInk -> colors.text
        active -> activeColor
        else -> colors.mutedText
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .then(
                if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(6.dp))
                else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StepButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalBitwigColors.current
    Box(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(5.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = colors.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ChannelStrip(
    name: String,
    accentColor: Color,
    volume: Float,
    volumeDisplay: String,
    pan: Float,
    vu: Float,
    mute: Boolean,
    solo: Boolean,
    arm: Boolean,
    isGroup: Boolean,
    isGroupExpanded: Boolean,
    crossfadeMode: String,
    showCrossfadeBadge: Boolean,
    isMaster: Boolean,
    isFx: Boolean,
    isSelected: Boolean,
    fineMode: Boolean,
    onSelect: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPanChange: (Float) -> Unit,
    onMuteToggle: () -> Unit,
    onSoloToggle: () -> Unit,
    onArmToggle: () -> Unit,
    onGroupToggle: () -> Unit,
    onCycleCrossfade: () -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val borderColor = if (isEInk) colors.border else if (isSelected) colors.orange else colors.surfaceVariant
    val borderWidth = if (isEInk && isSelected) 2.5.dp else if (isEInk) 1.dp else 1.5.dp
    val stepDelta = if (fineMode) 0.02f else 0.05f

    Column(
        modifier = Modifier
            .width(if (isEInk) 104.dp else 96.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface)
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .clickable { onSelect() }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isEInk && isSelected) 6.dp else 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .then(if (isGroup) Modifier.clickable { onGroupToggle() } else Modifier)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isGroup) {
                Icon(
                    imageVector = if (isGroupExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                    contentDescription = "Grupo",
                    tint = colors.orange,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = name,
                color = colors.text,
                fontSize = 12.sp,
                fontWeight = if (isEInk && isSelected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        // Pan slider (double-tap label or area resets to center)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { onPanChange(0.5f) })
                }
        ) {
            Slider(
                value = pan,
                onValueChange = onPanChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                colors = SliderDefaults.colors(
                    thumbColor = colors.cyan,
                    activeTrackColor = if (isEInk) colors.cyan else colors.cyan.copy(alpha = 0.6f),
                    inactiveTrackColor = colors.surfaceVariant
                )
            )
        }
        if (isEInk) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StepButton(
                    label = "◀",
                    onClick = { onPanChange((pan - stepDelta).coerceIn(0f, 1f)) },
                    modifier = Modifier.weight(1f).height(22.dp)
                )
                StepButton(
                    label = "C",
                    onClick = { onPanChange(0.5f) },
                    modifier = Modifier.weight(1f).height(22.dp)
                )
                StepButton(
                    label = "▶",
                    onClick = { onPanChange((pan + stepDelta).coerceIn(0f, 1f)) },
                    modifier = Modifier.weight(1f).height(22.dp)
                )
            }
        }

        // Mute / Solo / Arm
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToggleBadge(
                label = "M",
                active = mute,
                activeColor = colors.yellow,
                modifier = Modifier.weight(1f),
                onClick = onMuteToggle
            )
            if (!isMaster) {
                ToggleBadge(
                    label = "S",
                    active = solo,
                    activeColor = colors.cyan,
                    modifier = Modifier.weight(1f),
                    onClick = onSoloToggle
                )
                if (!isFx) {
                    ToggleBadge(
                        label = "R",
                        active = arm,
                        activeColor = colors.red,
                        modifier = Modifier.weight(1f),
                        onClick = onArmToggle
                    )
                }
            }
        }

        if (showCrossfadeBadge && !isMaster && !isFx) {
            Spacer(modifier = Modifier.height(4.dp))
            val cfColor = when (crossfadeMode) {
                "A" -> colors.orange
                "B" -> colors.cyan
                else -> colors.mutedText
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isEInk) colors.surface else colors.surfaceVariant)
                    .then(
                        if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(4.dp))
                        else Modifier
                    )
                    .clickable { onCycleCrossfade() },
                contentAlignment = Alignment.Center
            ) {
                Text(crossfadeMode, color = cfColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Vertical Multitouch Fader + VU Meter (omitted in E-Ink to avoid flicker/ghosting)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VerticalMultitouchFader(
                value = volume,
                accentColor = accentColor,
                fineMode = fineMode,
                onValueChange = onVolumeChange,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            if (!isEInk) {
                VuMeterBar(
                    level = vu,
                    modifier = Modifier
                        .width(10.dp)
                        .fillMaxHeight()
                )
            }
        }

        if (isEInk) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StepButton(
                    label = "-",
                    onClick = { onVolumeChange((volume - stepDelta).coerceIn(0f, 1f)) },
                    modifier = Modifier.weight(1f)
                )
                StepButton(
                    label = "+",
                    onClick = { onVolumeChange((volume + stepDelta).coerceIn(0f, 1f)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = volumeDisplay.ifBlank { "${(volume * 100).toInt()}%" },
            color = colors.mutedText,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ToggleBadge(
    label: String,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val bg = when {
        isEInk && active -> colors.text
        isEInk -> colors.surface
        active -> activeColor
        else -> colors.surfaceVariant
    }
    val textColor = when {
        isEInk && active -> colors.surface
        isEInk -> colors.text
        active -> Color.Black
        else -> colors.text
    }

    Box(
        modifier = modifier
            .height(24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .then(
                if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(5.dp))
                else Modifier
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun VerticalMultitouchFader(
    value: Float,
    accentColor: Color,
    fineMode: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentValue by rememberUpdatedState(value)
    val currentFine by rememberUpdatedState(fineMode)
    val currentCallback by rememberUpdatedState(onValueChange)
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { currentCallback(ZERO_DB_VALUE) })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    var lastY = down.position.y
                    var localValue = currentValue
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                        val dy = change.position.y - lastY
                        lastY = change.position.y
                        if (dy != 0f) {
                            change.consume()
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val scale = if (currentFine) 0.25f else 1.0f
                            localValue = (localValue - (dy / h) * scale).coerceIn(0f, 1f)
                            currentCallback(localValue)
                        }
                    }
                }
            }
    ) {
        val trackWidth = 8.dp.toPx()
        val centerX = size.width / 2f
        val thumbHeight = 22.dp.toPx()
        val usableHeight = (size.height - thumbHeight).coerceAtLeast(1f)
        val thumbY = (1f - value.coerceIn(0f, 1f)) * usableHeight

        // Background rail
        drawRoundRect(
            color = if (isEInk) colors.surface else colors.surfaceVariant,
            topLeft = Offset(centerX - trackWidth / 2f, 0f),
            size = Size(trackWidth, size.height),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        if (isEInk) {
            drawRoundRect(
                color = colors.border,
                topLeft = Offset(centerX - trackWidth / 2f, 0f),
                size = Size(trackWidth, size.height),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // 0 dB tick mark
        val zeroDbY = (1f - ZERO_DB_VALUE) * usableHeight + thumbHeight / 2f
        drawLine(
            color = if (isEInk) colors.border else colors.mutedText.copy(alpha = 0.5f),
            start = Offset(2.dp.toPx(), zeroDbY),
            end = Offset(size.width - 2.dp.toPx(), zeroDbY),
            strokeWidth = 1.dp.toPx()
        )

        // Active fill
        drawRoundRect(
            color = if (isEInk) colors.text else accentColor.copy(alpha = 0.7f),
            topLeft = Offset(centerX - trackWidth / 2f, thumbY + thumbHeight / 2f),
            size = Size(trackWidth, size.height - (thumbY + thumbHeight / 2f)),
            cornerRadius = CornerRadius(4.dp.toPx())
        )

        // Fader cap
        drawRoundRect(
            color = if (isEInk) colors.surface else colors.text,
            topLeft = Offset(4.dp.toPx(), thumbY),
            size = Size(size.width - 8.dp.toPx(), thumbHeight),
            cornerRadius = CornerRadius(5.dp.toPx())
        )
        if (isEInk) {
            drawRoundRect(
                color = colors.border,
                topLeft = Offset(4.dp.toPx(), thumbY),
                size = Size(size.width - 8.dp.toPx(), thumbHeight),
                cornerRadius = CornerRadius(5.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
        }
        drawLine(
            color = if (isEInk) colors.text else colors.bg,
            start = Offset(8.dp.toPx(), thumbY + thumbHeight / 2f),
            end = Offset(size.width - 8.dp.toPx(), thumbY + thumbHeight / 2f),
            strokeWidth = 2.dp.toPx()
        )
    }
}

@Composable
private fun VuMeterBar(
    level: Float,
    modifier: Modifier = Modifier
) {
    val colors = LocalBitwigColors.current
    Canvas(modifier = modifier) {
        val clamped = level.coerceIn(0f, 1f)
        drawRoundRect(
            color = colors.surfaceVariant,
            cornerRadius = CornerRadius(3.dp.toPx())
        )
        val activeHeight = size.height * clamped
        if (activeHeight > 1f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.red, colors.yellow, colors.green),
                    startY = 0f,
                    endY = size.height
                ),
                topLeft = Offset(0f, size.height - activeHeight),
                size = Size(size.width, activeHeight),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
        }
    }
}
