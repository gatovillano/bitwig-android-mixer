package com.bitwig.androidmixer.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitwig.androidmixer.model.CueMarkerState
import com.bitwig.androidmixer.model.SceneState
import com.bitwig.androidmixer.model.TrackState
import com.bitwig.androidmixer.ui.theme.LocalBitwigColors
import com.bitwig.androidmixer.ui.theme.LocalEInkMode
import com.bitwig.androidmixer.ui.theme.parseHexColor
import com.bitwig.androidmixer.ui.theme.trackAccentColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClipLauncherScreen(
    tracks: List<TrackState>,
    scenes: List<SceneState>,
    cueMarkers: List<CueMarkerState>,
    onLaunchClip: (Int, Int) -> Unit,
    onEditClip: (Int, Int) -> Unit,
    onStopTrackClips: (Int) -> Unit,
    onLaunchScene: (Int) -> Unit,
    onLaunchCueMarker: (Int) -> Unit,
    onToggleGroupExpand: (Int) -> Unit = {}
) {
    val activeTracks = tracks.filter { it.exists }
    val activeScenes = scenes.filter { it.exists }
    val activeCues = cueMarkers.filter { it.exists }
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        if (activeCues.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Flag, contentDescription = "Marcadores", tint = colors.cyan, modifier = Modifier.height(16.dp))
                activeCues.forEach { cue ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isEInk) colors.surface else colors.surfaceVariant)
                            .then(
                                if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .clickable { onLaunchCueMarker(cue.index) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = cue.name.ifBlank { "Cue ${cue.index + 1}" },
                            color = colors.cyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.weight(1f)) {
            // Track columns + Clip grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(hScroll)
                    .verticalScroll(vScroll)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeTracks.forEach { track ->
                        val trackColor = trackAccentColor(track.colorHex, isEInk, colors.orange)
                        Row(
                            modifier = Modifier
                                .width(104.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface)
                                .then(
                                    if (isEInk) Modifier.border(1.5.dp, colors.border, RoundedCornerShape(8.dp))
                                    else Modifier
                                )
                                .clickable { onStopTrackClips(track.index) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (track.isGroup) {
                                Icon(
                                    imageVector = if (track.isGroupExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                    contentDescription = "Expandir grupo",
                                    tint = trackColor,
                                    modifier = Modifier
                                        .height(16.dp)
                                        .clickable { onToggleGroupExpand(track.index) }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = track.name.ifBlank { "T${track.index + 1}" },
                                color = trackColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Detener pista",
                                tint = colors.mutedText,
                                modifier = Modifier.height(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                activeScenes.forEach { scene ->
                    val sceneIdx = scene.index
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        activeTracks.forEach { track ->
                            val slot = track.clips.firstOrNull { it.scene == sceneIdx } ?: track.clips.getOrNull(sceneIdx)
                            val hasContent = slot?.hasContent == true
                            val clipColor = if (hasContent) parseHexColor(slot!!.colorHex, colors.orange) else colors.surfaceVariant
                            val borderColor = when {
                                isEInk -> colors.border
                                slot?.isRecording == true -> colors.red
                                slot?.isPlaying == true -> colors.green
                                slot?.isQueued == true -> colors.yellow
                                else -> Color.Transparent
                            }
                            val borderWidth = when {
                                isEInk && (slot?.isRecording == true || slot?.isQueued == true) -> 2.dp
                                isEInk && hasContent -> 1.dp
                                isEInk -> 0.5.dp
                                else -> 2.dp
                            }
                            val slotBg = when {
                                isEInk && slot?.isPlaying == true -> colors.text
                                isEInk -> colors.surface
                                hasContent -> clipColor.copy(alpha = 0.35f)
                                else -> colors.surface
                            }
                            val slotTextColor = when {
                                isEInk && slot?.isPlaying == true -> colors.surface
                                hasContent -> colors.text
                                else -> colors.mutedText
                            }

                            Box(
                                modifier = Modifier
                                    .width(104.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(slotBg)
                                    .border(borderWidth, borderColor, RoundedCornerShape(8.dp))
                                    .combinedClickable(
                                        onClick = { onLaunchClip(track.index, sceneIdx) },
                                        onDoubleClick = { if (hasContent) onEditClip(track.index, sceneIdx) }
                                    )
                                    .padding(6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = when {
                                        slot?.isRecording == true -> "● ${slot.name.ifBlank { "REC" }}"
                                        slot?.isPlaying == true -> "▶ ${slot.name.ifBlank { "Clip" }}"
                                        slot?.isQueued == true -> "⏳ ${slot.name.ifBlank { "Clip" }}"
                                        hasContent -> slot?.name?.ifBlank { "Clip ${sceneIdx + 1}" } ?: "Clip"
                                        else -> "—"
                                    },
                                    color = slotTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = if (isEInk && slot?.isPlaying == true) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Scene launch column
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .verticalScroll(vScroll)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Escenas", color = colors.orange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                activeScenes.forEach { scene ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isEInk) colors.surface else colors.surfaceVariant)
                            .then(
                                if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .clickable { onLaunchScene(scene.index) }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = scene.name.ifBlank { "S${scene.index + 1}" },
                            color = colors.text,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Lanzar escena",
                            tint = colors.green
                        )
                    }
                }
            }
        }
    }
}
