package com.bitwig.androidmixer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitwig.androidmixer.model.ConnectionProfile
import com.bitwig.androidmixer.model.ConnectionStatus
import com.bitwig.androidmixer.model.DiscoveredHost
import com.bitwig.androidmixer.model.TransportState
import com.bitwig.androidmixer.ui.theme.LocalBitwigColors
import com.bitwig.androidmixer.ui.theme.LocalEInkMode

@Composable
fun TransportBar(
    transport: TransportState,
    status: ConnectionStatus,
    host: String,
    port: Int,
    profiles: List<ConnectionProfile>,
    discoveredHosts: List<DiscoveredHost>,
    isScanning: Boolean,
    keepScreenOn: Boolean,
    onAction: (String) -> Unit,
    onTempoChange: (Double) -> Unit,
    onConnect: (String, Int) -> Unit,
    onDisconnect: () -> Unit,
    onScanLan: () -> Unit,
    onSaveProfile: (String, String, Int) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            color = colors.surface,
            tonalElevation = if (isEInk) 0.dp else 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = if (isEInk) 8.dp else 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isEInk) 10.dp else 6.dp)
            ) {
                TransportButton(
                    icon = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    active = transport.isPlaying,
                    activeColor = colors.green,
                    onClick = { onAction("play") }
                )
                TransportButton(
                    icon = Icons.Default.Stop,
                    contentDescription = "Stop",
                    active = false,
                    activeColor = colors.text,
                    onClick = { onAction("stop") }
                )
                TransportButton(
                    icon = Icons.Default.FiberManualRecord,
                    contentDescription = "Record",
                    active = transport.isRecording,
                    activeColor = colors.red,
                    onClick = { onAction("record") }
                )
                TransportButton(
                    icon = Icons.Default.Loop,
                    contentDescription = "Loop",
                    active = transport.isLoopEnabled,
                    activeColor = colors.cyan,
                    onClick = { onAction("loop") }
                )
                TransportButton(
                    icon = Icons.Default.MusicNote,
                    contentDescription = "Metronome",
                    active = transport.isMetronomeEnabled,
                    activeColor = colors.yellow,
                    onClick = { onAction("metronome") }
                )
                TransportButton(
                    icon = Icons.Default.TouchApp,
                    contentDescription = "Tap Tempo",
                    active = false,
                    activeColor = colors.orange,
                    onClick = { onAction("tap_tempo") }
                )
                TextChipButton(
                    label = "AUTO",
                    active = transport.isArrangerAutoWrite || transport.isClipAutoWrite,
                    activeColor = colors.red,
                    onClick = { onAction("auto_arranger") }
                )
                TransportButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo",
                    active = false,
                    activeColor = colors.text,
                    onClick = { onAction("undo") }
                )
                TransportButton(
                    icon = Icons.AutoMirrored.Filled.Redo,
                    contentDescription = "Redo",
                    active = false,
                    activeColor = colors.text,
                    onClick = { onAction("redo") }
                )

                Spacer(modifier = Modifier.width(4.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isEInk) colors.surface else colors.surfaceVariant)
                        .then(
                            if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(6.dp))
                            else Modifier
                        )
                        .clickable { onTempoChange(transport.bpm - 1.0) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("-", color = colors.text, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = String.format("%.1f BPM", transport.bpm),
                    color = colors.orange,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isEInk) colors.surface else colors.surfaceVariant)
                        .then(
                            if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(6.dp))
                            else Modifier
                        )
                        .clickable { onTempoChange(transport.bpm + 1.0) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("+", color = colors.text, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(4.dp))

                val dotColor = when (status) {
                    ConnectionStatus.CONNECTED -> colors.green
                    ConnectionStatus.CONNECTING -> colors.yellow
                    ConnectionStatus.ERROR -> colors.red
                    ConnectionStatus.DISCONNECTED -> colors.mutedText
                }
                val statusLabel = when (status) {
                    ConnectionStatus.CONNECTED -> "ON"
                    ConnectionStatus.CONNECTING -> "..."
                    ConnectionStatus.ERROR -> "ERR"
                    ConnectionStatus.DISCONNECTED -> "OFF"
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isEInk && status == ConnectionStatus.CONNECTED) colors.text else if (isEInk) colors.surface else colors.surfaceVariant)
                        .then(
                            if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            else Modifier
                        )
                        .clickable { showDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isEInk) {
                        Text(
                            text = statusLabel,
                            color = if (status == ConnectionStatus.CONNECTED) colors.surface else colors.text,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Connection",
                        tint = if (isEInk && status == ConnectionStatus.CONNECTED) colors.surface else colors.text,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        if (isEInk) {
            HorizontalDivider(thickness = 1.dp, color = colors.border)
        }
    }

    if (showDialog) {
        ConnectionDialog(
            currentHost = host,
            currentPort = port,
            status = status,
            profiles = profiles,
            discoveredHosts = discoveredHosts,
            isScanning = isScanning,
            keepScreenOn = keepScreenOn,
            onDismiss = { showDialog = false },
            onConnect = { h, p ->
                showDialog = false
                onConnect(h, p)
            },
            onDisconnect = {
                showDialog = false
                onDisconnect()
            },
            onScanLan = onScanLan,
            onSaveProfile = onSaveProfile,
            onDeleteProfile = onDeleteProfile,
            onKeepScreenOnChange = onKeepScreenOnChange
        )
    }
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current
    val bg = when {
        isEInk && active -> colors.text
        isEInk -> colors.surface
        active -> activeColor.copy(alpha = 0.22f)
        else -> colors.surfaceVariant
    }
    val tint = when {
        isEInk && active -> colors.surface
        isEInk -> colors.text
        active -> activeColor
        else -> colors.text
    }

    val btnSize = if (isEInk) 38.dp else 34.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(btnSize)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .then(
                if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(8.dp))
                else Modifier
            )
            .clickable { onClick() }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun TextChipButton(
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
        else -> colors.text
    }

    Box(
        modifier = Modifier
            .height(if (isEInk) 38.dp else 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .then(
                if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(8.dp))
                else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = if (isEInk) 12.dp else 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ConnectionDialog(
    currentHost: String,
    currentPort: Int,
    status: ConnectionStatus,
    profiles: List<ConnectionProfile>,
    discoveredHosts: List<DiscoveredHost>,
    isScanning: Boolean,
    keepScreenOn: Boolean,
    onDismiss: () -> Unit,
    onConnect: (String, Int) -> Unit,
    onDisconnect: () -> Unit,
    onScanLan: () -> Unit,
    onSaveProfile: (String, String, Int) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit
) {
    var hostInput by remember { mutableStateOf(currentHost) }
    var portInput by remember { mutableStateOf(currentPort.toString()) }
    var profileName by remember { mutableStateOf("") }
    val colors = LocalBitwigColors.current
    val isEInk = LocalEInkMode.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Conexión y Ajustes") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mantener pantalla encendida", fontSize = 13.sp, color = colors.text)
                    Switch(checked = keepScreenOn, onCheckedChange = onKeepScreenOnChange)
                }

                OutlinedButton(
                    onClick = onScanLan,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buscando Bitwig en Wi-Fi...")
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buscar PC en Wi-Fi (Auto)")
                    }
                }

                if (discoveredHosts.isNotEmpty()) {
                    Text("Encontrados en red local:", fontSize = 12.sp, color = colors.cyan)
                    discoveredHosts.forEach { d ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isEInk) colors.surface else colors.surfaceVariant)
                                .then(
                                    if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                    else Modifier
                                )
                                .clickable {
                                    hostInput = d.host
                                    portInput = d.port.toString()
                                }
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(d.name, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("${d.host}:${d.port}", color = colors.orange, fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = hostInput,
                    onValueChange = { hostInput = it },
                    label = { Text("IP del PC (Wi-Fi o Tailscale)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = portInput,
                    onValueChange = { portInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Puerto WebSocket") },
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = { Text("Nombre perfil (ej. Tailscale)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val p = portInput.toIntOrNull() ?: 8090
                            onSaveProfile(profileName.ifBlank { hostInput }, hostInput, p)
                            profileName = ""
                        }
                    ) {
                        Text("Guardar")
                    }
                }

                if (profiles.isNotEmpty()) {
                    Text("Perfiles guardados:", fontSize = 12.sp, color = colors.mutedText)
                    profiles.forEach { prof ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isEInk) colors.surface else colors.surfaceVariant)
                                .then(
                                    if (isEInk) Modifier.border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                    else Modifier
                                )
                                .clickable {
                                    hostInput = prof.host
                                    portInput = prof.port.toString()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prof.name, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${prof.host}:${prof.port}", color = colors.mutedText, fontSize = 11.sp)
                            }
                            IconButton(
                                onClick = { onDeleteProfile(prof.name) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Eliminar", tint = colors.mutedText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = portInput.toIntOrNull() ?: 8090
                    onConnect(hostInput, p)
                }
            ) {
                Text("Conectar")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status == ConnectionStatus.CONNECTED) {
                    TextButton(onClick = onDisconnect) {
                        Text("Desconectar", color = colors.red)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    )
}
