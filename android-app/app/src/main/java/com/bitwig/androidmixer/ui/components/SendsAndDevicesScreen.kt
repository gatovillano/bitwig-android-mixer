package com.bitwig.androidmixer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitwig.androidmixer.model.DeviceState
import com.bitwig.androidmixer.model.RemoteParamState
import com.bitwig.androidmixer.model.TrackState
import com.bitwig.androidmixer.ui.theme.LocalBitwigColors
import com.bitwig.androidmixer.ui.theme.LocalEInkMode

@Composable
fun SendsAndDevicesScreen(
    tracks: List<TrackState>,
    selectedTrackIndex: Int,
    device: DeviceState,
    onSelectTrack: (Int) -> Unit,
    onSendVolumeChange: (Int, Int, Float) -> Unit,
    onDeviceParamChange: (Int, Float) -> Unit,
    onDeviceNav: (String) -> Unit,
    onToggleGroupExpand: (Int) -> Unit = {}
) {
    val activeTracks = tracks.filter { it.exists }
    val selectedTrack = activeTracks.find { it.index == selectedTrackIndex } ?: activeTracks.firstOrNull()
    val activeParams = device.params.filter { it.exists }

    var xParamIdx by remember { mutableIntStateOf(0) }
    var yParamIdx by remember { mutableIntStateOf(1) }
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Track selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            activeTracks.forEach { track ->
                val selected = selectedTrack?.index == track.index
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) colors.orange else if (isEInk) colors.surface else colors.surfaceVariant)
                        .then(
                            if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(8.dp))
                            else Modifier
                        )
                        .clickable { onSelectTrack(track.index) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (track.isGroup) {
                        Icon(
                            imageVector = if (track.isGroupExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                            contentDescription = "Expandir grupo",
                            tint = if (selected) colors.onAccent else colors.orange,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onToggleGroupExpand(track.index) }
                        )
                    }
                    Text(
                        text = track.name.ifBlank { "T${track.index + 1}" },
                        color = if (selected) colors.onAccent else colors.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Sends section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .then(
                    if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    else Modifier
                )
                .padding(12.dp)
        ) {
            Text(
                text = "Envíos (Sends) — ${selectedTrack?.name ?: "Sin pista"}",
                color = colors.orange,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            val sends = selectedTrack?.sends?.filter { it.exists }.orEmpty()
            if (sends.isEmpty()) {
                Text("No hay envíos configurados en esta pista.", color = colors.mutedText, fontSize = 12.sp)
            } else {
                sends.forEach { send ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = send.name.ifBlank { "Send ${send.index + 1}" },
                            color = colors.text,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(0.32f)
                        )
                        if (isEInk) {
                            EInkStepChip("-") {
                                onSendVolumeChange(selectedTrack!!.index, send.index, (send.volume - 0.05f).coerceIn(0f, 1f))
                            }
                        }
                        Slider(
                            value = send.volume,
                            onValueChange = { onSendVolumeChange(selectedTrack!!.index, send.index, it) },
                            modifier = Modifier.weight(0.68f),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.cyan,
                                activeTrackColor = colors.cyan,
                                inactiveTrackColor = colors.surfaceVariant
                            )
                        )
                        if (isEInk) {
                            EInkStepChip("+") {
                                onSendVolumeChange(selectedTrack!!.index, send.index, (send.volume + 0.05f).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
        }

        // Cursor Device + XY Pad section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .then(
                    if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    else Modifier
                )
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (device.exists) device.name else "Sin dispositivo seleccionado",
                        color = colors.orange,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pista: ${device.trackName.ifBlank { "-" }}",
                        color = colors.mutedText,
                        fontSize = 12.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onDeviceNav("prev_device") }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Dispositivo anterior", tint = colors.text)
                    }
                    IconButton(onClick = { onDeviceNav("next_device") }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Siguiente dispositivo", tint = colors.text)
                    }
                    Switch(
                        checked = device.enabled,
                        onCheckedChange = { onDeviceNav("toggle_enable") }
                    )
                }
            }

            if (device.exists) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onDeviceNav("browse_presets") }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = device.presetName.ifBlank { "Sin preset (tocar para explorar)" },
                            color = colors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (device.presetCategory.isNotBlank() || device.presetCreator.isNotBlank()) {
                            Text(
                                text = listOf(device.presetCategory, device.presetCreator)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • "),
                                color = colors.mutedText,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onDeviceNav("prev_preset") }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Preset anterior", tint = colors.text)
                        }
                        IconButton(onClick = { onDeviceNav("next_preset") }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Siguiente preset", tint = colors.text)
                        }
                        Text(
                            text = "Explorar",
                            color = if (isEInk) colors.text else colors.orange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.dp, if (isEInk) colors.border else colors.orange, RoundedCornerShape(6.dp))
                                .clickable { onDeviceNav("browse_presets") }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Página de controles:", color = colors.mutedText, fontSize = 12.sp)
                IconButton(onClick = { onDeviceNav("prev_page") }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Página anterior", tint = colors.text)
                }
                IconButton(onClick = { onDeviceNav("next_page") }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Página siguiente", tint = colors.text)
                }
            }

            if (activeParams.size >= 2) {
                val xParam = activeParams.getOrNull(xParamIdx) ?: activeParams[0]
                val yParam = activeParams.getOrNull(yParamIdx) ?: activeParams[1]
                XyPadSection(
                    params = activeParams,
                    xParam = xParam,
                    yParam = yParam,
                    onCycleX = { xParamIdx = (xParamIdx + 1) % activeParams.size },
                    onCycleY = { yParamIdx = (yParamIdx + 1) % activeParams.size },
                    onChangeXY = { x, y ->
                        onDeviceParamChange(xParam.index, x)
                        onDeviceParamChange(yParam.index, y)
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            activeParams.forEach { param ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(param.name, color = colors.text, fontSize = 12.sp)
                        Text(param.displayValue, color = colors.mutedText, fontSize = 12.sp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isEInk) {
                            EInkStepChip("-") {
                                onDeviceParamChange(param.index, (param.value - 0.05f).coerceIn(0f, 1f))
                            }
                        }
                        Slider(
                            value = param.value,
                            onValueChange = { onDeviceParamChange(param.index, it) },
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.orange,
                                activeTrackColor = colors.orange,
                                inactiveTrackColor = colors.surfaceVariant
                            )
                        )
                        if (isEInk) {
                            EInkStepChip("+") {
                                onDeviceParamChange(param.index, (param.value + 0.05f).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EInkStepChip(label: String, onClick: () -> Unit) {
    val colors = LocalBitwigColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun XyPadSection(
    params: List<RemoteParamState>,
    xParam: RemoteParamState,
    yParam: RemoteParamState,
    onCycleX: () -> Unit,
    onCycleY: () -> Unit,
    onChangeXY: (Float, Float) -> Unit
) {
    val currentCallback by rememberUpdatedState(onChangeXY)
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isEInk) colors.surface else colors.surfaceVariant)
                    .then(
                        if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(6.dp))
                        else Modifier
                    )
                    .clickable { onCycleX() }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("X: ${xParam.name}", color = colors.orange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isEInk) colors.surface else colors.surfaceVariant)
                    .then(
                        if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(6.dp))
                        else Modifier
                    )
                    .clickable { onCycleY() }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("Y: ${yParam.name}", color = colors.cyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.bg)
                .then(
                    if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    else Modifier
                )
                .pointerInput(xParam.index, yParam.index) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val ny = (1f - offset.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        currentCallback(nx, ny)
                    }
                }
                .pointerInput(xParam.index, yParam.index) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val nx = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val ny = (1f - change.position.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        currentCallback(nx, ny)
                    }
                }
        ) {
            // Grid lines
            val gridColor = if (isEInk) colors.mutedText.copy(alpha = 0.35f) else colors.surfaceVariant
            for (i in 1..3) {
                val gx = size.width * i / 4f
                val gy = size.height * i / 4f
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            }

            val px = xParam.value.coerceIn(0f, 1f) * size.width
            val py = (1f - yParam.value.coerceIn(0f, 1f)) * size.height

            drawLine(
                if (isEInk) colors.border else colors.orange.copy(alpha = 0.5f),
                Offset(px, 0f),
                Offset(px, size.height),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                if (isEInk) colors.border else colors.cyan.copy(alpha = 0.5f),
                Offset(0f, py),
                Offset(size.width, py),
                strokeWidth = 1.5.dp.toPx()
            )

            drawCircle(
                color = colors.orange,
                radius = 12.dp.toPx(),
                center = Offset(px, py)
            )
            drawCircle(
                color = if (isEInk) colors.surface else colors.text,
                radius = 14.dp.toPx(),
                center = Offset(px, py),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}
