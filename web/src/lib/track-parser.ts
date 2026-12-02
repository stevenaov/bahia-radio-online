import { ParsedTrack, STATION } from "./station";

const CLEANUP_REGEX =
  /\s*[\(\[]\s*(official\s*(music\s*)?video|video\s*oficial|audio\s*oficial|lyric\s*video|lyrics|letra|hd|hq|4k|live|en\s*vivo|remaster(ed)?|remix|explicit|clean)\s*[\)\]]/gi;

const EXTENSION_REGEX = /\.(mp3|wav|flac|m4a|aac|ogg)$/i;

export function decodeHtmlEntities(input: string): string {
  return input
    .replace(/&amp;/g, "&")
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;/g, "'")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&nbsp;/g, " ")
    .replace(/&#(\d+);/g, (_, num) => String.fromCharCode(Number(num)))
    .replace(/\s+/g, " ")
    .trim();
}

export function parseTrack(rawInput: string | null | undefined): ParsedTrack | null {
  if (!rawInput) return null;
  const cleaned = decodeHtmlEntities(rawInput)
    .replace(EXTENSION_REGEX, "")
    .replace(CLEANUP_REGEX, "")
    .replace(/_/g, " ")
    .replace(/\s+/g, " ")
    .trim();

  if (!cleaned) return null;

  const separators = [" - ", " — ", " – ", " | "];
  for (const sep of separators) {
    const idx = cleaned.indexOf(sep);
    if (idx > 0 && idx < cleaned.length - sep.length) {
      const left = cleaned.slice(0, idx).trim();
      const right = cleaned.slice(idx + sep.length).trim();
      if (left && right) {
        const artist = left;
        const title = right;
        return {
          raw: cleaned,
          title,
          artist,
          searchQuery: `${artist} ${title}`,
          displayLine: `${title} — ${artist}`,
        };
      }
    }
  }

  return {
    raw: cleaned,
    title: cleaned,
    artist: STATION.name,
    searchQuery: cleaned,
    displayLine: cleaned,
  };
}

export function parseHistoryWidgetHtml(html: string): {
  index: number;
  title: string;
  artist: string;
  raw: string;
}[] {
  const results: { index: number; title: string; artist: string; raw: string }[] = [];
  const seen = new Set<string>();

  // Match list items or table cells from Broadcast One history widget
  const liRegex = /<li[^>]*>([\s\S]*?)<\/li>/gi;
  let match: RegExpExecArray | null;
  while ((match = liRegex.exec(html)) !== null) {
    const text = decodeHtmlEntities(match[1].replace(/<[^>]+>/g, " "));
    if (!text || text.length < 3) continue;
    // Strip leading timestamp if present (e.g. "17:42 Artist - Title")
    const withoutTime = text.replace(/^\d{1,2}:\d{2}(:\d{2})?\s*[-•|]?\s*/, "").trim();
    const parsed = parseTrack(withoutTime);
    if (!parsed) continue;
    const key = parsed.raw.toLowerCase();
    if (seen.has(key)) continue;
    seen.add(key);
    results.push({
      index: results.length,
      title: parsed.title,
      artist: parsed.artist,
      raw: parsed.raw,
    });
    if (results.length >= 12) break;
  }

  if (results.length > 0) return results;

  // Fallback for <div> or <p> line items if Broadcast One changes markup
  const blockRegex = /<(?:div|p|span)[^>]*class="[^"]*(?:cancion|track|tema|historial-item)[^"]*"[^>]*>([\s\S]*?)<\/(?:div|p|span)>/gi;
  while ((match = blockRegex.exec(html)) !== null) {
    const text = decodeHtmlEntities(match[1].replace(/<[^>]+>/g, " "));
    const parsed = parseTrack(text);
    if (!parsed) continue;
    const key = parsed.raw.toLowerCase();
    if (seen.has(key)) continue;
    seen.add(key);
    results.push({
      index: results.length,
      title: parsed.title,
      artist: parsed.artist,
      raw: parsed.raw,
    });
    if (results.length >= 12) break;
  }

  return results;
}
