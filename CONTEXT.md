# CONTEXT.md — Bahía Radio Online (Android)

Documento de contexto técnico, visual y de producto para continuar el desarrollo con cualquier agente o desarrollador sin perder historial ni decisiones tomadas.

---

## 1. Resumen del proyecto y usuarios

- **Aplicación:** Bahía Radio Online (*«Siempre contigo»*)
- **Application ID / Namespace:** `com.bahiaradio.online`
- **Repositorio público:** `https://github.com/bahiaradio-online/bahia-radio-online`
- **Enlace inteligente / GitHub Pages:** `https://bahiaradio-online.github.io/envivo` (verificación raíz en `bahiaradio-online/bahiaradio-online.github.io/.well-known/assetlinks.json`)
- **Versión actual:** `v1.5.1` (`versionCode = 8`, Release firmado vía GitHub Actions en GitHub Releases)
- **Plan de evolución:** ver `ROADMAP.md`
- **Convención de commits:** escribir **siempre los mensajes de commit en español**.
- **Público objetivo y criterio de UI:**
  - El dueño de la emisora es **persona no vidente y utiliza TalkBack** todos los días; sus oyentes incluyen tanto usuarios de TalkBack como personas videntes.
  - **Regla importante:** mantener al 100% la accesibilidad técnica interna (`contentDescription`, `heading()`, `LiveRegionMode.Polite` solo en avisos puntuales — nunca en contadores por segundo, foco por teclado), **sin mencionar públicamente** «TalkBack» ni «discapacidad» en textos visibles de la app.

---

## 2. Servicios reales y endpoints de la emisora (verificados)

La emisora opera sobre **Broadcast One v0.84.3** (ForceLatinRadio). Todos los endpoints que usa la app son **públicos y sin login**:

### Audio streams (128 kbps MP3 + HLS) — Orden de fallback automático
1. **Principal directo (sin cortes):** `https://services.forcelatinradio.com:9532/live` (`audio/mpeg`)
2. **Respaldo adaptable (HLS):** `https://services.forcelatinradio.com/hls/bahia-radio-online/live.m3u8` (`application/x-mpegURL`)
3. **Respaldo HTTPS puerto 443:** `https://services.forcelatinradio.com/escuchar/bahia-radio-online/live` (`audio/mpeg`)

### Metadatos, historial, programación y pedidos
- **Now Playing JSON (polling adaptativo 10 s activo / 60 s en pausa en segundo plano):** `https://services.forcelatinradio.com/api/radios/bahia-radio-online/sonando`
  - Campos: `suena`, `siguiente`, `al_aire`, `locutor`, `transcurrido`, `duracion`.
  - Carátula HD (`600x600`) resuelta de forma asíncrona (no bloqueante) contra iTunes Search con caché LRU acotada con TTL (sin cachear errores transitorios de red) y caché en disco `Coil` de 50 MB.
- **Historial reciente (HTML ligero + snapshot local):** `https://services.forcelatinradio.com/radio/bahia-radio-online/widget/historial`
- **Programación semanal nativa (HTML ligero + snapshot local + recordatorios):** `https://services.forcelatinradio.com/radio/bahia-radio-online/programacion`
- **Pedir canciones (nativo dentro de la app, sin CAPTCHA):** `https://services.forcelatinradio.com/pedir/bahia-radio-online/`
- **Otros enlaces oficiales:**
  - Página pública: `https://services.forcelatinradio.com/radio/bahia-radio-online`
  - WhatsApp: `https://wa.me/593998849339`
  - Facebook: `https://www.facebook.com/share/1CArSK2yKb/`

### Actualizaciones automáticas (GitHub Releases)
- **API pública:** `https://api.github.com/repos/bahiaradio-online/bahia-radio-online/releases/latest`
- **Página latest:** `https://github.com/bahiaradio-online/bahia-radio-online/releases/latest`
- Descarga atómica (`.part` → `.apk`), sanitización del nombre de archivo, verificación de tamaño y limpieza automática de APKs obsoletos en `cacheDir/updates/`.

---

## 3. Reglas estrictas de diseño, UI y accesibilidad (NO romper)

1. **Liquid Glass (`io.github.kyant0:backdrop:2.0.1`) SOLO en botones y barras flotantes (estilo Apple iOS 26):**
   - **No aplicar** `drawBackdrop` sobre tarjetas de texto, carátulas ni filas de listas en `LazyColumn`.
   - `Modifier.layerBackdrop(backdrop)` se coloca **únicamente** en `AmbientBackground`.
   - En **Ajustes rápidos**, el interruptor *«Efectos Liquid Glass y fondo dinámico»* apaga `drawBackdrop` y los gradientes animados.
2. **Proporción de botones circulares:**
   - Todos los `LiquidGlassIconButton` y `LiquidGlassPlayButton` usan `requiredSize(size)` + `aspectRatio(1f)`.
3. **Accesibilidad TalkBack:**
   - Botón central Play/Pause (`80.dp`) con `contentDescription` y `stateDescription` explícitos.
   - Bloque *"Sonando ahora"* con `mergeDescendants = true` y `liveRegion = LiveRegionMode.Polite`.
   - **Nunca** poner `liveRegion` en contadores regresivos por segundo ni porcentajes de descarga 1%-a-1%.
   - Acción rápida **«¿Qué suena?»** (`RecordVoiceOver`) que anuncia canción, artista, locutor y próxima pista bajo demanda sin interrumpir el audio.
4. **Reproducción Media3 (`RadioPlaybackService` como `MediaLibraryService`):**
   - **Nunca** fijar `.setTitle()` estático en el `MediaItem` de `ExoPlayer` (solo `.setStation("Bahía Radio Online")`) para no bloquear metadatos ICY.
   - Metadatos enriquecidos inyectados mediante `LiveMetadataForwardingPlayer` preservando el artista junto al locutor (`"En vivo: <locutor> • <artista>"`) y refrescando el borde en vivo al reanudar tras pausas largas.

---

## 4. Firma Release y publicación automatizada (GitHub Actions)

- El keystore original `bahia-radio-release.jks` está guardado en **GitHub Actions Secrets** (`KEYSTORE_BASE64`, `BAHIA_KS_PASS`, `BAHIA_KEY_PASS`, `BAHIA_KEY_ALIAS`) y nunca se sube al repositorio.
- Huella SHA-256 oficial del certificado de firma (verificada automáticamente antes de publicar):
  `9bb89681a5e1d75979c7b2199ca788ae6b55d6bc0f66a92233c814747f977084`
- Para publicar una nueva versión:
  1. Subir `versionCode` y `versionName` en `app/build.gradle.kts`.
  2. Hacer commit y push a `main`.
  3. Crear y subir el tag `git tag vX.Y.Z && git push origin vX.Y.Z`.
  4. El workflow `.github/workflows/release.yml` ejecuta pruebas unitarias, compila el APK Release firmado, verifica que la huella SHA-256 coincida con la firma oficial y publica el Release en GitHub automáticamente.
