# Bahía Radio Online — Siempre contigo

Ecosistema oficial de **Bahía Radio Online** (*Siempre contigo*), compuesto por la **aplicación nativa para Android** y la **web oficial en Next.js**, ambos en un mismo repositorio organizado.

- 🌐 **Web oficial (en vivo y descarga):** [bahia-radio-online.vercel.app](https://bahia-radio-online.vercel.app)
- 📱 **Última versión Android (APK firmado):** [GitHub Releases](https://github.com/stevenaov/bahia-radio-online/releases/latest)
- 📻 **Página en ForceLatinRadio:** [services.forcelatinradio.com/radio/bahia-radio-online](https://services.forcelatinradio.com/radio/bahia-radio-online)

---

## Estructura del repositorio

```text
bahia-radio-online/
├── app/          ← Aplicación nativa Android (Kotlin, Jetpack Compose, Media3, Liquid Glass)
├── web/          ← Sitio web oficial (Next.js 15, React 19, Framer Motion, HLS.js) desplegado en Vercel
├── assets/       ← Logo vectorial oficial de Bahía Radio Online
├── CONTEXT.md    ← Contexto técnico completo para continuar el desarrollo
└── ROADMAP.md    ← Plan de versiones futuras
```

---

## App Android (`app/`)

Desarrollada en **Kotlin**, **Jetpack Compose**, **Media3 (`ExoPlayer` + `MediaSessionService`)** y efectos **Liquid Glass (`io.github.kyant0:backdrop`)**.

- **Reproducción 24/7 en segundo plano:** Funciona con la pantalla bloqueada, controles en notificación/bloqueo y reconexión automática ante cambios de Wi-Fi o datos móviles.
- **Respaldo automático de señal:** Conecta primero a Directo HD (`:9532/live`), con salto automático a **HLS (`.m3u8`)** y **HTTPS MP3** (`443`).
- **Metadatos en tiempo real y carátulas HD:** Consume `/api/radios/bahia-radio-online/sonando` e historial `/widget/historial`, resuelve carátulas HD y extrae paleta dinámica ambiental.
- **Aviso de locutor en vivo (`v1.4.0`):** Banner destacado en pantalla y notificación opcional cuando un locutor entra a cabina.
- **Peticiones, favoritas y temporizador:** Buscador nativo para pedir canciones sin salir de la app, lista de canciones favoritas, saludo rápido por WhatsApp y apagado gradual de 5 segundos.
- **Sección «Acerca de» y actualizaciones OTA:** Enlaces directos a la web oficial y GitHub, más verificación y descarga directa de nuevas versiones desde GitHub Releases.

### Compilación local (Android)
```bash
./gradlew assembleDebug testDebugUnitTest
```

> **Seguridad:** La llave de firma (`keystore/`) y los APK locales (`releases/`) están excluidos en `.gitignore`.

---

## Sitio web oficial (`web/`)

Aplicación **Next.js 15 (App Router)** + **React 19** + **Framer Motion** desplegada en **Vercel**:

- Reproductor en vivo integrado con fallback automático (`Directo HD`, `HLS Adaptativo`, `HTTPS MP3`).
- API Routes nativas (`/api/now-playing`, `/api/history`, `/api/latest-release`) para metadatos, carátulas HD, historial y descarga siempre actualizada del último APK desde GitHub Releases.

### Desarrollo local (Web)
```bash
cd web
npm install
npm run dev
```
