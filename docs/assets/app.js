/* Bahía Radio Online — Static Live Radio Player & Smart App Link Controller */

const STATION = {
  name: "Bahía Radio Online",
  slogan: "Siempre contigo",
  nowPlayingApi: "https://services.forcelatinradio.com/api/radios/bahia-radio-online/sonando",
  requestUrl: "https://services.forcelatinradio.com/pedir/bahia-radio-online/",
  publicPageUrl: "https://services.forcelatinradio.com/radio/bahia-radio-online",
  whatsappBase: "https://wa.me/593998849339",
  facebookUrl: "https://www.facebook.com/share/1CArSK2yKb/",
  githubReleaseApi: "https://api.github.com/repos/stevenaov/bahia-radio-online/releases/latest",
  githubReleasesUrl: "https://github.com/stevenaov/bahia-radio-online/releases/latest",
  smartLiveUrl: "https://stevenaov.github.io/bahia-radio-online/envivo",
  packageName: "com.bahiaradio.online",
};

const STREAM_SOURCES = [
  {
    id: "direct",
    label: "Directo HD",
    url: "https://services.forcelatinradio.com:9532/live",
    isHls: false,
  },
  {
    id: "hls",
    label: "HLS Adaptativo",
    url: "https://services.forcelatinradio.com/hls/bahia-radio-online/live.m3u8",
    isHls: true,
  },
  {
    id: "https",
    label: "HTTPS 443",
    url: "https://services.forcelatinradio.com/escuchar/bahia-radio-online/live",
    isHls: false,
  },
];

const WAVEFORM_HEIGHTS = [
  24, 38, 28, 52, 42, 68, 48, 86, 56, 94, 72, 58, 88, 64, 44, 78, 96, 70,
  50, 82, 60, 38, 74, 90, 66, 46, 76, 86, 54, 40, 66, 88, 60, 44, 70, 36,
];

const state = {
  isPlaying: false,
  isBuffering: false,
  sourceIdx: 0,
  volume: 0.9,
  isMuted: false,
  metadata: {
    isOnline: true,
    title: STATION.name,
    artist: STATION.slogan,
    nextLine: "",
    djName: "",
    elapsed: 0,
    duration: 0,
    fetchedAt: 0,
    artworkUrl: null,
    raw: "",
  },
  release: {
    tagName: "v1.5.1",
    apkUrl: STATION.githubReleasesUrl,
    sizeLabel: "~3.6 MB",
  },
  artworkCache: new Map(),
  hlsInstance: null,
  connectGuardId: null,
  pollTimerId: null,
};

// Audio element WITHOUT crossOrigin="anonymous" so Icecast streams never fail CORS
const audio = new Audio();
audio.preload = "none";

const el = {};

function $(id) {
  return document.getElementById(id);
}

function initDomRefs() {
  el.liveChipText = $("live-chip-text");
  el.djBanner = $("dj-banner");
  el.djName = $("dj-name");
  el.artworkImg = $("artwork-img");
  el.artworkFallback = $("artwork-fallback");
  el.trackKicker = $("track-kicker");
  el.trackTitle = $("track-title");
  el.trackArtist = $("track-artist");
  el.nextUp = $("next-up");
  el.nextUpText = $("next-up-text");
  el.waveformBars = $("waveform-bars");
  el.timeElapsed = $("time-elapsed");
  el.timeDuration = $("time-duration");
  el.playBtn = $("play-btn");
  el.playIcon = $("play-icon");
  el.reconnectBtn = $("reconnect-btn");
  el.muteBtn = $("mute-btn");
  el.muteIcon = $("mute-icon");
  el.volumeSlider = $("volume-slider");
  el.statusLine = $("status-line");
  el.channelButtons = Array.from(document.querySelectorAll("[data-channel]"));
  el.apkDownloadTop = $("apk-download-top");
  el.apkDownloadMain = $("apk-download-main");
  el.apkVersionBadge = $("apk-version-badge");
  el.openAppBtn = $("open-app-btn");
  el.whatsappBtn = $("whatsapp-btn");
  el.shareBtn = $("share-btn");
  el.shareToast = $("share-toast");
  el.liveAnnouncer = $("live-announcer");
}

function decodeHtml(input) {
  if (!input) return "";
  const doc = new DOMParser().parseFromString(input, "text/html");
  return (doc.documentElement.textContent || "").trim();
}

function parseTrack(rawInput) {
  const cleaned = decodeHtml(rawInput);
  if (!cleaned) return null;

  const channelNoise = /(vevo|official|oficial|topic|romanticas|music|channel|tv|lyrics|letra|hd|records|espect[aá]culo)$/i;
  const parenNoise = /\s*[(\[](official\s*(music\s*)?video|video\s*(clip\s*)?oficial[^)\]]*|audio\s*oficial|lyric\s*video|lyrics|letra|hd(\s*alta\s*definici[oó]n)?|4k|hq|live|en\s*vivo)[)\]]/gi;
  const trailingNoise = /\s+(letra|lyrics|official\s*video|video\s*(clip\s*)?oficial.*|hd\s+alta\s+definici[oó]n)$/i;

  const cleanPart = (s) =>
    s.replace(parenNoise, "").replace(trailingNoise, "").replace(/\s+/g, " ").replace(/^[-–—\s]+|[-–—\s]+$/g, "").trim();

  const segments = cleaned.split(/\s+[-–—]\s+/).map((s) => s.trim()).filter(Boolean);
  let artist = "";
  let title = cleaned;

  if (segments.length >= 3) {
    let rem = segments.slice();
    while (rem.length >= 3 && (channelNoise.test(rem[0]) || /vevo/i.test(rem[0]))) {
      rem.shift();
    }
    artist = rem[0];
    title = rem.slice(1).join(" - ");
  } else if (segments.length === 2) {
    artist = segments[0];
    title = segments[1];
  } else if (cleaned.includes(" / ")) {
    const slashParts = cleaned
      .split(/\s+\/\s+/)
      .map((s) => s.trim())
      .filter((s) => s && !/^video\s*(clip\s*)?oficial/i.test(s));
    if (slashParts.length >= 2) {
      artist = slashParts[0];
      title = slashParts.slice(1).join(" / ");
    }
  }

  const finalTitle = cleanPart(title) || cleaned;
  const finalArtist = cleanPart(artist) || STATION.name;
  const searchQuery =
    finalArtist !== STATION.name ? `${finalArtist} ${finalTitle}` : finalTitle;

  return {
    raw: cleaned,
    title: finalTitle,
    artist: finalArtist,
    searchQuery,
    displayLine:
      finalArtist !== STATION.name ? `${finalTitle} — ${finalArtist}` : finalTitle,
  };
}

function formatClock(totalSeconds) {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${mins}:${String(secs).padStart(2, "0")}`;
}

function buildWaveform() {
  if (!el.waveformBars) return;
  el.waveformBars.innerHTML = "";
  WAVEFORM_HEIGHTS.forEach((pct, idx) => {
    const bar = document.createElement("span");
    bar.className = "wave-bar";
    bar.style.height = `${Math.max(18, pct)}%`;
    bar.style.animationDelay = `${(idx % 9) * 0.11}s`;
    el.waveformBars.appendChild(bar);
  });
}

function updateWaveformProgress() {
  const { elapsed, duration, fetchedAt } = state.metadata;
  let currentElapsed = 0;
  let ratio = 0.5;

  if (duration > 0) {
    const delta = fetchedAt > 0 ? Math.max(0, Math.floor((Date.now() - fetchedAt) / 1000)) : 0;
    currentElapsed = Math.min(duration, elapsed + delta);
    ratio = Math.max(0, Math.min(1, currentElapsed / duration));
    if (el.timeElapsed) el.timeElapsed.textContent = formatClock(currentElapsed);
    if (el.timeDuration) el.timeDuration.textContent = formatClock(duration);
  } else {
    if (el.timeElapsed) el.timeElapsed.textContent = "EN DIRECTO";
    if (el.timeDuration) el.timeDuration.textContent = "24/7";
  }

  if (!el.waveformBars) return;
  const bars = el.waveformBars.children;
  const count = bars.length;
  for (let i = 0; i < count; i++) {
    const frac = i / Math.max(1, count - 1);
    const bar = bars[i];
    const isPlayhead = Math.abs(frac - ratio) < 0.032;
    bar.classList.toggle("is-playhead", isPlayhead);
    bar.classList.toggle("is-elapsed", !isPlayhead && frac <= ratio);
  }
}

function setStatus(message, isError = false) {
  if (!el.statusLine) return;
  el.statusLine.textContent = message || "";
  el.statusLine.classList.toggle("is-error", isError);
}

function updatePlayButtonUi() {
  document.body.classList.toggle("is-playing", state.isPlaying);
  if (!el.playBtn || !el.playIcon) return;

  const active = state.isPlaying || state.isBuffering;
  el.playBtn.setAttribute("aria-pressed", String(state.isPlaying));
  el.playBtn.setAttribute(
    "aria-label",
    active ? "Pausar transmisión en vivo" : "Reproducir Bahía Radio Online"
  );

  if (state.isBuffering) {
    el.playIcon.innerHTML = `<span class="spinner" aria-hidden="true"></span>`;
  } else if (state.isPlaying) {
    el.playIcon.innerHTML = `<svg width="28" height="28" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><rect x="6" y="5" width="4" height="14" rx="1.5"/><rect x="14" y="5" width="4" height="14" rx="1.5"/></svg>`;
  } else {
    el.playIcon.innerHTML = `<svg width="28" height="28" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" style="margin-left:3px"><path d="M8 5.8v12.4c0 .8.88 1.28 1.55.84l9.5-6.2a1 1 0 0 0 0-1.68l-9.5-6.2A1 1 0 0 0 8 5.8z"/></svg>`;
  }

  if (el.trackKicker) {
    el.trackKicker.textContent = state.isBuffering
      ? "Conectando señal en vivo…"
      : state.isPlaying
        ? `Reproduciendo • ${STREAM_SOURCES[state.sourceIdx].label}`
        : "Sonando ahora en cabina";
  }

  el.channelButtons.forEach((btn) => {
    const isSelected = btn.dataset.channel === STREAM_SOURCES[state.sourceIdx].id;
    btn.setAttribute("aria-checked", String(isSelected));
  });
}

function updateMuteUi() {
  const muted = state.isMuted || state.volume === 0;
  if (el.muteBtn) {
    el.muteBtn.setAttribute("aria-label", muted ? "Activar sonido" : "Silenciar radio");
  }
  if (el.muteIcon) {
    el.muteIcon.innerHTML = muted
      ? `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><line x1="23" y1="9" x2="17" y2="15"/><line x1="17" y1="9" x2="23" y2="15"/></svg>`
      : `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M15.54 8.46a5 5 0 0 1 0 7.07"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14"/></svg>`;
  }
}

function destroyHls() {
  if (state.connectGuardId) {
    clearTimeout(state.connectGuardId);
    state.connectGuardId = null;
  }
  if (state.hlsInstance) {
    try {
      state.hlsInstance.destroy();
    } catch (_) {
      // ignore cleanup error
    }
    state.hlsInstance = null;
  }
}

let hlsScriptPromise = null;
function loadHlsLibrary() {
  if (window.Hls) return Promise.resolve(window.Hls);
  if (hlsScriptPromise) return hlsScriptPromise;
  hlsScriptPromise = new Promise((resolve, reject) => {
    const script = document.createElement("script");
    script.src = "https://cdn.jsdelivr.net/npm/hls.js@1.5.20/dist/hls.min.js";
    script.async = true;
    script.onload = () => (window.Hls ? resolve(window.Hls) : reject(new Error("HLS unavailable")));
    script.onerror = () => reject(new Error("Failed to load hls.js"));
    document.head.appendChild(script);
  });
  return hlsScriptPromise;
}

async function startStream(sourceIdx, triedCount = 0) {
  state.sourceIdx = sourceIdx % STREAM_SOURCES.length;
  const source = STREAM_SOURCES[state.sourceIdx];
  state.isBuffering = true;
  state.isPlaying = false;
  setStatus(`Conectando a ${source.label}…`, false);
  updatePlayButtonUi();
  destroyHls();

  state.connectGuardId = setTimeout(() => {
    if (audio.paused && state.isBuffering) {
      fallbackOrStop(triedCount);
    }
  }, 8500);

  try {
    audio.pause();
    audio.removeAttribute("src");
    audio.load();
    audio.volume = state.isMuted ? 0 : state.volume;

    if (source.isHls) {
      if (audio.canPlayType("application/vnd.apple.mpegurl")) {
        audio.src = source.url;
      } else {
        const Hls = await loadHlsLibrary();
        if (!Hls.isSupported()) throw new Error("HLS not supported");
        const hls = new Hls({ enableWorker: true, lowLatencyMode: true });
        state.hlsInstance = hls;
        hls.loadSource(source.url);
        hls.attachMedia(audio);
        await new Promise((resolve, reject) => {
          const t = setTimeout(() => reject(new Error("HLS timeout")), 6500);
          hls.on(Hls.Events.MANIFEST_PARSED, () => {
            clearTimeout(t);
            resolve();
          });
          hls.on(Hls.Events.ERROR, (_ev, data) => {
            if (data.fatal) {
              clearTimeout(t);
              reject(new Error("HLS fatal"));
            }
          });
        });
      }
    } else {
      audio.src = `${source.url}?t=${Date.now()}`;
    }

    await audio.play();
    clearTimeout(state.connectGuardId);
    state.connectGuardId = null;
    state.isBuffering = false;
    state.isPlaying = true;
    setStatus("");
    updatePlayButtonUi();
    syncMediaSession();
  } catch (_) {
    fallbackOrStop(triedCount);
  }
}

function fallbackOrStop(triedCount) {
  destroyHls();
  if (triedCount + 1 < STREAM_SOURCES.length) {
    const nextIdx = (state.sourceIdx + 1) % STREAM_SOURCES.length;
    setStatus(`Cambiando a ${STREAM_SOURCES[nextIdx].label}…`, false);
    startStream(nextIdx, triedCount + 1);
  } else {
    state.isBuffering = false;
    state.isPlaying = false;
    setStatus("No se pudo iniciar la señal. Toca Play o prueba otro canal.", true);
    updatePlayButtonUi();
  }
}

function stopStream() {
  destroyHls();
  audio.pause();
  audio.removeAttribute("src");
  audio.load();
  state.isPlaying = false;
  state.isBuffering = false;
  setStatus("");
  updatePlayButtonUi();
}

function togglePlay() {
  if (state.isPlaying || state.isBuffering) {
    stopStream();
  } else {
    startStream(state.sourceIdx, 0);
  }
}

function syncMediaSession() {
  if (!("mediaSession" in navigator)) return;
  const { title, artist, djName, artworkUrl } = state.metadata;
  const displayArtist = djName
    ? artist && artist !== STATION.name
      ? `En vivo: ${djName} • ${artist}`
      : `En vivo: ${djName}`
    : artist;

  try {
    navigator.mediaSession.metadata = new MediaMetadata({
      title: title || STATION.name,
      artist: displayArtist || STATION.slogan,
      album: STATION.name,
      artwork: artworkUrl
        ? [{ src: artworkUrl, sizes: "600x600", type: "image/jpeg" }]
        : [],
    });
    navigator.mediaSession.playbackState = state.isPlaying ? "playing" : "paused";
    navigator.mediaSession.setActionHandler("play", () => startStream(state.sourceIdx, 0));
    navigator.mediaSession.setActionHandler("pause", stopStream);
    navigator.mediaSession.setActionHandler("stop", stopStream);
  } catch (_) {
    // ignore unsupported mediaSession fields
  }
}

async function resolveArtwork(searchQuery) {
  const key = (searchQuery || "").trim().toLowerCase();
  if (key.length < 3 || key === STATION.name.toLowerCase()) return null;

  const cached = state.artworkCache.get(key);
  if (cached && cached.expiresAt > Date.now()) return cached.url;

  try {
    const res = await fetch(
      `https://itunes.apple.com/search?term=${encodeURIComponent(searchQuery)}&media=music&entity=song&limit=3`
    );
    if (!res.ok) return null;
    const data = await res.json();
    const raw = data?.results?.find((r) => r.artworkUrl100)?.artworkUrl100;
    const hd = raw ? raw.replace("100x100bb", "600x600bb").replace("100x100", "600x600") : null;
    if (state.artworkCache.size > 120) state.artworkCache.clear();
    state.artworkCache.set(key, {
      url: hd,
      expiresAt: Date.now() + (hd ? 6 * 3600 * 1000 : 15 * 60 * 1000),
    });
    return hd;
  } catch (_) {
    return null;
  }
}

function updateMetadataUi(trackChanged) {
  const { title, artist, nextLine, djName, artworkUrl, isOnline } = state.metadata;

  if (el.trackTitle) el.trackTitle.textContent = title;
  if (el.trackArtist) el.trackArtist.textContent = artist;

  if (el.liveChipText) {
    el.liveChipText.textContent = djName
      ? `EN CABINA • ${djName}`
      : isOnline
        ? "EN EL AIRE • 24/7"
        : "FUERA DEL AIRE";
  }

  if (el.djBanner && el.djName) {
    if (djName) {
      el.djBanner.hidden = false;
      el.djName.textContent = djName;
    } else {
      el.djBanner.hidden = true;
    }
  }

  if (el.nextUp && el.nextUpText) {
    if (nextLine) {
      el.nextUp.hidden = false;
      el.nextUpText.textContent = nextLine;
    } else {
      el.nextUp.hidden = true;
    }
  }

  if (el.artworkImg && el.artworkFallback) {
    if (artworkUrl) {
      el.artworkImg.src = artworkUrl;
      el.artworkImg.alt = `Carátula de ${title}`;
      el.artworkImg.hidden = false;
      el.artworkFallback.hidden = true;
    } else {
      el.artworkImg.hidden = true;
      el.artworkFallback.hidden = false;
    }
  }

  if (el.whatsappBtn) {
    const songLine = artist !== STATION.name ? `${title} — ${artist}` : title;
    const greeting =
      title && title !== STATION.name
        ? `¡Hola Bahía Radio Online! Estoy escuchando "${songLine}" y quiero enviar un saludo a cabina:`
        : "¡Hola Bahía Radio Online! Les escribo para enviar un saludo a cabina:";
    el.whatsappBtn.href = `${STATION.whatsappBase}?text=${encodeURIComponent(greeting)}`;
  }

  if (trackChanged && el.liveAnnouncer && title !== STATION.name) {
    el.liveAnnouncer.textContent = `Sonando ahora: ${title}, de ${artist}.`;
  }

  updateWaveformProgress();
  syncMediaSession();
}

async function pollNowPlaying() {
  try {
    const res = await fetch(STATION.nowPlayingApi, { cache: "no-store" });
    if (!res.ok) return;
    const data = await res.json();
    const parsed = parseTrack(data.suena);
    const nextParsed = parseTrack(data.siguiente);
    const prevRaw = state.metadata.raw;
    const newRaw = parsed?.raw || "";
    const trackChanged = Boolean(newRaw && newRaw !== prevRaw);

    state.metadata = {
      isOnline: data.al_aire !== false,
      title: parsed?.title || STATION.name,
      artist: parsed?.artist || STATION.slogan,
      nextLine: nextParsed?.displayLine || "",
      djName: (data.locutor || "").trim(),
      elapsed: Number.isFinite(data.transcurrido) ? Math.max(0, data.transcurrido) : 0,
      duration: Number.isFinite(data.duracion) ? Math.max(0, data.duracion) : 0,
      fetchedAt: Date.now(),
      artworkUrl: trackChanged ? null : state.metadata.artworkUrl,
      raw: newRaw,
    };

    updateMetadataUi(trackChanged);

    if (parsed && (!state.metadata.artworkUrl || trackChanged)) {
      const art = await resolveArtwork(parsed.searchQuery);
      if (art && state.metadata.raw === newRaw) {
        state.metadata.artworkUrl = art;
        updateMetadataUi(false);
      }
    }
  } catch (_) {
    // keep previous metadata quietly
  } finally {
    const nextDelay = document.hidden ? 45000 : 10000;
    clearTimeout(state.pollTimerId);
    state.pollTimerId = setTimeout(pollNowPlaying, nextDelay);
  }
}

async function fetchLatestRelease() {
  try {
    const res = await fetch(STATION.githubReleaseApi, {
      headers: { Accept: "application/vnd.github+json" },
    });
    if (!res.ok) return;
    const data = await res.json();
    const apk = (data.assets || []).find((a) => (a.name || "").toLowerCase().endsWith(".apk"));
    if (data.tag_name) state.release.tagName = data.tag_name;
    if (apk?.browser_download_url) state.release.apkUrl = apk.browser_download_url;
    if (apk?.size) {
      state.release.sizeLabel = `${(apk.size / (1024 * 1024)).toFixed(1)} MB`;
    }
  } catch (_) {
    // keep defaults
  }

  if (el.apkVersionBadge) {
    el.apkVersionBadge.textContent = `APP OFICIAL ANDROID • ${state.release.tagName} • ${state.release.sizeLabel}`;
  }
  if (el.apkDownloadTop) {
    el.apkDownloadTop.href = state.release.apkUrl;
  }
  if (el.apkDownloadMain) {
    el.apkDownloadMain.href = state.release.apkUrl;
    const labelSpan = el.apkDownloadMain.querySelector("[data-apk-label]");
    if (labelSpan) {
      labelSpan.textContent = `Descargar App Android (${state.release.tagName})`;
    }
  }
}

function setupOpenInAppFallback() {
  if (!el.openAppBtn) return;
  const isAndroid = /Android/i.test(navigator.userAgent || "");
  if (!isAndroid) {
    el.openAppBtn.hidden = true;
    return;
  }
  const route = document.body.dataset.route || "envivo";
  const path = route === "pedir" ? "bahia-radio-online/pedir" : "bahia-radio-online/envivo";
  const fallback = encodeURIComponent(state.release.apkUrl || STATION.githubReleasesUrl);
  el.openAppBtn.href = `intent://stevenaov.github.io/${path}#Intent;scheme=https;package=${STATION.packageName};S.browser_fallback_url=${fallback};end`;
  el.openAppBtn.hidden = false;
}

async function handleShare() {
  const { title, artist } = state.metadata;
  const song = title !== STATION.name ? `"${title} — ${artist}"` : STATION.name;
  const text = `Escucha ${song} en vivo por ${STATION.name} — ${STATION.slogan}:`;
  const url = STATION.smartLiveUrl;

  if (navigator.share) {
    try {
      await navigator.share({ title: STATION.name, text, url });
      return;
    } catch (_) {
      // user cancelled or unavailable, fall through to clipboard
    }
  }

  try {
    await navigator.clipboard.writeText(`${text} ${url}`);
    if (el.shareToast) {
      el.shareToast.textContent = "Enlace copiado. Compártelo en WhatsApp o tus estados.";
      setTimeout(() => {
        if (el.shareToast) el.shareToast.textContent = "";
      }, 3600);
    }
  } catch (_) {
    if (el.shareToast) {
      el.shareToast.textContent = url;
    }
  }
}

function bindEvents() {
  el.playBtn?.addEventListener("click", togglePlay);
  el.reconnectBtn?.addEventListener("click", () => startStream(0, 0));

  el.muteBtn?.addEventListener("click", () => {
    state.isMuted = !state.isMuted;
    audio.volume = state.isMuted ? 0 : state.volume;
    if (el.volumeSlider) el.volumeSlider.value = String(state.isMuted ? 0 : state.volume);
    updateMuteUi();
  });

  el.volumeSlider?.addEventListener("input", (e) => {
    const val = Math.max(0, Math.min(1, Number(e.target.value)));
    state.volume = val;
    state.isMuted = val === 0;
    audio.volume = val;
    updateMuteUi();
  });

  el.channelButtons.forEach((btn) => {
    btn.addEventListener("click", () => {
      const idx = STREAM_SOURCES.findIndex((s) => s.id === btn.dataset.channel);
      if (idx >= 0) {
        state.sourceIdx = idx;
        updatePlayButtonUi();
        if (state.isPlaying || state.isBuffering) {
          startStream(idx, 0);
        }
      }
    });
  });

  el.shareBtn?.addEventListener("click", handleShare);

  audio.addEventListener("playing", () => {
    state.isBuffering = false;
    state.isPlaying = true;
    setStatus("");
    updatePlayButtonUi();
    syncMediaSession();
  });

  audio.addEventListener("waiting", () => {
    if (state.isPlaying) {
      state.isBuffering = true;
      updatePlayButtonUi();
    }
  });

  audio.addEventListener("error", () => {
    if (state.isPlaying || state.isBuffering) {
      fallbackOrStop(0);
    }
  });

  window.addEventListener("online", () => {
    if (state.isPlaying || state.isBuffering) {
      setStatus("Conexión recuperada, reconectando señal…", false);
      startStream(0, 0);
    }
  });

  document.addEventListener("visibilitychange", () => {
    if (!document.hidden) {
      pollNowPlaying();
    }
  });

  window.addEventListener("keydown", (e) => {
    if (
      e.code === "Space" &&
      document.activeElement &&
      !["INPUT", "TEXTAREA", "BUTTON", "A"].includes(document.activeElement.tagName)
    ) {
      e.preventDefault();
      togglePlay();
    }
  });
}

document.addEventListener("DOMContentLoaded", () => {
  initDomRefs();
  buildWaveform();
  updatePlayButtonUi();
  updateMuteUi();
  bindEvents();
  setupOpenInAppFallback();
  pollNowPlaying();
  fetchLatestRelease().then(setupOpenInAppFallback);
  setInterval(updateWaveformProgress, 1000);
});
