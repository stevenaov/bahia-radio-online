# CONTEXT.md — Bahía Radio Online (Android)

Documento de contexto técnico, visual y de producto para continuar el desarrollo con cualquier agente o desarrollador sin perder historial ni decisiones tomadas.

---

## 1. Resumen del proyecto y usuarios

- **Aplicación:** Bahía Radio Online (*«Siempre contigo»*)
- **Application ID / Namespace:** `com.bahiaradio.online`
- **Repositorio público:** `https://github.com/stevenaov/bahia-radio-online`
- **Web oficial (Next.js en Vercel):** `https://bahia-radio-online.vercel.app` (proyecto Vercel `bahia-radio-online`, carpeta `web/`)
- **Versión actual publicada:** `v1.4.0` (`versionCode = 6`, Release firmado en GitHub Releases)
- **Plan de futuras versiones:** ver `ROADMAP.md` (`v1.5.0`)
- **Convención de commits:** escribir **siempre los mensajes de commit en español**.
- **Público objetivo y criterio de UI:**
  - El dueño de la emisora es **persona no vidente y utiliza TalkBack** todos los días; sus oyentes incluyen tanto usuarios de TalkBack como personas videntes.
  - **Regla importante:** mantener al 100% la accesibilidad técnica interna (`contentDescription`, `heading()`, `LiveRegionMode.Polite`, foco por teclado, `aria-live`), **sin mencionar públicamente** «TalkBack» ni «discapacidad» en textos visibles de la web ni de la app (presentarla como una app de radio moderna para todos).

---

## 2. Servicios reales y endpoints de la emisora (verificados)

La emisora opera sobre **Broadcast One v0.84.3** (ForceLatinRadio). Todos los endpoints que usa la app son **públicos y sin login**:

### Audio streams (128 kbps MP3 + HLS) — Orden de fallback automático
1. **Principal directo (sin cortes):** `https://services.forcelatinradio.com:9532/live` (`audio/mpeg`)
2. **Respaldo adaptable (HLS):** `https://services.forcelatinradio.com/hls/bahia-radio-online/live.m3u8` (`application/x-mpegURL`)
3. **Respaldo HTTPS puerto 443:** `https://services.forcelatinradio.com/escuchar/bahia-radio-online/live` (`audio/mpeg`)

### Metadatos y catálogo público
- **Now Playing JSON (polling cada 10 s):** `https://services.forcelatinradio.com/api/radios/bahia-radio-online/sonando`
  - Campos: `suena` (String), `siguiente` (String), `al_aire` (Boolean), `locutor` (String), `transcurrido` (Int, seg), `duracion` (Int, seg).
  - *Nota:* No devuelve URL de carátula. La app limpia prefijos tipo `SebastianYatraVEVO - ` en `TrackParser.kt`, busca carátula HD (`600x600`) en la API pública de iTunes Search con caché en memoria, y si no hay coincidencia muestra el logo vectorial oficial.
- **Historial reciente (HTML ligero, polling cada 35 s):** `https://services.forcelatinradio.com/radio/bahia-radio-online/widget/historial`
- **Pedir canciones (nativo dentro de la app, sin CAPTCHA):** `https://services.forcelatinradio.com/pedir/bahia-radio-online/`
  - Búsqueda: `GET ?busca=<query>` (entrega cookie `csrftoken` + `<ul class="resultados">` con `csrfmiddlewaretoken` y `pista`).
  - Envío: `POST` con `CookieJar` en memoria + `Referer` + `Origin` + form fields `csrfmiddlewaretoken` y `pista`; lee los avisos del servidor desde `<ul class="avisos">`.
- **Otros enlaces oficiales:**
  - Página pública: `https://services.forcelatinradio.com/radio/bahia-radio-online`
  - Programación (pendiente de integrar nativa): `https://services.forcelatinradio.com/radio/bahia-radio-online/programacion`
  - WhatsApp: `https://wa.me/593998849339`
  - Facebook: `https://www.facebook.com/share/1CArSK2yKb/`

### Actualizaciones automáticas (GitHub Releases)
- **API pública:** `https://api.github.com/repos/stevenaov/bahia-radio-online/releases/latest`
- **Página latest:** `https://github.com/stevenaov/bahia-radio-online/releases/latest`
- La app compara semánticamente `tag_name` contra `BuildConfig.VERSION_NAME`, descarga el asset `.apk` en `cacheDir/updates/` con progreso en vivo e invoca el instalador de Android mediante `FileProvider` (`${applicationId}.fileprovider`) y `REQUEST_INSTALL_PACKAGES`.

---

## 3. Reglas estrictas de diseño, UI y accesibilidad (NO romper)

1. **Liquid Glass (`io.github.kyant0:backdrop:2.0.1`) SOLO en botones y barras flotantes (estilo Apple iOS 26):**
   - **No aplicar** `drawBackdrop` sobre tarjetas de texto, carátulas ni listas de historial.
   - `Modifier.layerBackdrop(backdrop)` se coloca **únicamente** en `AmbientBackground` (capa hermana en el fondo del `Box` raíz en `MainActivity.kt`) para evitar recursión de dibujado.
   - En **Ajustes rápidos**, el interruptor *«Efectos Liquid Glass y fondo dinámico»* apaga `drawBackdrop` y los gradientes animados, pasando a superficies oscuras sólidas de alto contraste.
2. **Proporción de botones circulares:**
   - Todos los `LiquidGlassIconButton` y `LiquidGlassPlayButton` usan `requiredSize(size)` + `aspectRatio(1f)` para que jamás se deformen a óvalos.
   - En cabeceras (`NowPlayingScreen` y `StationHistoryScreen`), el texto izquierdo debe llevar `Modifier.weight(1f).padding(end = 12.dp)` y los botones superiores son círculos compactos de `40.dp`.
3. **Logo oficial en vector:**
   - Redibujado a partir del logo oficial de la emisora en `assets/bahia_radio_logo.svg`, `ic_bahia_logo.xml`, `ic_launcher_foreground.xml` (safe-zone adaptativo con fondo blanco `#FFFFFF`) e `ic_notification_radio.xml`.
4. **Accesibilidad TalkBack:**
   - Botón central Play/Pause (`80.dp`) con `contentDescription`: `"Reproducir Bahía Radio Online"` / `"Pausar transmisión en vivo"` y `stateDescription` explícito.
   - Bloque de *"Sonando ahora"* con `Modifier.semantics(mergeDescendants = true)` y `liveRegion = LiveRegionMode.Polite` para anunciar cambios sin cortar el audio ni obligar a deslizar múltiples veces.
   - Títulos de sección marcados con `semantics { heading() }`.
   - Interruptores y radios en Ajustes con `mergeDescendants = true`, `Role.Switch` / `Role.RadioButton` y `stateDescription`.
5. **Reproducción Media3 (`RadioPlaybackService`):**
   - **Nunca** fijar `.setTitle()` estático en el `MediaItem` (solo `.setStation("Bahía Radio Online")`) para no bloquear metadatos ICY.
   - Los metadatos enriquecidos del JSON (título, artista, carátula HD) se inyectan mediante `LiveMetadataForwardingPlayer` (`ForwardingPlayer`) para actualizar la notificación, pantalla de bloqueo y Bluetooth **sin reiniciar el stream de audio**.
   - Al reanudar un stream en vivo pausado, `LiveMetadataForwardingPlayer.play()` hace `seekToDefaultPosition()` para volver al borde en vivo.

---

## 4. Arquitectura y mapa de archivos

```text
├── assets/bahia_radio_logo.svg                           # Logo vectorial maestro SVG
├── gradle/libs.versions.toml                             # Catálogo de versiones (AGP 9.1.0, Kotlin 2.3.20, Media3 1.6.1, Backdrop 2.0.1)
├── app/build.gradle.kts                                  # Config Release (R8, ShrinkResources, signingConfig, BuildConfig)
├── app/proguard-rules.pro                                # Reglas R8 (kotlinx.serialization, Media3, Backdrop, OkHttp)
└── app/src/main/
    ├── AndroidManifest.xml                               # Permisos foreground mediaPlayback, REQUEST_INSTALL_PACKAGES, FileProvider
    ├── res/
    │   ├── drawable/ic_bahia_logo.xml                    # Logo vectorial para UI
    │   ├── drawable/ic_launcher_foreground.xml           # Ícono adaptativo vectorial
    │   ├── drawable/ic_launcher_background.xml           # Fondo blanco del ícono adaptativo
    │   ├── drawable/ic_notification_radio.xml            # Ícono monocromo de notificación
    │   └── xml/file_paths.xml                            # Rutas cache-path para FileProvider de actualizaciones
    └── kotlin/com/bahiaradio/online/
        ├── MainActivity.kt                               # Edge-to-edge, Backdrop root, navegación, sheets y diálogo de actualización
        ├── data/
        │   ├── StationConfig.kt                          # Streams, APIs públicas, enlaces sociales y repo GitHub
        │   ├── RadioModels.kt                            # Modelos serializables y de dominio (NowPlaying, History, Requests, Prefs)
        │   ├── TrackParser.kt                            # Limpieza de títulos (VEVO/YouTube/HTML entities)
        │   ├── RadioRepository.kt                        # /sonando, iTunes artwork, /widget/historial, búsqueda y POST /pedir/
        │   ├── UserPreferencesRepository.kt              # DataStore (liquidGlassEnabled, autoPlayOnStart, streamPreference)
        │   └── AppUpdateManager.kt                       # Consulta GitHub Releases, VersionComparator, descarga APK e instalador
        ├── player/
        │   ├── StreamFallbackManager.kt                  # Fallback :9532 -> HLS -> HTTPS MP3 + RadioServiceBridge
        │   ├── LiveMetadataForwardingPlayer.kt           # Sincroniza notificación/lockscreen sin reiniciar el stream
        │   ├── RadioPlaybackService.kt                   # MediaSessionService + ExoPlayer + polling de metadatos en 2.º plano
        │   └── RadioPlayerController.kt                  # Puente MediaController <-> ViewModel
        └── ui/
            ├── RadioViewModel.kt                         # Estado unificado (audio, metadatos, progreso, pedidos, updates, paleta)
            ├── theme/                                    # Color.kt, Type.kt, Theme.kt, DynamicPaletteExtractor.kt (Coil + Palette)
            ├── components/
            │   ├── LiquidGlassButtons.kt                 # Botones circulares/píldora y barra flotante con Kyant0 Backdrop
            │   ├── AmbientBackground.kt                  # Fondo oscuro dinámico animado
            │   ├── LiveWaveformBar.kt                    # Onda de audio sincronizada con transcurrido/duracion
            │   ├── FloatingLiquidNavBar.kt               # Navegación inferior flotante + mini-reproductor flotante
            │   ├── SettingsBottomSheet.kt                # Ajustes rápidos + sección Actualizaciones
            │   ├── SongRequestBottomSheet.kt             # Buscador y pedido nativo de canciones
            │   └── UpdateDialog.kt                       # Diálogo de nueva versión con barra de descarga e instalador
            └── screens/
                ├── NowPlayingScreen.kt                   # Pantalla principal En Vivo
                └── StationHistoryScreen.kt               # Pantalla Emisora, enlaces, A continuación e Historial reciente
```

Pruebas unitarias actuales (`app/src/test/kotlin/com/bahiaradio/online/`):
- `data/TrackParserTest.kt`
- `data/AppUpdateManagerTest.kt`
- `player/StreamFallbackManagerTest.kt`

---

## 5. Entorno local, compilación y flujo de publicación

### Herramientas verificadas en esta máquina (Windows)
- **JDK:** `C:\Users\steve\.jdks\jbr-21.0.11` (establecer `JAVA_HOME` en PowerShell antes de correr Gradle)
- **Android SDK:** `C:\Users\steve\AppData\Local\Android\Sdk` (`platforms/android-36.1`, `platforms/android-37.0`, `build-tools/36.0.0`)
- **Gradle / AGP / Kotlin:** Gradle `9.3.1`, AGP `9.1.0`, Kotlin `2.3.20`, `compileSdk = 37`, `minSdk = 26`, `targetSdk = 36`
- **CLIs:** `android-cli` (`1.1.16919734`), `gh` (`2.106.0`, autenticado como `stevenaov`)
- **Dispositivo físico de pruebas:** POCO X7 Pro (HyperOS — requiere *Depuración USB* e *Instalar vía USB* activos)

### Firma Release (IMPORTANTE)
- El keystore persistente vive localmente en `keystore/bahia-radio-release.jks` (**excluido en `.gitignore`**, nunca subir al repositorio).
- **Conservar siempre ese archivo** para que las futuras versiones (`v1.3.0`, etc.) se instalen encima de `v1.2.0` sin obligar a desinstalar la app.

### Pasos para publicar una nueva versión (ej. `v1.3.0`)
1. Subir `versionCode` y `versionName` en `app/build.gradle.kts` (ej. `versionCode = 4`, `versionName = "1.3.0"`).
2. Ejecutar pruebas y compilar Release firmado:
   ```powershell
   $env:JAVA_HOME = "C:\Users\steve\.jdks\jbr-21.0.11"
   $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
   .\gradlew.bat testDebugUnitTest assembleRelease
   Copy-Item "app\build\outputs\apk\release\app-release.apk" "releases\BahiaRadioOnline-v1.3.0.apk" -Force
   ```
3. Hacer smoke-test del APK Release en un dispositivo antes de publicar (`adb install -r releases\BahiaRadioOnline-v1.3.0.apk`).
4. Hacer `git commit` + `git push origin main` y publicar el Release en GitHub:
   ```powershell
   & "C:\Program Files\GitHub CLI\gh.exe" release create "v1.3.0" "releases\BahiaRadioOnline-v1.3.0.apk" --title "Bahía Radio Online v1.3.0" --notes "Descripción de novedades..." --latest
   ```
5. Automáticamente todos los teléfonos con `v1.2.0` o superior detectarán la nueva versión y ofrecerán descargar e instalar en 1 toque.

---

## 6. Backlog de próximas mejoras recomendadas

Ordenadas por impacto práctico para los oyentes:

- [x] **Temporizador de apagado (*Sleep Timer*):** 15 / 30 / 45 / 60 min o *«Al terminar esta canción»* con *fade-out* de 5s (`v1.3.0`).
- [x] **Reconexión automática por cambio de red:** `ConnectivityManager.NetworkCallback` en `RadioPlaybackService` (`v1.3.0`).
- [x] **Canciones favoritas del oyente:** Lista local en DataStore con pedido rápido (`v1.3.0`).
- [x] **Saludo rápido a cabina por WhatsApp:** Mensaje prellenado con la canción actual hacia `https://wa.me/593998849339` (`v1.3.0`).
- [x] **Aviso de locutor en vivo y sección «Acerca de»:** Banner en pantalla + notificación local inteligente (`LiveDjTransitionTracker` / `LiveDjNotifier`) + hoja «Acerca de» con enlace a `https://bahia-radio-online.vercel.app` y GitHub (`v1.4.0`).
- [x] **Web oficial en Vercel (`web/`):** Next.js 15 + React 19 + Framer Motion + API Routes en `https://bahia-radio-online.vercel.app` (`v1.4.0`).
- [x] **Limpieza menor:** Eliminado archivo residual `DataRepository.kt` (`v1.4.0`).
- [ ] **Widget de escritorio (Glance) y Quick Settings Tile:** Encender/pausar Bahía Radio Online con un solo toque desde la pantalla principal o cortina de Android (`v1.5.0`).
- [ ] **Programación semanal nativa:** Integrar `/radio/bahia-radio-online/programacion` dentro de la pestaña **Emisora** con recordatorios locales opcionales (`v1.5.0`).
- [ ] **Soporte para Android Auto:** Exponer nodo raíz navegable en `MediaLibraryService` / `MediaSessionService` para reproducción desde el vehículo (`v1.5.0`).
