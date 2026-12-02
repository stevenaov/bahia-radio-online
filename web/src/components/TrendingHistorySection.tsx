"use client";

import React, { useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { ArrowUpRight, Music2 } from "lucide-react";
import { WhatsAppIcon } from "./BrandIcons";
import { useRadio } from "./RadioProvider";
import { buildWhatsAppGreetingUrl, STATION } from "@/lib/station";

export function TrendingHistorySection() {
  const { history, nowPlaying, isPlaying } = useRadio();
  const [hoveredIdx, setHoveredIdx] = useState<number | null>(null);
  const [showAll, setShowAll] = useState(false);

  const visibleTracks = showAll ? history.slice(0, 10) : history.slice(0, 5);
  const currentNorm = (nowPlaying.currentTrack?.title ?? "").toLowerCase();

  return (
    <section
      id="historial"
      className="scroll-mt-20 border-t border-[var(--rule)] bg-[var(--bg)] py-20 sm:py-28"
    >
      <div className="mx-auto grid max-w-7xl grid-cols-1 gap-10 px-5 sm:px-8 lg:grid-cols-12">
        {/* Left Sticky Headline */}
        <div className="lg:col-span-4">
          <div className="lg:sticky lg:top-28">
            <span className="font-mono-data text-xs tracking-widest text-[var(--orange-bright)] uppercase">
              EN DIRECTO · CABINA
            </span>
            <h2 className="font-display mt-3 text-[clamp(2.2rem,4.4vw,3.6rem)] leading-[1.0] font-extrabold tracking-[-0.03em] text-[var(--ink)]">
              Lo último que
              <br />
              sonó al aire
            </h2>
            <p className="mt-4 max-w-xs text-sm leading-relaxed text-[var(--ink-muted)] sm:text-base">
              Actualizado automáticamente desde la transmisión real de Bahía Radio Online. Pasa el
              cursor por cualquier canción para saludar a cabina.
            </p>

            <a
              href={STATION.requestSongUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="pill-lift mt-6 inline-flex items-center gap-2 rounded-full border border-white/20 bg-[var(--bg-elevated)] px-5 py-2.5 text-sm font-semibold text-[var(--ink)] hover:border-[var(--orange)]"
            >
              <Music2 className="h-4 w-4 text-[var(--orange-bright)]" aria-hidden="true" />
              Pedir una canción
              <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
            </a>
          </div>
        </div>

        {/* Right Interactive Track List with Tilted Hover Preview Card (frame 00:08 signature!) */}
        <div className="lg:col-span-8">
          <div className="divide-y divide-[var(--rule)] border-y border-[var(--rule)]">
            {visibleTracks.length === 0 ? (
              <div className="py-12 text-base text-[var(--ink-muted)]">
                Sincronizando el historial en vivo de Bahía Radio Online…
              </div>
            ) : (
              visibleTracks.map((track, idx) => {
                const isHovered = hoveredIdx === idx;
                const isCurrent =
                  idx === 0 &&
                  currentNorm.length > 0 &&
                  track.title.toLowerCase().includes(currentNorm.slice(0, 14));
                const waHref = buildWhatsAppGreetingUrl(`${track.title} — ${track.artist}`);

                return (
                  <div
                    key={`${track.raw}-${idx}`}
                    onMouseEnter={() => setHoveredIdx(idx)}
                    onMouseLeave={() => setHoveredIdx(null)}
                    className="group relative py-6 transition-colors"
                  >
                    <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
                      <div className="min-w-0 sm:w-[44%]">
                        <div className="flex items-center gap-2.5">
                          <span className="font-mono-data text-xs text-[var(--ink-muted)]">
                            {String(idx + 1).padStart(2, "0")}
                          </span>
                          {isCurrent && (
                            <span className="rounded-full bg-[var(--orange)]/20 px-2 py-0.5 font-mono-data text-[10px] font-semibold text-[var(--orange-bright)] uppercase">
                              {isPlaying ? "Sonando" : "Al aire"}
                            </span>
                          )}
                        </div>
                        <h3 className="font-display mt-1 truncate text-xl font-bold text-[var(--ink)] transition-colors group-hover:text-[var(--orange-bright)] sm:text-2xl">
                          {track.title}
                        </h3>
                        <p className="mt-0.5 truncate text-sm text-[var(--ink-muted)]">
                          {track.artist}
                        </p>
                      </div>

                      <div className="flex items-center justify-between gap-4 sm:w-[52%] sm:justify-end">
                        <p className="hidden text-sm text-[var(--ink-muted)] md:block">
                          {isCurrent
                            ? "Transmitiéndose ahora mismo en Bahía Radio Online."
                            : "Reproducida recientemente en nuestra programación continua."}
                        </p>

                        <a
                          href={waHref}
                          target="_blank"
                          rel="noopener noreferrer"
                          aria-label={`Enviar saludo por WhatsApp por ${track.title}`}
                          className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-white/15 text-[var(--ink)] transition-colors hover:border-[var(--orange)] hover:bg-[var(--orange)] hover:text-white"
                        >
                          <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
                        </a>
                      </div>
                    </div>

                    {/* Signature Floating Tilted Preview Card on Hover (Desktop) */}
                    <AnimatePresence>
                      {isHovered && (
                        <motion.div
                          initial={{ opacity: 0, scale: 0.9, rotate: -4, y: 12 }}
                          animate={{ opacity: 1, scale: 1, rotate: -2, y: 0 }}
                          exit={{ opacity: 0, scale: 0.92, y: 8 }}
                          transition={{ type: "spring", stiffness: 320, damping: 26 }}
                          className="pointer-events-auto absolute top-1/2 right-16 z-30 hidden w-60 -translate-y-1/2 overflow-hidden rounded-2xl border border-white/20 bg-gradient-to-br from-[#F45D22] via-[#FF9966] to-[#2CA8FF] p-4 text-[#1A0F0D] shadow-[0_24px_60px_-10px_rgba(0,0,0,0.75)] lg:block"
                        >
                          <span className="font-mono-data block text-[10px] font-semibold uppercase opacity-80">
                            {isCurrent ? "En vivo ahora" : `Pista #${idx + 1}`}
                          </span>
                          <p className="font-display mt-1 line-clamp-2 text-base leading-tight font-extrabold">
                            {track.title}
                          </p>
                          <p className="mt-0.5 truncate text-xs font-medium opacity-80">
                            {track.artist}
                          </p>
                          <a
                            href={waHref}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="mt-3 inline-flex w-full items-center justify-center gap-1.5 rounded-full bg-[#1A0F0D] px-3 py-1.5 text-xs font-semibold text-white transition-colors hover:bg-black"
                          >
                            <WhatsAppIcon className="h-3.5 w-3.5" />
                            Saludar por WhatsApp
                          </a>
                        </motion.div>
                      )}
                    </AnimatePresence>
                  </div>
                );
              })
            )}
          </div>

          {history.length > 5 && (
            <div className="mt-5 flex justify-end">
              <button
                type="button"
                onClick={() => setShowAll((v) => !v)}
                className="inline-flex cursor-pointer items-center gap-1.5 text-sm font-semibold text-[var(--orange-bright)] transition-colors hover:text-[var(--ink)]"
              >
                <span>{showAll ? "Ver menos canciones" : "Ver más del historial"}</span>
                <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
              </button>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
