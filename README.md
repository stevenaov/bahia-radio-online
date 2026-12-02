# Bahía Radio Online — App Oficial para Android

Aplicación nativa oficial de **Bahía Radio Online** (*Siempre contigo*), desarrollada en **Kotlin**, **Jetpack Compose**, **Media3** y **Liquid Glass (`io.github.kyant0:backdrop`)** con enfoque prioritario en **accesibilidad total con TalkBack**.

## Descarga directa (APK)
Descarga siempre la última versión firmada desde la sección de lanzamientos:
👉 [**Última versión (GitHub Releases)**](https://github.com/stevenaov/bahia-radio-online/releases/latest)

## Características principales
- **Reproducción en segundo plano real (`MediaSessionService` + ExoPlayer):** Funciona con la pantalla bloqueada, controles en notificación/pantalla de bloqueo y botones de auriculares Bluetooth o cable.
- **Fallback automático de señal:** Conecta primero al stream directo `:9532/live` y, ante cortes o bloqueos de red, cambia automáticamente a **HLS (`.m3u8`)** y luego al respaldo **HTTPS MP3**.
- **Metadatos en tiempo real y carátulas HD:** Consume el endpoint público `/api/radios/bahia-radio-online/sonando` e historial `/widget/historial`, resuelve carátulas HD y extrae paleta dinámica para el fondo ambiental, con respaldo ICY automático.
- **Pedir canciones dentro de la app:** Buscador nativo conectado al catálogo oficial de la emisora sin abrir el navegador.
- **Diseño Liquid Glass estilo iOS:** Efectos de refracción y desenfoque aplicados exclusivamente a botones y barras flotantes, con opción en **Ajustes rápidos** para desactivarlos (modo alto contraste / ahorro de batería).
- **Accesibilidad TalkBack de primer nivel:** Semántica agrupada (`mergeDescendants = true`), anuncios corteses (`LiveRegionMode.Polite`), encabezados estructurados y botones táctiles amplios con descripciones claras en español.
- **Actualizaciones automáticas vía GitHub Releases:** Verifica nuevas versiones al abrir o manualmente desde **Ajustes → Buscar actualizaciones**, descarga el APK con progreso y lanza el instalador de Android directamente.

## Compilación local
```bash
./gradlew assembleDebug testDebugUnitTest
```

> **Nota de seguridad:** La llave de firma (`keystore/`) y los APK locales (`releases/`) están excluidos en `.gitignore`. Para firmar una nueva versión Release localmente, coloca el keystore en `keystore/bahia-radio-release.jks` y ejecuta `./gradlew assembleRelease`.
