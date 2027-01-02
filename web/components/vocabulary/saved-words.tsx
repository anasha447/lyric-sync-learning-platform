"use client";

import { useInfiniteQuery } from "@tanstack/react-query";
import { Search } from "lucide-react";
import { AnimatePresence, motion } from "motion/react";
import { useSearchParams } from "next/navigation";
import { useEffect, useId, useRef, useState, type KeyboardEvent, type ReactNode } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { EmptyState } from "@/components/empty-state";
import { Example } from "@/components/example";
import { FilterPill, filterRow } from "@/components/filter-pill";
import { PageLights } from "@/components/songs/ambient-glow";
import { ShowMore, SongsNotLoaded } from "@/components/songs/song-grid";
import { SortMenu } from "@/components/sort-menu";
import { useAccount } from "@/lib/auth/use-session";
import { duration, ease } from "@/lib/motion";
import { usePlayingSong } from "@/lib/player/playing-song";
import { useLineSound } from "@/lib/player/use-line-sound";
import { useMediaQuery } from "@/lib/use-media-query";
import { cn } from "@/lib/utils";
import { useRemoveWord } from "@/lib/words/remove-word";
import { KINDS, MAX_SEARCH, WORD_ORDERS, wordChoiceIn, wordListQuery, wordsAddress, wordsOf, type SavedWord, type WordChoice } from "@/lib/words/word-list";
import { WordDetails } from "./word-details";
import { rowButtonId, WordRow, WordRowsSkeleton } from "./word-row";

/** Searching while somebody types would ask for every letter. */
const TYPING_MS = 250;

/** The learner's saved words (DESIGN.md → Layout → Saved words). */
export function SavedWords() {
  const account = useAccount();
  const { openAuth } = useAuthDialog();
  const [choice, setChoice] = useState<WordChoice>(wordChoiceIn(useSearchParams()));
  const query = useInfiniteQuery({ ...wordListQuery(choice), enabled: Boolean(account) });
  const { gone, remove } = useRemoveWord();
  const words = wordsOf(query.data?.pages, gone);
  const everything = !choice.text && !choice.kind;

  const choose = (changed: Partial<WordChoice>) => {
    const next = { ...choice, ...changed };
    setChoice(next);
    window.history.replaceState(window.history.state, "", wordsAddress(next));
  };

  if (account === null) {
    return (
      <Page>
        <EmptyState line="Sign up to keep the words you look up." action={{ label: "Sign up to save words", onClick: () => openAuth({ name: "sign-up" }) }} />
        <ExampleWords />
      </Page>
    );
  }
  // nothing was ever saved: there is nothing to search
  if (query.isSuccess && !query.isPlaceholderData && everything && words.length === 0 && !query.hasNextPage) {
    return (
      <Page>
        <EmptyState line="Look up a word in any song to save it." action={{ label: "Browse songs", href: "/library" }} />
        <ExampleWords />
      </Page>
    );
  }

  let list: ReactNode;
  if (query.isPending) {
    list = (
      <div aria-busy="true" aria-label="Loading your words">
        <WordRowsSkeleton />
      </div>
    );
  } else if (query.isError) {
    list = <SongsNotLoaded line="We couldn't load your words." onRetry={() => void query.refetch()} />;
  } else if (words.length === 0 && !query.hasNextPage) {
    list = <NothingFound choice={choice} onShowAll={() => choose({ text: "", kind: undefined })} />;
  } else {
    list = (
      <>
        <WordList words={words} onRemove={remove} />
        {query.hasNextPage && <ShowMore label="Show more words" busy={query.isFetchingNextPage} onClick={() => void query.fetchNextPage()} />}
      </>
    );
  }

  return (
    <Page search={<WordSearch value={choice.text} onSearch={(text) => choose({ text })} />}>
      <div className="flex flex-col gap-3">
        {/* as wide as the list: the open word stands beside both */}
        <div className="flex items-center justify-between gap-1 md:-ml-1 lg:mr-99">
          <div role="group" aria-label="Kind of word" className={filterRow}>
            <FilterPill chosen={!choice.kind} aria-pressed={!choice.kind} onClick={() => choose({ kind: undefined })}>
              All
            </FilterPill>
            {KINDS.map(({ value, label, color }) => (
              <FilterPill
                key={value}
                lang={color ? "de" : undefined}
                chosen={choice.kind === value}
                aria-pressed={choice.kind === value}
                onClick={() => choose({ kind: value })}
                className={choice.kind === value ? undefined : color}
              >
                {label}
              </FilterPill>
            ))}
          </div>
          <SortMenu options={WORD_ORDERS} value={choice.sort} onChange={(sort) => choose({ sort })} />
        </div>
        {list}
      </div>
    </Page>
  );
}

function Page({ search, children }: { search?: ReactNode; children: ReactNode }) {
  return (
    <div className="relative isolate flex flex-col gap-6 md:gap-10">
      <PageLights />
      <div className="flex items-center justify-between gap-6 max-md:contents md:min-h-(--size-control)">
        <h1 className="font-display text-headline text-ink max-md:sr-only">Saved words</h1>
        {search}
      </div>
      {children}
    </div>
  );
}

function WordSearch({ value, onSearch }: { value: string; onSearch: (text: string) => void }) {
  const [text, setText] = useState(value);
  const [asked, setAsked] = useState(value);
  // "Show all words" empties the field, too
  if (value !== asked) {
    setAsked(value);
    if (value !== text.trim()) setText(value);
  }
  const search = useRef(onSearch);
  useEffect(() => void (search.current = onSearch));
  useEffect(() => {
    const wanted = text.trim();
    if (wanted === value) return;
    const timer = setTimeout(() => search.current(wanted), TYPING_MS);
    return () => clearTimeout(timer);
  }, [text, value]);

  return (
    <form role="search" onSubmit={(event) => event.preventDefault()} className="relative w-full md:max-w-80">
      <Search size={18} strokeWidth={1.5} aria-hidden className="pointer-events-none absolute top-1/2 left-4 -translate-y-1/2 text-ink-muted" />
      <input
        type="search"
        value={text}
        onChange={(event) => setText(event.target.value)}
        maxLength={MAX_SEARCH}
        enterKeyHint="search"
        aria-label="Search your words"
        placeholder="German or English"
        className="h-(--size-control) w-full rounded-pill bg-card pr-4 pl-11 text-field text-ink placeholder:text-ink-muted"
      />
    </form>
  );
}

/** The list, with the open word beside it on a PC, and in its row's place on a phone. */
function WordList({ words, onRemove }: { words: SavedWord[]; onRemove: (word: SavedWord) => void }) {
  const beside = useMediaQuery("(min-width: 1024px)");
  const { current } = usePlayingSong();
  const sound = useLineSound();
  const [openId, setOpenId] = useState<string | null>(null);
  const opened = words.find(({ id }) => id === openId);
  const titleId = useId();

  const open = (word: SavedWord) => {
    current?.player.pause();
    setOpenId(word.id);
  };
  const close = (word: SavedWord) => {
    setOpenId(null);
    // on a phone the row is back only after this
    requestAnimationFrame(() => document.getElementById(rowButtonId(word))?.focus({ preventScroll: true }));
  };
  const details = (word: SavedWord) => (
    <WordDetails
      word={word}
      titleId={titleId}
      hearing={sound.playingId === word.id}
      onHear={() => word.heardIn && sound.toggle(word.id, word.heardIn)}
      onClose={() => close(word)}
      onRemove={() => {
        if (sound.playingId === word.id && word.heardIn) sound.toggle(word.id, word.heardIn);
        setOpenId(null);
        onRemove(word);
      }}
    />
  );
  const onKeyDown = (event: KeyboardEvent) => {
    if (event.key === "Escape" && opened) close(opened);
  };

  return (
    <div onKeyDown={onKeyDown} className="lg:grid lg:grid-cols-[minmax(0,1fr)_21.25rem] lg:items-start lg:gap-14">
      <ul aria-label="Saved words" className="flex flex-col gap-1 lg:-mx-4 lg:gap-0.5">
        {words.map((word) => {
          const isOpen = word.id === opened?.id;
          const row = (
            <WordRow
              word={word}
              open={isOpen}
              hearing={sound.playingId === word.id}
              onHear={() => word.heardIn && sound.toggle(word.id, word.heardIn)}
              onOpen={() => (isOpen ? close(word) : open(word))}
            />
          );
          return beside ? <li key={word.id}>{row}</li> : <PhoneRow key={word.id} open={isOpen} titleId={titleId} row={row} details={() => details(word)} />;
        })}
      </ul>
      {beside && (
        <AnimatePresence mode="wait">
          {opened && (
            <motion.section
              key={opened.id}
              aria-labelledby={titleId}
              initial={{ opacity: 0 }}
              animate={{ opacity: 1, transition: { duration: duration.standard, ease: ease.out } }}
              exit={{ opacity: 0, transition: { duration: duration.instant / 2, ease: ease.in } }}
              // beside the filters, and it stays while the list scrolls
              className="sticky top-8 -mt-13 rounded-xl bg-card p-6"
            >
              {details(opened)}
            </motion.section>
          )}
        </AnimatePresence>
      )}
    </div>
  );
}

const ROW_HEIGHT = 60;

/** The row grows into the open word and back, so the words below it glide. */
function PhoneRow({ open, titleId, row, details }: { open: boolean; titleId: string; row: ReactNode; details: () => ReactNode }) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (open) ref.current?.focus({ preventScroll: true });
  }, [open]);
  return (
    <motion.li
      initial={false}
      animate={{ height: open ? "auto" : ROW_HEIGHT }}
      transition={{ duration: duration.slow, ease: ease.out }}
      onAnimationComplete={() => open && ref.current?.scrollIntoView({ block: "nearest", behavior: "smooth" })}
      className="overflow-hidden rounded-xl"
    >
      {open ? (
        <section ref={ref} tabIndex={-1} aria-labelledby={titleId} className={cn("scroll-mt-18 rounded-xl bg-card p-4.5 outline-none", "scroll-mb-[calc(var(--space-bottom)+var(--player-space)+16px)]")}>
          {details()}
        </section>
      ) : (
        row
      )}
    </motion.li>
  );
}

function NothingFound({ choice: { text, kind }, onShowAll }: { choice: WordChoice; onShowAll: () => void }) {
  const line = text ? `No saved word for “${text}”.` : kind === "verb" ? "No verbs yet." : kind === "other" ? "No other words yet." : `No words with ${kind} yet.`;
  return (
    <div role="status" className="flex flex-col items-start gap-4 py-4">
      <p className="text-body text-ink-muted">{line}</p>
      <button type="button" onClick={onShowAll} className="inline-flex h-(--size-control) items-center rounded-pill bg-violet px-6 text-label text-ink">
        Show all words
      </button>
    </div>
  );
}

const EXAMPLES = [
  { word: "das Herz", gender: "neuter", color: "text-gender-das", meaning: "heart" },
  { word: "die Nacht", gender: "feminine", color: "text-gender-die", meaning: "night" },
  { word: "der Weg", gender: "masculine", color: "text-gender-der", meaning: "way, path" },
];

function ExampleWords() {
  return (
    <Example>
      <ul className="flex flex-col divide-y divide-hairline">
        {EXAMPLES.map(({ word, gender, color, meaning }) => (
          <li key={word} className="flex items-baseline justify-between gap-4 py-3 first:pt-0 last:pb-0">
            <span lang="de" className={cn("font-display text-title", color)}>
              {word}
              <span lang="en" className="sr-only">, {gender}</span>
            </span>
            <span className="text-body text-meaning">{meaning}</span>
          </li>
        ))}
      </ul>
    </Example>
  );
}
