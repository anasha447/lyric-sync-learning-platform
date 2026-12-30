import { Play, Repeat1 } from "lucide-react";
import { Fragment, type MouseEvent, type Ref } from "react";
import { lineClickPlays, lineClickRevealsTranslation, wordClickLooksUp } from "@/lib/player/line-click";
import { fitOneRow, rowWrap } from "@/lib/player/fit-text";
import { cn } from "@/lib/utils";
import type { Line, Word } from "@/lib/songs";
import { wordGroups } from "@/lib/words/words";
import { WordButton } from "./words/word-button";

export type LineState = "upcoming" | "active" | "done";

/**
 * One line of the song (GLOSSARY: Line). The active line grows from Lyric to Lyric Active
 * and turns white (DESIGN.md → Motion). It stays on one row: a long line gets smaller text.
 *
 * Playing from the line (DESIGN.md → Components → Lyric line): a tap anywhere on a phone; on a
 * PC ▶, the translation or the empty space, since a click on a word opens its word card; for
 * keyboards and screen readers the "Play from: …" button.
 */
export function LineView({
  line,
  widths,
  state,
  showTranslation,
  looped = false,
  onPlay,
  onLookUp,
  lookedUpId,
  ref,
}: {
  line: Line;
  /** How wide its texts are, in em (fit-text.ts). */
  widths: { text: number; translation: number };
  state: LineState;
  showTranslation: boolean;
  /** The line the learner is looping: marked with an icon, not colour alone. */
  looped?: boolean;
  /** Plays from this line; `revealTranslation` when a tap on its words should show the translation. */
  onPlay?: (revealTranslation: boolean) => void;
  /** A click or key on a word that opens its card; press and hold is handled around all lines. */
  onLookUp?: (word: Word, button: HTMLElement) => void;
  /** The word whose card is open: it's highlighted, together with the other half of a split verb. */
  lookedUpId?: string;
  ref?: Ref<HTMLLIElement>;
}) {
  const active = state === "active";
  const label = line.instrumental ? "Instrumental" : line.text;

  const onClick = (event: MouseEvent<HTMLLIElement>) => {
    // a click event from a pointer carries its type ("touch", "pen", "mouse"); a keyboard one doesn't
    const pointerType = (event.nativeEvent as PointerEvent).pointerType;
    const button = (event.target as HTMLElement).closest<HTMLElement>("[data-word]");
    const word = button && line.tokens.find((token) => token.id === button.dataset.word);
    if (word && onLookUp && wordClickLooksUp(pointerType, event.detail)) {
      onLookUp(word, button);
      return;
    }
    if (!onPlay) return;
    const onWords = (event.target as HTMLElement).closest("[data-words]") !== null;
    if (lineClickPlays(pointerType, onWords)) onPlay(lineClickRevealsTranslation(pointerType, onWords));
  };

  return (
    <li
      ref={ref}
      aria-current={active ? "true" : undefined}
      data-state={state}
      onClick={onClick}
      className={cn(
        "group relative flex flex-col items-center gap-1 rounded-md py-3 text-center select-none [-webkit-touch-callout:none]",
        onPlay && "cursor-pointer transition-colors duration-(--duration-instant) active:bg-plum/30 md:hover:bg-plum/30",
      )}
    >
      {onPlay && (
        <button
          type="button"
          aria-label={`Play from: ${label}`}
          onClick={(event) => {
            event.stopPropagation();
            onPlay(false);
          }}
          className={cn(
            "absolute top-3 left-0 inline-flex size-11 items-center justify-center rounded-pill text-ink-muted transition-opacity duration-(--duration-instant) hover:text-ink max-md:sr-only",
            active ? "opacity-100" : "opacity-0 group-hover:opacity-100 focus-visible:opacity-100",
          )}
        >
          <Play size={18} strokeWidth={1.5} aria-hidden />
        </button>
      )}
      {/* always as high as the active size, so nothing below moves when the line grows */}
      <p className="@container flex min-h-[calc(var(--text-lyric-active)*1.25)] w-full items-end justify-center md:px-12">
        <span
          data-size
          style={{ fontSize: fitOneRow(active ? "--text-lyric-active" : "--text-lyric", widths.text, looped ? "28px" : undefined) }}
          className={cn(
            "font-display transition-[font-size,line-height,color] duration-(--duration-standard) ease-out",
            rowWrap(widths.text),
            active ? "text-lyric-active text-ink" : "text-lyric text-ink-muted",
          )}
        >
          <span data-words>
            {line.instrumental ? (
              <span aria-label="Instrumental">♪</span>
            ) : line.tokens.length === 0 ? (
              line.text
            ) : (
              wordGroups(line.text, line.tokens).map((group, i) => (
                <Fragment key={i}>
                  {i > 0 && " "}
                  <span className="whitespace-nowrap">
                    {group.map(({ text, word }, j) =>
                      word ? (
                        <WordButton
                          key={word.id}
                          word={word}
                          highlighted={lookedUpId !== undefined && (word.id === lookedUpId || word.partnerTokenId === lookedUpId)}
                        />
                      ) : (
                        <Fragment key={j}>{text}</Fragment>
                      ),
                    )}
                  </span>
                </Fragment>
              ))
            )}
          </span>
          {looped && (
            <span className="ml-2 inline-flex translate-y-0.5 text-violet-light" title="Looping this line">
              <Repeat1 size={18} strokeWidth={1.5} aria-hidden />
              <span className="sr-only"> (looping)</span>
            </span>
          )}
        </span>
      </p>
      {showTranslation && line.translation && !line.instrumental && (
        <p lang="en" className="@container w-full text-translation md:px-12">
          <span className={cn("leading-none text-teal-light", rowWrap(widths.translation))} style={{ fontSize: fitOneRow("--text-translation", widths.translation) }}>
            {line.translation}
          </span>
        </p>
      )}
    </li>
  );
}
