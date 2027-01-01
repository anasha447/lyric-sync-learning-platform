"use client";

import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { MiniPlayer } from "@/components/player/controls/mini-player";
import { cn } from "@/lib/utils";
import { isActive } from "./nav";
import { PhoneBar } from "./phone-bar";
import { Sidebar } from "./sidebar";

/** The navigation around every page, except the landing page, which fills the whole width on its own. */
export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  if (pathname === "/") {
    return (
      <main id="main" className="min-h-dvh overflow-x-clip pb-(--player-space)">
        {children}
        <MiniPlayer />
      </main>
    );
  }
  // on a phone the song page has its own bar, with Back in place of the menu
  const ownBar = isActive(pathname, "/songs");
  return (
    <>
      <Sidebar />
      {!ownBar && <PhoneBar />}
      <main
        id="main"
        className={cn(
          "min-h-dvh overflow-x-clip px-4 pt-8 pb-[calc(var(--player-space)+var(--space-bottom)+2rem)] transition-[padding] duration-(--duration-standard) ease-out md:pr-6 md:pb-[calc(var(--player-space)+3rem)] md:pl-[calc(var(--sidebar-space)+24px)] lg:pr-8 lg:pl-[calc(var(--sidebar-space)+32px)]",
          !ownBar && "max-md:min-h-[calc(100dvh-3.5rem)] max-md:pt-4",
        )}
      >
        <div className="mx-auto w-full max-w-(--width-content)">{children}</div>
        <MiniPlayer />
      </main>
    </>
  );
}
