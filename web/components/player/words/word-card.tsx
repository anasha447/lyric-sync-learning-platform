"use client";

import { Bookmark, Play, X } from "lucide-react";
import { animate, motion, useReducedMotion } from "motion/react";
import { Fragment, useEffect, useId, useRef, type ReactNode, type RefObject } from "react";
import { ColouredLine } from "@/components/songs/coloured-line";
import { useToast } from "@/components/toast";
import { duration, ease } from "@/lib/motion";
import { freeSpace, scrollPageTo } from "@/lib/player/scroll";
import type { Line, Word } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { useSavedWord } from "@/lib/words/saved-words";
import { articleFor, GENDERS, headword, keyForms, partnerOf, wordTypeLabel } from "@/lib/words/words";
import { GenderName } from "./word-button";

export type LookedUp = {
  word: Word;
  /** The line it was heard in. */
  line: Line;
  lineIndex: number;
  /** Its button in the lyrics: focus goes back to it. */
  button: HTMLElement;
  /** False when a guest has used up today's word lookups. */
  allowed: boolean;
  /** Save it as soon as the card is open: the guest pressed Save word and then signed in. */
  save?: boolean;
};

type Props = {
  lookedUp: LookedUp;
  signedIn: boolean;
  onClose: () => void;
  onHear: () => void;
  /** Opens the login popup, and the card again afterwards. */
  onSignIn: (step: "sign-up" | "log-in", save: boolean) => void;
};

const surface = "bg-card bg-linear-160 from-violet/30 to-transparent to-62% outline-none";

/**
 * The word card (DESIGN.md → Components → Word card). "cover": on a PC, in the cover's place.
 * "line": below 1024 px, right under the line the word stands in.
 */
export function WordCard({ place, ...props }: Props & { place: "cover" | "line" }) {
  const { lookedUp, onClose } = props;
  const cardRef = useRef<HTMLDivElement>(null);
  const titleId = useId();
  useEffect(() => cardRef.current?.focus({ preventScroll: true }), []);
  useCloseOnPressOutside(cardRef, onClose);
  useInView(cardRef, lookedUp.button, place === "line");
  const close = () => {
    onClose();
    lookedUp.button.focus({ preventScroll: true });
  };

  const card = {
    ref: cardRef,
    lang: "en",
    role: "dialog",
    "aria-labelledby": titleId,
    tabIndex: -1,
    onKeyDown: (event: React.KeyboardEvent) => event.key === "Escape" && close(),
  } as const;
  const content = <CardContent {...props} place={place} titleId={titleId} onClose={close} />;

  if (place === "cover") {
    return (
      <motion.div
        {...card}
        initial={{ opacity: 0 }}
        animate={{ opacity: 1, transition: { duration: duration.standard, ease: ease.out } }}
        exit={{ opacity: 0, transition: { duration: duration.instant, ease: ease.in } }}
        className={cn("absolute inset-0 flex flex-col overflow-y-auto rounded-[28px] p-[clamp(20px,1.9vw,28px)]", surface)}
      >
        {content}
      </motion.div>
    );
  }
  return (
    <motion.div
      // a tap in the card is not a tap on the line
      onClick={(event) => event.stopPropagation()}
      initial={{ height: 0, opacity: 0 }}
      animate={{ height: "auto", opacity: 1, transition: { duration: duration.slow, ease: ease.out } }}
      exit={{ height: 0, opacity: 0, transition: { duration: duration.standard, ease: ease.out } }}
      className="w-full cursor-auto overflow-hidden"
    >
      <div {...card} className={cn("mt-4 mb-2 flex flex-col rounded-xl p-4.5", surface)}>
        {content}
      </div>
    </motion.div>
  );
}

/** A press anywhere else closes the card, but scrolling doesn't. Another word replaces it, and the player closes it itself. */
function useCloseOnPressOutside(cardRef: RefObject<HTMLElement | null>, onClose: () => void) {
  useEffect(() => {
    let start: { x: number; y: number } | null = null;
    const onDown = (event: PointerEvent) => (start = { x: event.clientX, y: event.clientY });
    const onUp = (event: PointerEvent) => {
      const pressed = start !== null && Math.hypot(event.clientX - start.x, event.clientY - start.y) < 10;
      start = null;
      const target = event.target as HTMLElement;
      if (pressed && !cardRef.current?.contains(target) && !target.closest("[data-word], [data-player]")) onClose();
    };
    const onCancel = () => void (start = null);
    document.addEventListener("pointerdown", onDown);
    document.addEventListener("pointerup", onUp);
    document.addEventListener("pointercancel", onCancel);
    return () => {
      document.removeEventListener("pointerdown", onDown);
      document.removeEventListener("pointerup", onUp);
      document.removeEventListener("pointercancel", onCancel);
    };
  }, [cardRef, onClose]);
}

const ROOM = 12;

/** Scrolls as far as needed to see the whole card, and never so far that its line is hidden. */
function useInView(cardRef: RefObject<HTMLElement | null>, word: HTMLElement, wanted: boolean) {
  const reduceMotion = useReducedMotion() ?? false;
  useEffect(() => {
    const card = cardRef.current;
    const line = word.closest("li");
    if (!wanted || !card || !line) return;
    const free = freeSpace();
    // the card is still closed: it will reach down from where it starts by its own height
    const below = card.getBoundingClientRect().top + card.offsetHeight + ROOM - free.bottom;
    const above = line.getBoundingClientRect().top - ROOM - free.top;
    const by = Math.min(Math.max(0, below), above);
    if (by === 0) return;
    const from = window.scrollY;
    const scroll = animate(0, by, {
      duration: reduceMotion ? 0 : duration.slow,
      ease: ease.out,
      onUpdate: (y) => scrollPageTo(from + y),
    });
    return () => scroll.stop();
  }, [cardRef, word, wanted, reduceMotion]);
}

const button = "inline-flex h-12 items-center justify-center gap-2 rounded-pill font-display text-title whitespace-nowrap transition-[filter,background-color,border-color] duration-(--duration-instant)";
const primary = `${button} bg-violet text-ink hover:brightness-107 active:brightness-90`;
const secondary = `${button} border border-hairline text-violet-light hover:border-hairline-strong`;

function CardContent({ place, lookedUp, signedIn, titleId, onClose, onHear, onSignIn }: Props & { place: "cover" | "line"; titleId: string }) {
  const { word, line, allowed } = lookedUp;
  const partner = partnerOf(word, line.tokens);
  const sung = partner ? [word, partner].sort((a, b) => a.start - b.start).map((w) => w.text).join(" … ") : word.text;
  const gender = word.gender && GENDERS[word.gender];
  const article = articleFor(word);
  const wordType = wordTypeLabel(word.pos);
  const kind = wordType && gender ? `${wordType}, ${gender.name}` : wordType;
  const forms = keyForms(word);
  const title = cn("min-w-0 font-display text-headline break-words text-ink", place === "cover" ? "lg:text-display" : "text-[1.625rem] font-bold");

  return (
    <>
      <div className="flex items-start justify-between gap-3">
        <h2 id={titleId} lang="de" className={title}>
          {allowed ? (
            <>
              {article && <span className={gender ? gender.color : undefined}>{article} </span>}
              {headword(word)}
              <GenderName word={word} />
            </>
          ) : (
            sung
          )}
        </h2>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close the word card"
          className="-mt-1.5 -mr-2.5 inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink"
        >
          <X size={20} strokeWidth={1.5} aria-hidden />
        </button>
      </div>

      {allowed ? (
        <>
          {word.meanings.length > 0 ? (
            <p data-meanings className="text-[1.0625rem] leading-snug text-ink">
              {word.meanings.join(", ")}
            </p>
          ) : (
            <p className="text-reading text-ink-muted">We don&apos;t have a meaning for this word yet.</p>
          )}
          <p className="mt-1.5 text-label text-ink-muted">
            <span lang="de">{sung}</span>
            {kind && ` · ${kind}`}
          </p>
          {forms.length > 0 && (
            <dl className="mt-2.5 grid grid-cols-[auto_minmax(0,1fr)] items-baseline gap-x-3 gap-y-0.5">
              {forms.map(({ name, text }) => (
                <Fragment key={name}>
                  <dt className="text-label text-ink-muted">{name}</dt>
                  <dd lang="de" className="text-reading text-ink">
                    <WithArticle text={text} />
                  </dd>
                </Fragment>
              ))}
            </dl>
          )}
          {place === "cover" && <HeardLine line={line} onHear={onHear} />}
          <div className="mt-auto flex gap-2.5 pt-4">
            {place === "line" && (
              <button type="button" onClick={onHear} className={cn(button, "flex-1 gap-2.5 bg-ink/8 pr-3 pl-1.5 text-ink hover:bg-ink/12")}>
                <PlayMark />
                Hear the line
              </button>
            )}
            <SaveButton {...{ lookedUp, signedIn, onSignIn }} />
          </div>
        </>
      ) : (
        <>
          <p className="mt-2 text-reading text-ink">You&apos;ve used today&apos;s 5 free words. Sign up to look up as many as you like.</p>
          <div className="mt-auto flex flex-col gap-2 pt-4">
            <button type="button" onClick={() => onSignIn("sign-up", false)} className={primary}>
              Sign up
            </button>
            <button type="button" onClick={() => onSignIn("log-in", false)} className={secondary}>
              I already have an account
            </button>
          </div>
        </>
      )}
    </>
  );
}

/** "die Städte": the article of a plural has its colour, like the word's own. */
export function WithArticle({ text }: { text: string }): ReactNode {
  if (!text.startsWith("die ")) return text;
  return (
    <>
      <span className={GENDERS.FEMININE.color}>die</span>
      {text.slice(3)}
    </>
  );
}

const PlayMark = () => (
  <span aria-hidden className="inline-flex size-9 shrink-0 items-center justify-center rounded-pill bg-sound text-on-sound">
    <Play size={15} fill="currentColor" strokeWidth={1.5} />
  </span>
);

/** The line the word was heard in. */
function HeardLine({ line, onHear }: { line: Line; onHear: () => void }) {
  return (
    <button
      type="button"
      onClick={onHear}
      aria-label="Hear the line"
      className="mt-3.5 flex w-full shrink-0 items-center gap-3 rounded-lg bg-ink/5 p-2.5 text-left transition-colors duration-(--duration-instant) hover:bg-ink/10"
    >
      <PlayMark />
      <span className="min-w-0">
        <span lang="de" className="line-clamp-2 text-reading leading-snug text-ink">
          <ColouredLine line={line} />
        </span>
        {line.translation && <span className="line-clamp-2 text-label text-meaning">{line.translation}</span>}
      </span>
    </button>
  );
}

function SaveButton({ lookedUp: { word, save }, signedIn, onSignIn }: Pick<Props, "lookedUp" | "signedIn" | "onSignIn">) {
  const toast = useToast();
  const { saved, saving, setSaved } = useSavedWord(word, (text) => toast({ icon: Bookmark, text }));
  const asked = useRef(false);
  useEffect(() => {
    if (!save || asked.current) return;
    asked.current = true;
    setSaved(true);
  }, [save, setSaved]);

  return (
    <button
      type="button"
      aria-pressed={saved}
      disabled={saving || word.meanings.length === 0}
      onClick={() => (signedIn ? setSaved(!saved) : onSignIn("sign-up", true))}
      className={cn(saved ? `${button} bg-ink/8 text-ink hover:bg-ink/12` : primary, "flex-1 px-4 disabled:opacity-60")}
    >
      <Bookmark size={16} strokeWidth={1.5} fill={saved ? "currentColor" : "none"} aria-hidden className={saved ? "text-gender-der" : undefined} />
      {saved ? "Saved" : "Save word"}
    </button>
  );
}
