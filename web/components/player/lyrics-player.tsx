"use client";

import { AnimatePresence, motion } from "motion/react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { OutsidePage } from "@/components/shell/outside-page";
import { SongHeader } from "@/components/songs/song-header";
import { useAccount } from "@/lib/auth/use-session";
import { duration, ease } from "@/lib/motion";
import { useTextWidths } from "@/lib/player/fit-text";
import { useAutoScroll } from "@/lib/player/use-auto-scroll";
import { useSongPlayer } from "@/lib/player/use-song-player";
import type { PublicSong, Word } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { useRememberSong } from "@/lib/use-last-song";
import { useMediaQuery } from "@/lib/use-media-query";
import { guestLookUp } from "@/lib/words/lookup-limit";
import { usePressAndHold } from "@/lib/words/use-press-and-hold";
import { wordAfterLogin } from "@/lib/words/word-after-login";
import { headword } from "@/lib/words/words";
import { Player } from "./controls/player-bar";
import { LineView, type LineState } from "./line-view";
import { WordCard, type LookedUp } from "./words/word-card";
import { WordHint } from "./words/word-hint";

/**
 * The song's header and lines, lit up in time with the one <audio> element, plus the player that
 * controls it: the bar on tablet and desktop, the mini player and sheet on phones.
 */
export function LyricsPlayer({ song }: { song: PublicSong }) {
  const { player, state } = useSongPlayer(song.lines, song.durationMs);
  const { activeLine, lastLine } = state;
  const audioRef = useRef<HTMLAudioElement>(null);
  useEffect(() => player.attach(audioRef.current), [player]);
  useRememberSong(song, player);
  const activeLineRef = useRef<HTMLElement | null>(null);
  // the song has begun: it played, or the learner jumped into it. Before that, the page rests at the top
  const [started, setStarted] = useState(false);
  if (state.playing && !started) setStarted(true);
  const { following, backToSong, follow } = useAutoScroll(started ? activeLine : -1, activeLineRef);
  const [showTranslations, setShowTranslations] = useState(true);
  const hasTranslations = song.lines.some((line) => line.translation && !line.instrumental);

  const texts = useMemo(() => song.lines.map((line) => line.text), [song.lines]);
  const translations = useMemo(() => song.lines.map((line) => line.translation ?? ""), [song.lines]);
  const textWidths = useTextWidths(texts, "--font-display", 600);
  const translationWidths = useTextWidths(translations, "--font-body", 400);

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

  // GLOSSARY: Word lookup. Opening a card pauses the song; only guests have a limit.
  const account = useAccount();
  const signedIn = Boolean(account);
  const { isOpen: signingIn, openAuth } = useAuthDialog();
  const wide = useMediaQuery("(min-width: 768px)");
  // from here on, the lyrics can move aside for the panel without leaving the page (DESIGN.md → Word card)
  const veryWide = useMediaQuery("(min-width: 1320px)");
  const [lookedUp, setLookedUp] = useState<LookedUp | null>(null);
  const closeCard = useCallback(() => setLookedUp(null), []);
  const lookUp = useCallback(
    (lineIndex: number, word: Word, button: HTMLElement) => {
      player.pause();
      // a word without a meaning has nothing to give, so it doesn't use up a lookup
      const allowed = signedIn || word.meanings.length === 0 || guestLookUp(headword(word));
      setLookedUp({ word, line: song.lines[lineIndex].tokens, lineIndex, button, allowed });
    },
    [player, signedIn, song.lines],
  );
  const lookUpAt = useCallback(
    (button: HTMLElement) => {
      const lineIndex = song.lines.findIndex((line) => line.tokens.some((token) => token.id === button.dataset.word));
      const word = song.lines[lineIndex]?.tokens.find((token) => token.id === button.dataset.word);
      if (!word) return;
      lookUp(lineIndex, word, button);
    },
    [lookUp, song.lines],
  );
  const pressAndHold = usePressAndHold(lookUpAt);

  // signed in from the lookup limit: the word they wanted opens, on the same line
  useEffect(() => {
    if (signingIn || account === undefined) return;
    const wanted = wordAfterLogin.take(); // also for a guest who closed the popup: then it's forgotten
    const button = signedIn && wanted && document.querySelector<HTMLElement>(`[data-word="${CSS.escape(wanted)}"]`);
    if (!button) return;
    button.scrollIntoView({ block: "center" });
    // after the popup has given back the focus
    const timer = setTimeout(() => lookUpAt(button));
    return () => clearTimeout(timer);
  }, [account, signedIn, signingIn, lookUpAt]);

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
    <>
      <SongHeader song={song} started={started} />
      <div className="relative flex flex-col items-center">
        <audio ref={audioRef} src={song.audioUrl} preload="metadata" />

        {/* room above the first line, so it can rest in the middle too */}
        <div aria-hidden className={cn("transition-[height] duration-(--duration-slow) ease-out", started ? "h-[25vh] md:h-[40vh]" : "h-0")} />
        <ol
          lang="de"
          aria-label="Lyrics"
          {...pressAndHold}
          className="flex w-full max-w-(--width-lyrics) flex-col transition-transform duration-(--duration-standard) ease-out"
          style={veryWide && lookedUp ? { transform: `translateX(${ASIDE})` } : undefined}
        >
          {song.lines.map((line, i) => (
            <LineView
              key={line.index}
              line={line}
              widths={{ text: textWidths[i], translation: translationWidths[i] }}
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

        {/* room under the last line: it rests in the middle, and neither the player nor a phone's word card covers it */}
        <div aria-hidden className="h-[50vh]" />

        <OutsidePage>
          <Player
            song={song}
            player={player}
            state={state}
            onSeek={(seconds) => {
              player.seekTo(seconds);
              setStarted(true);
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
            {!state.failed && song.lines.some((line) => line.tokens.length > 0) && <WordHint lookedUp={lookedUp !== null} />}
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
              layout={veryWide ? "panel" : wide ? "popover" : "sheet"}
              lookedUp={lookedUp}
              onClose={closeCard}
              onSignIn={(step) => {
                wordAfterLogin.keep(lookedUp.word.id);
                closeCard();
                openAuth({ name: step });
              }}
              onReplay={() => {
                player.replayLine(lookedUp.lineIndex);
                follow();
              }}
            />
          )}
        </AnimatePresence>
      </div>
    </>
  );
}

/** How far the lyrics move left for the word panel: only as much as the room beside them doesn't give. */
const ASIDE =
  "calc(-1 * max(0px, var(--width-word-panel) + 16px - (100vw - var(--width-sidebar) - var(--width-lyrics)) / 2))";
