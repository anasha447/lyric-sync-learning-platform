"use client";

import { Search } from "lucide-react";
import { useRouter } from "next/navigation";
import { useEffect, useRef, type FormEvent } from "react";
import { cn } from "@/lib/utils";
import { TypedWords } from "./typed-words";

/** The address with this at its end puts the cursor into the library's search field. */
export const SEARCH_HASH = "#search";
const MAX_LENGTH = 80;
const SEARCHED = ["song", "artist", "level"];

/** Searches after Enter and shows the songs in the library. An empty search shows all of them. */
export function SearchField({ value = "", className }: { value?: string; className?: string }) {
  const router = useRouter();
  const ref = useRef<HTMLInputElement>(null);
  useEffect(() => {
    if (window.location.hash === SEARCH_HASH) ref.current?.focus();
  }, []);

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    const text = ref.current?.value.trim() ?? "";
    ref.current?.blur(); // a phone's keyboard would cover the songs
    router.push(text ? `/library?${new URLSearchParams({ q: text })}` : "/library");
  };

  return (
    <form role="search" onSubmit={onSubmit} className={cn("relative", className)}>
      <Search size={18} strokeWidth={1.5} aria-hidden className="pointer-events-none absolute top-1/2 left-4 -translate-y-1/2 text-ink-muted" />
      <input
        ref={ref}
        key={value}
        type="search"
        name="q"
        defaultValue={value}
        maxLength={MAX_LENGTH}
        enterKeyHint="search"
        aria-label="Search songs"
        placeholder=" " // the words over it stand in its place
        className="h-(--size-control) w-full peer rounded-pill bg-card pr-4 pl-11 text-field text-ink"
      />
      <span aria-hidden className="pointer-events-none absolute inset-y-0 left-11 hidden items-center text-field whitespace-pre text-ink-muted peer-placeholder-shown:flex">
        Search <TypedWords words={SEARCHED} />
      </span>
    </form>
  );
}
