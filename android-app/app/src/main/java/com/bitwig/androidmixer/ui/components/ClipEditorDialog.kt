package com.bitwig.androidmixer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitwig.androidmixer.model.CursorClipState
import com.bitwig.androidmixer.ui.theme.LocalBitwigColors
import com.bitwig.androidmixer.ui.theme.LocalEInkMode
import com.bitwig.androidmixer.ui.theme.parseHexColor
import kotlin.math.abs

private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
private val SHARP_INDICES = setOf(1, 3, 6, 8, 10)

private fun midiNoteName(note: Int): String {
    val octave = (note / 12) - 2
    return "${NOTE_NAMES[note % 12]}$octave"
}

@Composable
fun ClipEditorDialog(
    trackName: String,
    clipName: String,
    cursorClip: CursorClipState,
    onToggleStep: (Int, Int) -> Unit,
    onScrollSteps: (String) -> Unit,
    onStepSizeChange: (Double) -> Unit,
    onClearAll: () -> Unit,
    onRenameClip: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val clipColor = parseHexColor(cursorClip.colorHex, colors.orange)

    var baseNote by remember { mutableIntStateOf(36) } // C1 (36) default
    var autoCentered by remember(cursorClip.track, cursorClip.scene) { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(clipName) { mutableStateOf(clipName) }

    // Auto-center the 12-note window on the clip's existing notes when loaded
    LaunchedEffect(cursorClip.notes) {
        if (!autoCentered && cursorClip.notes.isNotEmpty()) {
            val minY = cursorClip.notes.minOf { it.y }
            baseNote = ((minY / 12) * 12).coerceIn(0, 116)
            autoCentered = true
        }
    }

    val noteMap = remember(cursorClip.notes) {
        cursorClip.notes.associateBy { (it.x shl 8) or (it.y and 0xFF) }
    }

    val stepStart = cursorClip.stepPage * 16 + 1
    val stepEnd = stepStart + 15

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            shape = RoundedCornerShape(12.dp),
            color = colors.bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                // Header bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (isEInk) colors.text else clipColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = trackName.ifBlank { "Pista" },
                                color = colors.mutedText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = clipName.ifBlank { "Clip MIDI" },
                                color = colors.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = {
                            renameText = clipName
                            showRenameDialog = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Renombrar clip", tint = colors.mutedText)
                        }
                    }

                    // Step size selector
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(0.5 to "1/8", 0.25 to "1/16", 0.125 to "1/32").forEach { (size, label) ->
                            val selected = abs(cursorClip.stepSize - size) < 0.01
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) (if (isEInk) colors.text else colors.orange) else colors.surfaceVariant)
                                    .clickable { onStepSizeChange(size) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) (if (isEInk) colors.surface else colors.bg) else colors.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Step page nav
                        IconButton(
                            onClick = { onScrollSteps("prev") },
                            enabled = cursorClip.canScrollBack
                        ) {
                            Icon(
                                Icons.Default.ChevronLeft,
                                contentDescription = "Página anterior",
                                tint = if (cursorClip.canScrollBack) colors.text else colors.mutedText
                            )
                        }
                        Text(
                            text = "$stepStart–$stepEnd",
                            color = colors.text,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(
                            onClick = { onScrollSteps("next") },
                            enabled = cursorClip.canScrollForward
                        ) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = "Página siguiente",
                                tint = if (cursorClip.canScrollForward) colors.text else colors.mutedText
                            )
                        }

                        // Octave nav
                        IconButton(
                            onClick = { baseNote = (baseNote - 12).coerceAtLeast(0) },
                            enabled = baseNote > 0
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Bajar octava", tint = colors.text)
                        }
                        Text(
                            text = "${midiNoteName(baseNote)}–${midiNoteName((baseNote + 11).coerceAtMost(127))}",
                            color = colors.cyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = { baseNote = (baseNote + 12).coerceAtMost(116) },
                            enabled = baseNote < 116
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Subir octava", tint = colors.text)
                        }

                        IconButton(onClick = onClearAll) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Limpiar pasos", tint = colors.red)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = colors.text)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Step header row (1..16 + playing step indicator)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(42.dp))
                    for (x in 0 until 16) {
                        val isPlaying = cursorClip.playingStep == x
                        val isBeatStart = x % 4 == 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        isPlaying -> if (isEInk) colors.text else colors.green
                                        isBeatStart -> colors.surfaceVariant
                                        else -> colors.surface
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${x + 1}",
                                color = if (isPlaying) colors.bg else if (isBeatStart) colors.text else colors.mutedText,
                                fontSize = 10.sp,
                                fontWeight = if (isPlaying || isBeatStart) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 12-row x 16-col step grid (highest note on top)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (rowOffset in 11 downTo 0) {
                        val midiY = (baseNote + rowOffset).coerceIn(0, 127)
                        val isSharp = (midiY % 12) in SHARP_INDICES
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Note label
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSharp) colors.surface else colors.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = midiNoteName(midiY),
                                    color = if (midiY % 12 == 0) colors.orange else colors.text,
                                    fontSize = 10.sp,
                                    fontWeight = if (midiY % 12 == 0) FontWeight.Bold else FontWeight.Medium
                                )
                            }

                            for (x in 0 until 16) {
                                val note = noteMap[(x shl 8) or (midiY and 0xFF)]
                                val isActive = note != null
                                val isPlaying = cursorClip.playingStep == x
                                val isBeatStart = x % 4 == 0
                                val cellBg = when {
                                    isActive && isEInk -> colors.text
                                    isActive -> if (note!!.sustain) clipColor.copy(alpha = 0.55f) else clipColor
                                    isPlaying -> colors.surfaceVariant.copy(alpha = 0.85f)
                                    isBeatStart && !isSharp -> colors.surfaceVariant
                                    else -> colors.surface
                                }
                                val borderColor = when {
                                    isPlaying -> if (isEInk) colors.text else colors.green
                                    isEInk -> colors.border
                                    else -> colors.border.copy(alpha = 0.35f)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(cellBg)
                                        .border(if (isPlaying) 1.5.dp else 0.5.dp, borderColor, RoundedCornerShape(4.dp))
                                        .clickable { onToggleStep(x, midiY) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Renombrar clip") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Nombre del clip") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameClip(renameText.trim())
                    showRenameDialog = false
                }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
