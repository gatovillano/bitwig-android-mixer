package com.bitwig.androidmixer;

import com.bitwig.extension.callback.BooleanValueChangedCallback;
import com.bitwig.extension.callback.ColorValueChangedCallback;
import com.bitwig.extension.callback.DoubleValueChangedCallback;
import com.bitwig.extension.callback.EnumValueChangedCallback;
import com.bitwig.extension.callback.IntegerValueChangedCallback;
import com.bitwig.extension.callback.NoteStepChangedCallback;
import com.bitwig.extension.callback.StringArrayValueChangedCallback;
import com.bitwig.extension.callback.StringValueChangedCallback;
import com.bitwig.extension.controller.ControllerExtension;
import com.bitwig.extension.controller.api.Application;
import com.bitwig.extension.controller.api.Arranger;
import com.bitwig.extension.controller.api.BooleanValue;
import com.bitwig.extension.controller.api.BrowserFilterItem;
import com.bitwig.extension.controller.api.BrowserFilterItemBank;
import com.bitwig.extension.controller.api.BrowserItem;
import com.bitwig.extension.controller.api.BrowserResultsItemBank;
import com.bitwig.extension.controller.api.Clip;
import com.bitwig.extension.controller.api.ClipLauncherSlot;
import com.bitwig.extension.controller.api.ColorValue;
import com.bitwig.extension.controller.api.ControllerHost;
import com.bitwig.extension.controller.api.CueMarker;
import com.bitwig.extension.controller.api.CueMarkerBank;
import com.bitwig.extension.controller.api.CursorDevice;
import com.bitwig.extension.controller.api.CursorRemoteControlsPage;
import com.bitwig.extension.controller.api.CursorTrack;
import com.bitwig.extension.controller.api.DrumPad;
import com.bitwig.extension.controller.api.DrumPadBank;
import com.bitwig.extension.controller.api.EnumValue;
import com.bitwig.extension.controller.api.MasterTrack;
import com.bitwig.extension.controller.api.NoteStep;
import com.bitwig.extension.controller.api.PopupBrowser;
import com.bitwig.extension.controller.api.RangedValue;
import com.bitwig.extension.controller.api.RemoteControl;
import com.bitwig.extension.controller.api.Scene;
import com.bitwig.extension.controller.api.SceneBank;
import com.bitwig.extension.controller.api.Send;
import com.bitwig.extension.controller.api.StringValue;
import com.bitwig.extension.controller.api.Track;
import com.bitwig.extension.controller.api.TrackBank;
import com.bitwig.extension.controller.api.Transport;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

public class BitwigAndroidMixerExtension extends ControllerExtension {
    private static final int NUM_TRACKS = 64;
    private static final int NUM_FX_TRACKS = 4;
    private static final int NUM_SENDS = 4;
    private static final int NUM_SCENES = 128;
    private static final int NUM_REMOTE_CONTROLS = 8;
    private static final int NUM_CUE_MARKERS = 16;
    private static final int NUM_CLIP_STEPS = 16;
    private static final int NUM_CLIP_KEYS = 128;
    private static final int NUM_DRUM_PADS = 16;
    private static final int NUM_BROWSER_ITEMS = 20;
    private static final int NUM_BROWSER_CATEGORIES = 16;
    private static final int NUM_BROWSER_DEVICES = 32;
    private static final int WS_PORT = 8090;
    private static final int DISCOVERY_PORT = 8091;
    private static final long POLL_INTERVAL_MS = 16; // ~60 Hz command polling
    private static final long STATE_MIN_INTERVAL_MS = 40; // <= 25 Hz full state broadcast
    private static final long METERS_MIN_INTERVAL_MS = 50; // <= 20 Hz lightweight meters/playhead

    private ControllerHost host;
    private Application application;
    private Arranger arranger;
    private Transport transport;
    private TrackBank trackBank;
    private TrackBank effectTrackBank;
    private MasterTrack masterTrack;
    private SceneBank sceneBank;
    private CueMarkerBank cueMarkerBank;
    private CursorTrack cursorTrack;
    private CursorDevice cursorDevice;
    private CursorRemoteControlsPage remoteControlsPage;
    private DrumPadBank drumPadBank;
    private PopupBrowser popupBrowser;
    private BrowserResultsItemBank browserResultsBank;
    private BrowserFilterItemBank browserCategoryBank;
    private BrowserFilterItemBank browserDeviceBank;
    private Clip cursorClip;
    private int drumPadBaseNote = 36;
    private volatile int browserContentTypeIndex = -1;
    private int pendingPresetFilterTicks = 0;
    private String pendingPresetFilterDevice = "";
    private int pendingPresetStep = 0; // -1 = prev, +1 = next
    private int pendingPresetStepDelay = 0;

    private final Map<Integer, NoteStepInfo> activeClipNotes = new HashMap<>();
    private int clipStepPage = 0;
    private int selectedClipTrack = -1;
    private int selectedClipScene = -1;
    private double clipStepSize = 0.25;

    private record NoteStepInfo(int x, int y, boolean sustain, double velocity, double duration) {}

    private SimpleWebSocketServer wsServer;
    private DatagramSocket discoverySocket;
    private final ConcurrentLinkedQueue<Runnable> commandQueue = new ConcurrentLinkedQueue<>();
    private final int[] trackVu = new int[NUM_TRACKS];
    private final int[] fxVu = new int[NUM_FX_TRACKS];
    private int masterVu = 0;
    private volatile boolean stateDirty = true;
    private volatile boolean metersDirty = false;
    private long lastStateBroadcastMs = 0L;
    private long lastMetersBroadcastMs = 0L;
    private volatile boolean running = false;

    public BitwigAndroidMixerExtension(
            final BitwigAndroidMixerDefinition definition,
            final ControllerHost host) {
        super(definition, host);
    }

    @Override
    public void init() {
        host = (ControllerHost) getHost();
        application = host.createApplication();
        arranger = host.createArranger();
        transport = host.createTransport();
        trackBank = host.createMainTrackBank(NUM_TRACKS, NUM_SENDS, NUM_SCENES);
        effectTrackBank = host.createEffectTrackBank(NUM_FX_TRACKS, NUM_SCENES);
        masterTrack = host.createMasterTrack(0);
        sceneBank = host.createSceneBank(NUM_SCENES);
        cueMarkerBank = arranger.createCueMarkerBank(NUM_CUE_MARKERS);
        cursorTrack = host.createCursorTrack("ANDROID_MIXER_CURSOR", "Android Mixer", NUM_SENDS, 0, true);
        cursorDevice = cursorTrack.createCursorDevice();
        remoteControlsPage = cursorDevice.createCursorRemoteControlsPage(NUM_REMOTE_CONTROLS);
        drumPadBank = cursorDevice.createDrumPadBank(NUM_DRUM_PADS);
        popupBrowser = host.createPopupBrowser();
        browserResultsBank = popupBrowser.resultsColumn().createItemBank(NUM_BROWSER_ITEMS);
        browserCategoryBank = popupBrowser.categoryColumn().createItemBank(NUM_BROWSER_CATEGORIES);
        browserDeviceBank = popupBrowser.deviceColumn().createItemBank(NUM_BROWSER_DEVICES);
        cursorClip = host.createLauncherCursorClip(NUM_CLIP_STEPS, NUM_CLIP_KEYS);
        cursorClip.setStepSize(clipStepSize);
        cursorClip.scrollToKey(0);

        subscribeObservers();

        wsServer = new SimpleWebSocketServer(
                WS_PORT,
                this::onWebSocketMessage,
                conn -> {
                    stateDirty = true;
                    commandQueue.add(() -> conn.sendText(buildStateJson()));
                },
                msg -> host.println("[AndroidMixer] " + msg)
        );
        try {
            wsServer.start();
        } catch (Exception e) {
            host.println("[AndroidMixer] Failed to start WebSocket server: " + e.getMessage());
        }

        running = true;
        startDiscoveryResponder();
        host.scheduleTask(this::pollTick, POLL_INTERVAL_MS);
        host.showPopupNotification("Android Mixer Bridge ready on port " + WS_PORT);
    }

    private void startDiscoveryResponder() {
        Thread t = new Thread(() -> {
            try {
                discoverySocket = new DatagramSocket(DISCOVERY_PORT, InetAddress.getByName("0.0.0.0"));
                discoverySocket.setBroadcast(true);
                byte[] buf = new byte[256];
                String pcName = InetAddress.getLocalHost().getHostName();
                byte[] reply = ("BITWIG_MIXER_HERE:" + WS_PORT + ":" + pcName).getBytes(StandardCharsets.UTF_8);
                while (running && !discoverySocket.isClosed()) {
                    DatagramPacket packet = new DatagramPacket(buf, buf.length);
                    discoverySocket.receive(packet);
                    String req = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8).trim();
                    if ("BITWIG_MIXER_DISCOVER".equals(req)) {
                        DatagramPacket resp = new DatagramPacket(reply, reply.length, packet.getAddress(), packet.getPort());
                        discoverySocket.send(resp);
                    }
                }
            } catch (Exception ignored) {
            }
        }, "BitwigMixerDiscovery");
        t.setDaemon(true);
        t.start();
    }

    private void subscribeObservers() {
        observeBool(transport.isPlaying());
        observeBool(transport.isArrangerRecordEnabled());
        observeBool(transport.isArrangerLoopEnabled());
        observeBool(transport.isMetronomeEnabled());
        observeBool(transport.isArrangerAutomationWriteEnabled());
        observeBool(transport.isClipLauncherAutomationWriteEnabled());
        observeDouble(transport.tempo().value());
        transport.tempo().displayedValue().markInterested();
        observeDouble(transport.crossfade().value());
        transport.playPosition().markInterested();
        transport.playPosition().addValueObserver((DoubleValueChangedCallback) v -> metersDirty = true);
        observeDouble(transport.arrangerLoopStart());
        observeDouble(transport.arrangerLoopDuration());
        transport.timeSignature().numerator().markInterested();
        transport.timeSignature().numerator().addValueObserver((IntegerValueChangedCallback) v -> stateDirty = true);
        transport.timeSignature().denominator().markInterested();
        transport.timeSignature().denominator().addValueObserver((IntegerValueChangedCallback) v -> stateDirty = true);
        observeBool(arranger.isPlaybackFollowEnabled());

        observeDouble(masterTrack.volume().value());
        masterTrack.volume().displayedValue().markInterested();
        observeDouble(masterTrack.pan().value());
        observeBool(masterTrack.mute());
        masterTrack.addVuMeterObserver(128, -1, true, value -> {
            if (masterVu != value) {
                masterVu = value;
                metersDirty = true;
            }
        });

        for (int i = 0; i < NUM_TRACKS; i++) {
            final int trackIdx = i;
            Track track = trackAt(i);
            observeBool(track.exists());
            observeString(track.name());
            observeColor(track.color());
            observeDouble(track.volume().value());
            track.volume().displayedValue().markInterested();
            observeDouble(track.pan().value());
            observeBool(track.mute());
            observeBool(track.solo());
            observeBool(track.arm());
            observeBool(track.isGroup());
            observeBool(track.isGroupExpanded());
            observeEnum(track.crossFadeMode());
            track.addVuMeterObserver(128, -1, true, value -> {
                if (trackVu[trackIdx] != value) {
                    trackVu[trackIdx] = value;
                    metersDirty = true;
                }
            });

            for (int s = 0; s < NUM_SENDS; s++) {
                Send send = sendAt(track, s);
                observeBool(send.exists());
                observeString(send.name());
                observeDouble(send.value());
            }

            for (int c = 0; c < NUM_SCENES; c++) {
                ClipLauncherSlot slot = clipAt(track, c);
                slot.exists().markInterested();
                observeBool(slot.hasContent());
                observeBool(slot.isPlaying());
                observeBool(slot.isRecording());
                observeBool(slot.isPlaybackQueued());
                observeColor(slot.color());
                observeString(slot.name());
            }
        }

        for (int i = 0; i < NUM_FX_TRACKS; i++) {
            final int fxIdx = i;
            Track fx = fxTrackAt(i);
            observeBool(fx.exists());
            observeString(fx.name());
            observeColor(fx.color());
            observeDouble(fx.volume().value());
            fx.volume().displayedValue().markInterested();
            observeDouble(fx.pan().value());
            observeBool(fx.mute());
            observeBool(fx.solo());
            fx.addVuMeterObserver(128, -1, true, value -> {
                if (fxVu[fxIdx] != value) {
                    fxVu[fxIdx] = value;
                    metersDirty = true;
                }
            });
        }

        for (int s = 0; s < NUM_SCENES; s++) {
            Scene scene = sceneAt(s);
            observeBool(scene.exists());
            observeString(scene.name());
        }

        for (int m = 0; m < NUM_CUE_MARKERS; m++) {
            CueMarker marker = cueAt(m);
            observeBool(marker.exists());
            observeString(marker.name());
            observeDouble(marker.position());
            observeColor(marker.getColor());
        }

        observeString(cursorTrack.name());
        observeBool(cursorDevice.exists());
        observeString(cursorDevice.name());
        observeString(cursorDevice.presetName());
        observeString(cursorDevice.presetCategory());
        observeString(cursorDevice.presetCreator());
        observeBool(cursorDevice.isEnabled());
        observeBool(cursorDevice.hasDrumPads());

        observeBool(popupBrowser.exists());
        observeString(popupBrowser.title());
        observeString(popupBrowser.selectedContentTypeName());
        popupBrowser.contentTypeNames().markInterested();
        popupBrowser.contentTypeNames().addValueObserver((StringArrayValueChangedCallback) arr -> stateDirty = true);
        popupBrowser.selectedContentTypeIndex().markInterested();
        popupBrowser.selectedContentTypeIndex().addValueObserver((IntegerValueChangedCallback) v -> {
            browserContentTypeIndex = v;
            stateDirty = true;
        });
        observeBool(browserResultsBank.canScrollBackwards());
        observeBool(browserResultsBank.canScrollForwards());
        for (int i = 0; i < NUM_BROWSER_ITEMS; i++) {
            BrowserItem item = (BrowserItem) browserResultsBank.getItemAt(i);
            observeBool(item.exists());
            observeString(item.name());
            observeBool(item.isSelected());
        }
        for (int c = 0; c < NUM_BROWSER_CATEGORIES; c++) {
            BrowserFilterItem cat = (BrowserFilterItem) browserCategoryBank.getItemAt(c);
            observeBool(cat.exists());
            observeString(cat.name());
            observeBool(cat.isSelected());
        }
        for (int d = 0; d < NUM_BROWSER_DEVICES; d++) {
            BrowserFilterItem dev = (BrowserFilterItem) browserDeviceBank.getItemAt(d);
            observeBool(dev.exists());
            observeString(dev.name());
            observeBool(dev.isSelected());
        }

        for (int d = 0; d < NUM_DRUM_PADS; d++) {
            DrumPad pad = (DrumPad) drumPadBank.getItemAt(d);
            observeBool(pad.exists());
            observeString(pad.name());
            observeColor(pad.color());
            observeBool(pad.mute());
            observeBool(pad.solo());
        }

        for (int p = 0; p < NUM_REMOTE_CONTROLS; p++) {
            RemoteControl rc = remoteControlsPage.getParameter(p);
            observeBool(rc.exists());
            observeString(rc.name());
            observeDouble(rc.value());
            observeString(rc.displayedValue());
        }

        observeBool(cursorClip.exists());
        observeBool(cursorClip.canScrollStepsBackwards());
        observeBool(cursorClip.canScrollStepsForwards());
        observeColor(cursorClip.color());
        cursorClip.playingStep().markInterested();
        cursorClip.playingStep().addValueObserver((IntegerValueChangedCallback) v -> stateDirty = true);
        cursorClip.getLoopLength().markInterested();
        cursorClip.getLoopLength().addValueObserver((DoubleValueChangedCallback) v -> stateDirty = true);
        cursorClip.addNoteStepObserver((NoteStepChangedCallback) step -> {
            int key = (step.x() << 8) | (step.y() & 0xFF);
            String stepState = step.state().name();
            if ("Empty".equals(stepState)) {
                activeClipNotes.remove(key);
            } else {
                activeClipNotes.put(key, new NoteStepInfo(
                        step.x(),
                        step.y(),
                        "NoteSustain".equals(stepState),
                        step.velocity(),
                        step.duration()
                ));
            }
            stateDirty = true;
        });
    }

    private void observeBool(BooleanValue val) {
        val.markInterested();
        val.addValueObserver((BooleanValueChangedCallback) v -> stateDirty = true);
    }

    private void observeDouble(RangedValue val) {
        val.markInterested();
        val.addValueObserver((DoubleValueChangedCallback) v -> stateDirty = true);
    }

    private void observeDouble(com.bitwig.extension.controller.api.DoubleValue val) {
        val.markInterested();
        val.addValueObserver((DoubleValueChangedCallback) v -> stateDirty = true);
    }

    private void observeString(StringValue val) {
        val.markInterested();
        val.addValueObserver((StringValueChangedCallback) v -> stateDirty = true);
    }

    private void observeEnum(EnumValue val) {
        val.markInterested();
        val.addValueObserver((EnumValueChangedCallback) v -> stateDirty = true);
    }

    private void observeColor(ColorValue val) {
        val.markInterested();
        val.addValueObserver((ColorValueChangedCallback) (r, g, b) -> stateDirty = true);
    }

    private Track trackAt(int index) {
        return (Track) trackBank.getItemAt(index);
    }

    private Track fxTrackAt(int index) {
        return (Track) effectTrackBank.getItemAt(index);
    }

    private Send sendAt(Track track, int sendIndex) {
        return (Send) track.sendBank().getItemAt(sendIndex);
    }

    private ClipLauncherSlot clipAt(Track track, int sceneIndex) {
        return (ClipLauncherSlot) track.clipLauncherSlotBank().getItemAt(sceneIndex);
    }

    private Scene sceneAt(int sceneIndex) {
        return (Scene) sceneBank.getItemAt(sceneIndex);
    }

    private CueMarker cueAt(int index) {
        return (CueMarker) cueMarkerBank.getItemAt(index);
    }

    private void pollTick() {
        if (!running) return;
        Runnable task;
        while ((task = commandQueue.poll()) != null) {
            try {
                task.run();
            } catch (Exception e) {
                host.println("[AndroidMixer] Command error: " + e.getMessage());
            }
        }
        if (pendingPresetFilterTicks > 0 && popupBrowser.exists().get()) {
            pendingPresetFilterTicks--;
            String[] ctypes = popupBrowser.contentTypeNames().get();
            if (ctypes != null) {
                int presetsIdx = -1;
                for (int i = 0; i < ctypes.length; i++) {
                    if (ctypes[i] == null) continue;
                    String lower = ctypes[i].toLowerCase(Locale.ROOT).trim();
                    if (lower.equals("presets") || lower.equals("preajustes")) {
                        presetsIdx = i;
                        break;
                    }
                    if (presetsIdx < 0 && lower.contains("preset") && !lower.contains("plugin")) {
                        presetsIdx = i;
                    }
                }
                if (presetsIdx >= 0 && browserContentTypeIndex != presetsIdx) {
                    popupBrowser.selectedContentTypeIndex().set(presetsIdx);
                }
            }
            if (!pendingPresetFilterDevice.isBlank()) {
                for (int d = 0; d < NUM_BROWSER_DEVICES; d++) {
                    BrowserFilterItem dev = (BrowserFilterItem) browserDeviceBank.getItemAt(d);
                    if (dev.exists().get() && dev.name().get().equalsIgnoreCase(pendingPresetFilterDevice)) {
                        if (!dev.isSelected().get()) {
                            dev.isSelected().set(true);
                        }
                        pendingPresetFilterTicks = 0;
                        break;
                    }
                }
            }
        }
        if (pendingPresetStep != 0 && popupBrowser.exists().get()) {
            if (pendingPresetStepDelay > 0) {
                pendingPresetStepDelay--;
            } else {
                if (pendingPresetStep < 0) {
                    popupBrowser.selectPreviousFile();
                } else {
                    popupBrowser.selectNextFile();
                }
                popupBrowser.commit();
                pendingPresetStep = 0;
                stateDirty = true;
            }
        }
        if (wsServer != null && wsServer.getClientCount() > 0) {
            long now = System.currentTimeMillis();
            if (stateDirty && (now - lastStateBroadcastMs >= STATE_MIN_INTERVAL_MS)) {
                stateDirty = false;
                metersDirty = false;
                lastStateBroadcastMs = now;
                lastMetersBroadcastMs = now;
                try {
                    wsServer.broadcast(buildStateJson());
                } catch (Exception e) {
                    host.println("[AndroidMixer] State build error: " + e.getMessage());
                }
            } else if (metersDirty && (now - lastMetersBroadcastMs >= METERS_MIN_INTERVAL_MS)) {
                metersDirty = false;
                lastMetersBroadcastMs = now;
                try {
                    wsServer.broadcast(buildMetersJson());
                } catch (Exception e) {
                    host.println("[AndroidMixer] Meters build error: " + e.getMessage());
                }
            }
        }
        host.scheduleTask(this::pollTick, POLL_INTERVAL_MS);
    }

    private void onWebSocketMessage(String raw) {
        Map<String, String> msg = SimpleJson.parseFlatObject(raw);
        String type = msg.get("type");
        if (type == null) return;

        commandQueue.add(() -> handleCommand(type, msg));
    }

    private void handleCommand(String type, Map<String, String> msg) {
        switch (type) {
            case "transport" -> {
                String action = msg.getOrDefault("action", "");
                switch (action) {
                    case "play" -> transport.play();
                    case "stop" -> transport.stop();
                    case "record" -> transport.record();
                    case "loop" -> transport.toggleLoop();
                    case "metronome" -> transport.isMetronomeEnabled().toggle();
                    case "tap_tempo" -> transport.tapTempo();
                    case "auto_arranger" -> transport.isArrangerAutomationWriteEnabled().toggle();
                    case "auto_clip" -> transport.isClipLauncherAutomationWriteEnabled().toggle();
                    case "undo" -> application.undo();
                    case "redo" -> application.redo();
                }
            }
            case "tempo" -> {
                double bpm = parseDouble(msg.get("bpm"), 120.0);
                double clamped = Math.max(20.0, Math.min(300.0, bpm));
                double norm = (clamped - 20.0) / (666.0 - 20.0);
                transport.tempo().value().set(norm);
            }
            case "crossfade" -> {
                double val = clamp01(parseDouble(msg.get("value"), 0.5));
                transport.crossfade().value().set(val);
            }
            case "track_volume" -> {
                int idx = parseInt(msg.get("track"), -99);
                double val = clamp01(parseDouble(msg.get("value"), 0.0));
                if (idx == -1) {
                    masterTrack.volume().value().set(val);
                } else if (idx >= 0 && idx < NUM_TRACKS) {
                    trackAt(idx).volume().value().set(val);
                }
            }
            case "track_pan" -> {
                int idx = parseInt(msg.get("track"), -99);
                double val = clamp01(parseDouble(msg.get("value"), 0.5));
                if (idx == -1) {
                    masterTrack.pan().value().set(val);
                } else if (idx >= 0 && idx < NUM_TRACKS) {
                    trackAt(idx).pan().value().set(val);
                }
            }
            case "track_mute" -> {
                int idx = parseInt(msg.get("track"), -99);
                boolean val = Boolean.parseBoolean(msg.getOrDefault("value", "false"));
                if (idx == -1) {
                    masterTrack.mute().set(val);
                } else if (idx >= 0 && idx < NUM_TRACKS) {
                    trackAt(idx).mute().set(val);
                }
            }
            case "track_solo" -> {
                int idx = parseInt(msg.get("track"), -1);
                boolean val = Boolean.parseBoolean(msg.getOrDefault("value", "false"));
                if (idx >= 0 && idx < NUM_TRACKS) {
                    trackAt(idx).solo().set(val);
                }
            }
            case "track_arm" -> {
                int idx = parseInt(msg.get("track"), -1);
                boolean val = Boolean.parseBoolean(msg.getOrDefault("value", "false"));
                if (idx >= 0 && idx < NUM_TRACKS) {
                    trackAt(idx).arm().set(val);
                }
            }
            case "track_select" -> {
                int idx = parseInt(msg.get("track"), -1);
                if (idx >= 0 && idx < NUM_TRACKS) {
                    trackAt(idx).selectInMixer();
                }
            }
            case "track_group_expand" -> {
                int idx = parseInt(msg.get("track"), -1);
                if (idx >= 0 && idx < NUM_TRACKS) {
                    trackAt(idx).isGroupExpanded().toggle();
                }
            }
            case "track_crossfade" -> {
                int idx = parseInt(msg.get("track"), -1);
                String mode = msg.getOrDefault("mode", "AB");
                if (idx >= 0 && idx < NUM_TRACKS) {
                    trackAt(idx).crossFadeMode().set(mode);
                }
            }
            case "fx_volume" -> {
                int idx = parseInt(msg.get("track"), -1);
                double val = clamp01(parseDouble(msg.get("value"), 0.0));
                if (idx >= 0 && idx < NUM_FX_TRACKS) {
                    fxTrackAt(idx).volume().value().set(val);
                }
            }
            case "fx_pan" -> {
                int idx = parseInt(msg.get("track"), -1);
                double val = clamp01(parseDouble(msg.get("value"), 0.5));
                if (idx >= 0 && idx < NUM_FX_TRACKS) {
                    fxTrackAt(idx).pan().value().set(val);
                }
            }
            case "fx_mute" -> {
                int idx = parseInt(msg.get("track"), -1);
                boolean val = Boolean.parseBoolean(msg.getOrDefault("value", "false"));
                if (idx >= 0 && idx < NUM_FX_TRACKS) {
                    fxTrackAt(idx).mute().set(val);
                }
            }
            case "fx_solo" -> {
                int idx = parseInt(msg.get("track"), -1);
                boolean val = Boolean.parseBoolean(msg.getOrDefault("value", "false"));
                if (idx >= 0 && idx < NUM_FX_TRACKS) {
                    fxTrackAt(idx).solo().set(val);
                }
            }
            case "send_volume" -> {
                int trackIdx = parseInt(msg.get("track"), -1);
                int sendIdx = parseInt(msg.get("send"), -1);
                double val = clamp01(parseDouble(msg.get("value"), 0.0));
                if (trackIdx >= 0 && trackIdx < NUM_TRACKS && sendIdx >= 0 && sendIdx < NUM_SENDS) {
                    sendAt(trackAt(trackIdx), sendIdx).value().set(val);
                }
            }
            case "clip_launch" -> {
                int trackIdx = parseInt(msg.get("track"), -1);
                int sceneIdx = parseInt(msg.get("scene"), -1);
                if (trackIdx >= 0 && trackIdx < NUM_TRACKS && sceneIdx >= 0 && sceneIdx < NUM_SCENES) {
                    clipAt(trackAt(trackIdx), sceneIdx).launch();
                }
            }
            case "clip_stop" -> {
                int trackIdx = parseInt(msg.get("track"), -1);
                if (trackIdx >= 0 && trackIdx < NUM_TRACKS) {
                    trackAt(trackIdx).stop();
                }
            }
            case "clip_edit" -> {
                int trackIdx = parseInt(msg.get("track"), -1);
                int sceneIdx = parseInt(msg.get("scene"), -1);
                if (trackIdx >= 0 && trackIdx < NUM_TRACKS && sceneIdx >= 0 && sceneIdx < NUM_SCENES) {
                    selectedClipTrack = trackIdx;
                    selectedClipScene = sceneIdx;
                    clipStepPage = 0;
                    activeClipNotes.clear();
                    clipAt(trackAt(trackIdx), sceneIdx).select();
                    cursorClip.scrollToStep(0);
                    cursorClip.scrollToKey(0);
                    stateDirty = true;
                }
            }
            case "clip_toggle_step" -> {
                int x = parseInt(msg.get("x"), -1);
                int y = parseInt(msg.get("y"), -1);
                int velocity = Math.max(1, Math.min(127, parseInt(msg.get("velocity"), 100)));
                if (x >= 0 && x < NUM_CLIP_STEPS && y >= 0 && y < NUM_CLIP_KEYS) {
                    cursorClip.toggleStep(x, y, velocity);
                }
            }
            case "clip_clear_step" -> {
                int x = parseInt(msg.get("x"), -1);
                int y = parseInt(msg.get("y"), -1);
                if (x >= 0 && x < NUM_CLIP_STEPS && y >= 0 && y < NUM_CLIP_KEYS) {
                    cursorClip.clearStep(x, y);
                }
            }
            case "clip_scroll_steps" -> {
                String dir = msg.getOrDefault("dir", "");
                if ("prev".equals(dir) && clipStepPage > 0) {
                    cursorClip.scrollStepsPageBackwards();
                    clipStepPage--;
                    activeClipNotes.clear();
                    stateDirty = true;
                } else if ("next".equals(dir) && cursorClip.canScrollStepsForwards().get()) {
                    cursorClip.scrollStepsPageForward();
                    clipStepPage++;
                    activeClipNotes.clear();
                    stateDirty = true;
                }
            }
            case "clip_step_size" -> {
                double size = parseDouble(msg.get("size"), 0.25);
                if (size > 0.0 && size <= 4.0) {
                    clipStepSize = size;
                    clipStepPage = 0;
                    activeClipNotes.clear();
                    cursorClip.setStepSize(size);
                    cursorClip.scrollToStep(0);
                    stateDirty = true;
                }
            }
            case "clip_clear_all" -> {
                cursorClip.clearSteps();
                stateDirty = true;
            }
            case "clip_set_name" -> {
                String name = msg.get("name");
                if (name != null) {
                    cursorClip.setName(name);
                    stateDirty = true;
                }
            }
            case "scene_launch" -> {
                int sceneIdx = parseInt(msg.get("scene"), -1);
                if (sceneIdx >= 0 && sceneIdx < NUM_SCENES) {
                    sceneAt(sceneIdx).launch();
                }
            }
            case "cue_launch" -> {
                int idx = parseInt(msg.get("index"), -1);
                if (idx >= 0 && idx < NUM_CUE_MARKERS) {
                    cueAt(idx).launch(true);
                }
            }
            case "device_param" -> {
                int paramIdx = parseInt(msg.get("param"), -1);
                double val = clamp01(parseDouble(msg.get("value"), 0.0));
                if (paramIdx >= 0 && paramIdx < NUM_REMOTE_CONTROLS) {
                    remoteControlsPage.getParameter(paramIdx).value().set(val);
                }
            }
            case "device_nav" -> {
                String action = msg.getOrDefault("action", "");
                switch (action) {
                    case "prev_device" -> cursorDevice.selectPrevious();
                    case "next_device" -> cursorDevice.selectNext();
                    case "prev_page" -> remoteControlsPage.selectPreviousPage(false);
                    case "next_page" -> remoteControlsPage.selectNextPage(false);
                    case "toggle_enable" -> cursorDevice.isEnabled().toggle();
                    case "prev_preset" -> {
                        if (cursorDevice.exists().get()) {
                            if (popupBrowser.exists().get()) {
                                popupBrowser.selectPreviousFile();
                            } else {
                                pendingPresetFilterDevice = cursorDevice.name().get();
                                pendingPresetFilterTicks = 15;
                                pendingPresetStep = -1;
                                pendingPresetStepDelay = 8;
                                cursorDevice.replaceDeviceInsertionPoint().browse();
                                popupBrowser.shouldAudition().set(true);
                            }
                        }
                    }
                    case "next_preset" -> {
                        if (cursorDevice.exists().get()) {
                            if (popupBrowser.exists().get()) {
                                popupBrowser.selectNextFile();
                            } else {
                                pendingPresetFilterDevice = cursorDevice.name().get();
                                pendingPresetFilterTicks = 15;
                                pendingPresetStep = 1;
                                pendingPresetStepDelay = 8;
                                cursorDevice.replaceDeviceInsertionPoint().browse();
                                popupBrowser.shouldAudition().set(true);
                            }
                        }
                    }
                    case "prev_preset_category" -> cursorDevice.switchToPreviousPresetCategory();
                    case "next_preset_category" -> cursorDevice.switchToNextPresetCategory();
                    case "browse_presets" -> {
                        if (cursorDevice.exists().get()) {
                            pendingPresetStep = 0;
                            pendingPresetFilterDevice = cursorDevice.name().get();
                            pendingPresetFilterTicks = 15;
                            cursorDevice.replaceDeviceInsertionPoint().browse();
                            popupBrowser.shouldAudition().set(true);
                        }
                    }
                }
            }
            case "browser" -> {
                String action = msg.getOrDefault("action", "");
                int idx = parseInt(msg.get("index"), -1);
                switch (action) {
                    case "select_item" -> {
                        if (idx >= 0 && idx < NUM_BROWSER_ITEMS) {
                            ((BrowserItem) browserResultsBank.getItemAt(idx)).isSelected().set(true);
                        }
                    }
                    case "select_category" -> {
                        if (idx >= 0 && idx < NUM_BROWSER_CATEGORIES) {
                            ((BrowserFilterItem) browserCategoryBank.getItemAt(idx)).isSelected().set(true);
                        }
                    }
                    case "set_content_type" -> {
                        if (idx >= 0) {
                            host.println("[AndroidMixer] set_content_type idx=" + idx + " current=" + popupBrowser.selectedContentTypeIndex().get());
                            popupBrowser.selectedContentTypeIndex().set(idx);
                            stateDirty = true;
                        }
                    }
                    case "scroll_up" -> browserResultsBank.scrollPageBackwards();
                    case "scroll_down" -> browserResultsBank.scrollPageForwards();
                    case "prev_file" -> popupBrowser.selectPreviousFile();
                    case "next_file" -> popupBrowser.selectNextFile();
                    case "commit" -> popupBrowser.commit();
                    case "cancel" -> popupBrowser.cancel();
                }
            }
            case "bank_scroll" -> {
                String dir = msg.getOrDefault("direction", "");
                if ("prev".equals(dir)) {
                    trackBank.scrollBackwards();
                } else if ("next".equals(dir)) {
                    trackBank.scrollForwards();
                }
            }
            case "arranger_seek" -> {
                double pos = Math.max(0.0, parseDouble(msg.get("position"), 0.0));
                transport.setPosition(pos);
            }
            case "arranger_loop_range" -> {
                double start = Math.max(0.0, parseDouble(msg.get("start"), 0.0));
                double dur = Math.max(1.0, parseDouble(msg.get("duration"), 4.0));
                transport.arrangerLoopStart().set(start);
                transport.arrangerLoopDuration().set(dur);
            }
            case "arranger_prev_cue" -> transport.jumpToPreviousCueMarker();
            case "arranger_next_cue" -> transport.jumpToNextCueMarker();
            case "arranger_add_cue" -> transport.addCueMarkerAtPlaybackPosition();
            case "arranger_toggle_follow" -> arranger.isPlaybackFollowEnabled().toggle();
            case "arranger_return_all" -> {
                for (int i = 0; i < NUM_TRACKS; i++) {
                    Track t = trackAt(i);
                    if (t.exists().get()) {
                        t.returnToArrangement();
                    }
                }
            }
            case "track_return_arrangement" -> {
                int idx = parseInt(msg.get("track"), -1);
                if (idx >= 0 && idx < NUM_TRACKS) {
                    trackAt(idx).returnToArrangement();
                }
            }
            case "note_on" -> {
                int pitch = Math.max(0, Math.min(127, parseInt(msg.get("pitch"), 60)));
                int vel = Math.max(1, Math.min(127, parseInt(msg.get("vel"), 100)));
                cursorTrack.startNote(pitch, vel);
            }
            case "note_off" -> {
                int pitch = Math.max(0, Math.min(127, parseInt(msg.get("pitch"), 60)));
                cursorTrack.stopNote(pitch, 0);
            }
            case "drum_scroll" -> {
                String dir = msg.getOrDefault("dir", "");
                if ("prev".equals(dir)) {
                    drumPadBank.scrollBackwards();
                    drumPadBaseNote = Math.max(0, drumPadBaseNote - 16);
                    stateDirty = true;
                } else if ("next".equals(dir)) {
                    drumPadBank.scrollForwards();
                    drumPadBaseNote = Math.min(112, drumPadBaseNote + 16);
                    stateDirty = true;
                }
            }
        }
    }

    private String buildMetersJson() {
        int visibleTracks = 0;
        for (int i = NUM_TRACKS - 1; i >= 0; i--) {
            if (trackAt(i).exists().get()) {
                visibleTracks = i + 1;
                break;
            }
        }
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"type\":\"meters\",");
        sb.append("\"masterVu\":").append(fmt(masterVu / 127.0)).append(',');
        sb.append("\"playPosition\":").append(fmt(transport.playPosition().get())).append(',');
        sb.append("\"playPositionFormatted\":").append(SimpleJson.quote(transport.playPosition().getFormatted())).append(',');
        sb.append("\"trackVu\":[");
        for (int i = 0; i < visibleTracks; i++) {
            if (i > 0) sb.append(',');
            sb.append(fmt(trackVu[i] / 127.0));
        }
        sb.append("],\"fxVu\":[");
        for (int i = 0; i < NUM_FX_TRACKS; i++) {
            if (i > 0) sb.append(',');
            sb.append(fmt(fxVu[i] / 127.0));
        }
        sb.append("]}");
        return sb.toString();
    }

    private String buildStateJson() {
        StringBuilder sb = new StringBuilder(6144);
        sb.append("{\"type\":\"state\",");

        // Transport
        sb.append("\"transport\":{");
        sb.append("\"isPlaying\":").append(transport.isPlaying().get()).append(',');
        sb.append("\"isRecording\":").append(transport.isArrangerRecordEnabled().get()).append(',');
        sb.append("\"isLoopEnabled\":").append(transport.isArrangerLoopEnabled().get()).append(',');
        sb.append("\"isMetronomeEnabled\":").append(transport.isMetronomeEnabled().get()).append(',');
        sb.append("\"isArrangerAutoWrite\":").append(transport.isArrangerAutomationWriteEnabled().get()).append(',');
        sb.append("\"isClipAutoWrite\":").append(transport.isClipLauncherAutomationWriteEnabled().get()).append(',');
        sb.append("\"crossfade\":").append(fmt(transport.crossfade().value().get())).append(',');
        double tempoVal = transport.tempo().value().get();
        double bpm = 20.0 + tempoVal * (666.0 - 20.0);
        sb.append("\"bpm\":").append(String.format(Locale.US, "%.1f", bpm)).append(',');
        sb.append("\"bpmDisplay\":").append(SimpleJson.quote(transport.tempo().displayedValue().get()));
        sb.append("},");

        // Master
        sb.append("\"master\":{");
        sb.append("\"volume\":").append(fmt(masterTrack.volume().value().get())).append(',');
        sb.append("\"volumeDisplay\":").append(SimpleJson.quote(masterTrack.volume().displayedValue().get())).append(',');
        sb.append("\"pan\":").append(fmt(masterTrack.pan().value().get())).append(',');
        sb.append("\"mute\":").append(masterTrack.mute().get()).append(',');
        sb.append("\"vu\":").append(fmt(masterVu / 127.0));
        sb.append("},");

        int visibleTracks = 0;
        for (int i = NUM_TRACKS - 1; i >= 0; i--) {
            if (trackAt(i).exists().get()) {
                visibleTracks = i + 1;
                break;
            }
        }

        int visibleScenes = 0;
        for (int s = NUM_SCENES - 1; s >= 0; s--) {
            if (sceneAt(s).exists().get()) {
                visibleScenes = s + 1;
                break;
            }
        }

        // Tracks
        sb.append("\"tracks\":[");
        for (int i = 0; i < visibleTracks; i++) {
            if (i > 0) sb.append(',');
            Track t = trackAt(i);
            sb.append('{');
            sb.append("\"index\":").append(i).append(',');
            sb.append("\"exists\":").append(t.exists().get()).append(',');
            sb.append("\"name\":").append(SimpleJson.quote(t.name().get())).append(',');
            sb.append("\"color\":").append(SimpleJson.quote(colorToHex(
                    t.color().red(), t.color().green(), t.color().blue()))).append(',');
            sb.append("\"volume\":").append(fmt(t.volume().value().get())).append(',');
            sb.append("\"volumeDisplay\":").append(SimpleJson.quote(t.volume().displayedValue().get())).append(',');
            sb.append("\"pan\":").append(fmt(t.pan().value().get())).append(',');
            sb.append("\"mute\":").append(t.mute().get()).append(',');
            sb.append("\"solo\":").append(t.solo().get()).append(',');
            sb.append("\"arm\":").append(t.arm().get()).append(',');
            sb.append("\"isGroup\":").append(t.isGroup().get()).append(',');
            sb.append("\"isGroupExpanded\":").append(t.isGroupExpanded().get()).append(',');
            sb.append("\"crossfadeMode\":").append(SimpleJson.quote(t.crossFadeMode().get())).append(',');
            sb.append("\"vu\":").append(fmt(trackVu[i] / 127.0)).append(',');

            sb.append("\"sends\":[");
            for (int s = 0; s < NUM_SENDS; s++) {
                if (s > 0) sb.append(',');
                Send send = sendAt(t, s);
                sb.append('{');
                sb.append("\"index\":").append(s).append(',');
                sb.append("\"exists\":").append(send.exists().get()).append(',');
                sb.append("\"name\":").append(SimpleJson.quote(send.name().get())).append(',');
                sb.append("\"volume\":").append(fmt(send.value().get()));
                sb.append('}');
            }
            sb.append("],");

            sb.append("\"clips\":[");
            for (int c = 0; c < visibleScenes; c++) {
                if (c > 0) sb.append(',');
                ClipLauncherSlot slot = clipAt(t, c);
                sb.append('{');
                sb.append("\"scene\":").append(c).append(',');
                sb.append("\"hasContent\":").append(slot.hasContent().get()).append(',');
                sb.append("\"isPlaying\":").append(slot.isPlaying().get()).append(',');
                sb.append("\"isRecording\":").append(slot.isRecording().get()).append(',');
                sb.append("\"isQueued\":").append(slot.isPlaybackQueued().get()).append(',');
                sb.append("\"name\":").append(SimpleJson.quote(slot.name().get())).append(',');
                sb.append("\"color\":").append(SimpleJson.quote(colorToHex(
                        slot.color().red(), slot.color().green(), slot.color().blue())));
                sb.append('}');
            }
            sb.append(']');

            sb.append('}');
        }
        sb.append("],");

        // FX Tracks
        sb.append("\"fxTracks\":[");
        for (int i = 0; i < NUM_FX_TRACKS; i++) {
            if (i > 0) sb.append(',');
            Track fx = fxTrackAt(i);
            sb.append('{');
            sb.append("\"index\":").append(i).append(',');
            sb.append("\"exists\":").append(fx.exists().get()).append(',');
            sb.append("\"name\":").append(SimpleJson.quote(fx.name().get())).append(',');
            sb.append("\"color\":").append(SimpleJson.quote(colorToHex(
                    fx.color().red(), fx.color().green(), fx.color().blue()))).append(',');
            sb.append("\"volume\":").append(fmt(fx.volume().value().get())).append(',');
            sb.append("\"volumeDisplay\":").append(SimpleJson.quote(fx.volume().displayedValue().get())).append(',');
            sb.append("\"pan\":").append(fmt(fx.pan().value().get())).append(',');
            sb.append("\"mute\":").append(fx.mute().get()).append(',');
            sb.append("\"solo\":").append(fx.solo().get()).append(',');
            sb.append("\"vu\":").append(fmt(fxVu[i] / 127.0));
            sb.append('}');
        }
        sb.append("],");

        // Scenes
        sb.append("\"scenes\":[");
        for (int s = 0; s < visibleScenes; s++) {
            if (s > 0) sb.append(',');
            Scene scene = sceneAt(s);
            sb.append('{');
            sb.append("\"index\":").append(s).append(',');
            sb.append("\"exists\":").append(scene.exists().get()).append(',');
            sb.append("\"name\":").append(SimpleJson.quote(scene.name().get()));
            sb.append('}');
        }
        sb.append("],");

        // Cue Markers
        sb.append("\"cueMarkers\":[");
        for (int m = 0; m < NUM_CUE_MARKERS; m++) {
            if (m > 0) sb.append(',');
            CueMarker marker = cueAt(m);
            sb.append('{');
            sb.append("\"index\":").append(m).append(',');
            sb.append("\"exists\":").append(marker.exists().get()).append(',');
            sb.append("\"name\":").append(SimpleJson.quote(marker.name().get())).append(',');
            sb.append("\"position\":").append(fmt(marker.position().get())).append(',');
            sb.append("\"color\":").append(SimpleJson.quote(colorToHex(
                    marker.getColor().red(), marker.getColor().green(), marker.getColor().blue())));
            sb.append('}');
        }
        sb.append("],");

        // Arranger
        sb.append("\"arranger\":{");
        sb.append("\"playPosition\":").append(fmt(transport.playPosition().get())).append(',');
        sb.append("\"playPositionFormatted\":").append(SimpleJson.quote(transport.playPosition().getFormatted())).append(',');
        sb.append("\"loopStart\":").append(fmt(transport.arrangerLoopStart().get())).append(',');
        sb.append("\"loopDuration\":").append(fmt(transport.arrangerLoopDuration().get())).append(',');
        sb.append("\"timeSigNumerator\":").append(transport.timeSignature().numerator().get()).append(',');
        sb.append("\"timeSigDenominator\":").append(transport.timeSignature().denominator().get()).append(',');
        sb.append("\"isPlaybackFollow\":").append(arranger.isPlaybackFollowEnabled().get());
        sb.append("},");

        // Cursor Device
        sb.append("\"device\":{");
        sb.append("\"trackName\":").append(SimpleJson.quote(cursorTrack.name().get())).append(',');
        sb.append("\"exists\":").append(cursorDevice.exists().get()).append(',');
        sb.append("\"name\":").append(SimpleJson.quote(cursorDevice.name().get())).append(',');
        sb.append("\"presetName\":").append(SimpleJson.quote(cursorDevice.presetName().get())).append(',');
        sb.append("\"presetCategory\":").append(SimpleJson.quote(cursorDevice.presetCategory().get())).append(',');
        sb.append("\"presetCreator\":").append(SimpleJson.quote(cursorDevice.presetCreator().get())).append(',');
        sb.append("\"enabled\":").append(cursorDevice.isEnabled().get()).append(',');
        sb.append("\"hasDrumPads\":").append(cursorDevice.hasDrumPads().get()).append(',');
        sb.append("\"drumBaseNote\":").append(drumPadBaseNote).append(',');
        sb.append("\"drumPads\":[");
        for (int d = 0; d < NUM_DRUM_PADS; d++) {
            if (d > 0) sb.append(',');
            DrumPad pad = (DrumPad) drumPadBank.getItemAt(d);
            sb.append('{');
            sb.append("\"index\":").append(d).append(',');
            sb.append("\"exists\":").append(pad.exists().get()).append(',');
            sb.append("\"name\":").append(SimpleJson.quote(pad.name().get())).append(',');
            sb.append("\"color\":").append(SimpleJson.quote(colorToHex(
                    pad.color().red(), pad.color().green(), pad.color().blue()))).append(',');
            sb.append("\"mute\":").append(pad.mute().get()).append(',');
            sb.append("\"solo\":").append(pad.solo().get());
            sb.append('}');
        }
        sb.append("],");
        sb.append("\"params\":[");
        for (int p = 0; p < NUM_REMOTE_CONTROLS; p++) {
            if (p > 0) sb.append(',');
            RemoteControl rc = remoteControlsPage.getParameter(p);
            sb.append('{');
            sb.append("\"index\":").append(p).append(',');
            sb.append("\"exists\":").append(rc.exists().get()).append(',');
            sb.append("\"name\":").append(SimpleJson.quote(rc.name().get())).append(',');
            sb.append("\"value\":").append(fmt(rc.value().get())).append(',');
            sb.append("\"displayValue\":").append(SimpleJson.quote(rc.displayedValue().get()));
            sb.append('}');
        }
        sb.append("]},");

        // Cursor Clip (Step Sequencer)
        sb.append("\"cursorClip\":{");
        sb.append("\"exists\":").append(cursorClip.exists().get()).append(',');
        sb.append("\"track\":").append(selectedClipTrack).append(',');
        sb.append("\"scene\":").append(selectedClipScene).append(',');
        sb.append("\"playingStep\":").append(cursorClip.playingStep().get()).append(',');
        sb.append("\"stepPage\":").append(clipStepPage).append(',');
        sb.append("\"stepSize\":").append(fmt(clipStepSize)).append(',');
        sb.append("\"loopLength\":").append(fmt(cursorClip.getLoopLength().get())).append(',');
        sb.append("\"canScrollBack\":").append(clipStepPage > 0).append(',');
        sb.append("\"canScrollForward\":").append(cursorClip.canScrollStepsForwards().get()).append(',');
        sb.append("\"color\":").append(SimpleJson.quote(colorToHex(
                cursorClip.color().red(), cursorClip.color().green(), cursorClip.color().blue()))).append(',');
        sb.append("\"notes\":[");
        boolean firstNote = true;
        for (NoteStepInfo n : activeClipNotes.values()) {
            if (!firstNote) sb.append(',');
            firstNote = false;
            sb.append('{');
            sb.append("\"x\":").append(n.x()).append(',');
            sb.append("\"y\":").append(n.y()).append(',');
            sb.append("\"sustain\":").append(n.sustain()).append(',');
            sb.append("\"vel\":").append(fmt(n.velocity()));
            sb.append('}');
        }
        sb.append("]},");

        // Popup Browser
        sb.append("\"browser\":{");
        sb.append("\"exists\":").append(popupBrowser.exists().get() && pendingPresetStep == 0).append(',');
        sb.append("\"title\":").append(SimpleJson.quote(popupBrowser.title().get())).append(',');
        sb.append("\"selectedContentType\":").append(SimpleJson.quote(popupBrowser.selectedContentTypeName().get())).append(',');
        sb.append("\"selectedContentTypeIndex\":").append(popupBrowser.selectedContentTypeIndex().get()).append(',');
        sb.append("\"contentTypes\":[");
        String[] ctypes = popupBrowser.contentTypeNames().get();
        if (ctypes != null) {
            for (int i = 0; i < ctypes.length; i++) {
                if (i > 0) sb.append(',');
                sb.append(SimpleJson.quote(ctypes[i]));
            }
        }
        sb.append("],");
        sb.append("\"canScrollUp\":").append(browserResultsBank.canScrollBackwards().get()).append(',');
        sb.append("\"canScrollDown\":").append(browserResultsBank.canScrollForwards().get()).append(',');
        sb.append("\"categories\":[");
        for (int c = 0; c < NUM_BROWSER_CATEGORIES; c++) {
            if (c > 0) sb.append(',');
            BrowserFilterItem cat = (BrowserFilterItem) browserCategoryBank.getItemAt(c);
            sb.append('{');
            sb.append("\"index\":").append(c).append(',');
            sb.append("\"exists\":").append(cat.exists().get()).append(',');
            sb.append("\"name\":").append(SimpleJson.quote(cat.name().get())).append(',');
            sb.append("\"selected\":").append(cat.isSelected().get());
            sb.append('}');
        }
        sb.append("],");
        sb.append("\"items\":[");
        for (int i = 0; i < NUM_BROWSER_ITEMS; i++) {
            if (i > 0) sb.append(',');
            BrowserItem item = (BrowserItem) browserResultsBank.getItemAt(i);
            sb.append('{');
            sb.append("\"index\":").append(i).append(',');
            sb.append("\"exists\":").append(item.exists().get()).append(',');
            sb.append("\"name\":").append(SimpleJson.quote(item.name().get())).append(',');
            sb.append("\"selected\":").append(item.isSelected().get());
            sb.append('}');
        }
        sb.append("]}");

        sb.append('}');
        return sb.toString();
    }

    private static String colorToHex(float r, float g, float b) {
        int ri = Math.max(0, Math.min(255, Math.round(r * 255f)));
        int gi = Math.max(0, Math.min(255, Math.round(g * 255f)));
        int bi = Math.max(0, Math.min(255, Math.round(b * 255f)));
        return String.format("#%02X%02X%02X", ri, gi, bi);
    }

    private static String fmt(double v) {
        return String.format(Locale.US, "%.4f", v);
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static int parseInt(String s, int fallback) {
        if (s == null) return fallback;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double parseDouble(String s, double fallback) {
        if (s == null) return fallback;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void exit() {
        running = false;
        if (discoverySocket != null && !discoverySocket.isClosed()) {
            discoverySocket.close();
        }
        if (wsServer != null) {
            wsServer.stop();
        }
    }

    @Override
    public void flush() {
        // State broadcasting is handled in pollTick()
    }
}
