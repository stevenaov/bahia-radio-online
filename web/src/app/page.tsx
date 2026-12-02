import React from "react";
import { Header } from "@/components/Header";
import { StudioHero } from "@/components/StudioHero";
import { ManifestoSection } from "@/components/ManifestoSection";
import { EqualizerMorphShowcase } from "@/components/EqualizerMorphShowcase";
import { TrendingHistorySection } from "@/components/TrendingHistorySection";
import { AppStageSection } from "@/components/AppStageSection";
import { CommunityAndMicFooter } from "@/components/CommunityAndMicFooter";
import { RadioProvider } from "@/components/RadioProvider";

export default function HomePage() {
  return (
    <RadioProvider>
      <div className="flex min-h-screen flex-col bg-[var(--bg)] text-[var(--ink)]">
        <Header />
        <main id="contenido-principal" className="flex-1">
          <StudioHero />
          <ManifestoSection />
          <EqualizerMorphShowcase />
          <TrendingHistorySection />
          <AppStageSection />
        </main>
        <CommunityAndMicFooter />
      </div>
    </RadioProvider>
  );
}
