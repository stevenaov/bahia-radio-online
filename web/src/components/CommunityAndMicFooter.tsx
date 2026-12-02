"use client";

import React, { useRef, useState } from "react";
import { motion, useScroll, useTransform } from "framer-motion";
import { ArrowUpRight, Music2, Radio } from "lucide-react";
import {
  BahiaLogoMark,
  FacebookIcon,
  GitHubIcon,
  WhatsAppIcon,
} from "./BrandIcons";
import { useRadio } from "./RadioProvider";
import { buildWhatsAppGreetingUrl, STATION } from "@/lib/station";

export function CommunityAndMicFooter() {
  const { nowPlaying, release } = useRadio();
  const [warmMode, setWarmMode] = useState(false);

  const footerRef = useRef<HTMLElement>(null);
  const { scrollYProgress } = useScroll({
    target: footerRef,
    offset: ["start end", "end end"],
  });
  const micY = useTransform(scrollYProgress, [0, 1], [38, 0]);

  const greetingUrl = buildWhatsAppGreetingUrl(
    nowPlaying.currentTrack?.displayLine,
  );

  return (
    <div id="comunidad" className="scroll-mt-20 bg-[var(--bg)]">
      {/* Immersive Color-Morphing Community Banner (frames 00:12 - 00:13) */}
      <section className="px-5 py-14 sm:px-8 sm:py-20">
        <div
          onMouseEnter={() => setWarmMode(true)}
          onMouseLeave={() => setWarmMode(false)}
          className="relative mx-auto max-w-7xl overflow-hidden rounded-[32px] px-6 py-16 text-center text-white shadow-[0_32px_80px_-20px_rgba(0,0,0,0.7)] sm:rounded-[40px] sm:px-12 sm:py-24"
        >
          {/* Base Sky Blue Layer */}
          <div
            className="absolute inset-0 bg-[#2CA8FF]"
            aria-hidden="true"
          />

          {/* Flowing Sunset Coral Wave Layer that reveals smoothly on hover/interaction */}
          <motion.div
            aria-hidden="true"
            animate={{ opacity: warmMode ? 1 : 0.35 }}
            transition={{ duration: 0.7, ease: [0.23, 1, 0.32, 1] }}
            className="acoustic-wave-motion pointer-events-none absolute -inset-10"
            style={{
              backgroundImage:
                "repeating-radial-gradient(circle at 22% 85%, #F45D22 0px, #FF8E58 46px, #F5DEC6 92px, #2CA8FF 142px)",
            }}
          />

          {/* Soft readability scrim */}
          <div
            className="pointer-events-none absolute inset-0 bg-gradient-to-b from-[#1A0F0D]/28 via-[#1A0F0D]/18 to-[#1A0F0D]/42"
            aria-hidden="true"
          />

          <div className="relative z-10 mx-auto max-w-3xl">
            <div className="inline-flex items-center gap-2 rounded-full bg-[#1A0F0D]/30 px-4 py-1.5 text-xs font-semibold tracking-wide text-white backdrop-blur-sm">
              <BahiaLogoMark className="h-4 w-4" color="#FFFFFF" />
              <span>{STATION.name}</span>
            </div>

            <h2 className="font-display mt-5 text-[clamp(2.4rem,5.8vw,4.5rem)] leading-[1.0] font-extrabold tracking-[-0.03em] text-white drop-shadow-xs">
              Es más que radio.
              <br />
              Es compañía.
            </h2>

            <p className="mx-auto mt-4 max-w-xl text-base leading-relaxed text-white/95 sm:text-lg">
              Manda tu saludo directo a la cabina por WhatsApp, pide la canción que quieres escuchar
              o acompáñanos en Facebook todos los días.
            </p>

            {/* Tactile Pill Action Row matching frames 00:12 - 00:13 */}
            <div className="mt-9 flex flex-wrap items-center justify-center gap-3">
              <a
                href={greetingUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="pill-lift inline-flex min-h-12 items-center gap-2.5 rounded-full bg-[#1A0F0D] px-6 py-3 text-sm font-semibold text-white shadow-lg hover:bg-black"
              >
                <WhatsAppIcon className="h-5 w-5" />
                Saludar por WhatsApp
              </a>

              <a
                href={STATION.requestSongUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="pill-lift inline-flex min-h-12 items-center gap-2 rounded-full bg-white px-6 py-3 text-sm font-bold text-[#1A0F0D] shadow-lg hover:bg-[#FFF5EC]"
              >
                <Music2 className="h-4 w-4 text-[var(--orange)]" aria-hidden="true" />
                Pedir una canción
                <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
              </a>

              <a
                href={STATION.facebookUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="pill-lift inline-flex min-h-12 items-center gap-2.5 rounded-full border border-white/45 bg-[#1A0F0D]/28 px-5 py-3 text-sm font-semibold text-white backdrop-blur-sm hover:bg-[#1A0F0D]/50"
              >
                <FacebookIcon className="h-5 w-5" />
                Facebook
              </a>
            </div>
          </div>
        </div>
      </section>

      {/* Cinematic Studio Mic Footer (frames 00:14 - 00:15) */}
      <footer
        ref={footerRef}
        className="relative overflow-hidden bg-[var(--bg)] pt-14 text-[var(--ink)] sm:pt-20"
      >
        <div className="relative z-20 mx-auto max-w-7xl px-5 sm:px-8">
          <div className="grid grid-cols-1 gap-10 md:grid-cols-12">
            {/* Left Bold Poster Statement */}
            <div className="md:col-span-5">
              <p className="font-poster text-[clamp(2.8rem,6vw,4.5rem)] leading-[0.9] uppercase">
                <span className="inline-flex items-center gap-3 text-[var(--ink)]">
                  SIEMPRE
                  <span className="inline-flex h-10 w-10 items-center justify-center rounded-full bg-white text-[#1A0F0D]">
                    <BahiaLogoMark className="h-6 w-6" color="#1A0F0D" />
                  </span>
                </span>
                <span className="block text-[var(--orange)]">CONTIGO</span>
              </p>
              <p className="mt-4 max-w-xs text-sm leading-relaxed text-[var(--ink-muted)]">
                Transmisión online las 24 horas y aplicación nativa para Android con audio fluido,
                diseño moderno y actualizaciones directas desde GitHub Releases.
              </p>
            </div>

            {/* Center Spacer on Desktop for the Studio Mic Silhouette */}
            <div className="hidden md:col-span-2 md:block" />

            {/* Right Structured Columns */}
            <div className="grid grid-cols-2 gap-8 md:col-span-5">
              <div>
                <h3 className="font-mono-data text-xs tracking-widest text-[var(--ink-muted)] uppercase">
                  Navegación
                </h3>
                <ul className="mt-4 space-y-2.5 text-sm">
                  <li>
                    <a href="#en-vivo" className="text-[var(--ink)]/85 hover:text-[var(--orange-bright)]">
                      Escuchar en vivo
                    </a>
                  </li>
                  <li>
                    <a href="#experiencia" className="text-[var(--ink)]/85 hover:text-[var(--orange-bright)]">
                      Funciones de la App
                    </a>
                  </li>
                  <li>
                    <a href="#historial" className="text-[var(--ink)]/85 hover:text-[var(--orange-bright)]">
                      Historial reciente
                    </a>
                  </li>
                  <li>
                    <a href="#descargar" className="text-[var(--ink)]/85 hover:text-[var(--orange-bright)]">
                      Instalar APK ({release.tagName})
                    </a>
                  </li>
                </ul>
              </div>

              <div>
                <h3 className="font-mono-data text-xs tracking-widest text-[var(--ink-muted)] uppercase">
                  Enlaces oficiales
                </h3>
                <ul className="mt-4 space-y-2.5 text-sm">
                  <li>
                    <a
                      href={STATION.githubRepoUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1.5 text-[var(--ink)]/85 hover:text-[var(--orange-bright)]"
                    >
                      <GitHubIcon className="h-4 w-4" />
                      GitHub Repo
                    </a>
                  </li>
                  <li>
                    <a
                      href={STATION.githubReleasesUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="text-[var(--ink)]/85 hover:text-[var(--orange-bright)]"
                    >
                      Versiones y Releases
                    </a>
                  </li>
                  <li>
                    <a
                      href={STATION.publicPageUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1.5 text-[var(--ink)]/85 hover:text-[var(--orange-bright)]"
                    >
                      <Radio className="h-3.5 w-3.5" aria-hidden="true" />
                      ForceLatinRadio
                    </a>
                  </li>
                </ul>
              </div>

              <div className="col-span-2 border-t border-[var(--rule)] pt-4 text-xs text-[var(--ink-muted)]">
                © {new Date().getFullYear()} {STATION.name}. Todos los derechos reservados.
              </div>
            </div>
          </div>
        </div>

        {/* Monumental Wordmark + Transparent Studio Mic Foreground (Signature Closing Moment) */}
        <div className="relative mt-6 flex min-h-[140px] items-end justify-center pt-6 sm:mt-4 sm:min-h-[340px] sm:pt-12 lg:min-h-[410px]">
          {/* Giant Edge-to-Edge Gradient Wordmark Behind Mic */}
          <p
            aria-hidden="true"
            className="footer-wordmark-fill font-poster pointer-events-none select-none px-2 pt-4 pb-1 text-center text-[clamp(3.6rem,15.2vw,14.8rem)] leading-[0.9] uppercase"
          >
            BAHÍA RADIO
          </p>

          {/* Transparent Cutout Studio Microphone Emerging in Foreground (full unclipped dome) */}
          <motion.div
            style={{ y: micY }}
            className="pointer-events-none absolute bottom-0 left-1/2 z-20 hidden -translate-x-1/2 sm:block"
          >
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src="/images/studio-mic.png"
              alt=""
              aria-hidden="true"
              className="h-[290px] w-auto object-contain drop-shadow-[0_24px_45px_rgba(0,0,0,0.85)] lg:h-[360px]"
            />
          </motion.div>
        </div>
      </footer>
    </div>
  );
}
