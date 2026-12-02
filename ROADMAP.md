# ROADMAP — Bahía Radio Online (Android)

Plan de evolución de la aplicación oficial de **Bahía Radio Online** (*Siempre contigo*).

---

## Completado
- **v1.0.0:** Base nativa en Kotlin + Jetpack Compose + Media3 (`MediaSessionService`), fallback automático `:9532/live → HLS → HTTPS MP3`, metadatos en vivo (`/sonando` + carátulas HD + paleta dinámica), Liquid Glass (`io.github.kyant0:backdrop:2.0.1`) solo en botones y barras flotantes, logo SVG redibujado y accesibilidad TalkBack.
- **v1.1.0:** Buscador y envío de pedidos de canciones 100 % nativo dentro de la app (`/pedir/bahia-radio-online/`), botones circulares superiores corregidos (`40 dp` con `requiredSize`).
- **v1.2.0:** Verificador, descargador e instalador automático de actualizaciones vía GitHub Releases (`stevenaov/bahia-radio-online`).
- **v1.2.1:** Íconos vectoriales oficiales de WhatsApp y Facebook, y animaciones suaves de apertura, carátula viva y transiciones entre pestañas.
- **v1.3.0:** Temporizador de apagado (*Sleep Timer*) con *fade-out* suave, reconexión automática instantánea ante cambios de red (`ConnectivityManager`), lista local de canciones favoritas (`♥`) con pedido rápido, saludo a cabina prellenado por WhatsApp y asistente inicial de permisos al abrir por primera vez.

---

## Próximo hito — v1.4.0: Integración real con Android
*(Funciones de ecosistema nativo pensadas especialmente para uso diario y TalkBack)*

- [ ] **Widget de pantalla de inicio (Jetpack Glance):** Mostrar la canción actual y botón Play/Pausa directo desde el escritorio sin abrir la app.
- [ ] **Acceso rápido en la cortina de Android (*Quick Settings Tile*):** Mosaico nativo de Android para encender o pausar **Bahía Radio Online** en un solo toque desde cualquier pantalla (ideal para usuarios de TalkBack).
- [ ] **Soporte para Android Auto:** Exponer `MediaLibraryService` / árbol navegable mínimo sobre nuestro `MediaSessionService` de Media3 para controlar la emisora desde la pantalla del vehículo y por comandos de voz.
- [ ] **Programación semanal nativa:** Consumir `https://services.forcelatinradio.com/radio/bahia-radio-online/programacion` dentro de la pestaña **Emisora**, con opción de crear recordatorios locales antes de que comience un programa favorito.

---

## Siguiente hito — v1.5.0: Emisora en vivo y difusión pública
*(Pulido editorial y distribución sencilla para nuevos oyentes)*

- [ ] **Aviso de locutor en vivo (`locutor`):** Destacar un banner especial y notificación opcional cuando el campo `locutor` de `/sonando` indique transmisión en vivo desde cabina.
- [ ] **Página web oficial de descarga (GitHub Pages):** Sitio ligero en `https://stevenaov.github.io/bahia-radio-online` conectado dinámicamente a GitHub Releases `latest`, con un solo botón grande **«Descargar App Android»** fácil de compartir en Facebook, WhatsApp y la web de la radio.
- [ ] **Acción rápida accesible «Anunciar qué suena»:** Lectura limpia y bajo demanda de canción actual, artista y siguiente canción sin interrumpir el audio.
- [ ] **Ecualizador / Perfiles de sonido opcionales:** Acceso al ecualizador del sistema o perfiles suaves (*Normal*, *Voz clara en cabina*, *Bajos suaves*) sobre la sesión de audio de ExoPlayer.
