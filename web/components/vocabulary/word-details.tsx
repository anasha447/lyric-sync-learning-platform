"use client";

import { Bookmark, Pause, Play, X } from "lucide-react";
import Link from "next/link";
import { WithArticle } from "@/components/player/words/word-card";
import { SongCover } from "@/components/songs/song-cover";
import { cn } from "@/lib/utils";
import { articleOf, markedParts, type HeardIn, type SavedWord } from "@/lib/words/word-list";
import { GENDERS, keyForms } from "@/lib/words/words";

type Named = Pick<SavedWord, "lemma" | "partOfSpeech" | "gender">;

export const genderColour = (word: Named) => (articleOf(word) && word.gender ? GENDERS[word.gender].color : undefined);

/** What the colour says, for screen readers. */
export const GenderNote = ({ word }: { word: Named }) =>
  articleOf(word) && word.gender ? <span lang="en" className="sr-only">, {GENDERS[word.gender].name}</span> : null;

/** The line, with the saved word in its colour. Bright words stand out from a quiet line; loud ones are for the open card. */
export function LineWithWord({ word, line, quiet = false }: { word: Named; line: Pick<HeardIn, "text" | "words">; quiet?: boolean }) {
  return markedParts(line.text, line.words).map(({ text, marked }, i) => (
    <span key={i} className={marked ? cn("text-ink", quiet && "font-semibold", genderColour(word)) : undefined}>
      {text}
    </span>
  ));
}

type Props = {
  word: SavedWord;
  titleId: string;
  hearing: boolean;
  onHear: () => void;
  onClose: () => void;
  onRemove: () => void;
};

/** An open saved word (DESIGN.md → Layout → Saved words). */
export function WordDetails({ word, titleId, hearing, onHear, onClose, onRemove }: Props) {
  const article = articleOf(word);
  const forms = keyForms(word);
  const line = word.heardIn;
  const Icon = hearing ? Pause : Play;
  return (
    <div className="flex flex-col gap-4.5">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h2 id={titleId} lang="de" className="font-display text-display break-words text-ink max-lg:text-[1.625rem]">
            {article && <span className={genderColour(word)}>{article} </span>}
            {word.lemma}
            <GenderNote word={word} />
          </h2>
          {word.meanings.length > 0 && <p className="mt-0.5 text-[1.0625rem] leading-snug text-meaning">{word.meanings.join(", ")}</p>}
        </div>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close the word"
          className="-mt-1.5 -mr-2.5 inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink"
        >
          <X size={20} strokeWidth={1.5} aria-hidden />
        </button>
      </div>

      {forms.length > 0 && (
        <dl className="flex flex-col gap-0.5">
          {forms.map(({ name, text }) => (
            <div key={name} className="flex items-baseline gap-3">
              <dt className="w-16 shrink-0 text-label text-ink-muted">{name}</dt>
              <dd lang="de" className="text-reading text-ink">
                <WithArticle text={text} />
              </dd>
            </div>
          ))}
        </dl>
      )}

      {line ? (
        <>
          <div className="flex items-center gap-3.5">
            <button
              type="button"
              onClick={onHear}
              aria-pressed={hearing}
              aria-label={`Hear the line: ${line.text}`}
              className="inline-flex size-11 shrink-0 items-center justify-center rounded-pill bg-sound text-on-sound transition-transform duration-(--duration-instant) active:scale-94"
            >
              <Icon size={18} fill="currentColor" strokeWidth={1.5} aria-hidden />
            </button>
            <div className="min-w-0">
              <p lang="de" className="font-display text-[1.0625rem] leading-snug font-semibold text-ink">
                <LineWithWord word={word} line={line} />
              </p>
              {line.translation && <p className="mt-0.5 text-label text-meaning">{line.translation}</p>}
            </div>
          </div>
          <Link href={`/songs/${line.songSlug}`} prefetch={false} className="group flex items-center gap-3 rounded-md">
            <SongCover slug={line.songSlug} title={line.songTitle} decorative className="size-11 shrink-0 rounded-md" />
            <span className="min-w-0">
              <span lang="de" className="block truncate font-display text-title text-ink group-hover:text-violet-light">
                {line.songTitle}
              </span>
              <span className="text-label text-ink-muted">{word.sightings === 1 ? "Heard in 1 line" : `Heard in ${word.sightings} lines`}</span>
            </span>
          </Link>
        </>
      ) : (
        <p className="text-body text-ink-muted">The song of this word isn&apos;t in the library now.</p>
      )}

      <button
        type="button"
        aria-pressed
        title="Take the word out"
        onClick={onRemove}
        className="-my-1 inline-flex h-(--size-control) items-center gap-2 self-start rounded-pill font-display text-title text-ink hover:text-violet-light"
      >
        <Bookmark size={16} strokeWidth={1.5} fill="currentColor" aria-hidden className="text-gender-der" />
        Saved
      </button>
    </div>
  );
}
