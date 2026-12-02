import { NextResponse } from "next/server";
import { HistoryTrackItem, STATION } from "@/lib/station";
import { parseHistoryWidgetHtml } from "@/lib/track-parser";

export async function GET() {
  try {
    const res = await fetch(STATION.historyWidgetUrl, {
      signal: AbortSignal.timeout(5500),
      cache: "no-store",
      headers: {
        Accept: "text/html,application/xhtml+xml",
        "User-Agent": "BahiaRadioOnlineWeb/1.4",
      },
    });

    if (!res.ok) {
      throw new Error(`History widget responded ${res.status}`);
    }

    const html = await res.text();
    const tracks: HistoryTrackItem[] = parseHistoryWidgetHtml(html);

    return NextResponse.json(
      { tracks, fetchedAtMs: Date.now() },
      {
        headers: {
          "Cache-Control": "public, s-maxage=25, stale-while-revalidate=60",
        },
      },
    );
  } catch {
    return NextResponse.json(
      { tracks: [], fetchedAtMs: Date.now() },
      { status: 200 },
    );
  }
}
