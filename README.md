# Bitwig Android Mixer

Touch remote controller for mixing and performing music in **Bitwig Studio** from **Android** (Kotlin + Jetpack Compose) using a custom Bitwig extension with a local network WebSocket server. Includes a dedicated build optimized for **E-Ink** displays.

## Quick Download

You can download pre-built binaries ready to install from the [Releases](https://github.com/gatovillano/bitwig-android-mixer/releases/latest) page:

- `BitwigAndroidMixer-v1.0.0-standard.apk` — Standard Android app (dark color theme).
- `BitwigAndroidMixer-v1.0.0-eink.apk` — Android app optimized for **E-Ink** displays (high-contrast black & white, no ripple animations or shadows; installable side-by-side with the standard version).
- `BitwigAndroidMixer.bwextension` — Bitwig Studio extension.

## Screenshots

### Landscape Views

| Mixer | Clip Launcher |
| :---: | :---: |
| <img src="docs/screenshots/mixer-landscape.jpg" alt="Landscape Mixer" width="420" /> | <img src="docs/screenshots/clips-launcher.jpg" alt="Clip Launcher" width="420" /> |

<p align="center">
  <img src="docs/screenshots/midi-keyboard.jpg" alt="MIDI Keyboard" width="620" /><br />
  <em>MIDI — Touch Keyboard</em>
</p>

### Portrait Views

| Mixer | Sends & FX (XY Pad) | FX Macros |
| :---: | :---: | :---: |
| <img src="docs/screenshots/mixer-portrait.jpg" alt="Portrait Mixer" width="240" /> | <img src="docs/screenshots/sends-fx.jpg" alt="Sends and FX" width="240" /> | <img src="docs/screenshots/sends-fx-macros.jpg" alt="FX Macros" width="240" /> |

| MIDI — Drum Pads | MIDI — Chords |
| :---: | :---: |
| <img src="docs/screenshots/midi-pads.jpg" alt="MIDI Drum Pads" width="240" /> | <img src="docs/screenshots/midi-chords.jpg" alt="MIDI Chords" width="240" /> |

## Project Structure

- `bitwig-extension/` — Java extension for Bitwig Studio (`BitwigAndroidMixer.bwextension`). Exposes a WebSocket server on port `8090` with real-time state updates (~30 Hz) and bidirectional control.
- `android-app/` — Native Android app built with Kotlin + Jetpack Compose + Material 3 + OkHttp WebSocket, with `standard` and `eink` build flavors.

## 1. Bitwig Studio Extension

Copy `BitwigAndroidMixer.bwextension` to `~/Bitwig Studio/Extensions/` or build and install it from source:

```bash
./bitwig-extension/build.sh --install
```

Then in **Bitwig Studio**:
1. Open **Settings → Controllers**.
2. Click **Add Controller** → **Android** → **Wi-Fi Mixer**.
3. Make sure port `8090/TCP` is allowed in your local firewall if you use `ufw`.

## 2. Android App

1. Install the corresponding APK from [Releases](https://github.com/gatovillano/bitwig-android-mixer/releases/latest), or open the `android-app/` folder in **Android Studio** (you can also build via CLI with `./gradlew assembleStandardDebug` or `./gradlew assembleEinkDebug`).
2. Connect your Android device to the same Wi-Fi network as your PC.
3. In the app, tap the settings button in the transport bar and enter your PC's local IP address and port `8090` (or use local network discovery).

## Included Features

- **Mixer**: Vertical touch faders, real-time VU meters, Pan, Mute, Solo, Arm, pinned Master channel, and 16-track bank switching.
- **Sends & FX**: 4 sends per track and control over the 8 remote parameters of the selected device (with device & page navigation, bypass toggle, and XY Pad).
- **Clips**: Clip Launcher matrix (16 tracks × 8 scenes) with playing/queued/recording states and scene launching.
- **MIDI**: Touch controller with 3 modes (**Keyboard**, **Pads** with Drum Pad support and bank scrolling, and **Chords**), scale selection (Chromatic, Major, Minor, Dorian, Mixolydian, and Pentatonic), velocity control, and track/device selector.
- **Transport**: Play, Stop, Record, Loop, Metronome, and BPM adjustment.
- **E-Ink Build**: Dedicated flavor (`com.bitwig.androidmixer.eink`) with a high-contrast black-and-white palette, crisp borders, and no ripple effects or shadows for maximum clarity and low visual latency on e-paper displays.
