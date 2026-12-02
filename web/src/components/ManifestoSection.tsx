"use client";

import React, { useEffect, useRef, useState } from "react";
import { motion, useInView, useScroll, useTransform } from "framer-motion";
import { ArrowUpRight } from "lucide-react";
import { AndroidIcon, BahiaLogoMark } from "./BrandIcons";
import { useRadio } from "./RadioProvider";

export function ManifestoSection() {
  const { nowPlaying, release } = useRadio();
  const sectionRef = useRef<HTMLElement>(null);
  const statRef = useRef<HTMLDivElement>(null);
  const inView = useInView(statRef, { once: true, amount: 0.4 });

  const [count, setCount] = useState(0);
  useEffect(() => {
    if (!inView) return;
    let frame = 0;
    const target = 24;
    const tick = () => {
      frame += 1;
      const next = Math.min(target, Math.round((frame / 28) * target));
      setCount(next);
      if (next < target) requestAnimationFrame(tick);
    };
    const id = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(id);
  }, [inView]);

  const { scrollYProgress } = useScroll({
    target: sectionRef,
    offset: ["start end", "end start"],
  });
  const floatA = useTransform(scrollYProgress, [0, 1], [18, -22]);
  const floatB = useTransform(scrollYProgress, [0, 1], [-12, 24]);

  return (
    <section
      id="manifiesto"
      ref={sectionRef}
      className="scroll-mt-20 bg-[var(--bg)] py-16 sm:py-24"
    >
      <div className="mx-auto grid max-w-7xl grid-cols-1 gap-10 px-5 sm:px-8 lg:grid-cols-12 lg:items-start">
        {/* Left: Editorial Label + Animated Live Stat */}
        <div ref={statRef} className="lg:col-span-4">
          <p className="text-sm font-medium text-[var(--orange-bright)]">
            ¿Qué es Bahía Radio?
          </p>
          <div className="mt-6">
            <p className="font-poster text-[clamp(4rem,8vw,6.2rem)] leading-none text-[var(--ink)]">
              {count || 24}/7
            </p>
            <p className="mt-2 text-sm text-[var(--ink-muted)]">
              Señal continua en vivo · App nativa gratuita para Android
            </p>
          </div>
        </div>

        {/* Right: Large Editorial Statement with Floating Visual Chips (matching frame 00:05) */}
        <div className="relative lg:col-span-8">
          <p className="font-display text-[clamp(1.5rem,3.1vw,2.55rem)] leading-[1.24] font-semibold tracking-[-0.02em] text-[var(--ink)]">
            En Bahía Radio Online creemos que una buena radio se siente cerca.{" "}
            <span className="text-[var(--ink-muted)]">
              Nuestra aplicación nativa para Android reúne música continua, locutores en vivo,
              peticiones desde cabina y una experiencia fluida para que disfrutes la señal donde
              estés.
            </span>
          </p>

          {/* Subtle parallax visual accents echoing frame 00:05 */}
          <div className="mt-8 flex flex-wrap items-center justify-between gap-6">
            <a
              href={release.apkDownloadUrl}
              className="pill-lift inline-flex items-center gap-3 rounded-full bg-[#FFFDF9] py-2 pr-2 pl-5 text-sm font-semibold text-[#1A0F0D] shadow-lg"
            >
              <span>Descargar app {release.tagName}</span>
              <span className="flex h-9 w-9 items-center justify-center rounded-full bg-[var(--orange)] text-white">
                <AndroidIcon className="h-4 w-4" />
              </span>
            </a>

            <div className="flex items-center gap-4">
              <motion.div
                style={{ y: floatA }}
                className="flex h-16 w-16 items-center justify-center overflow-hidden rounded-2xl border border-white/15 bg-gradient-to-br from-[var(--orange)] to-[var(--sky)] shadow-xl"
              >
                {nowPlaying.artworkUrl ? (
                  /* eslint-disable-next-line @next/next/no-img-element */
                  <img
                    src={nowPlaying.artworkUrl}
                    alt="Carátula actual"
                    className="h-full w-full object-cover"
                  />
                ) : (
                  <BahiaLogoMark className="h-9 w-9" color="#FFFFFF" />
                )}
              </motion.div>

              <motion.a
                style={{ y: floatB }}
                href="#experiencia"
                className="flex items-center gap-2 rounded-2xl border border-white/12 bg-[var(--bg-elevated)] px-4 py-3 text-xs font-medium text-[var(--ink)] transition-colors hover:border-[var(--orange)]"
              >
                <span>Ver funciones de la app</span>
                <ArrowUpRight className="h-4 w-4 text-[var(--orange-bright)]" aria-hidden="true" />
              </motion.a>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
