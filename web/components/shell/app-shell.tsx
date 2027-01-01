"use client";

import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { Sidebar } from "./sidebar";
import { TabBar } from "./tab-bar";

/** The navigation around every page, except the landing page, which fills the whole width on its own. */
export function AppShell({ children }: { children: ReactNode }) {
  if (usePathname() === "/") {
    return (
      <main id="main" className="min-h-dvh overflow-x-clip">
        {children}
      </main>
    );
  }
  return (
    <>
      <Sidebar />
      <main
        id="main"
        className="min-h-dvh px-4 pt-8 pb-[calc(var(--height-tab-bar)+2rem)] md:pl-[calc(var(--sidebar-space)+24px)] md:pr-6 md:pb-12 lg:pl-[calc(var(--sidebar-space)+32px)] lg:pr-8"
      >
        <div className="mx-auto w-full max-w-(--width-content)">{children}</div>
      </main>
      <TabBar />
    </>
  );
}
