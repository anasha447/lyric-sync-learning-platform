"use client";

import { AnimatePresence, motion } from "motion/react";
import { useCallback, useEffect, useRef, useState } from "react";
import { OutsidePage } from "@/components/shell/outside-page";
import { duration, ease } from "@/lib/motion";
import { useAutoScroll } from "@/lib/player/use-auto-scroll";
import { useSongPlayer } from "@/lib/player/use-song-player";
import type { PublicSong, Word } from "@/lib/songs";
import { useMediaQuery } from "@/lib/use-media-query";
import { markHintSeen } from "@/lib/words/hints";
import { guestLookUp } from "@/lib/words/lookup-limit";
import { usePressAndHold } from "@/lib/words/use-press-and-hold";
import { headword } from "@/lib/words/words";
import { Player } from "./controls/player-bar";
import { LineView, type LineState } from "./line-view";
import { PressAndHoldHint } from "./words/press-and-hold-hint";
import { WordCard, type LookedUp } from "./words/word-card";

/**
 * The song's lines, lit up in time with the one <audio> element, plus the player that
 * controls it: the bar on tablet and desktop, the mini player and sheet on phones.
 */
export function LyricsPlayer({ song }: { song: PublicSong }) {
  const { player, state } = useSongPlayer(song.lines, song.durationMs);
  const { activeLine, lastLine } = state;
  const audioRef = useRef<HTMLAudioElement>(null);
  useEffect(() => player.attach(audioRef.current), [player]);
  const activeLineRef = useRef<HTMLElement | null>(null);
  const { following, backToSong, follow } = useAutoScroll(activeLine, activeLineRef);
  const [showTranslations, setShowTranslations] = useState(true);
  const hasTranslations = song.lines.some((line) => line.translation && !line.instrumental);

  // the underline fills through a CSS variable, so React renders once per line, not 60 times a second
  useEffect(
    () => player.onTick((_, progress) => activeLineRef.current?.style.setProperty("--line-progress", String(progress))),
    [player],
  );

  // Translations off: a tap on a line's words shows that line's translation until the song
  // has moved on from it (DESIGN.md → Lyric line). `reached` waits for the jump to land first.
  const [revealed, setRevealed] = useState<{ line: number; reached: boolean } | null>(null);
  if (revealed && !revealed.reached && activeLine === revealed.line) setRevealed({ ...revealed, reached: true });
  if (revealed?.reached && activeLine !== revealed.line) setRevealed(null);

  const playFrom = (index: number, revealTranslation: boolean) => {
    player.playFromLine(index);
    follow();
    setRevealed(revealTranslation && !showTranslations ? { line: index, reached: false } : null);
  };

  // GLOSSARY: Word lookup. Opening a card pauses the song; everyone is a guest until FE-5.6.
  const wide = useMediaQuery("(min-width: 768px)");
  const [lookedUp, setLookedUp] = useState<LookedUp | null>(null);
  const closeCard = useCallback(() => setLookedUp(null), []);
  const lookUp = useCallback(
    (lineIndex: number, word: Word, button: HTMLElement) => {
      player.pause();
      // a word without a meaning has nothing to give, so it doesn't use up a lookup
      const allowed = word.meanings.length === 0 || guestLookUp(headword(word));
      setLookedUp({ word, line: song.lines[lineIndex].tokens, lineIndex, button, allowed });
    },
    [player, song.lines],
  );
  const onHold = useCallback(
    (button: HTMLElement) => {
      const lineIndex = song.lines.findIndex((line) => line.tokens.some((token) => token.id === button.dataset.word));
      const word = song.lines[lineIndex]?.tokens.find((token) => token.id === button.dataset.word);
      if (!word) return;
      markHintSeen("press-and-hold");
      lookUp(lineIndex, word, button);
    },
    [lookUp, song.lines],
  );
  const pressAndHold = usePressAndHold(onHold);

  const stateOf = (index: number): LineState =>
    index === activeLine ? "active" : index <= lastLine ? "done" : "upcoming";

  // Space plays and pauses anywhere on the song page, unless a control has focus
  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key !== " " || event.repeat) return;
      const target = event.target as HTMLElement | null;
      if (target?.closest("button, a, input, textarea, select, [role='slider'], [contenteditable]")) return;
      event.preventDefault();
      player.toggle();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [player]);

  return (
    <div className="relative flex flex-col items-center">
      <audio ref={audioRef} src={song.audioUrl} preload="metadata" />

      <ol lang="de" aria-label="Lyrics" {...pressAndHold} className="flex w-full max-w-(--width-lyrics) flex-col">
        {song.lines.map((line, i) => (
          <LineView
            key={line.index}
            line={line}
            state={stateOf(i)}
            looped={state.loopLine === i}
            showTranslation={showTranslations || revealed?.line === i}
            onPlay={(revealTranslation) => playFrom(i, revealTranslation)}
            onLookUp={(word, button) => (word.id === lookedUp?.word.id ? closeCard() : lookUp(i, word, button))}
            lookedUpId={lookedUp?.lineIndex === i ? lookedUp.word.id : undefined}
            ref={i === activeLine ? (el) => void (activeLineRef.current = el) : undefined}
          />
        ))}
      </ol>

      {/* room under the last line, so the player never covers it */}
      <div aria-hidden className="h-[calc(var(--height-mini-player)+24px)] md:h-[calc(var(--height-player-bar)+24px)]" />

      <OutsidePage>
        <Player
          song={song}
          player={player}
          state={state}
          onSeek={(seconds) => {
            player.seekTo(seconds);
            follow();
          }}
          translations={hasTranslations ? { shown: showTranslations, toggle: () => setShowTranslations((shown) => !shown) } : null}
        />

        {/* what floats above the player: one place, so nothing covers anything else */}
        <div className="pointer-events-none fixed inset-x-4 bottom-[calc(var(--height-tab-bar)+var(--height-mini-player)+24px)] z-20 flex flex-col items-center gap-2 md:bottom-[calc(var(--height-player-bar)+16px)] md:left-(--width-sidebar-collapsed) lg:left-(--width-sidebar)">
          {state.failed && (
            <div
              role="alert"
              className="pointer-events-auto flex items-center gap-4 rounded-md border border-hairline bg-plum py-2 pr-2 pl-4 text-label text-ink shadow-overlay"
            >
              We couldn&apos;t play this song.
              <button
                type="button"
                onClick={player.retry}
                className="inline-flex h-11 shrink-0 items-center rounded-pill bg-violet px-6 text-label text-ink"
              >
                Try again
              </button>
            </div>
          )}
          {!state.failed && song.lines.some((line) => line.tokens.length > 0) && <PressAndHoldHint />}
          <AnimatePresence>
            {!following && state.playing && activeLine !== -1 && (
              <motion.button
                type="button"
                onClick={backToSong}
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0, transition: { duration: duration.standard, ease: ease.out } }}
                exit={{ opacity: 0, transition: { duration: duration.exit, ease: ease.in } }}
                className="pointer-events-auto rounded-pill bg-plum px-6 py-3 text-label text-ink shadow-overlay"
              >
                Back to the song
              </motion.button>
            )}
          </AnimatePresence>
        </div>
      </OutsidePage>

      <AnimatePresence>
        {lookedUp && (
          <WordCard
            key={lookedUp.word.id}
            wide={wide}
            lookedUp={lookedUp}
            onClose={closeCard}
            onReplay={() => {
              player.replayLine(lookedUp.lineIndex);
              follow();
            }}
          />
        )}
      </AnimatePresence>
    </div>
  );
}
