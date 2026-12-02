"use client";

import React, { useState } from "react";
import { motion } from "framer-motion";
import {
  CheckCircle2,
  Download,
  Heart,
  Mic,
  Moon,
  Pause,
  Play,
  Radio,
} from "lucide-react";
import { AndroidIcon, BahiaLogoMark, GitHubIcon } from "./BrandIcons";
import { useRadio } from "./RadioProvider";
import { STATION, STREAM_SOURCES } from "@/lib/station";

const BG_EQ_BARS = [120, 185, 250, 320, 260, 340, 260, 320, 250, 185, 120];

export function AppStageSection() {
  const { nowPlaying, isPlaying, togglePlay, activeSource, selectSource, release } =
    useRadio();
  const [phoneTab, setPhoneTab] = useState<"live" | "station">("live");

  const currentTitle = nowPlaying.currentTrack?.title ?? STATION.name;
  const currentArtist = nowPlaying.currentTrack?.artist ?? STATION.slogan;
  const apkMb =
    release.apkSizeBytes && release.apkSizeBytes > 0
      ? `${(release.apkSizeBytes / (1024 * 1024)).toFixed(2)} MB`
      : "~3.5 MB";

  return (
    <section
      id="descargar"
      className="scroll-mt-20 relative overflow-hidden bg-[var(--bg)] py-20 sm:py-28"
    >
      <div className="mx-auto max-w-7xl px-5 sm:px-8">
        {/* Centered Bold Heading matching frames 00:09 - 00:11 */}
        <div className="mx-auto max-w-2xl text-center">
          <h2 className="font-display text-[clamp(2.3rem,5vw,4rem)] leading-[1.02] font-extrabold tracking-[-0.03em] text-[var(--ink)]">
            Detrás de cada canción,
            <br />
            una app pensada para ti.
          </h2>
          <p className="mt-4 text-sm leading-relaxed text-[var(--ink-muted)] sm:text-base">
            Descarga el APK oficial directamente desde GitHub Releases. Ligera, gratuita, sin
            anuncios y con actualizaciones automáticas dentro de la misma aplicación.
          </p>
        </div>

        {/* Staggered 3-Card Stage over Symmetrical Background Waveform Bars */}
        <div className="relative mt-14">
          {/* Background Symmetrical Vertical Wave Bars (signature frames 00:09 - 00:11) */}
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 flex items-center justify-center gap-3 overflow-hidden sm:gap-5"
          >
            {BG_EQ_BARS.map((h, i) => (
              <div
                key={i}
                className="w-6 rounded-full bg-[#FBF7F2]/[0.055] sm:w-9"
                style={{ height: `${h}px` }}
              />
            ))}
          </div>

          {/* 3 Staggered Interactive Cards */}
          <div className="relative z-10 grid grid-cols-1 items-center gap-6 lg:grid-cols-12">
            {/* Left Panel: Live Stream Channels & GitHub Release Notes */}
            <motion.div
              initial={{ opacity: 0, y: 24 }}
              whileInView={{ opacity: 1, y: 0 }}
              viewport={{ once: true, amount: 0.25 }}
              transition={{ duration: 0.55, ease: [0.23, 1, 0.32, 1] }}
              className="rounded-[26px] border border-white/12 bg-[var(--bg-elevated)]/95 p-6 backdrop-blur-md lg:col-span-4"
            >
              <span className="font-mono-data text-xs text-[var(--orange-bright)] uppercase">
                Novedades {release.tagName} · {apkMb}
              </span>
              <h3 className="font-display mt-2 text-xl font-extrabold text-[var(--ink)]">
                Última versión oficial
              </h3>

              <ul className="mt-4 space-y-2.5 text-sm text-[var(--ink-muted)]">
                {(release.notes.length > 0
                  ? release.notes.slice(0, 4)
                  : [
                      "Aviso de locutor en vivo en cabina.",
                      "Reconexión automática Wi-Fi / datos.",
                      "Actualizaciones automáticas directo desde la app.",
                    ]
                ).map((note, idx) => (
                  <li key={idx} className="flex items-start gap-2.5">
                    <CheckCircle2
                      className="mt-0.5 h-4 w-4 shrink-0 text-[var(--orange-bright)]"
                      aria-hidden="true"
                    />
                    <span className="text-[var(--ink)]/90">{note}</span>
                  </li>
                ))}
              </ul>

              <div className="mt-6 border-t border-[var(--rule)] pt-4">
                <p className="font-mono-data text-[11px] text-[var(--ink-muted)] uppercase">
                  Canales de respaldo
                </p>
                <div className="mt-2.5 flex flex-wrap gap-2">
                  {STREAM_SOURCES.map((s) => (
                    <button
                      key={s.id}
                      type="button"
                      onClick={() => selectSource(s.id, isPlaying)}
                      className={`inline-flex cursor-pointer items-center gap-1.5 rounded-full px-3 py-1 text-xs font-medium transition-colors ${
                        s.id === activeSource.id
                          ? "bg-[var(--sky)] text-[#1A0F0D]"
                          : "bg-white/8 text-[var(--ink-muted)] hover:text-white"
                      }`}
                    >
                      <Radio className="h-3 w-3" aria-hidden="true" />
                      {s.label}
                    </button>
                  ))}
                </div>
              </div>
            </motion.div>

            {/* Center Elevated Panel: Live Interactive Android App Preview */}
            <motion.div
              initial={{ opacity: 0, y: 18, scale: 0.97 }}
              whileInView={{ opacity: 1, y: 0, scale: 1 }}
              viewport={{ once: true, amount: 0.25 }}
              transition={{ duration: 0.6, delay: 0.08, ease: [0.23, 1, 0.32, 1] }}
              className="mx-auto w-full max-w-[330px] rounded-[36px] border-[6px] border-white/15 bg-[#0A1320] p-4 text-white shadow-[0_36px_80px_-20px_rgba(0,0,0,0.85)] lg:col-span-4 lg:-my-6"
            >
              <div className="flex items-center justify-between text-[11px] text-white/70">
                <div className="flex items-center gap-2">
                  <BahiaLogoMark className="h-5 w-5" color="#FFFFFF" />
                  <span className="font-display font-bold text-white">Bahía Radio</span>
                </div>
                <span className="font-mono-data rounded-full bg-white/10 px-2 py-0.5 text-[10px]">
                  {release.tagName}
                </span>
              </div>

              {nowPlaying.djName ? (
                <div className="mt-3 flex items-center gap-2 rounded-xl border border-[var(--orange)]/50 bg-[var(--orange)]/15 px-3 py-1.5 text-xs">
                  <Mic className="h-3.5 w-3.5 text-[var(--orange-bright)]" aria-hidden="true" />
                  <span className="truncate font-semibold">En cabina: {nowPlaying.djName}</span>
                </div>
              ) : null}

              {phoneTab === "live" ? (
                <>
                  <div className="mx-auto mt-4 aspect-square w-full max-w-[215px] overflow-hidden rounded-[24px] border border-white/15 bg-gradient-to-br from-[#162C46] to-[#0B1626] shadow-xl">
                    {nowPlaying.artworkUrl ? (
                      /* eslint-disable-next-line @next/next/no-img-element */
                      <img
                        src={nowPlaying.artworkUrl}
                        alt={`App mostrando ${currentTitle}`}
                        className="h-full w-full object-cover"
                      />
                    ) : (
                      <div className="flex h-full w-full flex-col items-center justify-center p-4 text-center">
                        <BahiaLogoMark className="h-16 w-16" color="#FFFFFF" />
                        <span className="font-display mt-2 text-xs font-extrabold tracking-widest uppercase">
                          BAHÍA RADIO
                        </span>
                      </div>
                    )}
                  </div>

                  <div className="mt-4 flex items-center gap-2">
                    <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-white/10 text-[#FF5E7E]">
                      <Heart className="h-3.5 w-3.5 fill-current" aria-hidden="true" />
                    </span>
                    <div className="min-w-0 flex-1 text-center">
                      <p className="truncate font-display text-sm font-bold">{currentTitle}</p>
                      <p className="truncate text-xs text-white/65">{currentArtist}</p>
                    </div>
                    <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-white/10 text-white/75">
                      <Moon className="h-3.5 w-3.5" aria-hidden="true" />
                    </span>
                  </div>

                  <div className="mt-4 flex justify-center">
                    <button
                      type="button"
                      onClick={togglePlay}
                      aria-label={isPlaying ? "Pausar vista previa" : "Reproducir desde la vista previa"}
                      className="flex h-13 w-13 cursor-pointer items-center justify-center rounded-full bg-[var(--sky)] text-[#0A1320] shadow-[0_12px_28px_rgba(44,168,255,0.45)] transition-transform hover:scale-105"
                    >
                      {isPlaying ? (
                        <Pause className="h-6 w-6 fill-current" aria-hidden="true" />
                      ) : (
                        <Play className="ml-0.5 h-6 w-6 fill-current" aria-hidden="true" />
                      )}
                    </button>
                  </div>
                </>
              ) : (
                <div className="mt-4 space-y-2.5 min-h-[304px]">
                  <p className="font-mono-data text-[10px] tracking-wider text-white/60 uppercase">
                    Accesos rápidos en la app
                  </p>
                  {[
                    "Pedir canción sin salir de la app",
                    "Guardar favoritas con un toque",
                    "Enviar saludo a cabina por WhatsApp",
                    "Temporizador de apagado (15–60 min)",
                    "Actualizaciones automáticas OTA",
                  ].map((item) => (
                    <div
                      key={item}
                      className="flex items-center gap-2 rounded-xl bg-white/[0.07] px-3 py-2 text-xs text-white/90"
                    >
                      <span className="h-1.5 w-1.5 rounded-full bg-[var(--orange-bright)]" />
                      <span>{item}</span>
                    </div>
                  ))}
                </div>
              )}

              {/* Bottom Pill Switcher inside phone */}
              <div
                role="tablist"
                aria-label="Pestañas de vista previa"
                className="mt-4 grid grid-cols-2 rounded-full border border-white/15 bg-white/10 p-1 text-xs"
              >
                <button
                  type="button"
                  role="tab"
                  aria-selected={phoneTab === "live"}
                  onClick={() => setPhoneTab("live")}
                  className={`cursor-pointer rounded-full py-1.5 font-semibold transition-colors ${
                    phoneTab === "live"
                      ? "bg-white text-[#0A1320]"
                      : "text-white/75 hover:text-white"
                  }`}
                >
                  En vivo
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={phoneTab === "station"}
                  onClick={() => setPhoneTab("station")}
                  className={`cursor-pointer rounded-full py-1.5 font-semibold transition-colors ${
                    phoneTab === "station"
                      ? "bg-white text-[#0A1320]"
                      : "text-white/75 hover:text-white"
                  }`}
                >
                  Emisora
                </button>
              </div>
            </motion.div>

            {/* Right Panel: 3-Step Friendly APK Installation */}
            <motion.div
              initial={{ opacity: 0, y: 24 }}
              whileInView={{ opacity: 1, y: 0 }}
              viewport={{ once: true, amount: 0.25 }}
              transition={{ duration: 0.55, delay: 0.14, ease: [0.23, 1, 0.32, 1] }}
              className="rounded-[26px] border border-white/12 bg-[var(--bg-elevated)]/95 p-6 backdrop-blur-md lg:col-span-4"
            >
              <span className="font-mono-data text-xs text-[var(--sky-light)] uppercase">
                Fácil y seguro · Android 8+
              </span>
              <h3 className="font-display mt-2 text-xl font-extrabold text-[var(--ink)]">
                Instálala en 3 pasos
              </h3>

              <ol className="mt-4 space-y-3.5 text-sm text-[var(--ink-muted)]">
                <li className="flex gap-3">
                  <span className="font-mono-data flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[var(--orange)] text-xs font-bold text-white">
                    1
                  </span>
                  <span>
                    Descarga el archivo oficial <strong className="text-[var(--ink)]">APK</strong>{" "}
                    con el botón de abajo.
                  </span>
                </li>
                <li className="flex gap-3">
                  <span className="font-mono-data flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[var(--orange)] text-xs font-bold text-white">
                    2
                  </span>
                  <span>
                    Toca el archivo descargado y permite{" "}
                    <strong className="text-[var(--ink)]">Instalar apps desconocidas</strong> una
                    sola vez.
                  </span>
                </li>
                <li className="flex gap-3">
                  <span className="font-mono-data flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[var(--orange)] text-xs font-bold text-white">
                    3
                  </span>
                  <span>
                    ¡Listo! Desde la primera vez, las futuras mejoras se descargan directo desde la
                    propia app.
                  </span>
                </li>
              </ol>

              <a
                href={STATION.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="mt-6 inline-flex items-center gap-2 text-xs font-medium text-[var(--ink-muted)] transition-colors hover:text-[var(--ink)]"
              >
                <GitHubIcon className="h-4 w-4" />
                Código verificado en GitHub (stevenaov/bahia-radio-online)
              </a>
            </motion.div>
          </div>
        </div>

        {/* Centered Pill CTA matching frame 00:11 */}
        <div className="mt-14 flex justify-center">
          <a
            href={release.apkDownloadUrl}
            className="pill-lift inline-flex items-center gap-3 rounded-full bg-[#FFFDF9] py-2.5 pr-2.5 pl-6 text-base font-bold text-[#1A0F0D] shadow-[0_20px_50px_-14px_rgba(244,93,34,0.45)]"
          >
            <AndroidIcon className="h-5 w-5 text-[#1A0F0D]" />
            <span>Descargar Bahía Radio {release.tagName}</span>
            <span className="flex h-10 w-10 items-center justify-center rounded-full bg-[var(--orange)] text-white">
              <Download className="h-5 w-5" aria-hidden="true" />
            </span>
          </a>
        </div>
      </div>
    </section>
  );
}
