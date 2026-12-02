"use client";

import React, { useRef, useState } from "react";
import { motion, useInView } from "framer-motion";
import { BellRing, Moon, Sparkles, Wifi } from "lucide-react";
import { useRadio } from "./RadioProvider";

interface FeaturePillar {
  id: string;
  title: string;
  subtitle: string;
  detail: string;
  icon: React.ComponentType<{ className?: string }>;
  gradient: string;
  tallHeight: string;
}

const PILLARS: FeaturePillar[] = [
  {
    id: "signal",
    title: "Audio 24/7\ny Reconexión",
    subtitle: "Directo HD · HLS · HTTPS",
    detail:
      "Cambia entre Wi-Fi y datos móviles sin cortes. Si una señal se inestabiliza, salta sola al respaldo más limpio.",
    icon: Wifi,
    gradient:
      "linear-gradient(175deg, #2CA8FF 0%, #9AD9FF 32%, #F6D8B8 58%, #F45D22 100%)",
    tallHeight: "h-[280px] sm:h-[310px]",
  },
  {
    id: "design",
    title: "Diseño Fluido\nLiquid Glass",
    subtitle: "Interfaz nativa rápida",
    detail:
      "Construida en Kotlin nativo con carátulas HD dinámicas, animaciones suaves, controles en pantalla bloqueada y consumo mínimo de batería.",
    icon: Sparkles,
    gradient:
      "linear-gradient(175deg, #8FD5FF 0%, #F4DEC8 40%, #FF824D 76%, #D84315 100%)",
    tallHeight: "h-[340px] sm:h-[380px]",
  },
  {
    id: "dj",
    title: "Locutor en\nCabina Vivo",
    subtitle: "Avisos en vivo",
    detail:
      "Banner destacado en pantalla y notificación opcional para enterarte al instante cuando un locutor entra en vivo.",
    icon: BellRing,
    gradient:
      "linear-gradient(175deg, #F6E6D6 0%, #7CCBFF 44%, #2CA8FF 78%, #1665B5 100%)",
    tallHeight: "h-[310px] sm:h-[345px]",
  },
  {
    id: "comfort",
    title: "Favoritas &\nTemporizador",
    subtitle: "Pedidos en la app",
    detail:
      "Guarda canciones con un toque, programa el apagado con desvanecimiento de 5 segundos y pide temas directo desde la app.",
    icon: Moon,
    gradient:
      "linear-gradient(175deg, #2CA8FF 0%, #4FB8FF 48%, #F6CFA8 84%, #F45D22 100%)",
    tallHeight: "h-[250px] sm:h-[275px]",
  },
];

const SIDE_BARS_LEFT = [58, 96, 72];
const SIDE_BARS_RIGHT = [148, 114, 78, 52];

export function EqualizerMorphShowcase() {
  const { isPlaying } = useRadio();
  const sectionRef = useRef<HTMLElement>(null);
  const inView = useInView(sectionRef, { once: true, amount: 0.25 });
  const [selectedId, setSelectedId] = useState<string>("design");
  const [waveCollapsed, setWaveCollapsed] = useState(false);

  const expanded = inView && !waveCollapsed;
  const activePillar = PILLARS.find((p) => p.id === selectedId) ?? PILLARS[1];

  return (
    <section
      id="experiencia"
      ref={sectionRef}
      className="scroll-mt-20 overflow-hidden bg-[var(--bg)] py-20 sm:py-28"
    >
      <div className="mx-auto max-w-7xl px-5 sm:px-8">
        {/* Top Asymmetric Header matching frames 00:06 - 00:07 */}
        <div className="grid grid-cols-1 items-end gap-6 lg:grid-cols-12">
          <p className="max-w-sm text-sm leading-relaxed text-[var(--ink-muted)] sm:text-base lg:col-span-5">
            Desde transmisión continua con la pantalla apagada hasta avisos de cabina y peticiones
            nativas — cada detalle está construido para oyentes reales.
          </p>
          <div className="lg:col-span-7 lg:text-right">
            <h2 className="font-display text-[clamp(2.3rem,5vw,4.2rem)] leading-[0.98] font-extrabold tracking-[-0.03em] text-[var(--ink)]">
              Descubre todo lo que
              <br />
              trae nuestra App
            </h2>
          </div>
        </div>

        {/* Morphing Equalizer Stage (Bars -> Vertical Gradient Cards) */}
        <div className="mt-12 flex flex-col items-center">
          <div className="flex w-full items-center justify-center gap-2.5 sm:gap-4 lg:gap-5">
            {/* Left Acoustic Bars (Desktop) */}
            <div className="hidden items-center gap-3 xl:flex" aria-hidden="true">
              {SIDE_BARS_LEFT.map((h, i) => (
                <div
                  key={i}
                  className={`w-4 rounded-full bg-white/[0.11] ${
                    isPlaying ? "eq-pulse-bar" : ""
                  }`}
                  style={{ height: `${h}px`, animationDelay: `${i * 150}ms` }}
                />
              ))}
            </div>

            {/* 4 Morphing Feature Cards (Equalizer bars on enter -> Rich Gradient Cards) */}
            <div className="grid w-full max-w-4xl grid-cols-2 items-center gap-3 sm:grid-cols-4 sm:gap-4">
              {PILLARS.map((pillar, idx) => {
                const Icon = pillar.icon;
                const isSelected = pillar.id === selectedId;

                return (
                  <motion.button
                    key={pillar.id}
                    type="button"
                    layout
                    onClick={() => {
                      setWaveCollapsed(false);
                      setSelectedId(pillar.id);
                    }}
                    onMouseEnter={() => {
                      if (!waveCollapsed) setSelectedId(pillar.id);
                    }}
                    initial={{ scaleX: 0.24, opacity: 0.45, borderRadius: 999 }}
                    animate={
                      expanded
                        ? {
                            scaleX: 1,
                            opacity: 1,
                            y: isSelected ? -8 : 0,
                            borderRadius: 22,
                          }
                        : {
                            scaleX: 0.22,
                            opacity: 0.85,
                            y: 0,
                            borderRadius: 999,
                          }
                    }
                    transition={{
                      type: "spring",
                      stiffness: 170,
                      damping: 22,
                      delay: expanded ? idx * 0.06 : 0,
                    }}
                    style={{ backgroundImage: pillar.gradient }}
                    className={`group relative flex cursor-pointer flex-col justify-between overflow-hidden p-4 text-left text-[#1A0F0D] shadow-[0_24px_50px_-18px_rgba(0,0,0,0.65)] sm:p-5 ${
                      pillar.tallHeight
                    } ${isSelected ? "ring-2 ring-white/90" : "ring-1 ring-white/15"}`}
                  >
                    <motion.span
                      animate={{ opacity: expanded ? 1 : 0 }}
                      transition={{ duration: 0.25 }}
                      className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#1A0F0D]/15 text-[#1A0F0D] backdrop-blur-xs"
                    >
                      <Icon className="h-5 w-5" aria-hidden="true" />
                    </motion.span>

                    <motion.div
                      animate={{ opacity: expanded ? 1 : 0 }}
                      transition={{ duration: 0.25 }}
                      className="relative z-10"
                    >
                      <span className="font-mono-data block text-[11px] font-medium text-[#1A0F0D]/75">
                        {pillar.subtitle}
                      </span>
                      <h3 className="font-display mt-1 whitespace-pre-line text-lg leading-[1.08] font-extrabold text-[#1A0F0D] sm:text-xl">
                        {pillar.title}
                      </h3>
                    </motion.div>
                  </motion.button>
                );
              })}
            </div>

            {/* Right Acoustic Bars (Desktop) */}
            <div className="hidden items-center gap-3 lg:flex" aria-hidden="true">
              {SIDE_BARS_RIGHT.map((h, i) => (
                <div
                  key={i}
                  className={`w-4 rounded-full bg-white/[0.11] ${
                    isPlaying ? "eq-pulse-bar" : ""
                  }`}
                  style={{ height: `${h}px`, animationDelay: `${(i + 2) * 140}ms` }}
                />
              ))}
            </div>
          </div>

          {/* Active Pillar Readout + Interactive Morph Toggle */}
          <div className="mt-10 flex w-full max-w-4xl flex-col items-start justify-between gap-4 border-t border-[var(--rule)] pt-6 sm:flex-row sm:items-center">
            <div className="max-w-xl" aria-live="polite">
              <span className="font-mono-data text-xs text-[var(--orange-bright)] uppercase">
                {activePillar.subtitle}
              </span>
              <p className="mt-1 text-base leading-relaxed text-[var(--ink)]">
                {activePillar.detail}
              </p>
            </div>

            <button
              type="button"
              onClick={() => setWaveCollapsed((v) => !v)}
              className="shrink-0 cursor-pointer rounded-full border border-white/20 px-4 py-2 font-mono-data text-xs text-[var(--ink-muted)] transition-colors hover:border-[var(--orange)] hover:text-[var(--ink)]"
            >
              {waveCollapsed ? "Expandir tarjetas" : "Modo onda acústica"}
            </button>
          </div>
        </div>
      </div>
    </section>
  );
}
