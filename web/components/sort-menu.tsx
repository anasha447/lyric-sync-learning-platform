"use client";

import { ArrowDownWideNarrow, Check, ChevronDown } from "lucide-react";
import { useCallback, useEffect, useId, useRef, useState, type KeyboardEvent } from "react";
import { useDismiss } from "@/lib/use-dismiss";
import { cn } from "@/lib/utils";

type Option<T extends string> = { value: T; label: string };

/** "Sort by". A PC shows the order in words; a phone has room for the icon only. */
export function SortMenu<T extends string>({ options, value, onChange }: { options: readonly Option<T>[]; value: T; onChange: (value: T) => void }) {
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);
  const openerRef = useRef<HTMLButtonElement>(null);
  const menuRef = useRef<HTMLDivElement>(null);
  const id = useId();
  const close = useCallback(() => setOpen(false), []);
  useDismiss(rootRef, open, close);
  useEffect(() => {
    if (open) menuRef.current?.querySelector<HTMLElement>("[aria-checked=true]")?.focus();
  }, [open]);

  const leave = () => {
    setOpen(false);
    openerRef.current?.focus();
  };
  const onKeyDown = (event: KeyboardEvent) => {
    if (!open) return;
    if (event.key === "Escape") return leave();
    if (event.key === "Tab") return setOpen(false);
    const items = [...(menuRef.current?.querySelectorAll<HTMLElement>("[role=menuitemradio]") ?? [])];
    const now = items.indexOf(document.activeElement as HTMLElement);
    const next = { ArrowDown: now + 1, ArrowUp: now - 1, Home: 0, End: items.length - 1 }[event.key];
    if (next === undefined) return;
    event.preventDefault();
    items.at(next % items.length)?.focus();
  };

  const label = options.find((option) => option.value === value)?.label ?? "";
  return (
    <div ref={rootRef} onKeyDown={onKeyDown} className="relative shrink-0">
      <button
        ref={openerRef}
        type="button"
        aria-haspopup="menu"
        aria-expanded={open}
        aria-controls={open ? id : undefined}
        aria-label={`Sort by: ${label}`}
        onClick={() => setOpen(!open)}
        className="inline-flex h-(--size-control) items-center justify-center gap-1.5 rounded-pill text-label text-ink transition-colors duration-(--duration-instant) hover:bg-card/50 max-md:w-(--size-control) md:px-3"
      >
        <ArrowDownWideNarrow size={20} strokeWidth={1.5} aria-hidden className="md:hidden" />
        <span className="max-md:hidden">{label}</span>
        <ChevronDown size={16} strokeWidth={1.5} aria-hidden className="text-ink-muted max-md:hidden" />
      </button>
      {open && (
        <div
          ref={menuRef}
          id={id}
          role="menu"
          aria-label="Sort by"
          className="absolute top-full right-0 z-30 mt-1 flex w-48 flex-col rounded-lg border border-hairline bg-card p-1 shadow-overlay"
        >
          {options.map((option) => (
            <button
              key={option.value}
              type="button"
              role="menuitemradio"
              aria-checked={option.value === value}
              tabIndex={-1}
              onClick={() => {
                onChange(option.value);
                leave();
              }}
              className={cn(
                "flex h-(--size-control) items-center justify-between rounded-md px-3 text-label transition-colors duration-(--duration-instant) hover:bg-ink/8",
                option.value === value ? "text-ink" : "text-ink-muted",
              )}
            >
              {option.label}
              {option.value === value && <Check size={16} strokeWidth={1.5} aria-hidden />}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
