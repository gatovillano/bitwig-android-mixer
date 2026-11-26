# Bitwig Android Mixer

Controlador remoto táctil para mezclar música en **Bitwig Studio** desde **Android** (Kotlin + Jetpack Compose) mediante una extensión propia de Bitwig con servidor WebSocket en red local.

## Estructura del proyecto

- `bitwig-extension/` — Extensión Java para Bitwig Studio (`BitwigAndroidMixer.bwextension`). Expone un servidor WebSocket en el puerto `8090` con estado en tiempo real (~30 Hz) y control bidireccional.
- `android-app/` — Aplicación Android nativa en Kotlin + Jetpack Compose + Material 3 + OkHttp WebSocket.

## 1. Extensión de Bitwig Studio

Compilar e instalar en `~/Bitwig Studio/Extensions/`:

```bash
./bitwig-extension/build.sh --install
```

Luego en **Bitwig Studio**:
1. Abre **Settings → Controllers**.
2. Haz clic en **Add Controller** → **Android** → **Wi-Fi Mixer**.
3. Asegúrate de que el puerto `8090/TCP` esté permitido en tu firewall local si usas `ufw`.

## 2. Aplicación Android

1. Abre la carpeta `android-app/` en **Android Studio** (o compila con `./gradlew assembleDebug` si tienes el Android SDK configurado).
2. Conecta tu teléfono Android a la misma red Wi-Fi que tu PC.
3. En la app, toca el botón de configuración en la barra de transporte e ingresa la IP local de tu PC y el puerto `8090`.

## Funciones incluidas

- **Mixer**: Faders verticales táctiles, medidores VU en tiempo real, Pan, Mute, Solo, Arm, Master fijo y cambio de banco de 16 pistas.
- **Sends & FX**: 4 envíos por pista y control de los 8 parámetros remotos del dispositivo seleccionado (con navegación de dispositivos y páginas + bypass).
- **Clips**: Matriz de Clip Launcher (16 pistas × 8 escenas) con estado de reproducción/cola/grabación y lanzamiento de escenas.
- **Transporte**: Play, Stop, Record, Loop, Metrónomo y ajuste de BPM.
