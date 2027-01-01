"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";
import { isActive, navGroups } from "./nav";
import { whenOpen } from "./use-sidebar";

/** The links of the sidebar and of the phone's menu. Inside a `group/sidebar`; its `data-open` shows the names. */
export function NavList({ open }: { open: boolean }) {
  const pathname = usePathname();
  return (
    <nav aria-label="Main" className="flex min-h-0 flex-1 flex-col gap-1 overflow-x-hidden overflow-y-auto px-2">
      {navGroups.map(({ label: group, items }) => (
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
                  "relative flex h-(--size-nav-row) shrink-0 items-center rounded-md font-display text-body font-medium transition-colors duration-(--duration-instant)",
                  active ? "bg-card text-ink" : "text-ink-muted hover:bg-card/50 hover:text-ink",
                )}
              >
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
  );
}
