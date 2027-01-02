"use client";

import { Check, Ellipsis } from "lucide-react";
import { useCallback, useEffect, useRef, useState, useSyncExternalStore, type KeyboardEvent } from "react";
import { useDismiss } from "@/lib/use-dismiss";
import { cn } from "@/lib/utils";
import { readStored, writeStored } from "@/lib/words/storage";

type Language = "german" | "english";

const KEY = "lyricsync.card-front";
const CHANGED = "lyricsync:card-front";
const subscribe = (changed: () => void) => {
  window.addEventListener(CHANGED, changed);
  return () => window.removeEventListener(CHANGED, changed);
};

/** Which language is on the front of the cards. The browser remembers it. */
export function useLanguageFirst() {
  const first = useSyncExternalStore<Language>(
    subscribe,
    () => (readStored(KEY) === "english" ? "english" : "german"),
    () => "german",
  );
  const choose = (language: Language) => {
    writeStored(KEY, language);
    window.dispatchEvent(new Event(CHANGED));
  };
  return { first, choose };
}

const LANGUAGES = [
  { value: "german", label: "German first" },
  { value: "english", label: "English first" },
] as const;
const row = "flex h-12 w-full items-center justify-between rounded-md px-3.5 text-left font-display text-title font-medium text-ink -outline-offset-2 hover:bg-ink/8";

/** What is rarely needed, out of the way. */
export function CardMenu({ language, onRemove }: { language: ReturnType<typeof useLanguageFirst>; onRemove?: () => void }) {
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);
  const openerRef = useRef<HTMLButtonElement>(null);
  const menuRef = useRef<HTMLDivElement>(null);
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
    const items = [...(menuRef.current?.querySelectorAll<HTMLElement>("button") ?? [])];
    const now = items.indexOf(document.activeElement as HTMLElement);
    const next = { ArrowDown: now + 1, ArrowUp: now - 1, Home: 0, End: items.length - 1 }[event.key];
    if (next === undefined) return;
    event.preventDefault();
    items.at(next % items.length)?.focus();
  };

  return (
    <div ref={rootRef} onKeyDown={onKeyDown} className="absolute top-3 right-3 z-10">
      <button
        ref={openerRef}
        type="button"
        aria-haspopup="menu"
        aria-expanded={open}
        aria-label="More for this word"
        onClick={() => setOpen(!open)}
        className={cn("inline-flex size-11 items-center justify-center rounded-pill hover:text-ink", open ? "bg-ink/8 text-ink" : "text-ink-muted")}
      >
        <Ellipsis size={20} aria-hidden />
      </button>
      {open && (
        <div
          ref={menuRef}
          role="menu"
          aria-label="More for this word"
          className="fade-in absolute top-full right-0 mt-1 w-54 cursor-default rounded-lg border border-hairline bg-card p-1.5 shadow-overlay"
        >
          {LANGUAGES.map(({ value, label }) => (
            <button
              key={value}
              type="button"
              role="menuitemradio"
              aria-checked={language.first === value}
              tabIndex={-1}
              onClick={() => {
                language.choose(value);
                leave();
              }}
              className={row}
            >
              {label}
              {language.first === value && <Check size={18} strokeWidth={2} aria-hidden className="text-violet-light" />}
            </button>
          ))}
          {onRemove && (
            <>
              <div role="separator" className="mx-3.5 my-1.5 h-px bg-hairline" />
              <button
                type="button"
                role="menuitem"
                tabIndex={-1}
                onClick={() => {
                  setOpen(false);
                  onRemove();
                }}
                className={row}
              >
                Remove this word
              </button>
            </>
          )}
        </div>
      )}
    </div>
  );
}
