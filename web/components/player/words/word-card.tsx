"use client";

import { RotateCcw, X } from "lucide-react";
import { animate, motion, useReducedMotion } from "motion/react";
import { Fragment, useEffect, useId, useLayoutEffect, useRef, type KeyboardEvent, type RefObject } from "react";
import { keepTabInside } from "@/lib/focus";
import { duration, ease, springSoft } from "@/lib/motion";
import type { Word } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { cardPosition } from "@/lib/words/card-position";
import { articleFor, GENDERS, headword, keyForms, partnerOf, wordTypeLabel } from "@/lib/words/words";
import { GenderName } from "./word-button";

export type LookedUp = {
  word: Word;
  /** The words of its line, to find the other half of a split verb. */
  line: readonly Word[];
  lineIndex: number;
  /** Its button in the lyrics: the card opens there, and focus goes back to it. */
  button: HTMLElement;
  /** False when a guest has used up today's word lookups. */
  allowed: boolean;
};

type Props = {
  lookedUp: LookedUp;
  onClose: () => void;
  onReplay: () => void;
  /** From the guest lookup limit: opens the login popup, and the card again afterwards. */
  onSignIn: (step: "sign-up" | "log-in") => void;
};

export type CardLayout = "sheet" | "popover" | "panel";

/**
 * The word card (DESIGN.md → Components → Word card): a bottom sheet on phones, a popover at the
 * word on tablets and small PCs, a panel beside the lyrics on wide screens.
 */
export function WordCard({ layout, ...props }: Props & { layout: CardLayout }) {
  if (layout === "sheet") return <WordSheet {...props} />;
  return layout === "panel" ? <WordPanel {...props} /> : <WordPopover {...props} />;
}

/** Focus moves into the card; closing it with a key or button gives focus back to the word. */
function useCardFocus({ lookedUp, onClose }: Props) {
  const cardRef = useRef<HTMLDivElement>(null);
  useEffect(() => cardRef.current?.focus({ preventScroll: true }), []);
  const close = () => {
    onClose();
    lookedUp.button.focus({ preventScroll: true });
  };
  return { cardRef, close };
}

/** A press anywhere else closes the card; another word replaces it, and the player closes it itself. */
function useCloseOnPressOutside(cardRef: RefObject<HTMLElement | null>, onClose: () => void) {
  useEffect(() => {
    const onPointerDown = (event: PointerEvent) => {
      const target = event.target as HTMLElement;
      if (!cardRef.current?.contains(target) && !target.closest("[data-word], [data-player]")) onClose();
    };
    document.addEventListener("pointerdown", onPointerDown);
    return () => document.removeEventListener("pointerdown", onPointerDown);
  }, [cardRef, onClose]);
}

function WordPopover(props: Props) {
  const { lookedUp, onClose } = props;
  const { cardRef, close } = useCardFocus(props);
  const titleId = useId();

  // keep the card at its word while lines grow, shrink and wrap around it
  useLayoutEffect(() => {
    const card = cardRef.current;
    const parent = card?.offsetParent;
    if (!card || !parent) return;
    const place = () => {
      const origin = parent.getBoundingClientRect();
      const word = lookedUp.button.getBoundingClientRect();
      const player = parseFloat(getComputedStyle(card).getPropertyValue("--height-player-bar"));
      const { left, top, side } = cardPosition(
        { left: word.left - origin.left, top: word.top - origin.top, width: word.width, height: word.height },
        // not getBoundingClientRect: the card is still scaled down while it pops in
        { width: card.offsetWidth, height: card.offsetHeight },
        { width: origin.width, top: -origin.top, bottom: window.innerHeight - player - origin.top },
      );
      card.style.left = `${left}px`;
      card.style.top = `${top}px`;
      card.style.transformOrigin = side === "below" ? "top" : "bottom";
    };
    place();
    const observer = new ResizeObserver(place);
    observer.observe(parent);
    observer.observe(lookedUp.button);
    return () => observer.disconnect();
  }, [cardRef, lookedUp]);

  useCloseOnPressOutside(cardRef, onClose);

  return (
    <motion.div
      ref={cardRef}
      role="dialog"
      aria-labelledby={titleId}
      tabIndex={-1}
      onKeyDown={(event) => event.key === "Escape" && close()}
      initial={{ opacity: 0, scale: 0.96 }}
      animate={{ opacity: 1, scale: 1, transition: springSoft }}
      exit={{ opacity: 0, transition: { duration: duration.instant, ease: ease.in } }}
      className="absolute z-20 w-[360px] rounded-lg border border-hairline bg-card p-4 shadow-overlay outline-none"
    >
      <CardContent {...props} titleId={titleId} onClose={close} />
    </motion.div>
  );
}

/** Beside the lyrics, which move aside for it (lyrics-player.tsx), so it covers no word. */
function WordPanel(props: Props) {
  const { cardRef, close } = useCardFocus(props);
  const titleId = useId();
  useCloseOnPressOutside(cardRef, props.onClose);

  return (
    <motion.div
      ref={cardRef}
      role="dialog"
      aria-labelledby={titleId}
      tabIndex={-1}
      onKeyDown={(event) => event.key === "Escape" && close()}
      initial={{ opacity: 0, x: 24 }}
      animate={{ opacity: 1, x: 0, transition: { duration: duration.standard, ease: ease.out } }}
      exit={{ opacity: 0, transition: { duration: duration.instant, ease: ease.in } }}
      className="fixed top-0 right-0 bottom-(--height-player-bar) z-30 w-(--width-word-panel) overflow-y-auto border-l border-hairline bg-frame p-6 outline-none"
    >
      <CardContent {...props} titleId={titleId} onClose={close} />
    </motion.div>
  );
}

const ABOVE_SHEET = 16;

function WordSheet(props: Props) {
  const { cardRef, close } = useCardFocus(props);
  const titleId = useId();
  const reduceMotion = useReducedMotion() ?? false;
  const { button: word } = props.lookedUp;

  // the held word's line moves up if the sheet would cover it
  useEffect(() => {
    const line = word.closest("li");
    if (!line || !cardRef.current) return;
    const hidden = line.getBoundingClientRect().bottom + ABOVE_SHEET - (window.innerHeight - cardRef.current.offsetHeight);
    if (hidden <= 0) return;
    const scroll = animate(window.scrollY, window.scrollY + hidden, {
      duration: reduceMotion ? 0 : duration.slow,
      ease: ease.out,
      onUpdate: (y) => window.scrollTo(0, y),
    });
    return () => scroll.stop();
  }, [cardRef, word, reduceMotion]);

  // the finger that held the word lifts over the backdrop; only a new press on it closes the card
  const pressedBackdrop = useRef(false);

  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    if (event.key === "Escape") close();
    keepTabInside(event);
  };

  return (
    <>
      <motion.div
        aria-hidden
        onPointerDown={() => (pressedBackdrop.current = true)}
        onClick={() => pressedBackdrop.current && close()}
        initial={{ opacity: 0 }}
        animate={{ opacity: 1, transition: { duration: duration.slow, ease: ease.out } }}
        exit={{ opacity: 0, transition: { duration: duration.standard, ease: ease.in } }}
        className="fixed inset-0 z-40 bg-page/60"
      />
      <motion.div
        ref={cardRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
        onKeyDown={onKeyDown}
        initial={{ y: "100%" }}
        animate={{ y: 0, transition: { duration: duration.slow, ease: ease.out } }}
        exit={{ y: "100%", transition: { duration: duration.standard, ease: ease.in } }}
        className="fixed inset-x-0 bottom-0 z-50 rounded-t-xl border-t border-hairline bg-card px-4 pt-4 pb-[calc(env(safe-area-inset-bottom)+24px)] shadow-overlay outline-none"
      >
        <CardContent {...props} titleId={titleId} onClose={close} />
      </motion.div>
    </>
  );
}

const button = "inline-flex h-(--size-control) items-center justify-center gap-2 rounded-pill px-6 text-label transition-colors duration-(--duration-instant)";
const secondary = `${button} border border-hairline text-violet-light hover:border-hairline-strong`;

function CardContent({ lookedUp, titleId, onClose, onReplay, onSignIn }: Props & { titleId: string }) {
  const { word, line, allowed } = lookedUp;
  const partner = partnerOf(word, line);
  const sung = partner ? [word, partner].sort((a, b) => a.start - b.start).map((w) => w.text).join(" … ") : word.text;
  const gender = word.gender && GENDERS[word.gender];
  const article = articleFor(word);
  const wordType = wordTypeLabel(word.pos);
  const forms = keyForms(word);

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-start justify-between gap-4">
        {allowed ? (
          <div className="min-w-0">
            <p lang="de" className="text-label text-ink-muted">
              {sung}
            </p>
            <h2 id={titleId} lang="de" className={cn("font-display text-headline break-words", gender ? gender.color : "text-ink")}>
              {article && `${article} `}
              {headword(word)}
              <GenderName word={word} />
            </h2>
            {wordType && <p className="text-label text-ink-muted">{gender ? `${wordType}, ${gender.name}` : wordType}</p>}
          </div>
        ) : (
          <h2 id={titleId} lang="de" className="min-w-0 font-display text-headline break-words text-ink">
            {sung}
          </h2>
        )}
        <button
          type="button"
          onClick={onClose}
          aria-label="Close the word card"
          className="-mt-2 -mr-2 inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink"
        >
          <X size={20} strokeWidth={1.5} aria-hidden />
        </button>
      </div>

      {allowed ? (
        <>
          {word.meanings.length > 0 ? (
            <ul className="flex flex-col gap-1 text-body text-ink">
              {word.meanings.map((meaning) => (
                <li key={meaning}>{meaning}</li>
              ))}
            </ul>
          ) : (
            <p className="text-body text-ink-muted">We don&apos;t have a meaning for this word yet.</p>
          )}
          {forms.length > 0 && (
            <dl className="grid grid-cols-[auto_minmax(0,1fr)] items-baseline gap-x-4 gap-y-1">
              {forms.map(({ name, text }) => (
                <Fragment key={name}>
                  <dt className="text-label text-ink-muted">{name}</dt>
                  <dd lang="de" className="text-body text-ink">
                    {text}
                  </dd>
                </Fragment>
              ))}
            </dl>
          )}
          <button type="button" onClick={onReplay} className={secondary}>
            <RotateCcw size={18} strokeWidth={1.5} aria-hidden />
            Replay line
          </button>
        </>
      ) : (
        <>
          <p className="text-body text-ink">
            You&apos;ve used today&apos;s 5 free words. Sign up to look up as many as you like.
          </p>
          <div className="flex flex-col gap-2">
            <button type="button" onClick={() => onSignIn("sign-up")} className={`${button} bg-violet text-ink hover:bg-violet/90`}>
              Sign up
            </button>
            <button type="button" onClick={() => onSignIn("log-in")} className={secondary}>
              I already have an account
            </button>
          </div>
        </>
      )}
    </div>
  );
}
