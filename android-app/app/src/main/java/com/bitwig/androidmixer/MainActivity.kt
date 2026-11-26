package com.bitwig.androidmixer

import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bitwig.androidmixer.ui.MixerViewModel
import com.bitwig.androidmixer.ui.components.ClipEditorDialog
import com.bitwig.androidmixer.ui.components.ClipLauncherScreen
import com.bitwig.androidmixer.ui.components.MidiScreen
import com.bitwig.androidmixer.ui.components.MixerScreen
import com.bitwig.androidmixer.ui.components.PresetBrowserDialog
import com.bitwig.androidmixer.ui.components.SendsAndDevicesScreen
import com.bitwig.androidmixer.ui.components.TransportBar
import com.bitwig.androidmixer.ui.theme.BitwigMixerTheme
import com.bitwig.androidmixer.ui.theme.LocalBitwigColors
import com.bitwig.androidmixer.ui.theme.LocalEInkMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BitwigMixerTheme {
                val vm: MixerViewModel = viewModel()
                val state by vm.mixerState.collectAsStateWithLifecycle()
                val status by vm.connectionStatus.collectAsStateWithLifecycle()
                val host by vm.host.collectAsStateWithLifecycle()
                val port by vm.port.collectAsStateWithLifecycle()
                val profiles by vm.profiles.collectAsStateWithLifecycle()
                val discovered by vm.discoveredHosts.collectAsStateWithLifecycle()
                val isScanning by vm.isScanning.collectAsStateWithLifecycle()
                val keepScreenOn by vm.keepScreenOn.collectAsStateWithLifecycle()
                val selectedTrack by vm.selectedTrackIndex.collectAsStateWithLifecycle()
                var currentTab by remember { mutableIntStateOf(0) }
                val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

                val colors = LocalBitwigColors.current
                val isEInk = LocalEInkMode.current

                LaunchedEffect(keepScreenOn) {
                    if (keepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                val navBarColors = if (isEInk) {
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = Color.Black,
                        indicatorColor = Color.Black,
                        unselectedIconColor = Color.Black,
                        unselectedTextColor = Color.Black
                    )
                } else {
                    NavigationBarItemDefaults.colors()
                }

                val navRailColors = if (isEInk) {
                    NavigationRailItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = Color.Black,
                        indicatorColor = Color.Black,
                        unselectedIconColor = Color.Black,
                        unselectedTextColor = Color.Black
                    )
                } else {
                    NavigationRailItemDefaults.colors()
                }

                Scaffold(
                    containerColor = colors.bg,
                    bottomBar = {
                        if (!isLandscape) {
                            Column {
                                if (isEInk) {
                                    HorizontalDivider(thickness = 1.dp, color = colors.border)
                                }
                                NavigationBar(
                                    containerColor = colors.surface,
                                    tonalElevation = if (isEInk) 0.dp else 3.dp
                                ) {
                                    NavigationBarItem(
                                        selected = currentTab == 0,
                                        onClick = { currentTab = 0 },
                                        icon = { Icon(Icons.Default.GraphicEq, contentDescription = "Mixer") },
                                        label = { Text("Mixer") },
                                        colors = navBarColors
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == 1,
                                        onClick = { currentTab = 1 },
                                        icon = { Icon(Icons.Default.Tune, contentDescription = "Sends & FX") },
                                        label = { Text("Sends & FX") },
                                        colors = navBarColors
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == 2,
                                        onClick = { currentTab = 2 },
                                        icon = { Icon(Icons.Default.GridView, contentDescription = "Clips") },
                                        label = { Text("Clips") },
                                        colors = navBarColors
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == 3,
                                        onClick = { currentTab = 3 },
                                        icon = { Icon(Icons.Default.Piano, contentDescription = "MIDI") },
                                        label = { Text("MIDI") },
                                        colors = navBarColors
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.bg)
                            .padding(padding)
                    ) {
                        if (isLandscape) {
                            NavigationRail(
                                containerColor = colors.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                NavigationRailItem(
                                    selected = currentTab == 0,
                                    onClick = { currentTab = 0 },
                                    icon = { Icon(Icons.Default.GraphicEq, contentDescription = "Mixer") },
                                    label = { Text("Mixer") },
                                    colors = navRailColors
                                )
                                NavigationRailItem(
                                    selected = currentTab == 1,
                                    onClick = { currentTab = 1 },
                                    icon = { Icon(Icons.Default.Tune, contentDescription = "Sends & FX") },
                                    label = { Text("FX") },
                                    colors = navRailColors
                                )
                                NavigationRailItem(
                                    selected = currentTab == 2,
                                    onClick = { currentTab = 2 },
                                    icon = { Icon(Icons.Default.GridView, contentDescription = "Clips") },
                                    label = { Text("Clips") },
                                    colors = navRailColors
                                )
                                NavigationRailItem(
                                    selected = currentTab == 3,
                                    onClick = { currentTab = 3 },
                                    icon = { Icon(Icons.Default.Piano, contentDescription = "MIDI") },
                                    label = { Text("MIDI") },
                                    colors = navRailColors
                                )
                            }
                            if (isEInk) {
                                VerticalDivider(thickness = 1.dp, color = colors.border)
                            }
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            TransportBar(
                                transport = state.transport,
                                status = status,
                                host = host,
                                port = port,
                                profiles = profiles,
                                discoveredHosts = discovered,
                                isScanning = isScanning,
                                keepScreenOn = keepScreenOn,
                                onAction = vm::transportAction,
                                onTempoChange = vm::setTempo,
                                onConnect = vm::connect,
                                onDisconnect = vm::disconnect,
                                onScanLan = vm::scanLan,
                                onSaveProfile = vm::saveProfile,
                                onDeleteProfile = vm::deleteProfile,
                                onKeepScreenOnChange = vm::setKeepScreenOn
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    0 -> MixerScreen(
                                        tracks = state.tracks,
                                        fxTracks = state.fxTracks,
                                        master = state.master,
                                        crossfade = state.transport.crossfade,
                                        selectedTrackIndex = selectedTrack,
                                        onSelectTrack = vm::selectTrack,
                                        onVolumeChange = vm::setTrackVolume,
                                        onPanChange = vm::setTrackPan,
                                        onMuteChange = vm::setTrackMute,
                                        onSoloChange = vm::setTrackSolo,
                                        onArmChange = vm::setTrackArm,
                                        onToggleGroupExpand = vm::toggleGroupExpand,
                                        onTrackCrossfadeMode = vm::setTrackCrossfadeMode,
                                        onCrossfadeChange = vm::setCrossfade,
                                        onFxVolumeChange = vm::setFxVolume,
                                        onFxPanChange = vm::setFxPan,
                                        onFxMuteChange = vm::setFxMute,
                                        onFxSoloChange = vm::setFxSolo,
                                        onScrollBank = vm::scrollBank
                                    )
                                    1 -> SendsAndDevicesScreen(
                                        tracks = state.tracks,
                                        selectedTrackIndex = selectedTrack,
                                        device = state.device,
                                        onSelectTrack = vm::selectTrack,
                                        onSendVolumeChange = vm::setSendVolume,
                                        onDeviceParamChange = vm::setDeviceParam,
                                        onDeviceNav = vm::deviceNav,
                                        onToggleGroupExpand = vm::toggleGroupExpand
                                    )
                                    2 -> {
                                        var editingClip by remember { mutableStateOf<Pair<Int, Int>?>(null) }
                                        ClipLauncherScreen(
                                            tracks = state.tracks,
                                            scenes = state.scenes,
                                            cueMarkers = state.cueMarkers,
                                            onLaunchClip = vm::launchClip,
                                            onEditClip = { trackIdx, sceneIdx ->
                                                vm.editClip(trackIdx, sceneIdx)
                                                editingClip = trackIdx to sceneIdx
                                            },
                                            onStopTrackClips = vm::stopTrackClips,
                                            onLaunchScene = vm::launchScene,
                                            onLaunchCueMarker = vm::launchCueMarker,
                                            onToggleGroupExpand = vm::toggleGroupExpand
                                        )
                                        val activeEdit = editingClip
                                        if (activeEdit != null) {
                                            val editTrack = state.tracks.getOrNull(activeEdit.first)
                                            val editSlot = editTrack?.clips?.getOrNull(activeEdit.second)
                                            ClipEditorDialog(
                                                trackName = editTrack?.name.orEmpty(),
                                                clipName = editSlot?.name.orEmpty(),
                                                cursorClip = state.cursorClip,
                                                onToggleStep = { x, y -> vm.toggleClipStep(x, y) },
                                                onScrollSteps = vm::scrollClipSteps,
                                                onStepSizeChange = vm::setClipStepSize,
                                                onClearAll = vm::clearClipSteps,
                                                onRenameClip = vm::setClipName,
                                                onDismiss = { editingClip = null }
                                            )
                                        }
                                    }
                                    3 -> MidiScreen(
                                        tracks = state.tracks,
                                        selectedTrackIndex = selectedTrack,
                                        device = state.device,
                                        onSelectTrack = vm::selectTrack,
                                        onDeviceNav = vm::deviceNav,
                                        onNoteOn = vm::noteOn,
                                        onNoteOff = vm::noteOff,
                                        onScrollDrumPads = vm::scrollDrumPads,
                                        onToggleGroupExpand = vm::toggleGroupExpand
                                    )
                                }
                            }
                        }

                        if (state.browser.exists) {
                            PresetBrowserDialog(
                                browser = state.browser,
                                onAction = vm::browserAction
                            )
                        }
                    }
                }
            }
        }
    }
}
