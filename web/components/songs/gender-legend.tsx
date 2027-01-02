"use client";

import { Info } from "lucide-react";
import { useCallback, useId, useRef, useState } from "react";
import { useDismiss } from "@/lib/use-dismiss";
import { cn } from "@/lib/utils";
import { GENDERS } from "@/lib/words/words";

/**
 * The ⓘ of the song page: it opens what the colours of the nouns mean (DESIGN.md → The Marker Rule).
 */
export function GenderLegend() {
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);
  const openerRef = useRef<HTMLButtonElement>(null);
  const panelId = useId();

  useDismiss(rootRef, open, useCallback(() => setOpen(false), []));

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
        aria-label="der, die, das: what the colours mean"
        title="What the colours mean"
        className="inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted transition-colors duration-(--duration-instant) hover:bg-card/50 hover:text-ink"
      >
        <Info size={20} strokeWidth={1.5} aria-hidden />
      </button>

      {open && (
        <div
          id={panelId}
          className="absolute top-full right-0 z-30 mt-1 w-60 rounded-lg border border-hairline bg-card p-4 text-left shadow-overlay"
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
