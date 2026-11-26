# Bitwig Android Mixer

Controlador remoto táctil para mezclar y tocar música en **Bitwig Studio** desde **Android** (Kotlin + Jetpack Compose) mediante una extensión propia de Bitwig con servidor WebSocket en red local. Incluye una variante dedicada optimizada para pantallas **E-Ink**.

## Descarga rápida

Puedes descargar los binarios listos para instalar desde la sección de [Releases](https://github.com/gatovillano/bitwig-android-mixer/releases/latest):

- `BitwigAndroidMixer-v1.0.0-standard.apk` — Aplicación Android estándar (tema oscuro a color).
- `BitwigAndroidMixer-v1.0.0-eink.apk` — Aplicación Android optimizada para pantallas **E-Ink** (alto contraste blanco/negro, sin animaciones de ripple ni sombras; puede instalarse en paralelo con la versión estándar).
- `BitwigAndroidMixer.bwextension` — Extensión para Bitwig Studio.

## Capturas de pantalla

### Vistas horizontales

| Mixer | Clip Launcher |
| :---: | :---: |
| <img src="docs/screenshots/mixer-landscape.jpg" alt="Mixer horizontal" width="420" /> | <img src="docs/screenshots/clips-launcher.jpg" alt="Clip Launcher" width="420" /> |

<p align="center">
  <img src="docs/screenshots/midi-keyboard.jpg" alt="MIDI Teclado" width="620" /><br />
  <em>MIDI — Teclado táctil</em>
</p>

### Vistas verticales

| Mixer | Sends & FX (Pad XY) | FX Macros |
| :---: | :---: | :---: |
| <img src="docs/screenshots/mixer-portrait.jpg" alt="Mixer vertical" width="240" /> | <img src="docs/screenshots/sends-fx.jpg" alt="Sends y FX" width="240" /> | <img src="docs/screenshots/sends-fx-macros.jpg" alt="Macros FX" width="240" /> |

| MIDI — Drum Pads | MIDI — Acordes |
| :---: | :---: |
| <img src="docs/screenshots/midi-pads.jpg" alt="MIDI Drum Pads" width="240" /> | <img src="docs/screenshots/midi-chords.jpg" alt="MIDI Acordes" width="240" /> |

## Estructura del proyecto

- `bitwig-extension/` — Extensión Java para Bitwig Studio (`BitwigAndroidMixer.bwextension`). Expone un servidor WebSocket en el puerto `8090` con estado en tiempo real (~30 Hz) y control bidireccional.
- `android-app/` — Aplicación Android nativa en Kotlin + Jetpack Compose + Material 3 + OkHttp WebSocket, con sabores de compilación `standard` y `eink`.

## 1. Extensión de Bitwig Studio

Copia `BitwigAndroidMixer.bwextension` en `~/Bitwig Studio/Extensions/` o compílala e instálala desde el código fuente:

```bash
./bitwig-extension/build.sh --install
```

Luego en **Bitwig Studio**:
1. Abre **Settings → Controllers**.
2. Haz clic en **Add Controller** → **Android** → **Wi-Fi Mixer**.
3. Asegúrate de que el puerto `8090/TCP` esté permitido en tu firewall local si usas `ufw`.

## 2. Aplicación Android

1. Instala el APK correspondiente desde [Releases](https://github.com/gatovillano/bitwig-android-mixer/releases/latest), o abre la carpeta `android-app/` en **Android Studio** (también puedes compilar por consola con `./gradlew assembleStandardDebug` o `./gradlew assembleEinkDebug`).
2. Conecta tu dispositivo Android a la misma red Wi-Fi que tu PC.
3. En la app, toca el botón de configuración en la barra de transporte e ingresa la IP local de tu PC y el puerto `8090` (o usa el escaneo de red local).

## Funciones incluidas

- **Mixer**: Faders verticales táctiles, medidores VU en tiempo real, Pan, Mute, Solo, Arm, Master fijo y cambio de banco de 16 pistas.
- **Sends & FX**: 4 envíos por pista y control de los 8 parámetros remotos del dispositivo seleccionado (con navegación de dispositivos y páginas + bypass).
- **Clips**: Matriz de Clip Launcher (16 pistas × 8 escenas) con estado de reproducción/cola/grabación y lanzamiento de escenas.
- **MIDI**: Controlador táctil con 3 modos (**Teclado**, **Pads** con soporte para Drum Pads y desplazamiento de banco, y **Acordes**), selección de escalas (Cromática, Mayor, Menor, Dórica, Mixolidia y Pentatónica), control de velocidad y selector de pista/dispositivo.
- **Transporte**: Play, Stop, Record, Loop, Metrónomo y ajuste de BPM.
- **Versión E-Ink**: Variante dedicada (`com.bitwig.androidmixer.eink`) con paleta blanco/negro de alto contraste, bordes definidos y sin efectos ripple ni sombras para máxima nitidez y baja latencia visual en pantallas de tinta electrónica.
