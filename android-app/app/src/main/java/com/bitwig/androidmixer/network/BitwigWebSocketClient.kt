package com.bitwig.androidmixer.network

import com.bitwig.androidmixer.model.ArrangerState
import com.bitwig.androidmixer.model.BrowserItemState
import com.bitwig.androidmixer.model.BrowserState
import com.bitwig.androidmixer.model.ClipSlotState
import com.bitwig.androidmixer.model.ConnectionStatus
import com.bitwig.androidmixer.model.CueMarkerState
import com.bitwig.androidmixer.model.CursorClipState
import com.bitwig.androidmixer.model.DeviceState
import com.bitwig.androidmixer.model.DrumPadState
import com.bitwig.androidmixer.model.FxTrackState
import com.bitwig.androidmixer.model.MasterState
import com.bitwig.androidmixer.model.MixerState
import com.bitwig.androidmixer.model.NoteStepState
import com.bitwig.androidmixer.model.RemoteParamState
import com.bitwig.androidmixer.model.SceneState
import com.bitwig.androidmixer.model.SendState
import com.bitwig.androidmixer.model.TrackState
import com.bitwig.androidmixer.model.TransportState
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class MetersUpdate(
    val masterVu: Float,
    val playPosition: Double,
    val playPositionFormatted: String,
    val trackVu: List<Float>,
    val fxVu: List<Float>
)

class BitwigWebSocketClient(
    private val onState: (MixerState) -> Unit,
    private val onMeters: (MetersUpdate) -> Unit = {},
    private val onStatus: (ConnectionStatus, String?) -> Unit
) {
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(10, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var webSocket: WebSocket? = null

    fun connect(host: String, port: Int) {
        disconnect(notify = false)
        val url = "ws://$host:$port"
        onStatus(ConnectionStatus.CONNECTING, null)
        val request = Request.Builder().url(url).build()
        var createdSocket: WebSocket? = null
        createdSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (webSocket !== this@BitwigWebSocketClient.webSocket) return
                onStatus(ConnectionStatus.CONNECTED, null)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (webSocket !== this@BitwigWebSocketClient.webSocket) return
                try {
                    val root = JSONObject(text)
                    when (root.optString("type")) {
                        "state" -> onState(parseState(root))
                        "meters" -> onMeters(parseMeters(root))
                    }
                } catch (_: Exception) {
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (webSocket !== this@BitwigWebSocketClient.webSocket) return
                onStatus(ConnectionStatus.ERROR, t.message ?: "Connection failed")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (webSocket !== this@BitwigWebSocketClient.webSocket) return
                onStatus(ConnectionStatus.DISCONNECTED, reason.ifEmpty { null })
            }
        })
        webSocket = createdSocket
    }

    fun disconnect(notify: Boolean = true) {
        val old = webSocket
        webSocket = null
        old?.close(1000, "User disconnected")
        if (notify) {
            onStatus(ConnectionStatus.DISCONNECTED, null)
        }
    }

    fun sendCommand(payload: JSONObject) {
        webSocket?.send(payload.toString())
    }

    private fun parseMeters(root: JSONObject): MetersUpdate {
        val trackVuArr = root.optJSONArray("trackVu") ?: JSONArray()
        val trackVu = buildList(trackVuArr.length()) {
            for (i in 0 until trackVuArr.length()) {
                add(trackVuArr.optDouble(i, 0.0).toFloat())
            }
        }
        val fxVuArr = root.optJSONArray("fxVu") ?: JSONArray()
        val fxVu = buildList(fxVuArr.length()) {
            for (i in 0 until fxVuArr.length()) {
                add(fxVuArr.optDouble(i, 0.0).toFloat())
            }
        }
        return MetersUpdate(
            masterVu = root.optDouble("masterVu", 0.0).toFloat(),
            playPosition = root.optDouble("playPosition", 0.0),
            playPositionFormatted = root.optString("playPositionFormatted", "1.1.1.00"),
            trackVu = trackVu,
            fxVu = fxVu
        )
    }

    private fun parseState(root: JSONObject): MixerState {
        val tObj = root.optJSONObject("transport") ?: JSONObject()
        val transport = TransportState(
            isPlaying = tObj.optBoolean("isPlaying"),
            isRecording = tObj.optBoolean("isRecording"),
            isLoopEnabled = tObj.optBoolean("isLoopEnabled"),
            isMetronomeEnabled = tObj.optBoolean("isMetronomeEnabled"),
            isArrangerAutoWrite = tObj.optBoolean("isArrangerAutoWrite"),
            isClipAutoWrite = tObj.optBoolean("isClipAutoWrite"),
            crossfade = tObj.optDouble("crossfade", 0.5).toFloat(),
            bpm = tObj.optDouble("bpm", 120.0),
            bpmDisplay = tObj.optString("bpmDisplay", "120.0")
        )

        val mObj = root.optJSONObject("master") ?: JSONObject()
        val master = MasterState(
            volume = mObj.optDouble("volume", 0.8).toFloat(),
            volumeDisplay = mObj.optString("volumeDisplay", "0.0 dB"),
            pan = mObj.optDouble("pan", 0.5).toFloat(),
            mute = mObj.optBoolean("mute"),
            vu = mObj.optDouble("vu", 0.0).toFloat()
        )

        val tracksArr = root.optJSONArray("tracks") ?: JSONArray()
        val tracks = buildList(tracksArr.length()) {
            for (i in 0 until tracksArr.length()) {
                val tr = tracksArr.getJSONObject(i)
                val sendsArr = tr.optJSONArray("sends") ?: JSONArray()
                val sends = buildList(sendsArr.length()) {
                    for (s in 0 until sendsArr.length()) {
                        val sn = sendsArr.getJSONObject(s)
                        add(
                            SendState(
                                index = sn.optInt("index", s),
                                exists = sn.optBoolean("exists"),
                                name = sn.optString("name", "Send ${s + 1}"),
                                volume = sn.optDouble("volume", 0.0).toFloat()
                            )
                        )
                    }
                }
                val clipsArr = tr.optJSONArray("clips") ?: JSONArray()
                val clips = buildList(clipsArr.length()) {
                    for (c in 0 until clipsArr.length()) {
                        val cl = clipsArr.getJSONObject(c)
                        add(
                            ClipSlotState(
                                scene = cl.optInt("scene", c),
                                hasContent = cl.optBoolean("hasContent"),
                                isPlaying = cl.optBoolean("isPlaying"),
                                isRecording = cl.optBoolean("isRecording"),
                                isQueued = cl.optBoolean("isQueued"),
                                name = cl.optString("name", ""),
                                colorHex = cl.optString("color", "#555555")
                            )
                        )
                    }
                }
                add(
                    TrackState(
                        index = tr.optInt("index", i),
                        exists = tr.optBoolean("exists"),
                        name = tr.optString("name", "Track ${i + 1}"),
                        colorHex = tr.optString("color", "#FF6B00"),
                        volume = tr.optDouble("volume", 0.8).toFloat(),
                        volumeDisplay = tr.optString("volumeDisplay", "0.0 dB"),
                        pan = tr.optDouble("pan", 0.5).toFloat(),
                        mute = tr.optBoolean("mute"),
                        solo = tr.optBoolean("solo"),
                        arm = tr.optBoolean("arm"),
                        isGroup = tr.optBoolean("isGroup"),
                        isGroupExpanded = tr.optBoolean("isGroupExpanded", true),
                        crossfadeMode = tr.optString("crossfadeMode", "AB"),
                        vu = tr.optDouble("vu", 0.0).toFloat(),
                        sends = sends,
                        clips = clips
                    )
                )
            }
        }

        val fxArr = root.optJSONArray("fxTracks") ?: JSONArray()
        val fxTracks = buildList(fxArr.length()) {
            for (i in 0 until fxArr.length()) {
                val fx = fxArr.getJSONObject(i)
                add(
                    FxTrackState(
                        index = fx.optInt("index", i),
                        exists = fx.optBoolean("exists"),
                        name = fx.optString("name", "FX ${i + 1}"),
                        colorHex = fx.optString("color", "#00BCD4"),
                        volume = fx.optDouble("volume", 0.8).toFloat(),
                        volumeDisplay = fx.optString("volumeDisplay", "0.0 dB"),
                        pan = fx.optDouble("pan", 0.5).toFloat(),
                        mute = fx.optBoolean("mute"),
                        solo = fx.optBoolean("solo"),
                        vu = fx.optDouble("vu", 0.0).toFloat()
                    )
                )
            }
        }

        val scenesArr = root.optJSONArray("scenes") ?: JSONArray()
        val scenes = buildList(scenesArr.length()) {
            for (s in 0 until scenesArr.length()) {
                val sc = scenesArr.getJSONObject(s)
                add(
                    SceneState(
                        index = sc.optInt("index", s),
                        exists = sc.optBoolean("exists"),
                        name = sc.optString("name", "Scene ${s + 1}")
                    )
                )
            }
        }

        val cueArr = root.optJSONArray("cueMarkers") ?: JSONArray()
        val cueMarkers = buildList(cueArr.length()) {
            for (m in 0 until cueArr.length()) {
                val cm = cueArr.getJSONObject(m)
                add(
                    CueMarkerState(
                        index = cm.optInt("index", m),
                        exists = cm.optBoolean("exists"),
                        name = cm.optString("name", "Cue ${m + 1}"),
                        position = cm.optDouble("position", 0.0),
                        colorHex = cm.optString("color", "#00BCD4")
                    )
                )
            }
        }

        val dObj = root.optJSONObject("device") ?: JSONObject()
        val paramsArr = dObj.optJSONArray("params") ?: JSONArray()
        val params = buildList(paramsArr.length()) {
            for (p in 0 until paramsArr.length()) {
                val pr = paramsArr.getJSONObject(p)
                add(
                    RemoteParamState(
                        index = pr.optInt("index", p),
                        exists = pr.optBoolean("exists"),
                        name = pr.optString("name", "Param ${p + 1}"),
                        value = pr.optDouble("value", 0.0).toFloat(),
                        displayValue = pr.optString("displayValue", "")
                    )
                )
            }
        }
        val drumPadsArr = dObj.optJSONArray("drumPads") ?: JSONArray()
        val drumPads = buildList(drumPadsArr.length()) {
            for (d in 0 until drumPadsArr.length()) {
                val dp = drumPadsArr.getJSONObject(d)
                add(
                    DrumPadState(
                        index = dp.optInt("index", d),
                        exists = dp.optBoolean("exists"),
                        name = dp.optString("name", "Pad ${d + 1}"),
                        colorHex = dp.optString("color", "#FF6B00"),
                        mute = dp.optBoolean("mute"),
                        solo = dp.optBoolean("solo")
                    )
                )
            }
        }
        val device = DeviceState(
            trackName = dObj.optString("trackName", ""),
            exists = dObj.optBoolean("exists"),
            name = dObj.optString("name", "No Device"),
            presetName = dObj.optString("presetName", ""),
            presetCategory = dObj.optString("presetCategory", ""),
            presetCreator = dObj.optString("presetCreator", ""),
            enabled = dObj.optBoolean("enabled", true),
            hasDrumPads = dObj.optBoolean("hasDrumPads", false),
            drumBaseNote = dObj.optInt("drumBaseNote", 36),
            drumPads = drumPads,
            params = params
        )

        val ccObj = root.optJSONObject("cursorClip") ?: JSONObject()
        val notesArr = ccObj.optJSONArray("notes") ?: JSONArray()
        val notes = buildList(notesArr.length()) {
            for (n in 0 until notesArr.length()) {
                val no = notesArr.getJSONObject(n)
                add(
                    NoteStepState(
                        x = no.optInt("x", 0),
                        y = no.optInt("y", 60),
                        sustain = no.optBoolean("sustain", false),
                        velocity = no.optDouble("vel", 0.8).toFloat()
                    )
                )
            }
        }
        val cursorClip = CursorClipState(
            exists = ccObj.optBoolean("exists", false),
            track = ccObj.optInt("track", -1),
            scene = ccObj.optInt("scene", -1),
            playingStep = ccObj.optInt("playingStep", -1),
            stepPage = ccObj.optInt("stepPage", 0),
            stepSize = ccObj.optDouble("stepSize", 0.25).toFloat(),
            loopLength = ccObj.optDouble("loopLength", 4.0).toFloat(),
            canScrollBack = ccObj.optBoolean("canScrollBack", false),
            canScrollForward = ccObj.optBoolean("canScrollForward", false),
            colorHex = ccObj.optString("color", "#FF6B00"),
            notes = notes
        )

        val aObj = root.optJSONObject("arranger") ?: JSONObject()
        val arranger = ArrangerState(
            playPosition = aObj.optDouble("playPosition", 0.0),
            playPositionFormatted = aObj.optString("playPositionFormatted", "1.1.1.00"),
            loopStart = aObj.optDouble("loopStart", 0.0),
            loopDuration = aObj.optDouble("loopDuration", 4.0),
            timeSigNumerator = aObj.optInt("timeSigNumerator", 4).coerceAtLeast(1),
            timeSigDenominator = aObj.optInt("timeSigDenominator", 4).coerceAtLeast(1),
            isPlaybackFollow = aObj.optBoolean("isPlaybackFollow", true)
        )

        val bObj = root.optJSONObject("browser") ?: JSONObject()
        val contentTypesArr = bObj.optJSONArray("contentTypes") ?: JSONArray()
        val contentTypes = buildList(contentTypesArr.length()) {
            for (i in 0 until contentTypesArr.length()) {
                add(contentTypesArr.optString(i, ""))
            }
        }
        val categoriesArr = bObj.optJSONArray("categories") ?: JSONArray()
        val categories = buildList(categoriesArr.length()) {
            for (c in 0 until categoriesArr.length()) {
                val co = categoriesArr.getJSONObject(c)
                add(
                    BrowserItemState(
                        index = co.optInt("index", c),
                        exists = co.optBoolean("exists"),
                        name = co.optString("name", ""),
                        selected = co.optBoolean("selected")
                    )
                )
            }
        }
        val itemsArr = bObj.optJSONArray("items") ?: JSONArray()
        val browserItems = buildList(itemsArr.length()) {
            for (i in 0 until itemsArr.length()) {
                val io = itemsArr.getJSONObject(i)
                add(
                    BrowserItemState(
                        index = io.optInt("index", i),
                        exists = io.optBoolean("exists"),
                        name = io.optString("name", ""),
                        selected = io.optBoolean("selected")
                    )
                )
            }
        }
        val browser = BrowserState(
            exists = bObj.optBoolean("exists"),
            title = bObj.optString("title", ""),
            selectedContentType = bObj.optString("selectedContentType", ""),
            selectedContentTypeIndex = bObj.optInt("selectedContentTypeIndex", -1),
            contentTypes = contentTypes,
            canScrollUp = bObj.optBoolean("canScrollUp"),
            canScrollDown = bObj.optBoolean("canScrollDown"),
            categories = categories,
            items = browserItems
        )

        return MixerState(
            transport = transport,
            master = master,
            tracks = tracks,
            fxTracks = fxTracks,
            scenes = scenes,
            cueMarkers = cueMarkers,
            arranger = arranger,
            device = device,
            cursorClip = cursorClip,
            browser = browser
        )
    }
}
