package com.bitwig.androidmixer.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bitwig.androidmixer.model.ConnectionProfile
import com.bitwig.androidmixer.model.ConnectionStatus
import com.bitwig.androidmixer.model.DiscoveredHost
import com.bitwig.androidmixer.model.MixerState
import com.bitwig.androidmixer.network.BitwigWebSocketClient
import com.bitwig.androidmixer.network.LanDiscovery
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MixerViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("bitwig_mixer_prefs", Context.MODE_PRIVATE)

    private val _mixerState = MutableStateFlow(MixerState())
    val mixerState: StateFlow<MixerState> = _mixerState.asStateFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _host = MutableStateFlow(prefs.getString("last_host", "192.168.1.100") ?: "192.168.1.100")
    val host: StateFlow<String> = _host.asStateFlow()

    private val _port = MutableStateFlow(prefs.getInt("last_port", 8090))
    val port: StateFlow<Int> = _port.asStateFlow()

    private val _profiles = MutableStateFlow(loadProfiles())
    val profiles: StateFlow<List<ConnectionProfile>> = _profiles.asStateFlow()

    private val _discoveredHosts = MutableStateFlow<List<DiscoveredHost>>(emptyList())
    val discoveredHosts: StateFlow<List<DiscoveredHost>> = _discoveredHosts.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(prefs.getBoolean("keep_screen_on", true))
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _selectedTrackIndex = MutableStateFlow(0)
    val selectedTrackIndex: StateFlow<Int> = _selectedTrackIndex.asStateFlow()

    private var userInitiatedDisconnect = false
    private var reconnectJob: Job? = null
    private val lastCommandSentMs = HashMap<String, Long>()
    private val pendingThrottledPayloads = HashMap<String, JSONObject>()
    private val pendingThrottledJobs = HashMap<String, Job>()

    private val wsClient = BitwigWebSocketClient(
        onState = { state -> _mixerState.value = state },
        onMeters = { meters ->
            _mixerState.update { cur ->
                val updatedTracks = if (meters.trackVu.isEmpty()) {
                    cur.tracks
                } else {
                    cur.tracks.mapIndexed { idx, tr ->
                        val vu = meters.trackVu.getOrNull(idx)
                        if (vu != null && vu != tr.vu) tr.copy(vu = vu) else tr
                    }
                }
                val updatedFx = if (meters.fxVu.isEmpty()) {
                    cur.fxTracks
                } else {
                    cur.fxTracks.mapIndexed { idx, fx ->
                        val vu = meters.fxVu.getOrNull(idx)
                        if (vu != null && vu != fx.vu) fx.copy(vu = vu) else fx
                    }
                }
                cur.copy(
                    master = cur.master.copy(vu = meters.masterVu),
                    tracks = updatedTracks,
                    fxTracks = updatedFx,
                    arranger = cur.arranger.copy(
                        playPosition = meters.playPosition,
                        playPositionFormatted = meters.playPositionFormatted
                    )
                )
            }
        },
        onStatus = { status, err ->
            _connectionStatus.value = status
            _errorMessage.value = err
            if (status == ConnectionStatus.CONNECTED) {
                reconnectJob?.cancel()
                reconnectJob = null
            } else if (!userInitiatedDisconnect &&
                (status == ConnectionStatus.ERROR || status == ConnectionStatus.DISCONNECTED)
            ) {
                scheduleReconnect()
            }
        }
    )

    init {
        if (prefs.getBoolean("auto_connect", false)) {
            connect(_host.value, _port.value)
        }
    }

    private fun scheduleReconnect() {
        if (reconnectJob?.isActive == true) return
        reconnectJob = viewModelScope.launch {
            delay(2000)
            reconnectJob = null
            if (!userInitiatedDisconnect && _connectionStatus.value != ConnectionStatus.CONNECTED) {
                wsClient.connect(_host.value, _port.value)
            }
        }
    }

    fun connect(newHost: String = _host.value, newPort: Int = _port.value) {
        val cleanHost = newHost.trim()
        if (cleanHost.isEmpty()) return
        userInitiatedDisconnect = false
        reconnectJob?.cancel()
        _host.value = cleanHost
        _port.value = newPort
        prefs.edit()
            .putString("last_host", cleanHost)
            .putInt("last_port", newPort)
            .putBoolean("auto_connect", true)
            .apply()
        wsClient.connect(cleanHost, newPort)
    }

    fun disconnect() {
        userInitiatedDisconnect = true
        reconnectJob?.cancel()
        prefs.edit().putBoolean("auto_connect", false).apply()
        wsClient.disconnect()
    }

    fun setKeepScreenOn(enabled: Boolean) {
        _keepScreenOn.value = enabled
        prefs.edit().putBoolean("keep_screen_on", enabled).apply()
    }

    fun scanLan() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            _discoveredHosts.value = LanDiscovery.discover()
            _isScanning.value = false
        }
    }

    fun saveProfile(name: String, host: String, port: Int) {
        val cleanName = name.trim().ifEmpty { host }
        val updated = _profiles.value.filterNot { it.name == cleanName } +
            ConnectionProfile(cleanName, host.trim(), port)
        _profiles.value = updated
        persistProfiles(updated)
    }

    fun deleteProfile(name: String) {
        val updated = _profiles.value.filterNot { it.name == name }
        _profiles.value = updated
        persistProfiles(updated)
    }

    private fun loadProfiles(): List<ConnectionProfile> {
        val raw = prefs.getString("profiles_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(ConnectionProfile(o.getString("name"), o.getString("host"), o.getInt("port")))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistProfiles(list: List<ConnectionProfile>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("name", it.name).put("host", it.host).put("port", it.port))
        }
        prefs.edit().putString("profiles_json", arr.toString()).apply()
    }

    fun selectTrack(index: Int) {
        _selectedTrackIndex.value = index
        send(JSONObject().put("type", "track_select").put("track", index))
    }

    fun transportAction(action: String) {
        send(JSONObject().put("type", "transport").put("action", action))
    }

    fun setTempo(bpm: Double) {
        sendThrottled("tempo", JSONObject().put("type", "tempo").put("bpm", bpm))
    }

    fun setCrossfade(value: Float) {
        sendThrottled("crossfade", JSONObject().put("type", "crossfade").put("value", value.toDouble()))
    }

    fun setTrackVolume(trackIndex: Int, value: Float) {
        sendThrottled(
            "track_vol_$trackIndex",
            JSONObject().put("type", "track_volume").put("track", trackIndex).put("value", value.toDouble())
        )
    }

    fun setTrackPan(trackIndex: Int, value: Float) {
        sendThrottled(
            "track_pan_$trackIndex",
            JSONObject().put("type", "track_pan").put("track", trackIndex).put("value", value.toDouble())
        )
    }

    fun setTrackMute(trackIndex: Int, mute: Boolean) {
        send(JSONObject().put("type", "track_mute").put("track", trackIndex).put("value", mute))
    }

    fun setTrackSolo(trackIndex: Int, solo: Boolean) {
        send(JSONObject().put("type", "track_solo").put("track", trackIndex).put("value", solo))
    }

    fun setTrackArm(trackIndex: Int, arm: Boolean) {
        send(JSONObject().put("type", "track_arm").put("track", trackIndex).put("value", arm))
    }

    fun toggleGroupExpand(trackIndex: Int) {
        send(JSONObject().put("type", "track_group_expand").put("track", trackIndex))
    }

    fun setTrackCrossfadeMode(trackIndex: Int, mode: String) {
        send(JSONObject().put("type", "track_crossfade").put("track", trackIndex).put("mode", mode))
    }

    fun setFxVolume(fxIndex: Int, value: Float) {
        sendThrottled(
            "fx_vol_$fxIndex",
            JSONObject().put("type", "fx_volume").put("track", fxIndex).put("value", value.toDouble())
        )
    }

    fun setFxPan(fxIndex: Int, value: Float) {
        sendThrottled(
            "fx_pan_$fxIndex",
            JSONObject().put("type", "fx_pan").put("track", fxIndex).put("value", value.toDouble())
        )
    }

    fun setFxMute(fxIndex: Int, mute: Boolean) {
        send(JSONObject().put("type", "fx_mute").put("track", fxIndex).put("value", mute))
    }

    fun setFxSolo(fxIndex: Int, solo: Boolean) {
        send(JSONObject().put("type", "fx_solo").put("track", fxIndex).put("value", solo))
    }

    fun setSendVolume(trackIndex: Int, sendIndex: Int, value: Float) {
        sendThrottled(
            "send_${trackIndex}_$sendIndex",
            JSONObject()
                .put("type", "send_volume")
                .put("track", trackIndex)
                .put("send", sendIndex)
                .put("value", value.toDouble())
        )
    }

    fun launchClip(trackIndex: Int, sceneIndex: Int) {
        send(JSONObject().put("type", "clip_launch").put("track", trackIndex).put("scene", sceneIndex))
    }

    fun editClip(trackIndex: Int, sceneIndex: Int) {
        send(JSONObject().put("type", "clip_edit").put("track", trackIndex).put("scene", sceneIndex))
    }

    fun toggleClipStep(x: Int, y: Int, velocity: Int = 100) {
        send(
            JSONObject()
                .put("type", "clip_toggle_step")
                .put("x", x)
                .put("y", y)
                .put("velocity", velocity)
        )
    }

    fun scrollClipSteps(direction: String) {
        send(JSONObject().put("type", "clip_scroll_steps").put("dir", direction))
    }

    fun setClipStepSize(size: Double) {
        send(JSONObject().put("type", "clip_step_size").put("size", size))
    }

    fun clearClipSteps() {
        send(JSONObject().put("type", "clip_clear_all"))
    }

    fun setClipName(name: String) {
        send(JSONObject().put("type", "clip_set_name").put("name", name))
    }

    fun stopTrackClips(trackIndex: Int) {
        send(JSONObject().put("type", "clip_stop").put("track", trackIndex))
    }

    fun launchScene(sceneIndex: Int) {
        send(JSONObject().put("type", "scene_launch").put("scene", sceneIndex))
    }

    fun launchCueMarker(index: Int) {
        send(JSONObject().put("type", "cue_launch").put("index", index))
    }

    fun setDeviceParam(paramIndex: Int, value: Float) {
        sendThrottled(
            "device_param_$paramIndex",
            JSONObject().put("type", "device_param").put("param", paramIndex).put("value", value.toDouble())
        )
    }

    fun deviceNav(action: String) {
        send(JSONObject().put("type", "device_nav").put("action", action))
    }

    fun browserAction(action: String, index: Int = -1) {
        val msg = JSONObject().put("type", "browser").put("action", action)
        if (index >= 0) msg.put("index", index)
        send(msg)
    }

    fun scrollBank(direction: String) {
        send(JSONObject().put("type", "bank_scroll").put("direction", direction))
    }

    fun seekArranger(positionBeats: Double) {
        sendThrottled(
            "arranger_seek",
            JSONObject().put("type", "arranger_seek").put("position", positionBeats.coerceAtLeast(0.0))
        )
    }

    fun setArrangerLoopRange(startBeats: Double, durationBeats: Double) {
        sendThrottled(
            "arranger_loop_range",
            JSONObject()
                .put("type", "arranger_loop_range")
                .put("start", startBeats.coerceAtLeast(0.0))
                .put("duration", durationBeats.coerceAtLeast(1.0))
        )
    }

    fun prevCueMarker() {
        send(JSONObject().put("type", "arranger_prev_cue"))
    }

    fun nextCueMarker() {
        send(JSONObject().put("type", "arranger_next_cue"))
    }

    fun addCueMarkerAtPlayhead() {
        send(JSONObject().put("type", "arranger_add_cue"))
    }

    fun togglePlaybackFollow() {
        send(JSONObject().put("type", "arranger_toggle_follow"))
    }

    fun returnAllToArrangement() {
        send(JSONObject().put("type", "arranger_return_all"))
    }

    fun returnTrackToArrangement(trackIndex: Int) {
        send(JSONObject().put("type", "track_return_arrangement").put("track", trackIndex))
    }

    fun noteOn(pitch: Int, velocity: Int = 100) {
        send(
            JSONObject()
                .put("type", "note_on")
                .put("pitch", pitch.coerceIn(0, 127))
                .put("vel", velocity.coerceIn(1, 127))
        )
    }

    fun noteOff(pitch: Int) {
        send(JSONObject().put("type", "note_off").put("pitch", pitch.coerceIn(0, 127)))
    }

    fun scrollDrumPads(direction: String) {
        send(JSONObject().put("type", "drum_scroll").put("dir", direction))
    }

    private fun send(obj: JSONObject) {
        wsClient.sendCommand(obj)
    }

    private fun sendThrottled(key: String, obj: JSONObject, intervalMs: Long = 25L) {
        val now = System.currentTimeMillis()
        val last = lastCommandSentMs[key] ?: 0L
        if (now - last >= intervalMs && pendingThrottledJobs[key]?.isActive != true) {
            lastCommandSentMs[key] = now
            wsClient.sendCommand(obj)
            return
        }
        pendingThrottledPayloads[key] = obj
        if (pendingThrottledJobs[key]?.isActive == true) return
        val waitMs = (intervalMs - (now - last)).coerceAtLeast(1L)
        pendingThrottledJobs[key] = viewModelScope.launch {
            delay(waitMs)
            pendingThrottledJobs.remove(key)
            val latest = pendingThrottledPayloads.remove(key) ?: return@launch
            lastCommandSentMs[key] = System.currentTimeMillis()
            wsClient.sendCommand(latest)
        }
    }

    override fun onCleared() {
        reconnectJob?.cancel()
        pendingThrottledJobs.values.forEach { it.cancel() }
        pendingThrottledJobs.clear()
        pendingThrottledPayloads.clear()
        wsClient.disconnect(notify = false)
        super.onCleared()
    }
}
