import type { Metadata, Viewport } from "next";
import "./globals.css";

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
    <html lang="es">
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="anonymous" />
        <link
          href="https://fonts.googleapis.com/css2?family=Anton&family=Bricolage+Grotesque:opsz,wght@12..96,600;12..96,700;12..96,800&family=Hanken+Grotesk:wght@400;500;600&family=IBM+Plex+Mono:wght@400;500&display=swap"
          rel="stylesheet"
        />
      </head>
      <body className="antialiased selection:bg-[#F45D22] selection:text-white">
        <a href="#contenido-principal" className="skip-link">
          Ir al contenido principal
        </a>
        {children}
      </body>
    </html>
  );
}
