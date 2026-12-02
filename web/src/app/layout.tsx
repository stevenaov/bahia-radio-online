import type { Metadata, Viewport } from "next";
import {
  Anton,
  Bricolage_Grotesque,
  Hanken_Grotesk,
  IBM_Plex_Mono,
} from "next/font/google";
import "./globals.css";

const anton = Anton({
  subsets: ["latin"],
  weight: ["400"],
  variable: "--font-poster",
  display: "swap",
});

const bricolage = Bricolage_Grotesque({
  subsets: ["latin"],
  weight: ["600", "700", "800"],
  variable: "--font-display",
  display: "swap",
});

const hanken = Hanken_Grotesk({
  subsets: ["latin"],
  weight: ["400", "500", "600"],
  variable: "--font-body",
  display: "swap",
});

const ibmMono = IBM_Plex_Mono({
  subsets: ["latin"],
  weight: ["400", "500"],
  variable: "--font-mono",
  display: "swap",
});

export const metadata: Metadata = {
  title: "Bahía Radio Online — Siempre contigo | En vivo 24/7 y App Android",
  description:
    "Escucha Bahía Radio Online en vivo las 24 horas y descarga la aplicación oficial nativa para Android con aviso de locutor en cabina, peticiones, favoritas y actualizaciones automáticas.",
  icons: {
    icon: "/bahia-logo.svg",
  },
  openGraph: {
    title: "Bahía Radio Online — Siempre contigo",
    description:
      "Radio en vivo 24/7 y app oficial nativa para Android. Siempre contigo.",
    type: "website",
    locale: "es_EC",
  },
};

export const viewport: Viewport = {
  themeColor: "#1A0F0D",
  width: "device-width",
  initialScale: 1,
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="es"
      className={`${anton.variable} ${bricolage.variable} ${hanken.variable} ${ibmMono.variable}`}
    >
      <body className="antialiased selection:bg-[#F45D22] selection:text-white">
        <a href="#contenido-principal" className="skip-link">
          Ir al contenido principal
        </a>
        {children}
      </body>
    </html>
  );
}
