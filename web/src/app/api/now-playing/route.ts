import { NextResponse } from "next/server";
import { NowPlayingPayload, STATION } from "@/lib/station";
import { parseTrack } from "@/lib/track-parser";

interface RawSonandoResponse {
  suena?: string;
  siguiente?: string;
  al_aire?: boolean;
  locutor?: string;
  transcurrido?: number;
  duracion?: number;
}

interface ItunesSearchResult {
  results?: Array<{
    artworkUrl100?: string;
    trackName?: string;
    artistName?: string;
  }>;
}

// Lightweight in-memory artwork cache so repeated polls don't hammer iTunes
const artworkCache = new Map<string, { url: string | null; expiresAt: number }>();

async function resolveArtworkUrl(searchQuery: string): Promise<string | null> {
  const key = searchQuery.trim().toLowerCase();
  if (!key || key === STATION.name.toLowerCase()) return null;

  const cached = artworkCache.get(key);
  if (cached && cached.expiresAt > Date.now()) {
    return cached.url;
  }

  try {
    const url = `https://itunes.apple.com/search?term=${encodeURIComponent(searchQuery)}&entity=song&limit=3`;
    const res = await fetch(url, {
      signal: AbortSignal.timeout(3500),
      headers: { Accept: "application/json" },
      next: { revalidate: 3600 },
    });
    if (!res.ok) return null;
    const data = (await res.json()) as ItunesSearchResult;
    const rawArt = data.results?.find((r) => r.artworkUrl100)?.artworkUrl100;
    const hdArt = rawArt ? rawArt.replace("100x100bb", "600x600bb") : null;

    if (artworkCache.size > 150) artworkCache.clear();
    artworkCache.set(key, { url: hdArt, expiresAt: Date.now() + 1000 * 60 * 60 * 6 });
    return hdArt;
  } catch {
    return null;
  }
}

export async function GET() {
  try {
    const res = await fetch(STATION.nowPlayingApiUrl, {
      signal: AbortSignal.timeout(5000),
      cache: "no-store",
      headers: {
        Accept: "application/json",
        "User-Agent": "BahiaRadioOnlineWeb/1.4",
      },
    });

    if (!res.ok) {
      throw new Error(`Station API responded ${res.status}`);
    }

    const raw = (await res.json()) as RawSonandoResponse;
    const currentTrack = parseTrack(raw.suena);
    const nextTrack = parseTrack(raw.siguiente);
    const artworkUrl = currentTrack
      ? await resolveArtworkUrl(currentTrack.searchQuery)
      : null;

    const payload: NowPlayingPayload = {
      isOnline: raw.al_aire ?? true,
      currentTrack,
      nextTrack,
      djName: (raw.locutor ?? "").trim(),
      elapsedSeconds: Number.isFinite(raw.transcurrido) ? Math.max(0, Number(raw.transcurrido)) : 0,
      durationSeconds: Number.isFinite(raw.duracion) ? Math.max(0, Number(raw.duracion)) : 0,
      artworkUrl,
      fetchedAtMs: Date.now(),
    };

    return NextResponse.json(payload, {
      headers: {
        "Cache-Control": "public, s-maxage=8, stale-while-revalidate=15",
      },
    });
  } catch {
    const fallback: NowPlayingPayload = {
      isOnline: true,
      currentTrack: null,
      nextTrack: null,
      djName: "",
      elapsedSeconds: 0,
      durationSeconds: 0,
      artworkUrl: null,
      fetchedAtMs: Date.now(),
    };
    return NextResponse.json(fallback, { status: 200 });
  }
}
