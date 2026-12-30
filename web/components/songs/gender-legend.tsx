"use client";

import { Info } from "lucide-react";
import { useEffect, useId, useRef, useState } from "react";
import { cn } from "@/lib/utils";
import { useGenderLetters } from "@/lib/words/gender-letters";
import { GENDERS } from "@/lib/words/words";

/**
 * "der die das" in the colours of the nouns: always in sight on the song page. It opens what the
 * colours mean, and the switch for the letters m, f, n (DESIGN.md → The Marker Rule).
 */
export function GenderLegend() {
  const [open, setOpen] = useState(false);
  const [letters, toggleLetters] = useGenderLetters();
  const rootRef = useRef<HTMLDivElement>(null);
  const openerRef = useRef<HTMLButtonElement>(null);
  const panelId = useId();

  useEffect(() => {
    if (!open) return;
    const onPointerDown = (event: PointerEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false);
    };
    document.addEventListener("pointerdown", onPointerDown);
    return () => document.removeEventListener("pointerdown", onPointerDown);
  }, [open]);

  return (
    <div
      ref={rootRef}
      className="relative"
      onKeyDown={(event) => {
        if (event.key !== "Escape" || !open) return;
        setOpen(false);
        openerRef.current?.focus();
      }}
    >
      <button
        ref={openerRef}
        type="button"
        aria-expanded={open}
        aria-controls={open ? panelId : undefined}
        onClick={() => setOpen(!open)}
        className="inline-flex h-11 items-center gap-2 rounded-pill px-3 text-label transition-colors duration-(--duration-instant) hover:bg-plum/50"
      >
        {Object.values(GENDERS).map(({ article, color }) => (
          <span key={article} lang="de" className={color}>
            {article}
          </span>
        ))}
        <Info size={18} strokeWidth={1.5} aria-hidden className="text-ink-muted" />
        <span className="sr-only">: what the colours mean</span>
      </button>

      {open && (
        <div
          id={panelId}
          className="absolute top-full right-0 z-10 mt-1 w-72 rounded-lg border border-hairline bg-plum p-4 text-left shadow-overlay"
        >
          <p className="text-label text-ink">Nouns show their gender by colour:</p>
          <ul className="mt-2 flex flex-col gap-1 text-body text-ink">
            {Object.values(GENDERS).map(({ article, marker, name, color }) => (
              <li key={article} className="flex items-baseline gap-2">
                <span lang="de" className={cn("w-10 font-display text-title", color)}>
                  {article}
                  {letters && <sup aria-hidden className="ml-px font-body text-[0.625em] font-semibold">{marker}</sup>}
                </span>
                <span>{name}</span>
              </li>
            ))}
          </ul>
          <button
            type="button"
            role="switch"
            aria-checked={letters}
            onClick={toggleLetters}
            className="mt-2 flex min-h-11 w-full items-center justify-between gap-4 text-left text-label text-ink"
          >
            Show m, f, n on the nouns
            <span
              aria-hidden
              className={cn(
                "inline-flex h-6 w-11 shrink-0 items-center rounded-pill border p-0.5 transition-colors duration-(--duration-instant)",
                letters ? "border-violet-light bg-violet" : "border-ink-muted bg-night",
              )}
            >
              <span className={cn("size-4.5 rounded-pill bg-ink transition-transform duration-(--duration-instant)", letters && "translate-x-5")} />
            </span>
          </button>
        </div>
      )}
    </div>
  );
}
