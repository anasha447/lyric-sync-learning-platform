"use client";

import { ChevronRight } from "lucide-react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useState } from "react";
import { useReviewCounts } from "@/lib/review/reviews";
import { cn } from "@/lib/utils";
import { isActive, navGroups, type NavItem, type NavPage } from "./nav";
import { whenOpen } from "./use-sidebar";

const row = "relative flex h-(--size-nav-row) w-full shrink-0 items-center rounded-md font-display text-body font-medium transition-colors duration-(--duration-instant)";
const quiet = "text-ink-muted hover:bg-card/50 hover:text-ink";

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
          {items.map((item) => {
            if (item.pages) return <NavSection key={item.href} item={item} pages={item.pages} open={open} />;
            const active = isActive(pathname, item.href);
            return (
              <Link
                key={item.href}
                href={item.href}
                aria-current={active ? "page" : undefined}
                title={open ? undefined : item.label}
                className={cn(row, active ? "bg-card text-ink" : quiet)}
              >
                <NavIcon item={item} />
                <span className={cn("ml-1", whenOpen)}>{item.label}</span>
              </Link>
            );
          })}
        </div>
      ))}
    </nav>
  );
}

const NavIcon = ({ item: { icon: Icon, color } }: { item: NavItem }) => (
  <span className="inline-flex w-12 shrink-0 justify-center">
    <Icon strokeWidth={1.5} className={cn("size-(--size-nav-icon)", color)} aria-hidden />
  </span>
);

/** An entry that opens its pages below it, and stays open. With only the icons it leads to the first page. */
function NavSection({ item, pages, open }: { item: NavItem; pages: NavPage[]; open: boolean }) {
  const pathname = usePathname();
  const router = useRouter();
  const counts = useReviewCounts();
  const here = isActive(pathname, item.href);
  const [wanted, setWanted] = useState<boolean | null>(null);
  const expanded = wanted ?? here;
  const due = pages.reduce((sum, { exercise }) => sum + counts[exercise], 0);

  const onClick = () => {
    if (open) return setWanted(!expanded);
    setWanted(true);
    router.push(pages[0].href);
  };

  return (
    <div className="flex flex-col gap-1">
      <button
        type="button"
        onClick={onClick}
        aria-expanded={open ? expanded : undefined}
        aria-label={due > 0 ? `${item.label}, ${due} due` : item.label}
        title={open ? undefined : item.label}
        className={cn(row, here ? "text-ink" : quiet, here && !(open && expanded) && "bg-card")}
      >
        <NavIcon item={item} />
        {due > 0 && !open && <span aria-hidden className="absolute top-2 left-7.5 size-2 rounded-pill bg-sound" />}
        <span className={cn("ml-1", whenOpen)}>{item.label}</span>
        <span aria-hidden className={cn("ml-auto flex items-center gap-2 pr-3", whenOpen)}>
          {due > 0 && !expanded && <span className="font-mono text-mono text-sound">{due}</span>}
          <ChevronRight size={16} strokeWidth={1.5} className={cn("text-ink-muted transition-transform duration-(--duration-standard) ease-out", expanded && "rotate-90")} />
        </span>
      </button>
      {open && expanded && (
        <ul className="fade-in flex flex-col gap-1">
          {pages.map(({ href, label, exercise }) => {
            const active = isActive(pathname, href);
            return (
              <li key={href}>
                <Link href={href} aria-current={active ? "page" : undefined} className={cn(row, "justify-between pr-3 pl-13", active ? "bg-card text-ink" : quiet)}>
                  {label}
                  {counts[exercise] > 0 && (
                    <span className="font-mono text-mono text-sound">
                      {counts[exercise]}
                      <span className="sr-only"> due</span>
                    </span>
                  )}
                </Link>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
