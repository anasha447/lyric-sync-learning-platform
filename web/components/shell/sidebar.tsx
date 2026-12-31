"use client";

import { AudioLines, Pin, PinOff } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";
import { AccountCard } from "./account-card";
import { isActive, sidebarGroups } from "./nav";
import { useSidebar, whenOpen } from "./use-sidebar";

/**
 * Tablet and desktop: 64 px of icons that open to 240 px under the mouse or the keyboard
 * (DESIGN.md → Navigation). The icons never move, so nothing jumps while it opens.
 */
export function Sidebar() {
  const pathname = usePathname();
  const { open, pinned, togglePin, handlers } = useSidebar();
  const PinIcon = pinned ? PinOff : Pin;
  return (
    <aside
      {...handlers}
      data-open={open ? "" : undefined}
      className={cn(
        "group/sidebar fixed inset-y-0 left-0 z-40 hidden w-(--width-sidebar-collapsed) flex-col overflow-hidden rounded-r-xl border-r border-hairline bg-frame whitespace-nowrap md:flex",
        "transition-[width,box-shadow] duration-(--duration-standard) ease-out data-open:w-(--width-sidebar)",
        !pinned && "data-open:shadow-overlay",
      )}
    >
      <div className="flex h-16 shrink-0 items-center">
        <Link href="/" className="flex h-11 flex-1 items-center rounded-md font-display text-title text-ink">
          <span className="inline-flex w-(--width-sidebar-collapsed) shrink-0 justify-center">
            <AudioLines size={22} strokeWidth={1.75} className="text-violet-light" aria-hidden />
          </span>
          <span className={cn("-ml-2", whenOpen)}>Deutify</span>
        </Link>
        <button
          type="button"
          onClick={togglePin}
          aria-pressed={pinned}
          aria-label="Keep the sidebar open"
          title={pinned ? "Let it close" : "Keep it open"}
          className={cn("mr-3 hidden size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink", open && "lg:inline-flex")}
        >
          <PinIcon size={18} strokeWidth={1.5} aria-hidden />
        </button>
      </div>

      <nav aria-label="Main" className="flex min-h-0 flex-1 flex-col gap-1 overflow-x-hidden overflow-y-auto px-2">
        {sidebarGroups.map(({ label: group, items }) => (
          <div key={group ?? "top"} role="group" aria-label={group} className="flex flex-col gap-1">
            {group && (
              <p aria-hidden className="relative flex h-9 items-end px-3 pb-1 text-label text-ink-muted">
                <span className={whenOpen}>{group}</span>
                {/* closed, a line takes the place of the word */}
                <span className="absolute inset-x-3 bottom-4 h-px bg-hairline-strong transition-opacity duration-(--duration-instant) group-data-open/sidebar:opacity-0" />
              </p>
            )}
            {items.map(({ href, label, icon: Icon, color }) => {
              const active = isActive(pathname, href);
              return (
                <Link
                  key={href}
                  href={href}
                  aria-current={active ? "page" : undefined}
                  title={open ? undefined : label}
                  className={cn(
                    "relative flex h-(--size-nav-row) items-center rounded-md font-display text-body font-medium transition-colors duration-(--duration-instant)",
                    active ? "bg-card text-ink" : "text-ink-muted hover:bg-card/50 hover:text-ink",
                  )}
                >
                  {active && <span aria-hidden className="absolute inset-y-2.5 left-0 w-[3px] rounded-pill bg-violet-light" />}
                  <span className="inline-flex w-12 shrink-0 justify-center">
                    <Icon strokeWidth={1.5} className={cn("size-(--size-nav-icon)", color)} aria-hidden />
                  </span>
                  <span className={cn("ml-1", whenOpen)}>{label}</span>
                </Link>
              );
            })}
          </div>
        ))}
      </nav>

      <AccountCard />
    </aside>
  );
}
