import React from "react";

export function BahiaLogoMark({
  className = "h-8 w-8",
  color = "currentColor",
}: {
  className?: string;
  color?: string;
}) {
  return (
    <svg
      viewBox="0 0 512 456"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
    >
      <path
        d="M210 56 A88 88 0 0 0 210 170"
        stroke={color}
        strokeWidth="22"
        strokeLinecap="round"
      />
      <path
        d="M230 80 A52 52 0 0 0 230 146"
        stroke={color}
        strokeWidth="22"
        strokeLinecap="round"
      />
      <path
        d="M302 56 A88 88 0 0 1 302 170"
        stroke={color}
        strokeWidth="22"
        strokeLinecap="round"
      />
      <path
        d="M282 80 A52 52 0 0 1 282 146"
        stroke={color}
        strokeWidth="22"
        strokeLinecap="round"
      />
      <circle cx="256" cy="113" r="20" fill={color} />
      <path
        d="M228 198 L256 124 L284 198"
        stroke={color}
        strokeWidth="22"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <rect
        x="78"
        y="198"
        width="356"
        height="212"
        rx="50"
        stroke={color}
        strokeWidth="24"
      />
      <rect
        x="118"
        y="238"
        width="276"
        height="54"
        rx="14"
        stroke={color}
        strokeWidth="18"
      />
      <line
        x1="176"
        y1="240"
        x2="176"
        y2="274"
        stroke="#E85035"
        strokeWidth="18"
        strokeLinecap="round"
      />
      <g stroke={color} strokeWidth="20" strokeLinecap="round">
        <line x1="136" y1="320" x2="136" y2="372" />
        <line x1="172" y1="320" x2="172" y2="372" />
        <line x1="208" y1="320" x2="208" y2="372" />
        <line x1="244" y1="320" x2="244" y2="372" />
      </g>
      <circle cx="344" cy="346" r="34" stroke={color} strokeWidth="18" />
      <circle cx="344" cy="346" r="13" fill={color} />
    </svg>
  );
}

export function WhatsAppIcon({ className = "h-5 w-5" }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden="true">
      <path
        fill="#25D366"
        d="M12.04 2C6.58 2 2.13 6.45 2.13 11.91c0 1.75.46 3.45 1.32 4.95L2.05 22l5.25-1.38c1.45.79 3.08 1.21 4.74 1.21 5.46 0 9.91-4.45 9.91-9.91 0-2.65-1.03-5.14-2.9-7.01A9.82 9.82 0 0 0 12.04 2Zm5.82 14.01c-.25.7-1.44 1.34-2 1.42-.51.08-1.15.11-1.86-.12-.43-.14-.98-.32-1.69-.63-2.97-1.28-4.91-4.29-5.06-4.49-.15-.2-1.21-1.61-1.21-3.07 0-1.46.76-2.18 1.03-2.48.27-.3.59-.37.79-.37.2 0 .4 0 .57.01.18.01.43-.07.67.51.25.6.84 2.06.92 2.21.07.15.12.32.02.52-.1.2-.15.32-.3.5-.15.17-.31.39-.45.52-.15.15-.3.31-.13.61.17.3.77 1.27 1.65 2.06 1.14 1.01 2.1 1.33 2.4 1.48.3.15.47.12.64-.07.17-.2.74-.86.94-1.16.2-.3.4-.25.67-.15.27.1 1.73.82 2.03.97.3.15.5.22.57.35.07.12.07.72-.18 1.42Z"
      />
    </svg>
  );
}

export function FacebookIcon({ className = "h-5 w-5" }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden="true">
      <path
        fill="#1877F2"
        d="M24 12.073C24 5.405 18.627 0 12 0S0 5.405 0 12.073C0 18.1 4.388 23.094 10.125 24v-8.437H7.078v-3.49h3.047V9.412c0-3.026 1.792-4.697 4.533-4.697 1.312 0 2.686.236 2.686.236v2.971H15.83c-1.491 0-1.956.93-1.956 1.886v2.265h3.328l-.532 3.49h-2.796V24C19.612 23.094 24 18.1 24 12.073Z"
      />
    </svg>
  );
}

export function AndroidIcon({ className = "h-5 w-5" }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden="true">
      <path
        fill="currentColor"
        d="M17.523 15.341a.96.96 0 1 1 0-1.92.96.96 0 0 1 0 1.92Zm-11.046 0a.96.96 0 1 1 0-1.92.96.96 0 0 1 0 1.92Zm11.405-6.02 1.997-3.459a.416.416 0 0 0-.152-.567.416.416 0 0 0-.568.152L17.137 8.95A12.13 12.13 0 0 0 12 7.813c-1.855 0-3.603.409-5.137 1.137L4.841 5.447a.416.416 0 0 0-.568-.152.416.416 0 0 0-.152.567l1.997 3.459C2.688 11.186.343 14.658 0 18.761h24c-.343-4.103-2.688-7.575-6.118-9.44Z"
      />
    </svg>
  );
}

export function GitHubIcon({ className = "h-5 w-5" }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden="true">
      <path
        fill="currentColor"
        d="M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"
      />
    </svg>
  );
}

export function TideWaveUnderline({ className = "w-full h-3.5" }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 280 18"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      preserveAspectRatio="none"
      aria-hidden="true"
    >
      <path
        d="M3 10.5C24 3 44 15 66 9.5C88 4 110 15 134 9.5C158 4 180 15 204 9.5C228 4 252 14.5 277 8.5"
        stroke="#E85035"
        strokeWidth="4.2"
        strokeLinecap="round"
      />
    </svg>
  );
}
