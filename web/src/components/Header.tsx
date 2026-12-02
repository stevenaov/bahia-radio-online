"use client";

import React, { useState } from "react";
import { Download, Menu, Pause, Play, X } from "lucide-react";
import { BahiaLogoMark } from "./BrandIcons";
import { useRadio } from "./RadioProvider";
import { STATION } from "@/lib/station";

const NAV_LINKS = [
  { href: "#manifiesto", label: "Nosotros" },
  { href: "#experiencia", label: "La App" },
  { href: "#historial", label: "Historial" },
  { href: "#descargar", label: "Descargar" },
];

export function Header() {
  const { isPlaying, isBuffering, togglePlay, release, nowPlaying } = useRadio();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  return (
    <header className="sticky top-0 z-50 border-b border-[var(--rule)] bg-[#1A0F0D]/88 backdrop-blur-md">
      <div className="mx-auto flex max-w-7xl items-center justify-between gap-4 px-5 py-3.5 sm:px-8">
        <a
          href="#en-vivo"
          className="group flex min-w-0 items-center gap-2.5 text-[var(--ink)] no-underline"
          aria-label={`${STATION.name} — Ir al inicio`}
        >
          <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-[var(--orange)] text-white transition-transform duration-200 group-hover:scale-105">
            <BahiaLogoMark className="h-5 w-5" color="#FFFFFF" />
          </span>
          <span className="flex min-w-0 flex-col leading-tight">
            <span className="truncate font-display text-base font-extrabold tracking-tight">
              Bahía Radio
            </span>
            <span className="truncate text-[11px] text-[var(--ink-muted)]">
              {nowPlaying.djName ? `En cabina: ${nowPlaying.djName}` : STATION.slogan}
            </span>
          </span>
        </a>

        <nav
          aria-label="Navegación principal"
          className="hidden items-center gap-7 md:flex"
        >
          {NAV_LINKS.map((item) => (
            <a
              key={item.href}
              href={item.href}
              className="text-sm font-medium text-[var(--ink-muted)] transition-colors hover:text-[var(--ink)]"
            >
              {item.label}
            </a>
          ))}
        </nav>

        <div className="flex items-center gap-2.5">
          <button
            type="button"
            onClick={togglePlay}
            aria-pressed={isPlaying}
            className="pill-lift hidden h-10 cursor-pointer items-center gap-2 rounded-full border border-white/25 bg-transparent px-4 text-sm font-medium text-[var(--ink)] hover:border-white/60 sm:inline-flex"
          >
            <span
              className={`h-2 w-2 rounded-full ${
                isPlaying ? "bg-[var(--orange)]" : "bg-white/40"
              }`}
              aria-hidden="true"
            />
            {isPlaying || isBuffering ? (
              <Pause className="h-3.5 w-3.5" aria-hidden="true" />
            ) : (
              <Play className="h-3.5 w-3.5 fill-current" aria-hidden="true" />
            )}
            <span>{isBuffering ? "Conectando" : isPlaying ? "Al aire" : "Escuchar"}</span>
          </button>

          <a
            href={release.apkDownloadUrl}
            className="pill-lift inline-flex h-10 shrink-0 items-center gap-2 rounded-full bg-[var(--orange)] px-4 text-sm font-semibold text-white hover:bg-[var(--orange-bright)]"
          >
            <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span className="hidden sm:inline">Descargar APK</span>
            <span className="sm:hidden">APK</span>
          </a>

          <button
            type="button"
            onClick={() => setMobileMenuOpen((v) => !v)}
            aria-expanded={mobileMenuOpen}
            aria-label={mobileMenuOpen ? "Cerrar menú" : "Abrir menú"}
            className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-white/20 text-[var(--ink)] md:hidden"
          >
            {mobileMenuOpen ? (
              <X className="h-5 w-5" aria-hidden="true" />
            ) : (
              <Menu className="h-5 w-5" aria-hidden="true" />
            )}
          </button>
        </div>
      </div>

      {mobileMenuOpen && (
        <nav
          aria-label="Navegación móvil"
          className="border-t border-[var(--rule)] bg-[#1A0F0D] px-5 py-4 md:hidden"
        >
          <div className="flex flex-col gap-3">
            {NAV_LINKS.map((item) => (
              <a
                key={item.href}
                href={item.href}
                onClick={() => setMobileMenuOpen(false)}
                className="py-1.5 text-base font-medium text-[var(--ink)]"
              >
                {item.label}
              </a>
            ))}
          </div>
        </nav>
      )}
    </header>
  );
}
