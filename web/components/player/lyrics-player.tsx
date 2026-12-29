"use client";

import { AnimatePresence, motion } from "motion/react";
import { useCallback, useEffect, useState } from "react";
import { OutsidePage } from "@/components/shell/outside-page";
import { duration, ease } from "@/lib/motion";
import { useAutoScroll } from "@/lib/player/use-auto-scroll";
import { useLineSync } from "@/lib/player/use-line-sync";
import { useMediaQuery, usePlayerControls } from "@/lib/player/use-player-controls";
import type { PublicSong, Word } from "@/lib/songs";
import { markHintSeen } from "@/lib/words/hints";
import { guestLookUp } from "@/lib/words/lookup-limit";
import { usePressAndHold } from "@/lib/words/use-press-and-hold";
import { headword } from "@/lib/words/words";
import { LineView, type LineState } from "./line-view";
import { Player } from "./player-bar";
import { PressAndHoldHint } from "./press-and-hold-hint";
import { WordCard, type LookedUp } from "./word-card";

/**
 * The song's lines, lit up in time with the one <audio> element, plus the player that
 * controls it: the bar on tablet and desktop, the mini player and sheet on phones.
 */
export function LyricsPlayer({ song }: { song: PublicSong }) {
  const [audio, setAudio] = useState<HTMLAudioElement | null>(null);
  const controls = usePlayerControls(audio, song.lines, song.durationMs);
  const { activeIndex, activeLineRef } = useLineSync(audio, song.lines, controls.loopIndexRef, controls.stopAtRef);
  const { following, backToSong, follow } = useAutoScroll(activeIndex, activeLineRef);
  // the last line that started, kept through gaps; going back in the song lowers it again
  const [lastSung, setLastSung] = useState(-1);
  if (activeIndex !== -1 && activeIndex !== lastSung) setLastSung(activeIndex);
  const currentLine = activeIndex !== -1 ? activeIndex : lastSung;

  // Translations off: a tap on a line's words shows that line's translation until the song
  // has moved on from it (DESIGN.md → Lyric line). `reached` waits for the jump to land first.
  const [revealed, setRevealed] = useState<{ line: number; reached: boolean } | null>(null);
  if (revealed && !revealed.reached && activeIndex === revealed.line) setRevealed({ ...revealed, reached: true });
  if (revealed?.reached && activeIndex !== revealed.line) setRevealed(null);

  const { playFromLine } = controls;
  const playFrom = (index: number, revealTranslation: boolean) => {
    playFromLine(index);
    follow();
    setRevealed(revealTranslation && !controls.showTranslations ? { line: index, reached: false } : null);
  };

  // GLOSSARY: Word lookup. Opening a card pauses the song; everyone is a guest until FE-5.6.
  const wide = useMediaQuery("(min-width: 768px)");
  const [lookedUp, setLookedUp] = useState<LookedUp | null>(null);
  const closeCard = useCallback(() => setLookedUp(null), []);
  const { pause } = controls;
  const lookUp = useCallback(
    (lineIndex: number, word: Word, button: HTMLElement) => {
      pause();
      // a word without a meaning has nothing to give, so it doesn't use up a lookup
      const allowed = word.meanings.length === 0 || guestLookUp(headword(word));
      setLookedUp({ word, line: song.lines[lineIndex].tokens, lineIndex, button, allowed });
    },
    [pause, song.lines],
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
    index === activeIndex ? "active" : index <= lastSung ? "done" : "upcoming";

  // Space plays and pauses anywhere on the song page, unless a control has focus
  const { toggle } = controls;
  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key !== " " || event.repeat) return;
      const target = event.target as HTMLElement | null;
      if (target?.closest("button, a, input, textarea, select, [role='slider'], [contenteditable]")) return;
      event.preventDefault();
      toggle();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [toggle]);

  return (
    <div className="relative flex flex-col items-center">
      <audio ref={setAudio} src={song.audioUrl} preload="metadata" />

      <ol lang="de" aria-label="Lyrics" {...pressAndHold} className="flex w-full max-w-(--width-lyrics) flex-col">
        {song.lines.map((line, i) => (
          <LineView
            key={line.index}
            line={line}
            state={stateOf(i)}
            looped={controls.loopIndex === i}
            showTranslation={controls.showTranslations || revealed?.line === i}
            onPlay={(revealTranslation) => playFrom(i, revealTranslation)}
            onLookUp={(word, button) => (word.id === lookedUp?.word.id ? closeCard() : lookUp(i, word, button))}
            lookedUpId={lookedUp?.lineIndex === i ? lookedUp.word.id : undefined}
            ref={i === activeIndex ? (el) => void (activeLineRef.current = el) : undefined}
          />
        ))}
      </ol>

      {/* room under the last line, so the player never covers it */}
      <div aria-hidden className="h-[calc(var(--height-mini-player)+24px)] md:h-[calc(var(--height-player-bar)+24px)]" />

      <OutsidePage>
        <Player song={song} audio={audio} controls={controls} currentLine={currentLine} />

        {/* what floats above the player: one place, so nothing covers anything else */}
        <div className="pointer-events-none fixed inset-x-4 bottom-[calc(var(--height-tab-bar)+var(--height-mini-player)+24px)] z-20 flex flex-col items-center gap-2 md:bottom-[calc(var(--height-player-bar)+16px)] md:left-(--width-sidebar-collapsed) lg:left-(--width-sidebar)">
          {song.lines.some((line) => line.tokens.length > 0) && <PressAndHoldHint />}
          <AnimatePresence>
            {!following && controls.playing && activeIndex !== -1 && (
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
              controls.replayLine(lookedUp.lineIndex);
              follow();
            }}
          />
        )}
      </AnimatePresence>
    </div>
  );
}
