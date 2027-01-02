"use client";

import { Bookmark, Music, Pause, Play } from "lucide-react";
import { SongCover } from "@/components/songs/song-cover";
import { cn } from "@/lib/utils";
import { fullName, type SavedWord } from "@/lib/words/word-list";
import { GenderNote, genderColour, LineWithWord } from "./word-details";

type Props = { word: SavedWord; open: boolean; hearing: boolean; onHear: () => void; onOpen: () => void; onRemove: () => void };

/** The button that opens a word; the focus goes back to it. */
export const rowButtonId = (word: SavedWord) => `word-${word.id}`;

/** One saved word: its line to hear, the word, its meaning, where there is room the line to read, and the way out of the list. */
export function WordRow({ word, open, hearing, onHear, onOpen, onRemove }: Props) {
  const name = fullName(word);
  const Icon = hearing ? Pause : Play;
  return (
    <div className={cn("flex items-center gap-3.5 rounded-lg transition-colors duration-(--duration-instant) lg:gap-4.5 lg:px-4", open ? "bg-violet/20" : "lg:hover:bg-card/60")}>
      {word.heardIn ? (
        <button type="button" onClick={onHear} aria-pressed={hearing} aria-label={`Hear the line with ${name}`} className="relative size-11 shrink-0 rounded-md -outline-offset-2">
          <SongCover slug={word.heardIn.songSlug} title={word.heardIn.songTitle} decorative className="size-11 rounded-md" />
          <span
            aria-hidden
            className={cn("absolute inset-0 m-auto flex size-6.5 items-center justify-center rounded-pill", hearing ? "bg-sound text-on-sound" : "bg-page/80 text-ink")}
          >
            <Icon size={12} fill="currentColor" strokeWidth={1.5} />
          </span>
        </button>
      ) : (
        <span aria-hidden className="flex size-11 shrink-0 items-center justify-center rounded-md bg-card text-ink-muted">
          <Music size={18} strokeWidth={1.5} />
        </span>
      )}
      <button
        id={rowButtonId(word)}
        type="button"
        aria-expanded={open}
        onClick={onOpen}
        className="min-h-15 min-w-0 flex-1 py-1.5 text-left -outline-offset-2 lg:grid lg:grid-cols-[minmax(0,10rem)_minmax(0,1fr)] lg:items-center lg:gap-5 xl:grid-cols-[10rem_8.75rem_minmax(0,1fr)]"
      >
        <span lang="de" className={cn("block font-display text-[1.125rem] leading-6 font-semibold text-ink max-lg:truncate lg:break-words", genderColour(word))}>
          {name}
          <GenderNote word={word} />
        </span>
        <span className="line-clamp-2 text-label text-meaning max-lg:line-clamp-1 lg:text-reading">{word.meanings.join(", ")}</span>
        {word.heardIn && (
          <span lang="de" className="truncate text-reading text-ink-muted max-xl:hidden">
            <LineWithWord word={word} line={word.heardIn} quiet />
          </span>
        )}
      </button>
      <button
        type="button"
        onClick={onRemove}
        aria-label={`Remove ${name} from Saved words`}
        title="Remove from Saved words"
        className="group/save -mr-2.5 inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill -outline-offset-2 transition-colors duration-(--duration-instant) hover:bg-ink/8"
      >
        <Bookmark size={18} strokeWidth={1.5} fill="currentColor" aria-hidden className="text-gender-der group-hover/save:fill-none" />
      </button>
    </div>
  );
}

export function WordRowsSkeleton() {
  return (
    <div aria-hidden className="flex flex-col gap-1">
      {[40, 28, 36, 24, 44, 32, 30, 38].map((width, i) => (
        <div key={i} className="flex h-15 items-center gap-3.5 motion-safe:animate-pulse lg:gap-4.5">
          <span className="size-11 shrink-0 rounded-md bg-card" />
          <span className="flex flex-1 flex-col gap-2">
            <span className="h-4 rounded-sm bg-card" style={{ width: `${width}%` }} />
            <span className="h-3 w-1/4 rounded-sm bg-card" />
          </span>
        </div>
      ))}
    </div>
  );
}
