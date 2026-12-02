import { NextResponse } from "next/server";
import { LatestReleasePayload, STATION } from "@/lib/station";

interface GitHubAsset {
  name?: string;
  browser_download_url?: string;
  size?: number;
}

interface GitHubReleaseResponse {
  tag_name?: string;
  name?: string;
  body?: string;
  published_at?: string;
  html_url?: string;
  assets?: GitHubAsset[];
}

function parseReleaseNotes(body?: string): string[] {
  if (!body) return [];
  return body
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line.length > 0 && !line.startsWith("#"))
    .map((line) => line.replace(/^[-*•]\s*/, "").replace(/\*\*(.*?)\*\*/g, "$1").trim())
    .filter((line) => line.length > 4)
    .slice(0, 5);
}

export async function GET() {
  try {
    const res = await fetch(STATION.githubLatestReleaseApi, {
      signal: AbortSignal.timeout(5500),
      headers: {
        Accept: "application/vnd.github+json",
        "User-Agent": "BahiaRadioOnlineWeb/1.4",
      },
      next: { revalidate: 300 },
    });

    if (!res.ok) {
      throw new Error(`GitHub API responded ${res.status}`);
    }

    const data = (await res.json()) as GitHubReleaseResponse;
    const apkAsset = data.assets?.find((a) =>
      a.name?.toLowerCase().endsWith(".apk"),
    );

    const tagName = data.tag_name ?? "v1.4.0";
    const version = tagName.replace(/^v/i, "");

    const payload: LatestReleasePayload = {
      tagName,
      version,
      title: data.name?.trim() || `Bahía Radio Online ${tagName}`,
      publishedAt: data.published_at ?? null,
      notes: parseReleaseNotes(data.body),
      apkName: apkAsset?.name ?? null,
      apkDownloadUrl: apkAsset?.browser_download_url ?? STATION.githubReleasesUrl,
      apkSizeBytes: typeof apkAsset?.size === "number" ? apkAsset.size : null,
      htmlUrl: data.html_url ?? STATION.githubReleasesUrl,
      fromGitHub: true,
    };

    return NextResponse.json(payload, {
      headers: {
        "Cache-Control": "public, s-maxage=300, stale-while-revalidate=600",
      },
    });
  } catch {
    const fallback: LatestReleasePayload = {
      tagName: "v1.4.0",
      version: "1.4.0",
      title: "Bahía Radio Online v1.4.0",
      publishedAt: null,
      notes: [
        "Aviso de locutor en vivo en cabina con notificación opcional.",
        "Reproducción 24/7 con reconexión automática y temporizador.",
        "Diseño nativo fluido con actualizaciones automáticas dentro de la app.",
      ],
      apkName: "BahiaRadioOnline-v1.4.0.apk",
      apkDownloadUrl: STATION.githubReleasesUrl,
      apkSizeBytes: null,
      htmlUrl: STATION.githubReleasesUrl,
      fromGitHub: false,
    };

    return NextResponse.json(fallback, { status: 200 });
  }
}
