"use client";

import { ChevronLeft, ChevronRight, Pause, Play } from "lucide-react";
import { motion, type PanInfo, useDragControls, useReducedMotion } from "motion/react";
import { useEffect, useLayoutEffect, useRef, useState, useSyncExternalStore, type MouseEvent, type ReactNode } from "react";
import { WithArticle } from "@/components/player/words/word-card";
import { SongCover } from "@/components/songs/song-cover";
import { GenderNote, genderColour, LineWithWord } from "@/components/vocabulary/word-details";
import { duration, ease } from "@/lib/motion";
import { useLineSound } from "@/lib/player/use-line-sound";
import { usePageSpaceKey } from "@/lib/player/use-space-key";
import type { ReviewCard } from "@/lib/review/reviews";
import { shortMeaning } from "@/lib/review/short-meaning";
import { cn } from "@/lib/utils";
import { readStored, writeStored } from "@/lib/words/storage";
import { articleOf } from "@/lib/words/word-list";
import { GENDERS, keyForms, wordTypeLabel } from "@/lib/words/words";
import { CardMenu, useLanguageFirst } from "./card-menu";

/** How far a finger moves the card for the next one, in px; a quick one needs less (px/s). */
const SWIPE_FAR = 72;
const SWIPE_FAST = 400;
const TURNED_KEY = "lyricsync.card-turned";
const noChanges = () => () => {};
const answerButton = "h-14 short:h-12 flex-1 rounded-pill font-display text-title text-ink transition-[filter,background-color] duration-(--duration-instant) active:brightness-90";
const arrow = "inline-flex size-12 items-center justify-center rounded-pill text-ink hover:bg-card/50 disabled:text-ink-muted disabled:opacity-40 disabled:hover:bg-transparent";

type Props = {
  card: ReviewCard;
  /** The first card of a round is simply there; the next ones come in. */
  first: boolean;
  /** Which way the learner went to this card; it comes in from there. */
  from?: 1 | -1;
  onBack?: () => void;
  onNext?: () => void;
  onAnswer: (known: boolean) => void;
  onRemove?: () => void;
};

/** A card that turns (DESIGN.md → Pages → Review). The word is at the same place on both sides. */
export function WordCard({ card, first, from, onBack, onNext, onAnswer, onRemove }: Props) {
  const reduceMotion = useReducedMotion() ?? false;
  const sound = useLineSound();
  const language = useLanguageFirst();
  const [turned, setTurned] = useState(false);
  const [knewHow] = useState(() => readStored(TURNED_KEY) === true);
  const knowsHow = useSyncExternalStore(noChanges, () => knewHow, () => true);
  const ref = useRef<HTMLElement>(null);
  const drag = useDragControls();
  /** A swipe ends with a click, which must not turn the card or press a button. */
  const swiped = useRef(false);
  const hearing = sound.playingId === card.id;
  const { line } = card;
  const english = language.first === "english";

  const turn = () => {
    writeStored(TURNED_KEY, true);
    setTurned(!turned);
  };
  const hear = () => sound.toggle(card.id, line);
  usePageSpaceKey(turn);

  // the button that was pressed has gone: the keyboard goes on at the card
  useLayoutEffect(() => {
    if (!first) ref.current?.focus({ preventScroll: true });
  }, [first]);
  useEffect(() => {
    if (turned) ref.current?.focus({ preventScroll: true });
  }, [turned]);

  const latest = useRef({ turn, onBack, onNext });
  useEffect(() => void (latest.current = { turn, onBack, onNext }));
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      const target = event.target as HTMLElement;
      if (event.defaultPrevented || event.ctrlKey || event.altKey || event.metaKey || document.querySelector("dialog[open], [aria-modal='true']")) return;
      if (target.closest("input, textarea, [role='menu'], [role='slider']")) return;
      if (event.key === "ArrowLeft") latest.current.onBack?.();
      else if (event.key === "ArrowRight") latest.current.onNext?.();
      else if (event.key === "Enter" && !event.repeat && !target.closest("a, button")) latest.current.turn();
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, []);

  const onClick = (event: MouseEvent) => {
    if (!(event.target as HTMLElement).closest("a, button, [role='menu']")) turn();
  };

  const onSwipe = (_: unknown, { offset, velocity }: PanInfo) => {
    const far = Math.abs(offset.x) > SWIPE_FAR || (Math.abs(offset.x) > SWIPE_FAR / 3 && Math.abs(velocity.x) > SWIPE_FAST);
    if (far) (offset.x < 0 ? onNext : onBack)?.();
  };

  const word = (
    <h2 lang="de" className={cn("max-w-full font-display leading-[1.2] font-bold tracking-[-0.02em] break-words hyphens-auto text-ink", sizeOf(card.lemma))}>
      {articleOf(card) && <span className={genderColour(card)}>{articleOf(card)} </span>}
      {card.lemma}
      <GenderNote word={card} />
    </h2>
  );

  return (
    <div className="grid grid-cols-2 items-center gap-x-4 gap-y-2 md:grid-cols-[3rem_minmax(0,32.5rem)_3rem] md:justify-center md:gap-x-10">
      <button type="button" onClick={onBack} disabled={!onBack} aria-label="Previous word" className={cn(arrow, "max-md:order-2")}>
        <ChevronLeft size={22} strokeWidth={1.5} aria-hidden />
      </button>
      <motion.section
        ref={ref}
        tabIndex={-1}
        aria-label={turned ? "Card, the back" : "Card, the front"}
        onClick={onClick}
        onClickCapture={(event) => {
          if (swiped.current) event.stopPropagation();
        }}
        onPointerDown={(event) => {
          swiped.current = false;
          if (event.pointerType === "touch") drag.start(event);
        }}
        drag="x"
        dragListener={false}
        dragControls={drag}
        dragDirectionLock
        dragSnapToOrigin
        dragConstraints={{ left: 0, right: 0 }}
        dragElastic={{ left: onNext ? 0.7 : 0.15, right: onBack ? 0.7 : 0.15 }}
        dragTransition={{ bounceStiffness: 500, bounceDamping: 50 }}
        onDragStart={() => void (swiped.current = true)}
        onDragEnd={onSwipe}
        initial={first ? false : { opacity: 0, ...(from && !reduceMotion ? { x: from * 48 } : { y: 8 }) }}
        animate={{ opacity: 1, x: 0, y: 0, transition: { duration: duration.standard, ease: ease.out } }}
        className="relative cursor-pointer touch-pan-y rounded-xl outline-none perspective-[1600px] max-md:col-span-2"
      >
        <motion.div
          initial={false}
          animate={{ rotateY: turned && !reduceMotion ? 180 : 0 }}
          transition={{ duration: duration.slow, ease: ease.out }}
          className="grid min-h-(--height-review-card) transform-3d"
        >
          <Side shown={!turned} fades={reduceMotion}>
            {english ? <h2 className="max-w-full font-display text-display break-words text-ink">{shortMeaning(card.meanings)}</h2> : word}
            <div className="flex flex-1 flex-col items-center justify-center gap-8 py-6 short:gap-5 short:py-4">
              {english ? (
                line.translation && <p className="text-[1.1875rem] leading-snug text-balance text-meaning">{line.translation}</p>
              ) : (
                <>
                  <HearButton large hearing={hearing} text={line.text} onClick={hear} />
                  <p lang="de" className="font-display text-[1.1875rem] leading-snug font-medium text-balance text-ink-muted md:text-[1.25rem]">
                    <LineWithWord word={card} line={line} />
                  </p>
                </>
              )}
            </div>
            <div className="flex w-full items-center justify-between gap-4 text-left">
              <span className="flex min-w-0 items-center gap-2.5">
                <SongCover slug={line.songSlug} title={line.songTitle} decorative className="size-8 shrink-0 rounded-sm" />
                <span lang="de" className="truncate text-reading text-ink-muted">
                  {line.songTitle}
                </span>
              </span>
              <button
                type="button"
                onClick={turn}
                aria-label="Turn the card"
                className={cn("-my-2 min-h-11 shrink-0 rounded-pill px-1 text-body text-ink-muted hover:text-ink", knowsHow && "sr-only focus-visible:not-sr-only")}
              >
                <span className="pointer-coarse:hidden">Click to turn</span>
                <span className="hidden pointer-coarse:inline">Tap to turn</span>
              </button>
            </div>
          </Side>

          <Side shown={turned} fades={reduceMotion} back>
            {word}
            {card.meanings.length > 0 && (
              <p className="mt-1.5 max-w-full font-display text-[1.5rem] leading-[1.33] font-semibold break-words text-ink">{shortMeaning(card.meanings)}</p>
            )}
            <p className="mt-0.5 text-label text-ink-muted">{kindOf(card)}</p>
            <div className="flex flex-1 flex-col items-center justify-center gap-7 py-7 short:gap-3.5 short:py-2">
              <Forms card={card} />
              <div className="flex items-center gap-3.5 text-left">
                <HearButton hearing={hearing} text={line.text} onClick={hear} />
                <div className="min-w-0">
                  <p lang="de" className="font-display text-[1.0625rem] leading-snug font-semibold text-ink">
                    <LineWithWord word={card} line={line} />
                  </p>
                  {line.translation && <p className="mt-0.5 text-body text-meaning">{line.translation}</p>}
                </div>
              </div>
            </div>
            <div className="flex w-full gap-3">
              <button type="button" onClick={() => onAnswer(false)} className={cn(answerButton, "border border-hairline-strong hover:bg-ink/8")}>
                Hard
              </button>
              <button type="button" onClick={() => onAnswer(true)} className={cn(answerButton, "bg-violet hover:brightness-107")}>
                Easy
              </button>
            </div>
          </Side>
        </motion.div>
        <CardMenu language={language} onRemove={onRemove} />
      </motion.section>
      <button type="button" onClick={onNext} disabled={!onNext} aria-label="Next word" className={cn(arrow, "max-md:order-3 max-md:justify-self-end")}>
        <ChevronRight size={22} strokeWidth={1.5} aria-hidden />
      </button>
    </div>
  );
}

/** Both sides lie in one place, so the card is always as high as its fuller side. */
function Side({ shown, fades, back = false, children }: { shown: boolean; fades: boolean; back?: boolean; children: ReactNode }) {
  return (
    <div
      inert={!shown}
      className={cn(
        "flex min-w-0 flex-col items-center rounded-xl bg-card px-5.5 pt-18 pb-5.5 text-center shadow-overlay [grid-area:1/1] md:px-7 md:pt-18 md:pb-7 short:pt-10 short:pb-4",
        fades ? "transition-opacity" : "backface-hidden",
        fades && !shown && "opacity-0",
        back && !fades && "rotate-y-180",
      )}
    >
      {children}
    </div>
  );
}

function HearButton({ hearing, text, onClick, large = false }: { hearing: boolean; text: string; onClick: () => void; large?: boolean }) {
  const Icon = hearing ? Pause : Play;
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={hearing}
      aria-label={`Hear the line: ${text}`}
      className={cn(
        "inline-flex shrink-0 items-center justify-center rounded-pill bg-sound text-on-sound transition-[transform,box-shadow] duration-(--duration-instant) active:scale-94",
        large ? "size-16" : "size-11",
        hearing && "shadow-playing",
      )}
    >
      <Icon size={large ? 26 : 18} fill="currentColor" strokeWidth={1.5} aria-hidden />
    </button>
  );
}

function Forms({ card }: { card: ReviewCard }) {
  const forms = keyForms(card);
  if (forms.length === 0) return null;
  return (
    <dl className="grid grid-cols-[auto_auto] gap-x-5 gap-y-0.5 text-left short:flex short:gap-x-7 short:text-center">
      {forms.map(({ name, text }) => (
        <div key={name} className="contents short:block">
          <dt className="self-center text-body text-ink-muted">{name}</dt>
          <dd lang="de" className="text-reading text-ink">
            <WithArticle text={text} />
          </dd>
        </div>
      ))}
    </dl>
  );
}

/** "Noun, feminine" */
const kindOf = ({ partOfSpeech, gender }: ReviewCard) => [wordTypeLabel(partOfSpeech), gender && GENDERS[gender].name].filter(Boolean).join(", ");

/** German has long words; most are short and may be large. */
function sizeOf(lemma: string): string {
  if (lemma.length > 16) return "text-[1.625rem] md:text-[2.25rem] short:text-[1.75rem]";
  return lemma.length > 10 ? "text-[2rem] md:text-[2.75rem] short:text-[2.25rem]" : "text-[2.75rem] md:text-[3.25rem] short:text-[2.5rem]";
}
