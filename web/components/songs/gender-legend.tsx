"use client";

import { Info } from "lucide-react";
import { useEffect, useId, useRef, useState } from "react";
import { cn } from "@/lib/utils";
import { GENDERS } from "@/lib/words/words";

/**
 * "der die das" in the colours of the nouns: always in sight on the song page. It opens what the
 * colours mean (DESIGN.md → The Marker Rule).
 */
export function GenderLegend() {
  const [open, setOpen] = useState(false);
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
        className="inline-flex h-(--size-control) items-center gap-2 rounded-pill px-3 text-label transition-colors duration-(--duration-instant) hover:bg-card/50"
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
          className="absolute top-full right-0 z-10 mt-1 w-60 rounded-lg border border-hairline bg-card p-4 text-left shadow-overlay"
        >
          <p className="text-label text-ink">Nouns show their gender by colour:</p>
          <ul className="mt-2 flex flex-col gap-1 text-body text-ink">
            {Object.values(GENDERS).map(({ article, name, color }) => (
              <li key={article} className="flex items-baseline gap-2">
                <span lang="de" className={cn("w-10 font-display text-title", color)}>
                  {article}
                </span>
                <span>{name}</span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
