# Bahía Radio Online — Siempre contigo

Aplicación oficial nativa para Android de **Bahía Radio Online** (*Siempre contigo*), desarrollada en **Kotlin**, **Jetpack Compose**, **Media3 (`ExoPlayer` + `MediaLibraryService`)** y efectos **Liquid Glass (`io.github.kyant0:backdrop`)**.

- 🌐 **Enlace en vivo / Reproductor web (abre la app si está instalada):** [stevenaov.github.io/bahia-radio-online/envivo](https://stevenaov.github.io/bahia-radio-online/envivo)
- 📱 **Última versión Android (APK firmado):** [GitHub Releases](https://github.com/stevenaov/bahia-radio-online/releases/latest)
- 📻 **Página en ForceLatinRadio:** [services.forcelatinradio.com/radio/bahia-radio-online](https://services.forcelatinradio.com/radio/bahia-radio-online)

---

## Características principales (`v1.5.1`)

- **Reproducción 24/7 en segundo plano y reconexión inteligente:** Funciona con la pantalla bloqueada, controles en notificación/Bluetooth y reconexión automática ante cambios de Wi-Fi o datos móviles.
- **Respaldo automático de señal:** Conecta primero a Directo HD (`:9532/live`), con salto automático a **HLS (`.m3u8`)** y **HTTPS MP3** (`443`).
- **Metadatos en tiempo real, caché persistente y carátulas HD:** Consume `/api/radios/bahia-radio-online/sonando`, historial `/widget/historial` y programación `/programacion`, con caché en disco de imágenes y datos para carga instantánea.
- **Mosaico rápido y widget de escritorio:** Enciende o pausa la emisora en un toque desde la cortina de Android (*Quick Settings Tile*) o el widget de pantalla de inicio.
- **Android Auto:** Soporte nativo mediante `MediaLibraryService` para escuchar desde el vehículo.
- **Perfiles de sonido y despertador:** Perfiles de ecualización (*Normal*, *Voz clara en cabina*, *Bajos suaves*, *Modo nocturno*), ecualizador del sistema y alarma diaria con subida gradual de volumen (*fade-in*).
- **Aviso de locutor en vivo y programación semanal:** Banner destacado, notificación opcional al entrar un locutor a cabina, programación semanal nativa con recordatorios locales y acción rápida «¿Qué suena?».
- **Peticiones, favoritas, temporizador y actualizaciones OTA:** Buscador nativo de canciones, favoritas con filtro, saludo por WhatsApp, apagado gradual de 5 segundos y descarga directa de nuevas versiones desde GitHub Releases.

---

## Compilación y pruebas

```bash
./gradlew testDebugUnitTest assembleDebug
```

Para compilar una versión Release firmada localmente, coloca tu archivo en `keystore/bahia-radio-release.jks` y define las variables `BAHIA_KS_PASS`, `BAHIA_KEY_PASS` y `BAHIA_KEY_ALIAS` (o crea `keystore/keystore.properties`, excluido en `.gitignore`):

```bash
./gradlew testDebugUnitTest assembleRelease
```

Los lanzamientos oficiales se compilan, verifican criptográficamente contra la firma anterior y publican automáticamente mediante **GitHub Actions** al etiquetar una versión (`v*`).
