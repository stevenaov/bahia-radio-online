export type StreamSourceId = "direct" | "hls" | "https";

export interface StreamSourceOption {
  id: StreamSourceId;
  label: string;
  shortLabel: string;
  dialMark: string;
  description: string;
  url: string;
  isHls: boolean;
}

export const STATION = {
  name: "Bahía Radio Online",
  shortName: "Bahía Radio",
  slogan: "Siempre contigo",
  bio: "El corazón musical y cultural de nuestra comunidad de oyentes que te acompaña en cada momento del día.",
  publicPageUrl: "https://services.forcelatinradio.com/radio/bahia-radio-online",
  requestSongUrl: "https://services.forcelatinradio.com/pedir/bahia-radio-online/",
  scheduleUrl: "https://services.forcelatinradio.com/radio/bahia-radio-online/programacion",
  whatsappUrl: "https://wa.me/593998849339",
  facebookUrl: "https://www.facebook.com/share/1CArSK2yKb/",
  nowPlayingApiUrl:
    "https://services.forcelatinradio.com/api/radios/bahia-radio-online/sonando",
  historyWidgetUrl:
    "https://services.forcelatinradio.com/radio/bahia-radio-online/widget/historial",
  githubOwner: "stevenaov",
  githubRepo: "bahia-radio-online",
  githubRepoUrl: "https://github.com/stevenaov/bahia-radio-online",
  githubReleasesUrl: "https://github.com/stevenaov/bahia-radio-online/releases/latest",
  githubLatestReleaseApi:
    "https://api.github.com/repos/stevenaov/bahia-radio-online/releases/latest",
} as const;

export const STREAM_SOURCES: StreamSourceOption[] = [
  {
    id: "direct",
    label: "Directo HD",
    shortLabel: "Directo :9532",
    dialMark: "95.3",
    description: "Señal principal directa en alta definición con baja latencia.",
    url: "https://services.forcelatinradio.com:9532/live",
    isHls: false,
  },
  {
    id: "hls",
    label: "HLS Adaptativo",
    shortLabel: "HLS M3U8",
    dialMark: "99.8",
    description: "Flujo segmentado ideal para redes móviles con señal variable.",
    url: "https://services.forcelatinradio.com/hls/bahia-radio-online/live.m3u8",
    isHls: true,
  },
  {
    id: "https",
    label: "HTTPS MP3",
    shortLabel: "Puerto 443",
    dialMark: "104.3",
    description: "Respaldo universal por puerto 443 para redes Wi-Fi con firewall.",
    url: "https://services.forcelatinradio.com/escuchar/bahia-radio-online/live",
    isHls: false,
  },
];

export function buildWhatsAppGreetingUrl(currentSong?: string | null): string {
  const message = currentSong?.trim()
    ? `¡Hola Bahía Radio Online! Estoy escuchando "${currentSong.trim()}" desde la web oficial y quiero enviar un saludo a cabina:`
    : "¡Hola Bahía Radio Online! Les escribo desde la web oficial para enviar un saludo a cabina:";
  return `${STATION.whatsappUrl}?text=${encodeURIComponent(message)}`;
}

export interface ParsedTrack {
  raw: string;
  title: string;
  artist: string;
  searchQuery: string;
  displayLine: string;
}

export interface NowPlayingPayload {
  isOnline: boolean;
  currentTrack: ParsedTrack | null;
  nextTrack: ParsedTrack | null;
  djName: string;
  elapsedSeconds: number;
  durationSeconds: number;
  artworkUrl: string | null;
  fetchedAtMs: number;
}

export interface HistoryTrackItem {
  index: number;
  title: string;
  artist: string;
  raw: string;
}

export interface LatestReleasePayload {
  tagName: string;
  version: string;
  title: string;
  publishedAt: string | null;
  notes: string[];
  apkName: string | null;
  apkDownloadUrl: string;
  apkSizeBytes: number | null;
  htmlUrl: string;
  fromGitHub: boolean;
}
