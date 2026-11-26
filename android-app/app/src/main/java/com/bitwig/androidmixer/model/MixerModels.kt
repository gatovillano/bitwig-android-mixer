package com.bitwig.androidmixer.model

data class TransportState(
    val isPlaying: Boolean = false,
    val isRecording: Boolean = false,
    val isLoopEnabled: Boolean = false,
    val isMetronomeEnabled: Boolean = false,
    val isArrangerAutoWrite: Boolean = false,
    val isClipAutoWrite: Boolean = false,
    val crossfade: Float = 0.5f,
    val bpm: Double = 120.0,
    val bpmDisplay: String = "120.0 BPM"
)

data class MasterState(
    val volume: Float = 0.8f,
    val volumeDisplay: String = "0.0 dB",
    val pan: Float = 0.5f,
    val mute: Boolean = false,
    val vu: Float = 0f
)

data class SendState(
    val index: Int,
    val exists: Boolean,
    val name: String,
    val volume: Float
)

data class ClipSlotState(
    val scene: Int,
    val hasContent: Boolean,
    val isPlaying: Boolean,
    val isRecording: Boolean,
    val isQueued: Boolean,
    val name: String,
    val colorHex: String
)

data class TrackState(
    val index: Int,
    val exists: Boolean,
    val name: String,
    val colorHex: String,
    val volume: Float,
    val volumeDisplay: String,
    val pan: Float,
    val mute: Boolean,
    val solo: Boolean,
    val arm: Boolean,
    val isGroup: Boolean = false,
    val isGroupExpanded: Boolean = true,
    val crossfadeMode: String = "AB",
    val vu: Float,
    val sends: List<SendState>,
    val clips: List<ClipSlotState>
)

data class FxTrackState(
    val index: Int,
    val exists: Boolean,
    val name: String,
    val colorHex: String,
    val volume: Float,
    val volumeDisplay: String,
    val pan: Float,
    val mute: Boolean,
    val solo: Boolean,
    val vu: Float
)

data class SceneState(
    val index: Int,
    val exists: Boolean,
    val name: String
)

data class CueMarkerState(
    val index: Int,
    val exists: Boolean,
    val name: String,
    val position: Double,
    val colorHex: String = "#00BCD4"
)

data class ArrangerState(
    val playPosition: Double = 0.0,
    val playPositionFormatted: String = "1.1.1.00",
    val loopStart: Double = 0.0,
    val loopDuration: Double = 4.0,
    val timeSigNumerator: Int = 4,
    val timeSigDenominator: Int = 4,
    val isPlaybackFollow: Boolean = true
)

data class RemoteParamState(
    val index: Int,
    val exists: Boolean,
    val name: String,
    val value: Float,
    val displayValue: String
)

data class DrumPadState(
    val index: Int,
    val exists: Boolean,
    val name: String,
    val colorHex: String = "#FF6B00",
    val mute: Boolean = false,
    val solo: Boolean = false
)

data class DeviceState(
    val trackName: String = "",
    val exists: Boolean = false,
    val name: String = "No Device",
    val presetName: String = "",
    val presetCategory: String = "",
    val presetCreator: String = "",
    val enabled: Boolean = true,
    val hasDrumPads: Boolean = false,
    val drumBaseNote: Int = 36,
    val drumPads: List<DrumPadState> = emptyList(),
    val params: List<RemoteParamState> = emptyList()
)

data class BrowserItemState(
    val index: Int,
    val exists: Boolean,
    val name: String,
    val selected: Boolean = false
)

data class BrowserState(
    val exists: Boolean = false,
    val title: String = "",
    val selectedContentType: String = "",
    val selectedContentTypeIndex: Int = -1,
    val contentTypes: List<String> = emptyList(),
    val canScrollUp: Boolean = false,
    val canScrollDown: Boolean = false,
    val categories: List<BrowserItemState> = emptyList(),
    val items: List<BrowserItemState> = emptyList()
)

data class NoteStepState(
    val x: Int,
    val y: Int,
    val sustain: Boolean = false,
    val velocity: Float = 0.8f
)

data class CursorClipState(
    val exists: Boolean = false,
    val track: Int = -1,
    val scene: Int = -1,
    val playingStep: Int = -1,
    val stepPage: Int = 0,
    val stepSize: Float = 0.25f,
    val loopLength: Float = 4f,
    val canScrollBack: Boolean = false,
    val canScrollForward: Boolean = false,
    val colorHex: String = "#FF6B00",
    val notes: List<NoteStepState> = emptyList()
)

data class MixerState(
    val transport: TransportState = TransportState(),
    val master: MasterState = MasterState(),
    val tracks: List<TrackState> = emptyList(),
    val fxTracks: List<FxTrackState> = emptyList(),
    val scenes: List<SceneState> = emptyList(),
    val cueMarkers: List<CueMarkerState> = emptyList(),
    val arranger: ArrangerState = ArrangerState(),
    val device: DeviceState = DeviceState(),
    val cursorClip: CursorClipState = CursorClipState(),
    val browser: BrowserState = BrowserState()
)

data class ConnectionProfile(
    val name: String,
    val host: String,
    val port: Int
)

data class DiscoveredHost(
    val name: String,
    val host: String,
    val port: Int
)

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}
