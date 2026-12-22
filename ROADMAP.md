# ROADMAP — Bahía Radio Online (Android)

Plan de evolución de la aplicación oficial de **Bahía Radio Online** (*Siempre contigo*).

---

## Completado
- **v1.0.0:** Base nativa en Kotlin + Jetpack Compose + Media3 (`MediaSessionService`), fallback automático `:9532/live → HLS → HTTPS MP3`, metadatos en vivo (`/sonando` + carátulas HD + paleta dinámica), Liquid Glass (`io.github.kyant0:backdrop:2.0.1`) solo en botones y barras flotantes, logo SVG redibujado y accesibilidad TalkBack.
- **v1.1.0:** Buscador y envío de pedidos de canciones 100 % nativo dentro de la app (`/pedir/bahia-radio-online/`), botones circulares superiores corregidos (`40 dp` con `requiredSize`).
- **v1.2.0:** Verificador, descargador e instalador automático de actualizaciones vía GitHub Releases (`bahiaradio-online/bahia-radio-online`).
- **v1.2.1:** Íconos vectoriales oficiales de WhatsApp y Facebook, y animaciones suaves de apertura, carátula viva y transiciones entre pestañas.
- **v1.3.0:** Temporizador de apagado (*Sleep Timer*) con *fade-out* suave, reconexión automática instantánea ante cambios de red (`ConnectivityManager`), lista local de canciones favoritas (`♥`) con pedido rápido, saludo a cabina prellenado por WhatsApp y asistente inicial de permisos al abrir por primera vez.
- **v1.4.0:** Aviso de locutor en vivo (`locutor`) con banner destacado en pantalla y notificación local inteligente (`LiveDjTransitionTracker` + `LiveDjNotifier`) y sección «Acerca de» (`AboutBottomSheet`).
- **v1.5.0:**
  - **Correcciones clave (`C1–C6`):** Eliminado spam de anuncios por segundo en temporizador y descargas, corregida fuga de `ImageLoader` en paleta dinámica, arranque y reconexión con `registerDefaultNetworkCallback`, salto al borde en vivo al reanudar MP3, metadatos sin bloqueo por iTunes, entidades HTML completas, reloj de onda aislado para evitar recomposiciones globales y ahorro de batería en pausa.
  - **Caché persistente mejorada:** Caché en disco de 50 MB para carátulas (`Coil`), caché HTTP de 15 MB (`OkHttp`), LRU con TTL para portadas y snapshots locales de historial y programación semanal con limpieza desde Ajustes.
  - **Ecosistema Android y audio (`F1–F8`):** Mosaico rápido en cortina (*Quick Settings Tile*), widget de pantalla de inicio, programación semanal nativa (`/programacion`) con recordatorios locales, soporte para **Android Auto** (`MediaLibraryService`), perfiles de ecualización + ecualizador del sistema, acción rápida «¿Qué suena?», mejoras en historial/favoritas (*pull-to-refresh*, pedir/compartir directo desde historial, filtro de favoritas) y despertador con la radio (*fade-in*).
  - **Automatización:** Workflows de GitHub Actions para CI y publicación firmada automática con verificación criptográfica de firma contra la versión anterior.
- **v1.5.1:**
  - **Android App Links verificados (`autoVerify="true"`):** Enlace inteligente `https://bahiaradio-online.github.io/envivo` (con `/.well-known/assetlinks.json` en `bahiaradio-online/bahiaradio-online.github.io` firmado con la huella SHA-256 oficial) que abre directamente la app y reproduce en vivo al instante si está instalada.
  - **Reproductor web en GitHub Pages (`docs/`):** Página moderna estática para quienes no quieran instalar la app, con reproductor en vivo (fallback de 3 señales), metadatos en tiempo real, carátulas HD, tarjetas Open Graph para WhatsApp y descarga del último APK.
