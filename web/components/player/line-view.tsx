import { Play } from "lucide-react";
import { AnimatePresence } from "motion/react";
import { Fragment, memo, type CSSProperties, type MouseEvent, type ReactNode } from "react";
import { lineClickPlays, lineClickRevealsTranslation, wordClickLooksUp } from "@/lib/player/line-click";
import { lyricSize } from "@/lib/player/fit-text";
import { cn } from "@/lib/utils";
import type { Line, Word } from "@/lib/songs";
import { wordGroups } from "@/lib/words/words";
import { WordButton } from "./words/word-button";

/** How bright a line is, by its distance from the one that is sung. The last one holds for all further away. */
const BRIGHTNESS = [1, 0.78, 0.64, 0.55];
export const FARTHEST = BRIGHTNESS.length - 1;

/**
 * One line of the song (GLOSSARY: Line). The active line grows from Lyric to Lyric Active, and the
 * others get quieter with their distance from it (DESIGN.md → Motion). A long line gets smaller text, and
 * two rows before it gets too small to read.
 *
 * Playing from the line (DESIGN.md → Components → Lyric line): a tap anywhere on a phone; on a
 * PC ▶, the translation or the empty space, since a click on a word opens its word card; for
 * keyboards and screen readers the "Play from: …" button.
 *
 * Whether translations show, and that all lines are bright while the song rests, is said once around all
 * lines (globals.css → .lyrics): a hundred lines don't have to be drawn again for it.
 */
export const LineView = memo(function LineView({
  line,
  index = line.index,
  width,
  active,
  distance,
  revealed = false,
  onPlay,
  onLookUp,
  onCloseWord,
  lookedUpId,
  card,
}: {
  line: Line;
  index?: number;
  /** How wide its text is, in em (fit-text.ts). */
  width: number;
  active: boolean;
  /** How many lines away the song is, up to FARTHEST. */
  distance: number;
  /** Its translation shows, though translations are off. */
  revealed?: boolean;
  /** Plays from this line; `revealTranslation` when a tap on its words should show the translation. */
  onPlay?: (index: number, revealTranslation: boolean) => void;
  /** A click or key on a word that opens its card; press and hold is handled around all lines. */
  onLookUp?: (index: number, word: Word, button: HTMLElement) => void;
  /** A click on the word that is open. */
  onCloseWord?: () => void;
  /** The word whose card is open: it's highlighted, together with the other half of a split verb. */
  lookedUpId?: string;
  /** The word card, below 1024 px: it opens under its line. */
  card?: ReactNode;
}) {
  const label = line.instrumental ? "Instrumental" : line.text;

  const onClick = (event: MouseEvent<HTMLLIElement>) => {
    // a click event from a pointer carries its type ("touch", "pen", "mouse"); a keyboard one doesn't
    const pointerType = (event.nativeEvent as PointerEvent).pointerType;
    const button = (event.target as HTMLElement).closest<HTMLElement>("[data-word]");
    const word = button && line.tokens.find((token) => token.id === button.dataset.word);
    if (word && onLookUp && wordClickLooksUp(pointerType, event.detail)) {
      if (word.id === lookedUpId) onCloseWord?.();
      else onLookUp(index, word, button);
      return;
    }
    if (!onPlay) return;
    const onWords = (event.target as HTMLElement).closest("[data-words]") !== null;
    if (lineClickPlays(pointerType, onWords)) onPlay(index, lineClickRevealsTranslation(pointerType, onWords));
  };

  return (
    <li
      aria-current={active ? "true" : undefined}
      onClick={onClick}
      className={cn(
        "group relative -mx-3 rounded-lg px-3 py-4.5 select-none [-webkit-touch-callout:none] lg:-mx-4 lg:px-4 lg:py-5.5",
        onPlay && "cursor-pointer transition-colors duration-(--duration-instant) active:bg-card/30 lg:hover:bg-card/30",
      )}
    >
      {onPlay && (
        <button
          type="button"
          aria-label={`Play from: ${label}`}
          onClick={(event) => {
            event.stopPropagation();
            onPlay(index, false);
          }}
          className={cn(
            "absolute top-5.5 -left-10 inline-flex size-(--size-icon) items-center justify-center rounded-pill text-ink-muted opacity-0 transition-opacity duration-(--duration-instant) group-hover:opacity-100 hover:text-ink focus-visible:opacity-100 max-lg:sr-only",
          )}
        >
          <Play size={18} strokeWidth={1.5} aria-hidden />
        </button>
      )}
      <div data-line className="@container w-full" style={{ "--brightness": BRIGHTNESS[distance] } as CSSProperties}>
      <p>
        <span
          data-size
          style={{ fontSize: lyricSize(active ? "--text-lyric-active" : "--text-lyric", width) }}
          className={cn(
            "block font-display text-balance text-ink transition-[font-size] duration-(--duration-slow) ease-out",
            active ? "text-lyric-active" : "text-lyric",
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
        </span>
      </p>
      {line.translation && !line.instrumental && (
        <div
          data-translation={revealed ? "revealed" : ""}
        >
          <p lang="en" className={cn("min-h-0 overflow-hidden text-balance text-meaning transition-[font-size] duration-(--duration-slow) ease-out", active ? "text-translation-active" : "text-translation")}>
            {line.translation}
          </p>
        </div>
      )}
      </div>
      <AnimatePresence>{card}</AnimatePresence>
    </li>
  );
});
