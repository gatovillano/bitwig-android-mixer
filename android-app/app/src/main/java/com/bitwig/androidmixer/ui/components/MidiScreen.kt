package com.bitwig.androidmixer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitwig.androidmixer.model.DeviceState
import com.bitwig.androidmixer.model.TrackState
import com.bitwig.androidmixer.ui.theme.LocalBitwigColors
import com.bitwig.androidmixer.ui.theme.LocalEInkMode
import com.bitwig.androidmixer.ui.theme.parseHexColor
import com.bitwig.androidmixer.ui.theme.trackAccentColor

private enum class MidiMode(val label: String, val icon: ImageVector) {
    KEYBOARD("Teclado", Icons.Default.Piano),
    PADS("Pads", Icons.Default.GridOn),
    CHORDS("Acordes", Icons.Default.MusicNote)
}

private val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

private enum class MidiScale(val label: String, val intervals: List<Int>) {
    CHROMATIC("Cromática", listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)),
    MAJOR("Mayor", listOf(0, 2, 4, 5, 7, 9, 11)),
    MINOR("Menor", listOf(0, 2, 3, 5, 7, 8, 10)),
    DORIAN("Dórica", listOf(0, 2, 3, 5, 7, 9, 10)),
    MIXOLYDIAN("Mixolidia", listOf(0, 2, 4, 5, 7, 9, 10)),
    PENTATONIC("Pentatónica", listOf(0, 3, 5, 7, 10))
}

private data class ChordPadDef(
    val label: String,
    val subtitle: String,
    val pitches: List<Int>
)

@Composable
fun MidiScreen(
    tracks: List<TrackState>,
    selectedTrackIndex: Int,
    device: DeviceState,
    onSelectTrack: (Int) -> Unit,
    onDeviceNav: (String) -> Unit,
    onNoteOn: (Int, Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    onScrollDrumPads: (String) -> Unit,
    onToggleGroupExpand: (Int) -> Unit = {}
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current

    var mode by remember { mutableStateOf(if (device.hasDrumPads) MidiMode.PADS else MidiMode.KEYBOARD) }
    var velocity by remember { mutableIntStateOf(100) }

    val activeTracks = tracks.filter { it.exists }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Track selector strip for routing MIDI
        if (activeTracks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                activeTracks.forEach { track ->
                    val isSelected = track.index == selectedTrackIndex
                    val accent = trackAccentColor(track.colorHex, isEInk, colors.orange)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when {
                                    isSelected && isEInk -> Color.Black
                                    isSelected -> accent.copy(alpha = 0.22f)
                                    else -> colors.surface
                                }
                            )
                            .border(
                                1.dp,
                                if (isSelected && !isEInk) accent else colors.border,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { onSelectTrack(track.index) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(3.5.dp))
                                .background(if (isSelected && isEInk) Color.White else accent)
                        )
                        if (track.isGroup) {
                            Icon(
                                imageVector = if (track.isGroupExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                contentDescription = "Expandir grupo",
                                tint = if (isSelected && isEInk) Color.White else accent,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onToggleGroupExpand(track.index) }
                            )
                        }
                        Text(
                            text = track.name.ifBlank { "Track ${track.index + 1}" },
                            color = if (isSelected && isEInk) Color.White else colors.text,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Device Navigation + Mode Switcher + Velocity
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Device Navigator
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Dispositivo anterior",
                    tint = colors.text,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onDeviceNav("prev_device") }
                )
                Column(modifier = Modifier.width(120.dp)) {
                    Text(
                        text = if (device.exists) device.name else "Sin dispositivo",
                        color = colors.text,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(device.trackName.ifBlank { "Pista" })
                            if (device.hasDrumPads) append(" • Drum")
                        },
                        color = if (device.hasDrumPads && !isEInk) colors.orange else colors.mutedText,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Siguiente dispositivo",
                    tint = colors.text,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onDeviceNav("next_device") }
                )
            }

            // Mode Tabs
            MidiMode.entries.forEach { m ->
                val selected = mode == m
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                selected && isEInk -> Color.Black
                                selected -> colors.orange.copy(alpha = 0.2f)
                                else -> colors.surface
                            }
                        )
                        .border(
                            1.dp,
                            if (selected && !isEInk) colors.orange else colors.border,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { mode = m }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = m.icon,
                        contentDescription = m.label,
                        tint = when {
                            selected && isEInk -> Color.White
                            selected -> colors.orange
                            else -> colors.text
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = m.label,
                        color = when {
                            selected && isEInk -> Color.White
                            selected -> colors.orange
                            else -> colors.text
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Velocity selector
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Vel", color = colors.mutedText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                listOf(80, 100, 127).forEach { v ->
                    val sel = velocity == v
                    Text(
                        text = "$v",
                        color = when {
                            sel && isEInk -> Color.White
                            sel -> colors.cyan
                            else -> colors.mutedText
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when {
                                    sel && isEInk -> Color.Black
                                    sel -> colors.cyan.copy(alpha = 0.2f)
                                    else -> Color.Transparent
                                }
                            )
                            .clickable { velocity = v }
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Main Instrument Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (mode) {
                MidiMode.KEYBOARD -> KeyboardInstrument(
                    velocity = velocity,
                    onNoteOn = onNoteOn,
                    onNoteOff = onNoteOff
                )
                MidiMode.PADS -> DrumPadsInstrument(
                    device = device,
                    velocity = velocity,
                    onNoteOn = onNoteOn,
                    onNoteOff = onNoteOff,
                    onScrollDrumPads = onScrollDrumPads
                )
                MidiMode.CHORDS -> ChordsInstrument(
                    velocity = velocity,
                    onNoteOn = onNoteOn,
                    onNoteOff = onNoteOff
                )
            }
        }
    }
}

@Composable
private fun KeyboardInstrument(
    velocity: Int,
    onNoteOn: (Int, Int) -> Unit,
    onNoteOff: (Int) -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val density = LocalDensity.current

    var baseOctave by remember { mutableIntStateOf(3) } // C3 = 48
    var octaveSpan by remember { mutableIntStateOf(2) } // 1 or 2 octaves
    var scale by remember { mutableStateOf(MidiScale.CHROMATIC) }
    var rootNote by remember { mutableIntStateOf(0) }

    val activePointers = remember { mutableStateMapOf<PointerId, Int>() }
    val activePitches = activePointers.values.toSet()

    DisposableEffect(Unit) {
        onDispose {
            activePointers.values.toSet().forEach { onNoteOff(it) }
            activePointers.clear()
        }
    }

    val startMidi = ((baseOctave + 1) * 12).coerceIn(12, 96)
    val totalSemitones = octaveSpan * 12 + 1
    val whitePitches = remember(startMidi, totalSemitones) {
        (0 until totalSemitones).map { startMidi + it }.filter { (it % 12) !in setOf(1, 3, 6, 8, 10) }
    }
    val blackPitches = remember(startMidi, totalSemitones) {
        (0 until totalSemitones).map { startMidi + it }.filter { (it % 12) in setOf(1, 3, 6, 8, 10) }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Keyboard Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallControlPill("Oct -") { baseOctave = (baseOctave - 1).coerceAtLeast(0) }
            Text(
                text = "C$baseOctave",
                color = colors.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            SmallControlPill("Oct +") { baseOctave = (baseOctave + 1).coerceAtMost(6) }
            SmallControlPill(if (octaveSpan == 1) "1 Oct" else "2 Oct") {
                octaveSpan = if (octaveSpan == 1) 2 else 1
            }
            SmallControlPill("Escala: ${scale.label}") {
                val entries = MidiScale.entries
                scale = entries[(entries.indexOf(scale) + 1) % entries.size]
            }
            if (scale != MidiScale.CHROMATIC) {
                SmallControlPill("Raíz: ${NOTE_NAMES[rootNote]}") {
                    rootNote = (rootNote + 1) % 12
                }
            }
        }

        // Multi-touch Piano Surface
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, colors.border, RoundedCornerShape(8.dp))
        ) {
            val whiteCount = whitePitches.size.coerceAtLeast(1)
            val whiteWidthDp = maxWidth / whiteCount
            val blackWidthDp = whiteWidthDp * 0.62f
            val blackHeightDp = maxHeight * 0.6f
            val whiteWidthPx = with(density) { whiteWidthDp.toPx() }
            val blackWidthPx = with(density) { blackWidthDp.toPx() }
            val blackHeightPx = with(density) { blackHeightDp.toPx() }

            fun pitchAt(x: Float, y: Float): Int? {
                if (y <= blackHeightPx) {
                    for (bp in blackPitches) {
                        val whiteBefore = whitePitches.count { it < bp }
                        val centerX = whiteBefore * whiteWidthPx
                        if (x >= centerX - blackWidthPx / 2f && x <= centerX + blackWidthPx / 2f) {
                            return bp
                        }
                    }
                }
                val idx = (x / whiteWidthPx).toInt().coerceIn(0, whitePitches.lastIndex)
                return whitePitches.getOrNull(idx)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(whitePitches, blackPitches, velocity, whiteWidthPx, blackHeightPx) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { change ->
                                    val id = change.id
                                    if (change.pressed) {
                                        val newPitch = pitchAt(change.position.x, change.position.y)
                                        val prevPitch = activePointers[id]
                                        if (newPitch != null && newPitch != prevPitch) {
                                            if (prevPitch != null) {
                                                activePointers.remove(id)
                                                if (prevPitch !in activePointers.values) {
                                                    onNoteOff(prevPitch)
                                                }
                                            }
                                            val alreadyHeld = newPitch in activePointers.values
                                            activePointers[id] = newPitch
                                            if (!alreadyHeld) {
                                                onNoteOn(newPitch, velocity)
                                            }
                                        }
                                    } else {
                                        val prevPitch = activePointers.remove(id)
                                        if (prevPitch != null && prevPitch !in activePointers.values) {
                                            onNoteOff(prevPitch)
                                        }
                                    }
                                    change.consume()
                                }
                            }
                        }
                    }
            ) {
                // White keys
                Row(modifier = Modifier.fillMaxSize()) {
                    whitePitches.forEach { pitch ->
                        val isPressed = pitch in activePitches
                        val inScale = ((pitch - rootNote + 120) % 12) in scale.intervals
                        val bg = when {
                            isPressed && isEInk -> Color.Black
                            isPressed -> colors.orange
                            isEInk -> Color.White
                            inScale -> Color(0xFFE8ECF2)
                            else -> Color(0xFFB0B6C2)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bg)
                                .border(0.8.dp, Color(0xFF22252B)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (pitch % 12 == 0 || isPressed) {
                                val oct = (pitch / 12) - 1
                                Text(
                                    text = "${NOTE_NAMES[pitch % 12]}$oct",
                                    color = if (isPressed) Color.White else Color(0xFF333740),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Black keys
                blackPitches.forEach { bp ->
                    val isPressed = bp in activePitches
                    val whiteBefore = whitePitches.count { it < bp }
                    val xOffsetDp = whiteWidthDp * whiteBefore - (blackWidthDp / 2f)
                    val bg = when {
                        isPressed -> colors.orange
                        isEInk -> Color.Black
                        else -> Color(0xFF191B20)
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = xOffsetDp)
                            .width(blackWidthDp)
                            .height(blackHeightDp)
                            .clip(RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
                            .background(bg)
                            .border(
                                1.dp,
                                if (isEInk) Color.Black else Color(0xFF3C404B),
                                RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun DrumPadsInstrument(
    device: DeviceState,
    velocity: Int,
    onNoteOn: (Int, Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    onScrollDrumPads: (String) -> Unit,
    onToggleGroupExpand: (Int) -> Unit = {}
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val baseNote = device.drumBaseNote

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Bank Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallControlPill("< Banco") { onScrollDrumPads("prev") }
                SmallControlPill("Banco >") { onScrollDrumPads("next") }
                val noteLow = "${NOTE_NAMES[baseNote % 12]}${(baseNote / 12) - 1}"
                val high = (baseNote + 15).coerceAtMost(127)
                val noteHigh = "${NOTE_NAMES[high % 12]}${(high / 12) - 1}"
                Text(
                    text = "$noteLow – $noteHigh",
                    color = colors.mutedText,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = if (device.hasDrumPads) "Drum Machine" else "Notas MIDI",
                color = if (device.hasDrumPads && !isEInk) colors.green else colors.mutedText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // 4x4 MPC-style Grid (row 0 at top = pads 12..15, row 3 at bottom = pads 0..3)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (row in 3 downTo 0) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 4) {
                        val padIdx = row * 4 + col
                        val pitch = (baseNote + padIdx).coerceIn(0, 127)
                        val padState = device.drumPads.getOrNull(padIdx)
                        val padExists = padState?.exists == true
                        val padColor = when {
                            isEInk -> Color.Black
                            padExists -> parseHexColor(padState?.colorHex ?: "#FF6B00")
                            else -> colors.orange
                        }
                        val noteLabel = "${NOTE_NAMES[pitch % 12]}${(pitch / 12) - 1}"
                        val label = if (padExists && !padState?.name.isNullOrBlank()) {
                            padState!!.name
                        } else {
                            "Pad ${padIdx + 1}"
                        }

                        var pressed by remember(pitch) { mutableStateOf(false) }

                        DisposableEffect(pitch) {
                            onDispose {
                                if (pressed) {
                                    pressed = false
                                    onNoteOff(pitch)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        pressed && isEInk -> Color.Black
                                        pressed -> padColor.copy(alpha = 0.85f)
                                        isEInk -> Color.White
                                        padExists -> padColor.copy(alpha = 0.22f)
                                        else -> colors.surface
                                    }
                                )
                                .border(
                                    if (pressed || padExists) 1.5.dp else 1.dp,
                                    if (isEInk) Color.Black else if (padExists || pressed) padColor else colors.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .pointerInput(pitch, velocity) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val anyPressed = event.changes.any { it.pressed }
                                            if (anyPressed && !pressed) {
                                                pressed = true
                                                onNoteOn(pitch, velocity)
                                            } else if (!anyPressed && pressed) {
                                                pressed = false
                                                onNoteOff(pitch)
                                            }
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                                .padding(6.dp)
                        ) {
                            Text(
                                text = noteLabel,
                                color = if (pressed) Color.White else colors.mutedText,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                            if (padState?.mute == true || padState?.solo == true) {
                                Text(
                                    text = if (padState.solo) "S" else "M",
                                    color = if (padState.solo) colors.cyan else colors.orange,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.TopStart)
                                )
                            }
                            Text(
                                text = label,
                                color = if (pressed) Color.White else colors.text,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChordsInstrument(
    velocity: Int,
    onNoteOn: (Int, Int) -> Unit,
    onNoteOff: (Int) -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current

    var rootNote by remember { mutableIntStateOf(0) } // C
    var scale by remember { mutableStateOf(MidiScale.MAJOR) }
    var octave by remember { mutableIntStateOf(3) }

    val chords = remember(rootNote, scale, octave) {
        val intervals = if (scale == MidiScale.CHROMATIC) MidiScale.MAJOR.intervals else scale.intervals
        val baseMidi = (octave + 1) * 12 + rootNote
        val degreePitches = List(14) { i ->
            val octOffset = (i / intervals.size) * 12
            baseMidi + intervals[i % intervals.size] + octOffset
        }
        val roman = listOf("I", "ii", "iii", "IV", "V", "vi", "vii")
        val triadChords = (0 until 7).map { deg ->
            val p0 = degreePitches[deg]
            val p1 = degreePitches[deg + 2]
            val p2 = degreePitches[deg + 4]
            val quality = chordQuality(p0, p1, p2)
            val name = "${NOTE_NAMES[p0 % 12]}$quality"
            ChordPadDef(
                label = name,
                subtitle = roman[deg],
                pitches = listOf(p0, p1, p2)
            )
        }
        val seventhChords = listOf(0, 1, 3, 4, 5).map { deg ->
            val p0 = degreePitches[deg]
            val p1 = degreePitches[deg + 2]
            val p2 = degreePitches[deg + 4]
            val p3 = degreePitches[deg + 6]
            val quality = chord7Quality(p0, p1, p2, p3)
            val name = "${NOTE_NAMES[p0 % 12]}$quality"
            ChordPadDef(
                label = name,
                subtitle = "${roman[deg]}7",
                pitches = listOf(p0, p1, p2, p3)
            )
        }
        triadChords + seventhChords
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallControlPill("Raíz: ${NOTE_NAMES[rootNote]}") {
                rootNote = (rootNote + 1) % 12
            }
            SmallControlPill("Escala: ${scale.label}") {
                val chordScales = listOf(MidiScale.MAJOR, MidiScale.MINOR, MidiScale.DORIAN, MidiScale.MIXOLYDIAN)
                val idx = chordScales.indexOf(scale)
                scale = chordScales[(idx + 1) % chordScales.size]
            }
            SmallControlPill("Oct -") { octave = (octave - 1).coerceAtLeast(1) }
            Text(
                text = "Oct $octave",
                color = colors.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            SmallControlPill("Oct +") { octave = (octave + 1).coerceAtMost(5) }
        }

        // 4x3 Chord Grid
        val rows = chords.chunked(4)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rows.forEach { rowChords ->
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowChords.forEach { chord ->
                        var pressed by remember(chord) { mutableStateOf(false) }

                        DisposableEffect(chord) {
                            onDispose {
                                if (pressed) {
                                    pressed = false
                                    chord.pitches.forEach { onNoteOff(it) }
                                }
                            }
                        }

                        val accent = if (chord.subtitle.contains("7")) colors.cyan else colors.orange
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        pressed && isEInk -> Color.Black
                                        pressed -> accent.copy(alpha = 0.85f)
                                        isEInk -> Color.White
                                        else -> colors.surface
                                    }
                                )
                                .border(
                                    if (pressed) 1.5.dp else 1.dp,
                                    if (isEInk) Color.Black else if (pressed) accent else colors.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .pointerInput(chord, velocity) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val anyPressed = event.changes.any { it.pressed }
                                            if (anyPressed && !pressed) {
                                                pressed = true
                                                chord.pitches.forEach { onNoteOn(it, velocity) }
                                            } else if (!anyPressed && pressed) {
                                                pressed = false
                                                chord.pitches.forEach { onNoteOff(it) }
                                            }
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                                .padding(8.dp)
                        ) {
                            Text(
                                text = chord.subtitle,
                                color = if (pressed) Color.White else accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                Text(
                                    text = chord.label,
                                    color = if (pressed) Color.White else colors.text,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = chord.pitches.joinToString("-") { NOTE_NAMES[it % 12] },
                                    color = if (pressed) Color.White.copy(alpha = 0.85f) else colors.mutedText,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                    repeat(4 - rowChords.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun chordQuality(p0: Int, p1: Int, p2: Int): String {
    val i1 = (p1 - p0 + 12) % 12
    val i2 = (p2 - p0 + 12) % 12
    return when {
        i1 == 4 && i2 == 7 -> ""
        i1 == 3 && i2 == 7 -> "m"
        i1 == 3 && i2 == 6 -> "dim"
        i1 == 4 && i2 == 8 -> "aug"
        else -> ""
    }
}

private fun chord7Quality(p0: Int, p1: Int, p2: Int, p3: Int): String {
    val triad = chordQuality(p0, p1, p2)
    val i3 = (p3 - p0 + 12) % 12
    return when {
        triad == "" && i3 == 11 -> "maj7"
        triad == "" && i3 == 10 -> "7"
        triad == "m" && i3 == 10 -> "m7"
        triad == "m" && i3 == 11 -> "mMaj7"
        triad == "dim" && i3 == 10 -> "m7b5"
        else -> "${triad}7"
    }
}

@Composable
private fun SmallControlPill(
    text: String,
    onClick: () -> Unit
) {
    val colors = LocalBitwigColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = colors.text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
