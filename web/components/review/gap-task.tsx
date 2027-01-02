"use client";

import { Check, CircleAlert, Pause, Play } from "lucide-react";
import { useEffect, useMemo, useRef, useState, type FormEvent, type ReactNode } from "react";
import { mainButton } from "@/components/empty-state";
import { SongCover } from "@/components/songs/song-cover";
import { genderColour } from "@/components/vocabulary/word-details";
import { usePlayingSong } from "@/lib/player/playing-song";
import { useLineSound } from "@/lib/player/use-line-sound";
import { checkGap, cutLine, firstLetters } from "@/lib/review/gaps";
import type { ReviewCard } from "@/lib/review/reviews";
import { shortMeaning } from "@/lib/review/short-meaning";
import { cn } from "@/lib/utils";
import { fullName } from "@/lib/words/word-list";

const LETTERS = ["ä", "ö", "ü", "ß"];
const SLOWER = 0.7;

type Phase = "typing" | "answer shown" | "solved" | "skipped";
type Props = {
  card: ReviewCard;
  /** The learner has pressed something before, so the next line may sound by itself. */
  playAtOnce: boolean;
  /** Called once, as soon as it's decided. */
  onSolved: (known: boolean) => void;
  onNext: (known: boolean) => void;
};

const Word = ({ children }: { children: ReactNode }) => (
  <b lang="de" className="font-semibold">
    {children}
  </b>
);

/** Hear a line and type its missing word (DESIGN.md → Pages → Review). */
export function GapTask({ card, playAtOnce, onSolved, onNext }: Props) {
  const { line } = card;
  const { parts, gaps } = useMemo(() => cutLine(line.text, line.words), [line]);
  const [typed, setTyped] = useState<string[]>(() => gaps.map(() => ""));
  const [phase, setPhase] = useState<Phase>("typing");
  const [mistakes, setMistakes] = useState(0);
  const [message, setMessage] = useState<ReactNode>(null);
  const { current } = usePlayingSong();
  const sound = useLineSound();
  const inputs = useRef<(HTMLInputElement | null)[]>([]);
  const lastInput = useRef(0);
  const next = useRef<HTMLButtonElement>(null);
  const hearing = sound.playingId === card.id;
  const over = phase === "solved" || phase === "skipped";
  const meaning = card.meanings.length > 0 ? ` means ${shortMeaning(card.meanings)}` : "";

  const start = useRef(() => sound.play(card.id, line));
  useEffect(() => {
    if (playAtOnce) start.current();
    // with a finger the field would bring up the keyboard before the line was heard
    if (window.matchMedia("(pointer: fine)").matches) inputs.current[0]?.focus({ preventScroll: true });
  }, [playAtOnce]);
  useEffect(() => {
    if (over) next.current?.focus({ preventScroll: true });
  }, [over]);

  const check = (event: FormEvent) => {
    event.preventDefault();
    if (over) return;
    const results = gaps.map((gap, i) => checkGap(typed[i], gap));
    const wrong = results.findIndex((result) => result !== "right");
    if (wrong < 0) {
      setPhase("solved");
      setMessage(
        <>
          Right. <Word>{fullName(card)}</Word>
          {meaning}.
        </>,
      );
      return onSolved(mistakes < 2);
    }
    inputs.current[wrong]?.focus();
    if (!typed[wrong].trim() || phase === "answer shown") return;
    setMistakes(mistakes + 1);
    const gap = gaps[wrong];
    if (mistakes > 0) {
      setPhase("answer shown");
      setTyped(gaps.map(() => ""));
      setMessage(
        <>
          It is <Word>{gaps.map(({ text }) => text).join(" … ")}</Word>. Type it once.
        </>,
      );
    } else if (results[wrong] === "article") {
      setMessage(
        gap.word ? (
          <>
            <Word>{gap.word}</Word> is right. Only the article isn&apos;t.
          </>
        ) : (
          "Only the article isn't right."
        ),
      );
    } else {
      setMessage(
        <>
          Not yet. It starts with <Word>{firstLetters(gap)}</Word>
        </>,
      );
    }
  };
  const skip = () => {
    setPhase("skipped");
    setMessage(
      <>
        <Word>{fullName(card)}</Word>
        {meaning}. It comes back.
      </>,
    );
    onSolved(false);
  };
  const type = (index: number, text: string) => {
    if (current?.player.getState().playing) current.player.pause();
    setTyped((before) => before.with(index, text));
  };
  const insert = (letter: string) => {
    const input = inputs.current[lastInput.current];
    if (!input) return;
    const from = input.selectionStart ?? input.value.length;
    type(lastInput.current, input.value.slice(0, from) + letter + input.value.slice(input.selectionEnd ?? from));
    input.focus({ preventScroll: true });
    requestAnimationFrame(() => input.setSelectionRange(from + 1, from + 1));
  };

  const wrongNow = mistakes > 0 && phase === "typing";
  const Icon = hearing ? Pause : Play;
  const MessageIcon = phase === "solved" ? Check : CircleAlert;
  return (
    <form onSubmit={check} className="flex flex-col items-center gap-3.5 pt-3.5 text-center md:gap-7 md:pt-16">
      <div className="grid w-full grid-cols-[1fr_auto_1fr] items-center">
        <button
          type="button"
          onClick={() => sound.toggle(card.id, line)}
          aria-pressed={hearing}
          aria-label="Hear the line"
          className={cn(
            "col-start-2 inline-flex size-16 items-center justify-center rounded-pill bg-sound text-on-sound transition-[transform,box-shadow] duration-(--duration-instant) active:scale-94 md:size-20",
            hearing && "shadow-playing",
          )}
        >
          <Icon size={28} fill="currentColor" strokeWidth={1.5} aria-hidden />
        </button>
        <button
          type="button"
          onClick={() => sound.play(card.id, line, SLOWER)}
          aria-label="Hear the line slower"
          className="ml-3.5 min-h-11 justify-self-start rounded-pill px-3.5 text-body text-ink-muted hover:text-ink"
        >
          Slower
        </button>
      </div>

      <div className="max-w-full">
        <p lang="de" className="font-display text-[1.5rem] leading-[1.6] font-semibold tracking-[-0.01em] text-balance text-ink md:text-[2.5rem]">
          {parts.map((part, i) => {
            if ("text" in part) return <span key={i}>{part.text}</span>;
            const gap = gaps[part.gap];
            if (over) {
              return (
                <span key={i} className={cn("fade-in font-bold", genderColour(card) ?? "text-violet-light")}>
                  {gap.text}
                </span>
              );
            }
            const width = gap.word ? "w-38 md:w-65" : "w-18 md:w-28";
            if (part.repeated) {
              return (
                <span key={i} className={cn("mx-0.5 inline-block h-9 border-b-2 border-hairline-strong align-bottom md:h-15", width)}>
                  <span lang="en" className="sr-only">
                    the same word
                  </span>
                </span>
              );
            }
            return (
              <input
                key={i}
                ref={(element) => void (inputs.current[part.gap] = element)}
                lang="de"
                value={typed[part.gap]}
                onChange={(event) => type(part.gap, event.target.value)}
                onFocus={() => void (lastInput.current = part.gap)}
                aria-label={gap.article && gap.word ? "The missing words" : "The missing word"}
                aria-invalid={wrongNow}
                autoCapitalize="off"
                autoComplete="off"
                autoCorrect="off"
                spellCheck={false}
                enterKeyHint="done"
                maxLength={60}
                className={cn(
                  "mx-0.5 h-9 rounded-none border-b-2 bg-transparent px-1 text-center text-ink caret-violet-light outline-none! md:h-15",
                  width,
                  wrongNow ? "border-error" : "border-ink-muted focus:border-violet-light", // the line is the focus mark
                )}
              />
            );
          })}
        </p>
        {/* it would give the word away; its place is kept, so nothing moves when it comes */}
        <p className="min-h-6 text-body text-meaning md:min-h-7 md:text-[1.125rem]">{over && <span className="fade-in">{line.translation}</span>}</p>
      </div>

      <p role="status" className="flex min-h-6 items-center justify-center gap-2 text-reading leading-6 text-ink">
        {message && (
          <>
            <MessageIcon
              size={20}
              strokeWidth={2}
              aria-hidden
              className={cn("shrink-0", phase === "solved" ? "text-gender-das" : wrongNow ? "text-error" : "text-ink-muted")}
            />
            <span>{message}</span>
          </>
        )}
      </p>

      <div role="group" aria-label="German letters" className={cn("flex gap-2", over && "invisible")}>
        {LETTERS.map((letter) => (
          <button
            key={letter}
            type="button"
            lang="de"
            onPointerDown={(event) => event.preventDefault()} // the field keeps the focus, and the phone its keyboard
            onClick={() => insert(letter)}
            className="size-11 rounded-md bg-card text-[1.0625rem] text-ink hover:brightness-125"
          >
            {letter}
          </button>
        ))}
      </div>

      <div className="flex items-center gap-3">
        {over ? (
          <button ref={next} type="button" onClick={() => onNext(phase === "solved" && mistakes < 2)} className={mainButton}>
            Next
          </button>
        ) : (
          <>
            <button type="button" onClick={skip} className="min-h-11 rounded-pill px-3 text-body text-ink-muted hover:text-ink">
              Skip
            </button>
            <button type="submit" className={mainButton}>
              Check
            </button>
          </>
        )}
      </div>

      <p className="flex max-w-full items-center gap-2.5 text-reading text-ink-muted">
        <SongCover slug={line.songSlug} title={line.songTitle} decorative className="size-8 shrink-0 rounded-sm" />
        <span lang="de" className="truncate">
          {line.songTitle}
        </span>
      </p>
    </form>
  );
}
