"use client";

import { ChevronLeft, ChevronRight } from "lucide-react";
import Link from "next/link";
import { Logo } from "@/components/logo";
import { cn } from "@/lib/utils";
import { AccountCard } from "./account-card";
import { NavList } from "./nav-list";
import { useSidebar, whenOpen } from "./use-sidebar";

const arrow = "hidden size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink";

/**
 * Tablet and desktop: 64 px of icons, or 240 px with the names (DESIGN.md → Navigation). The icons
 * never move, so nothing jumps while it opens; the page beside it makes room (globals.css → --sidebar-space).
 */
export function Sidebar() {
  const { open, toggle, handlers } = useSidebar();
  return (
    <aside
      {...handlers}
      data-open={open ? "" : undefined}
      className="group/sidebar fixed inset-y-0 left-0 z-40 hidden w-(--width-sidebar-collapsed) flex-col overflow-hidden bg-frame whitespace-nowrap transition-[width] duration-(--duration-standard) ease-out data-open:w-(--width-sidebar) md:flex"
    >
      <div className="flex h-16 shrink-0 items-center">
        <Link href="/home" className="flex h-11 flex-1 items-center rounded-md font-display text-title text-ink">
          <span className="inline-flex w-(--width-sidebar-collapsed) shrink-0 justify-center">
            <Logo className="w-8" />
          </span>
          <span className={cn("-ml-2", whenOpen)}>Deutify</span>
        </Link>
        <button type="button" onClick={toggle} aria-label="Close the sidebar" title="Close (Ctrl+B)" className={cn(arrow, "mr-3", open && "inline-flex")}>
          <ChevronLeft size={18} strokeWidth={1.5} aria-hidden />
        </button>
      </div>

      <NavList open={open} />

      {/* for fingers and the keyboard; the mouse only has to rest on the sidebar */}
      <button type="button" onClick={toggle} aria-label="Open the sidebar" title="Open (Ctrl+B)" className={cn(arrow, "mx-auto", !open && "inline-flex")}>
        <ChevronRight size={18} strokeWidth={1.5} aria-hidden />
      </button>
      <AccountCard />
    </aside>
  );
}
