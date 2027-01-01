import type { Metadata, Viewport } from "next";
// Self-hosted fonts (ADR-0010): bundled with our assets, never loaded from Google.
import "@fontsource-variable/plus-jakarta-sans";
import "@fontsource-variable/figtree";
import "@fontsource-variable/jetbrains-mono";
import "./globals.css";
import { Providers } from "./providers";
import { AppShell } from "@/components/shell/app-shell";

export const metadata: Metadata = {
  title: { default: "Deutify", template: "%s · Deutify" },
  icons: { icon: { url: "/brand/deutify-letter-on-dark.svg", type: "image/svg+xml" } },
  description: "Learn German through music. Lyrics light up in time with the song; every word explains itself.",
};

export const viewport: Viewport = {
  themeColor: "#12081F",
  colorScheme: "dark",
  // the page reaches behind the phone's own bar; controls keep away from it with --space-bottom
  viewportFit: "cover",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <body>
        <Providers>
          <a
            href="#main"
            className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-pill focus:bg-violet focus:px-6 focus:py-3 focus:text-label focus:text-ink"
          >
            Skip to content
          </a>
          <AppShell>{children}</AppShell>
        </Providers>
      </body>
    </html>
  );
}
