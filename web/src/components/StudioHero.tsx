"use client";

import React, { useRef } from "react";
import { motion, useScroll, useTransform } from "framer-motion";
import {
  ArrowUpRight,
  Loader2,
  Mic,
  Pause,
  Play,
  Volume2,
  VolumeX,
} from "lucide-react";
import { BahiaLogoMark } from "./BrandIcons";
import { useRadio } from "./RadioProvider";
import { STATION, STREAM_SOURCES } from "@/lib/station";

const EASE_OUT = [0.23, 1, 0.32, 1] as const;

function formatClock(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${mins}:${secs.toString().padStart(2, "0")}`;
}

export function StudioHero() {
  const {
    isPlaying,
    isBuffering,
    errorMessage,
    volume,
    isMuted,
    activeSource,
    nowPlaying,
    elapsedSeconds,
    release,
    togglePlay,
    selectSource,
    setVolume,
    toggleMute,
  } = useRadio();

  const heroRef = useRef<HTMLElement>(null);
  const { scrollYProgress } = useScroll({
    target: heroRef,
    offset: ["start start", "end start"],
  });
  const imageY = useTransform(scrollYProgress, [0, 1], ["0%", "10%"]);
  const cardY = useTransform(scrollYProgress, [0, 1], ["0px", "-28px"]);

  const currentTitle = nowPlaying.currentTrack?.title ?? STATION.name;
  const currentArtist = nowPlaying.currentTrack?.artist ?? STATION.slogan;
  const hasDuration = nowPlaying.durationSeconds > 0;
  const progressPct = hasDuration
    ? Math.min(100, Math.round((elapsedSeconds / nowPlaying.durationSeconds) * 100))
    : isPlaying
      ? 100
      : 0;

  return (
    <section
      id="en-vivo"
      ref={heroRef}
      className="relative overflow-hidden bg-[var(--bg)] pt-6 pb-16 sm:pt-10 sm:pb-24"
    >
      <div className="mx-auto max-w-7xl px-5 sm:px-8">
        {/* Monumental Poster Headline Row */}
        <div className="relative z-20">
          <motion.div
            initial={{ opacity: 0, y: 26 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.65, ease: EASE_OUT }}
            className="flex flex-col"
          >
            <h1 className="font-poster text-[clamp(3.3rem,10.2vw,8.8rem)] leading-[0.88] uppercase text-[var(--ink)]">
              <span className="block">ESCUCHA BAHÍA</span>
              <span className="flex flex-wrap items-center gap-x-5 gap-y-2">
                <span className="text-[var(--ink)]">RADIO</span>
                <span className="text-[var(--orange)]">EN VIVO!</span>
                {/* Punchy editorial side-note matching video's right-side statement */}
                <span className="font-display ml-auto hidden max-w-[260px] text-left text-base leading-tight font-bold tracking-tight text-[var(--sand)] normal-case lg:inline-block">
                  {nowPlaying.djName ? (
                    <span className="flex items-center gap-2 text-[#FF9B73]">
                      <Mic className="h-4 w-4 shrink-0" aria-hidden="true" />
                      En cabina ahora: {nowPlaying.djName}
                    </span>
                  ) : (
                    "CADA CANCIÓN Y CADA SALUDO TE ACOMPAÑA 24/7."
                  )}
                </span>
              </span>
            </h1>
          </motion.div>
        </div>

        {/* Panoramic Studio Banner with Parallax Host Art + Floating Live Card */}
        <motion.div
          initial={{ opacity: 0, y: 32, scale: 0.985 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          transition={{ duration: 0.75, delay: 0.12, ease: EASE_OUT }}
          className="relative mt-6 overflow-hidden rounded-[28px] border border-white/10 bg-[#241512] shadow-[0_36px_90px_-24px_rgba(0,0,0,0.75)] sm:mt-8 sm:rounded-[36px]"
        >
          {/* Full-bleed Editorial Studio Photo */}
          <div className="relative h-[270px] w-full overflow-hidden sm:h-[420px] lg:h-[540px]">
            <motion.div
              style={{ y: imageY }}
              className="absolute inset-0 -top-6 -bottom-6"
            >
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img
                src="/images/hero-booth.jpg"
                alt="Cabina en vivo de Bahía Radio Online"
                className="h-full w-full object-cover object-[center_20%]"
              />
            </motion.div>

            {/* Scrims for crisp editorial contrast on desktop bottom/left */}
            <div
              className="pointer-events-none absolute inset-0 bg-gradient-to-t from-[#1A0F0D]/90 via-[#1A0F0D]/20 to-transparent"
              aria-hidden="true"
            />
            <div
              className="pointer-events-none absolute inset-0 hidden bg-gradient-to-r from-[#1A0F0D]/72 via-transparent to-[#1A0F0D]/35 lg:block"
              aria-hidden="true"
            />

            {/* Top-left Live On-Air Pill inside banner */}
            <div className="absolute top-4 left-4 z-20 flex flex-wrap items-center gap-2 sm:top-6 sm:left-6">
              <span className="inline-flex items-center gap-2 rounded-full bg-[#1A0F0D]/80 px-3.5 py-1.5 text-xs font-semibold tracking-wider text-white uppercase backdrop-blur-md">
                <span
                  className={`h-2 w-2 rounded-full ${
                    nowPlaying.isOnline ? "bg-[var(--orange)]" : "bg-white/40"
                  }`}
                  aria-hidden="true"
                />
                {nowPlaying.djName
                  ? `EN CABINA · ${nowPlaying.djName}`
                  : nowPlaying.isOnline
                    ? "EN EL AIRE · 24/7"
                    : "SEÑAL EN PAUSA"}
              </span>

              <span className="font-mono-data hidden rounded-full bg-[#1A0F0D]/65 px-3 py-1.5 text-xs text-white/85 backdrop-blur-md sm:inline-flex">
                {activeSource.label}
              </span>
            </div>
          </div>

          {/* Content Overlay: Stacked cleanly below photo on mobile (keeps host face 100% clear) | Floating inside banner on desktop */}
          <div className="relative z-20 -mt-8 flex flex-col justify-between gap-5 p-4 sm:p-6 lg:absolute lg:inset-x-0 lg:bottom-0 lg:mt-0 lg:flex-row lg:items-end lg:p-8">
            {/* Left Manifesto + Signal Switcher */}
            <div className="order-2 max-w-md space-y-4 lg:order-1">
              <p className="text-sm leading-relaxed text-white/90 sm:text-base">
                {STATION.bio}
              </p>

              {/* Quick Signal Switcher */}
              <div
                role="radiogroup"
                aria-label="Cambiar fuente de audio en vivo"
                className="flex flex-wrap items-center gap-2"
              >
                {STREAM_SOURCES.map((src) => {
                  const selected = src.id === activeSource.id;
                  return (
                    <button
                      key={src.id}
                      type="button"
                      role="radio"
                      aria-checked={selected}
                      onClick={() => selectSource(src.id, isPlaying)}
                      className={`cursor-pointer rounded-full px-3 py-1.5 font-mono-data text-xs transition-colors ${
                        selected
                          ? "bg-[var(--orange)] font-semibold text-white"
                          : "bg-[#1A0F0D]/80 text-white/80 hover:bg-[#1A0F0D] hover:text-white"
                      }`}
                    >
                      {src.label}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Right: Signature Floating White Live Player Card (inspired by Whispr hero card) */}
            <motion.div
              style={{ y: cardY }}
              aria-live="polite"
              className="order-1 w-full rounded-[24px] bg-[#FFFDF9] p-4 text-[#1A0F0D] shadow-[0_24px_60px_-15px_rgba(0,0,0,0.6)] sm:p-5 lg:order-2 lg:max-w-[375px]"
            >
                <div className="flex items-center justify-between gap-3">
                  <div className="flex items-center gap-2.5 min-w-0">
                    {/* Live Album Cover or Official Bahia Logo */}
                    <div className="h-12 w-12 shrink-0 overflow-hidden rounded-xl bg-[#1A0F0D] shadow-sm">
                      {nowPlaying.artworkUrl ? (
                        /* eslint-disable-next-line @next/next/no-img-element */
                        <img
                          src={nowPlaying.artworkUrl}
                          alt={`Carátula de ${currentTitle}`}
                          className="h-full w-full object-cover"
                        />
                      ) : (
                        <div className="flex h-full w-full items-center justify-center">
                          <BahiaLogoMark className="h-7 w-7" color="#FFFFFF" />
                        </div>
                      )}
                    </div>
                    <div className="min-w-0">
                      <span className="font-mono-data block text-[11px] font-medium tracking-wider text-[#8C6E63] uppercase">
                        {isPlaying ? "Reproduciendo ahora" : "Sonando en cabina"}
                      </span>
                      <p className="truncate font-display text-base font-extrabold text-[#1A0F0D]">
                        {currentTitle}
                      </p>
                    </div>
                  </div>

                  {/* Signature Coral Action Circle */}
                  <button
                    type="button"
                    onClick={togglePlay}
                    aria-label={isPlaying ? "Pausar transmisión en vivo" : "Reproducir Bahía Radio Online"}
                    aria-pressed={isPlaying}
                    className="pill-lift flex h-12 w-12 shrink-0 cursor-pointer items-center justify-center rounded-full bg-[var(--orange)] text-white shadow-[0_10px_24px_-6px_rgba(244,93,34,0.65)] hover:bg-[var(--orange-bright)]"
                  >
                    {isBuffering ? (
                      <Loader2 className="h-5 w-5 animate-spin" aria-hidden="true" />
                    ) : isPlaying ? (
                      <Pause className="h-5 w-5 fill-current" aria-hidden="true" />
                    ) : (
                      <Play className="ml-0.5 h-5 w-5 fill-current" aria-hidden="true" />
                    )}
                  </button>
                </div>

                <div className="mt-3 flex items-center justify-between gap-2 text-xs text-[#614D46]">
                  <span className="truncate font-medium">{currentArtist}</span>
                  <span className="font-mono-data shrink-0">
                    {hasDuration
                      ? `${formatClock(elapsedSeconds)} / ${formatClock(nowPlaying.durationSeconds)}`
                      : "EN VIVO"}
                  </span>
                </div>

                {/* Progress + Volume Row */}
                <div className="mt-2.5 flex items-center gap-3">
                  <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-[#ECE3DA]">
                    <div
                      className="h-full rounded-full bg-[var(--orange)] transition-all duration-700"
                      style={{ width: `${progressPct}%` }}
                    />
                  </div>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={toggleMute}
                      aria-label={isMuted ? "Activar sonido" : "Silenciar radio"}
                      className="flex h-7 w-7 cursor-pointer items-center justify-center rounded-full text-[#614D46] hover:bg-[#F3EAE2] hover:text-[#1A0F0D]"
                    >
                      {isMuted || volume === 0 ? (
                        <VolumeX className="h-3.5 w-3.5" aria-hidden="true" />
                      ) : (
                        <Volume2 className="h-3.5 w-3.5" aria-hidden="true" />
                      )}
                    </button>
                    <input
                      type="range"
                      min={0}
                      max={1}
                      step={0.05}
                      value={isMuted ? 0 : volume}
                      onChange={(e) => setVolume(Number(e.target.value))}
                      aria-label="Volumen"
                      className="h-1 w-14 cursor-pointer accent-[var(--orange)]"
                    />
                  </div>
                </div>

                {errorMessage ? (
                  <p role="alert" className="mt-2 text-xs font-medium text-[#C03414]">
                    {errorMessage}
                  </p>
                ) : nowPlaying.nextTrack ? (
                  <div className="mt-3 flex items-center justify-between gap-2 border-t border-[#EFE6DD] pt-2.5 text-xs text-[#6E5951]">
                    <span className="truncate">
                      <strong className="font-semibold text-[#1A0F0D]">Sigue:</strong>{" "}
                      {nowPlaying.nextTrack.displayLine}
                    </span>
                    <a
                      href={release.apkDownloadUrl}
                      className="inline-flex shrink-0 items-center gap-0.5 font-semibold text-[var(--orange)] hover:underline"
                    >
                      App {release.tagName}
                      <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
                    </a>
                  </div>
                ) : null}
            </motion.div>
          </div>
        </motion.div>
      </div>
    </section>
  );
}
