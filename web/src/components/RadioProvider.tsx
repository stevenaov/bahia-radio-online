"use client";

import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import {
  HistoryTrackItem,
  LatestReleasePayload,
  NowPlayingPayload,
  STREAM_SOURCES,
  StreamSourceId,
  StreamSourceOption,
} from "@/lib/station";

interface RadioContextValue {
  isPlaying: boolean;
  isBuffering: boolean;
  errorMessage: string | null;
  volume: number;
  isMuted: boolean;
  activeSource: StreamSourceOption;
  nowPlaying: NowPlayingPayload;
  elapsedSeconds: number;
  history: HistoryTrackItem[];
  release: LatestReleasePayload;
  togglePlay: () => void;
  selectSource: (sourceId: StreamSourceId, autoPlay?: boolean) => void;
  setVolume: (vol: number) => void;
  toggleMute: () => void;
}

const DEFAULT_NOW_PLAYING: NowPlayingPayload = {
  isOnline: true,
  currentTrack: null,
  nextTrack: null,
  djName: "",
  elapsedSeconds: 0,
  durationSeconds: 0,
  artworkUrl: null,
  fetchedAtMs: 0,
};

const DEFAULT_RELEASE: LatestReleasePayload = {
  tagName: "v1.4.0",
  version: "1.4.0",
  title: "Bahía Radio Online v1.4.0",
  publishedAt: null,
  notes: [
    "Aviso de locutor en vivo en cabina con notificación opcional.",
    "Sección «Acerca de» con enlaces directos a la web oficial y GitHub.",
    "Reproducción 24/7 con reconexión automática, favoritas y temporizador.",
  ],
  apkName: "BahiaRadioOnline-v1.4.0.apk",
  apkDownloadUrl: "https://github.com/stevenaov/bahia-radio-online/releases/latest",
  apkSizeBytes: null,
  htmlUrl: "https://github.com/stevenaov/bahia-radio-online/releases/latest",
  fromGitHub: false,
};

const RadioContext = createContext<RadioContextValue | null>(null);

export function RadioProvider({
  children,
  initialNowPlaying,
  initialHistory,
  initialRelease,
}: {
  children: React.ReactNode;
  initialNowPlaying?: NowPlayingPayload;
  initialHistory?: HistoryTrackItem[];
  initialRelease?: LatestReleasePayload;
}) {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  const hlsRef = useRef<any>(null);
  const connectTimeoutRef = useRef<number | null>(null);

  const [isPlaying, setIsPlaying] = useState(false);
  const [isBuffering, setIsBuffering] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [volume, setVolumeState] = useState(0.9);
  const [isMuted, setIsMuted] = useState(false);
  const [sourceId, setSourceId] = useState<StreamSourceId>("direct");

  const [nowPlaying, setNowPlaying] = useState<NowPlayingPayload>(
    initialNowPlaying ?? DEFAULT_NOW_PLAYING,
  );
  const [history, setHistory] = useState<HistoryTrackItem[]>(initialHistory ?? []);
  const [release, setRelease] = useState<LatestReleasePayload>(
    initialRelease ?? DEFAULT_RELEASE,
  );
  const [nowMs, setNowMs] = useState<number>(() => Date.now());

  const activeSource = useMemo(
    () => STREAM_SOURCES.find((s) => s.id === sourceId) ?? STREAM_SOURCES[0],
    [sourceId],
  );

  const clearConnectTimeout = useCallback(() => {
    if (connectTimeoutRef.current !== null) {
      window.clearTimeout(connectTimeoutRef.current);
      connectTimeoutRef.current = null;
    }
  }, []);

  const destroyHls = useCallback(() => {
    clearConnectTimeout();
    if (hlsRef.current) {
      try {
        hlsRef.current.destroy();
      } catch {
        // ignore cleanup error
      }
      hlsRef.current = null;
    }
  }, [clearConnectTimeout]);

  const startPlaybackWithSource = useCallback(
    async (source: StreamSourceOption, triedFallback = false) => {
      const audio = audioRef.current;
      if (!audio) return;

      setIsBuffering(true);
      setErrorMessage(null);
      destroyHls();

      connectTimeoutRef.current = window.setTimeout(() => {
        if (audioRef.current && audioRef.current.paused) {
          setIsBuffering(false);
          setIsPlaying(false);
          setErrorMessage("La señal tardó en responder. Intenta de nuevo o cambia de canal en el dial.");
        }
      }, 9_000);

      try {
        audio.pause();
        audio.removeAttribute("src");
        audio.load();
        audio.volume = isMuted ? 0 : volume;

        if (source.isHls) {
          const canNativeHls = audio.canPlayType("application/vnd.apple.mpegurl") !== "";
          if (canNativeHls) {
            audio.src = source.url;
          } else {
            const HlsModule = await import("hls.js");
            const Hls = HlsModule.default;
            if (Hls.isSupported()) {
              const hls = new Hls({
                enableWorker: true,
                lowLatencyMode: true,
              });
              hlsRef.current = hls;
              hls.loadSource(source.url);
              hls.attachMedia(audio);
              await new Promise<void>((resolve, reject) => {
                const guard = window.setTimeout(() => reject(new Error("HLS timeout")), 6_500);
                hls.on(Hls.Events.MANIFEST_PARSED, () => {
                  window.clearTimeout(guard);
                  resolve();
                });
                hls.on(Hls.Events.ERROR, (_evt, data) => {
                  if (data.fatal) {
                    window.clearTimeout(guard);
                    reject(new Error("HLS fatal error"));
                  }
                });
              });
            } else {
              throw new Error("HLS no soportado");
            }
          }
        } else {
          // Cache-busting query ensures live edge on reconnect
          audio.src = `${source.url}?t=${Date.now()}`;
        }

        await audio.play();
        clearConnectTimeout();
        setIsPlaying(true);
        setIsBuffering(false);
        setErrorMessage(null);
      } catch {
        clearConnectTimeout();
        if (!triedFallback) {
          const currentIdx = STREAM_SOURCES.findIndex((s) => s.id === source.id);
          const next = STREAM_SOURCES[(currentIdx + 1) % STREAM_SOURCES.length];
          if (next && next.id !== source.id) {
            setSourceId(next.id);
            await startPlaybackWithSource(next, true);
            return;
          }
        }
        setIsPlaying(false);
        setIsBuffering(false);
        setErrorMessage("No se pudo conectar la señal. Prueba cambiar de canal en el dial.");
      }
    },
    [clearConnectTimeout, destroyHls, isMuted, volume],
  );

  const togglePlay = useCallback(() => {
    const audio = audioRef.current;
    if (!audio) return;

    if (isPlaying || isBuffering) {
      destroyHls();
      audio.pause();
      audio.removeAttribute("src");
      audio.load();
      setIsPlaying(false);
      setIsBuffering(false);
      setErrorMessage(null);
    } else {
      void startPlaybackWithSource(activeSource);
    }
  }, [activeSource, destroyHls, isBuffering, isPlaying, startPlaybackWithSource]);

  const selectSource = useCallback(
    (nextId: StreamSourceId, autoPlay = true) => {
      const next = STREAM_SOURCES.find((s) => s.id === nextId) ?? STREAM_SOURCES[0];
      setSourceId(next.id);
      if (isPlaying || autoPlay) {
        void startPlaybackWithSource(next);
      }
    },
    [isPlaying, startPlaybackWithSource],
  );

  const setVolume = useCallback((vol: number) => {
    const clamped = Math.max(0, Math.min(1, vol));
    setVolumeState(clamped);
    setIsMuted(clamped === 0);
    if (audioRef.current) {
      audioRef.current.volume = clamped;
    }
  }, []);

  const toggleMute = useCallback(() => {
    setIsMuted((prev) => {
      const next = !prev;
      if (audioRef.current) {
        audioRef.current.volume = next ? 0 : volume;
      }
      return next;
    });
  }, [volume]);

  // Attach native audio element once (avoid crossOrigin="anonymous" so Icecast streams never hit CORS)
  useEffect(() => {
    const audio = new Audio();
    audio.preload = "none";
    audioRef.current = audio;

    const handleWaiting = () => setIsBuffering(true);
    const handlePlaying = () => {
      clearConnectTimeout();
      setIsBuffering(false);
      setIsPlaying(true);
    };
    const handlePause = () => {
      clearConnectTimeout();
      setIsPlaying(false);
      setIsBuffering(false);
    };
    const handleError = () => {
      clearConnectTimeout();
      setIsPlaying(false);
      setIsBuffering(false);
    };

    audio.addEventListener("waiting", handleWaiting);
    audio.addEventListener("playing", handlePlaying);
    audio.addEventListener("pause", handlePause);
    audio.addEventListener("error", handleError);

    return () => {
      destroyHls();
      audio.pause();
      audio.removeEventListener("waiting", handleWaiting);
      audio.removeEventListener("playing", handlePlaying);
      audio.removeEventListener("pause", handlePause);
      audio.removeEventListener("error", handleError);
      audioRef.current = null;
    };
  }, [clearConnectTimeout, destroyHls]);

  // Poll /api/now-playing every 12s
  useEffect(() => {
    let active = true;
    const poll = async () => {
      try {
        const res = await fetch("/api/now-playing", { cache: "no-store" });
        if (!res.ok) return;
        const data = (await res.json()) as NowPlayingPayload;
        if (active) setNowPlaying(data);
      } catch {
        // silent retry on next tick
      }
    };
    void poll();
    const id = window.setInterval(poll, 12_000);
    return () => {
      active = false;
      window.clearInterval(id);
    };
  }, []);

  // Poll /api/history every 40s
  useEffect(() => {
    let active = true;
    const poll = async () => {
      try {
        const res = await fetch("/api/history", { cache: "no-store" });
        if (!res.ok) return;
        const data = (await res.json()) as { tracks?: HistoryTrackItem[] };
        if (active && Array.isArray(data.tracks) && data.tracks.length > 0) {
          setHistory(data.tracks);
        }
      } catch {
        // silent
      }
    };
    void poll();
    const id = window.setInterval(poll, 40_000);
    return () => {
      active = false;
      window.clearInterval(id);
    };
  }, []);

  // Fetch /api/latest-release once on mount (in case SSR cache was stale)
  useEffect(() => {
    let active = true;
    const loadRelease = async () => {
      try {
        const res = await fetch("/api/latest-release");
        if (!res.ok) return;
        const data = (await res.json()) as LatestReleasePayload;
        if (active && data?.tagName) setRelease(data);
      } catch {
        // keep default / SSR release
      }
    };
    void loadRelease();
    return () => {
      active = false;
    };
  }, []);

  // 1s ticker for live track elapsed time
  useEffect(() => {
    const id = window.setInterval(() => setNowMs(Date.now()), 1_000);
    return () => window.clearInterval(id);
  }, []);

  const elapsedSeconds = useMemo(() => {
    if (nowPlaying.durationSeconds <= 0) return 0;
    const delta =
      nowPlaying.fetchedAtMs > 0
        ? Math.max(0, Math.floor((nowMs - nowPlaying.fetchedAtMs) / 1000))
        : 0;
    return Math.min(nowPlaying.durationSeconds, nowPlaying.elapsedSeconds + delta);
  }, [nowMs, nowPlaying]);

  const value = useMemo<RadioContextValue>(
    () => ({
      isPlaying,
      isBuffering,
      errorMessage,
      volume,
      isMuted,
      activeSource,
      nowPlaying,
      elapsedSeconds,
      history,
      release,
      togglePlay,
      selectSource,
      setVolume,
      toggleMute,
    }),
    [
      activeSource,
      elapsedSeconds,
      errorMessage,
      history,
      isBuffering,
      isMuted,
      isPlaying,
      nowPlaying,
      release,
      selectSource,
      setVolume,
      toggleMute,
      togglePlay,
      volume,
    ],
  );

  return <RadioContext.Provider value={value}>{children}</RadioContext.Provider>;
}

export function useRadio(): RadioContextValue {
  const ctx = useContext(RadioContext);
  if (!ctx) {
    throw new Error("useRadio must be used inside RadioProvider");
  }
  return ctx;
}
