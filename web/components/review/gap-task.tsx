"use client";

import { Check, CircleAlert, Pause, Play } from "lucide-react";
import { useEffect, useMemo, useRef, useState, type FormEvent, type ReactNode } from "react";
import { mainButton } from "@/components/empty-state";
import { SongCover } from "@/components/songs/song-cover";
import { genderColour } from "@/components/vocabulary/word-details";
import { usePlayingSong } from "@/lib/player/playing-song";
import { useLineSound } from "@/lib/player/use-line-sound";
import { compare, cutLine, findMistake, type Gap, type Mistake } from "@/lib/review/gaps";
import type { ReviewCard } from "@/lib/review/reviews";
import type { Recall } from "@/lib/review/session";
import { shortMeaning } from "@/lib/review/short-meaning";
import { cn } from "@/lib/utils";
import { fullName } from "@/lib/words/word-list";

const LETTERS = ["ä", "ö", "ü", "ß"];
const SLOWER = 0.7;

type Phase = "typing" | "answer shown" | "solved" | "skipped";
type Props = {
  card: ReviewCard;
  /** A wrong answer is an answer too: the word doesn't make room for an easier one. */
  onTry: () => void;
  /** Called once, as soon as it's decided. */
  onSolved: (recall: Recall, mistake?: Mistake) => void;
  onNext: (recall: Recall) => void;
};

const Word = ({ children }: { children: ReactNode }) => (
  <b lang="de" className="font-semibold">
    {children}
  </b>
);

/** The one thing that is wrong, and what is right already. */
function Hint({ mistake, typed, gap, meaning }: { mistake: Mistake; typed: string; gap: Gap; meaning: string | null }) {
  const word = gap.word ?? "";
  switch (mistake) {
    case "ARTICLE":
      if (!gap.word) return "Look at the article once more.";
      return (
        <>
          <Word>{word}</Word> is right. {/\s/.test(typed.trim()) ? "Look at the article once more." : "An article is sung before it."}
        </>
      );
    case "SPELLING": {
      const { letters } = compare(typed.trim().split(/\s+/).at(-1)!, word);
      return letters.every(({ right }) => right) ? (
        "Almost. One letter is too many."
      ) : (
        <>
          Almost. These letters are right: <Word>{letters.map(({ letter, right }) => (right ? letter : "_")).join("\u00a0")}</Word>
        </>
      );
    }
    case "FORM":
      return "Right word, but another form is sung here.";
    case "MEANING":
      return "That's the meaning. Now in German.";
    case "OTHER":
      return meaning ? `That's another word. This one means “${meaning}”.` : "That's another word. Listen once more.";
  }
}

/** With the letters marked that weren't typed, if it was close. */
function RightAnswer({ typed, answer }: { typed: string; answer: string }) {
  const { letters, close } = compare(typed, answer);
  return (
    <Word>
      {letters.map(({ letter, right }, i) =>
        close && !right && letter.trim() ? (
          <span key={i} className="text-error underline decoration-2 underline-offset-4">
            {letter}
          </span>
        ) : (
          letter
        ),
      )}
    </Word>
  );
}

/** Hear a line and type its missing word (DESIGN.md → Pages → Review). */
export function GapTask({ card, onTry, onSolved, onNext }: Props) {
  const { line } = card;
  const { parts, gaps } = useMemo(() => cutLine(line.text, line.words), [line]);
  const [typed, setTyped] = useState<string[]>(() => gaps.map(() => ""));
  const [phase, setPhase] = useState<Phase>("typing");
  const [mistake, setMistake] = useState<Mistake>();
  const [result, setResult] = useState<Recall>("KNOWN");
  const [message, setMessage] = useState<ReactNode>(null);
  const { current } = usePlayingSong();
  const sound = useLineSound();
  const inputs = useRef<(HTMLInputElement | null)[]>([]);
  const lastInput = useRef(0);
  const next = useRef<HTMLButtonElement>(null);
  const hearing = sound.playingId === card.id;
  const over = phase === "solved" || phase === "skipped";
  const meaning = card.meanings.length > 0 ? shortMeaning(card.meanings) : null;
  const means = meaning ? ` means ${meaning}` : "";
  const recall = phase === "skipped" || phase === "answer shown" ? "MISSED" : mistake ? "HELPED" : "KNOWN";

  // only the learner stops a song that plays, by asking for the line
  const playUnasked = (speed?: number) => {
    if (!current?.player.getState().playing) sound.play(card.id, line, speed);
  };
  useEffect(() => {
    // with a finger the field would bring up the keyboard before the line was heard
    if (window.matchMedia("(pointer: fine)").matches) inputs.current[0]?.focus({ preventScroll: true });
  }, []);
  useEffect(() => {
    if (over) next.current?.focus({ preventScroll: true });
  }, [over]);

  const check = (event: FormEvent) => {
    event.preventDefault();
    if (over) return;
    const found = gaps.map((gap, i) => findMistake(typed[i], gap, card));
    const wrong = found.findIndex(Boolean);
    if (wrong < 0) {
      setPhase("solved");
      setMessage(
        <>
          Right. <Word>{fullName(card)}</Word>
          {means}.
        </>,
      );
      setResult(recall);
      return onSolved(recall, mistake);
    }
    inputs.current[wrong]?.focus();
    if (phase === "answer shown") return;
    if (!typed[wrong].trim()) return setMessage("Listen once more, then write what you hear.");
    if (mistake) {
      setPhase("answer shown");
      setTyped(gaps.map(() => ""));
      return setMessage(
        <>
          You typed <Word>{typed[wrong].trim()}</Word>. It is <RightAnswer typed={typed[wrong]} answer={gaps[wrong].text} />
          {gaps.length > 1 && <Word> … {gaps.filter((_, i) => i !== wrong).map(({ text }) => text).join(" … ")}</Word>}. Type it once.
        </>,
      );
    }
    const kind = found[wrong]!;
    onTry();
    setMistake(kind);
    if (kind === "OTHER") playUnasked(SLOWER);
    setMessage(<Hint mistake={kind} typed={typed[wrong]} gap={gaps[wrong]} meaning={meaning} />);
  };
  const skip = () => {
    setPhase("skipped");
    setMessage(
      <>
        <Word>{fullName(card)}</Word>
        {means}.
      </>,
    );
    setResult("MISSED");
    onSolved("MISSED", mistake);
  };
  const type = (index: number, text: string) => setTyped((before) => before.with(index, text));
  const insert = (letter: string) => {
    const input = inputs.current[lastInput.current];
    if (!input) return;
    const from = input.selectionStart ?? input.value.length;
    type(lastInput.current, input.value.slice(0, from) + letter + input.value.slice(input.selectionEnd ?? from));
    input.focus({ preventScroll: true });
    requestAnimationFrame(() => input.setSelectionRange(from + 1, from + 1));
  };

  const wrongNow = mistake !== undefined && phase === "typing";
  const Icon = hearing ? Pause : Play;
  const MessageIcon = phase === "solved" ? Check : CircleAlert;
  return (
    <form onSubmit={check} className="flex flex-col items-center gap-3.5 pt-3.5 text-center md:gap-8 md:pt-0 short:gap-5">
      <div className="grid w-full grid-cols-[1fr_auto_1fr] items-center">
        <button
          type="button"
          onClick={() => sound.toggle(card.id, line)}
          aria-pressed={hearing}
          aria-label="Hear the line"
          className={cn(
            "col-start-2 inline-flex size-16 items-center justify-center rounded-pill bg-sound text-on-sound transition-[transform,box-shadow] duration-(--duration-instant) active:scale-94 md:size-20 short:size-16",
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
        <p lang="de" className="font-display text-[1.5rem] leading-[1.6] font-semibold tracking-[-0.01em] text-balance text-ink md:text-[2.5rem] short:text-[2rem]">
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
                <span key={i} className={cn("mx-0.5 inline-block h-9 border-b-2 border-hairline-strong align-bottom md:h-15 short:h-12", width)}>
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
                  "mx-0.5 h-9 rounded-none border-b-2 bg-transparent px-1 text-center text-ink caret-violet-light outline-none! md:h-15 short:h-12",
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

      <p role="status" className="flex min-h-12 max-w-140 items-center text-reading leading-6 text-balance text-ink md:min-h-6">
        {message && (
          <span>
            <MessageIcon
              size={20}
              strokeWidth={2}
              aria-hidden
              className={cn("mr-2 inline-block align-[-0.28em]", phase === "solved" ? "text-gender-das" : wrongNow ? "text-error" : "text-ink-muted")}
            />
            {message}
          </span>
        )}
      </p>

      {/* one row on a PC, so that everything fits the window */}
      <div className="flex flex-col items-center gap-3.5 md:flex-row md:gap-8">
      <div role="group" aria-label="German letters" className={cn("flex gap-2", over && "invisible md:hidden")}>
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
          <button ref={next} type="button" onClick={() => onNext(result)} className={mainButton}>
            Next
          </button>
        ) : (
          <>
            <button type="button" onClick={skip} className="min-h-11 rounded-pill px-3 text-body text-ink-muted hover:text-ink">
              {phase === "answer shown" ? "Skip" : "I don't know"}
            </button>
            <button type="submit" className={mainButton}>
              Check
            </button>
          </>
        )}
      </div>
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
