"use client";

import { AnimatePresence, motion } from "motion/react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { OutsidePage } from "@/components/shell/outside-page";
import { AmbientGlow } from "@/components/songs/ambient-glow";
import { SongColumn } from "@/components/songs/song-column";
import { SongTopBar } from "@/components/songs/song-top-bar";
import { useAccount } from "@/lib/auth/use-session";
import { duration, ease } from "@/lib/motion";
import { useTextWidths } from "@/lib/player/fit-text";
import { useAutoScroll } from "@/lib/player/use-auto-scroll";
import { usePlayerState, usePlayingSong, type PlayingSong } from "@/lib/player/playing-song";
import type { Word } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { useMediaQuery } from "@/lib/use-media-query";
import { guestLookUp } from "@/lib/words/lookup-limit";
import { usePressAndHold } from "@/lib/words/use-press-and-hold";
import { wordAfterLogin } from "@/lib/words/word-after-login";
import { headword } from "@/lib/words/words";
import { SongControls, SongPlayerBar } from "./controls/song-controls";
import { LineView } from "./line-view";
import { WordCard, type LookedUp } from "./words/word-card";
import { WordHint } from "./words/word-hint";

/**
 * The song and its lines, lit up in time with the sound (playing-song.tsx). On a PC the song with its
 * player is beside the lyrics; below 1024 px there is a bar at the top and the player at the bottom.
 */
export function LyricsPlayer({ song, player }: PlayingSong) {
  const state = usePlayerState(player);
  const { activeLine, lastLine, resting } = state;
  // the song plays on without its lyrics, also when a word was open
  useEffect(() => () => player.resumeAfterWord(), [player]);
  const activeLineRef = useRef<HTMLElement | null>(null);
  // the song has begun: it played, or the learner jumped into it. Before that, the page rests at the top
  const [started, setStarted] = useState(() => player.time > 0);
  if (state.playing && !started) setStarted(true);
  const { translations } = usePlayingSong();
  const showTranslations = translations.shown;
  const listRef = useRef<HTMLOListElement>(null);
  const { following, backToSong, follow } = useAutoScroll(started ? activeLine : -1, activeLineRef, listRef, `${resting} ${showTranslations}`);
  const hasTranslations = song.lines.some((line) => line.translation && !line.instrumental);

  const texts = useMemo(() => song.lines.map((line) => line.text), [song.lines]);
  const textWidths = useTextWidths(texts, "--font-display", 700);

  // Translations off: a tap on a line's words shows that line's translation until the song
  // has moved on from it (DESIGN.md → Lyric line). `reached` waits for the jump to land first.
  const [revealed, setRevealed] = useState<{ line: number; reached: boolean } | null>(null);
  if (revealed && !revealed.reached && activeLine === revealed.line) setRevealed({ ...revealed, reached: true });
  if (revealed?.reached && activeLine !== revealed.line) setRevealed(null);

  const playFrom = (index: number, revealTranslation: boolean) => {
    player.playFromLine(index);
    follow();
    setLookedUp(null);
    setRevealed(revealTranslation && !showTranslations ? { line: index, reached: false } : null);
  };

  // GLOSSARY: Word lookup. Opening a card pauses the song; only guests have a limit.
  const account = useAccount();
  const signedIn = Boolean(account);
  const { isOpen: signingIn, openAuth } = useAuthDialog();
  const wide = useMediaQuery("(min-width: 1024px)");
  const [lookedUp, setLookedUp] = useState<LookedUp | null>(null);
  const closeCard = useCallback(() => {
    setLookedUp(null);
    player.resumeAfterWord();
  }, [player]);
  const lookUp = useCallback(
    (lineIndex: number, word: Word, button: HTMLElement, save = false) => {
      player.pauseForWord();
      // a word without a meaning has nothing to give, so it doesn't use up a lookup
      const allowed = signedIn || word.meanings.length === 0 || guestLookUp(headword(word));
      setLookedUp({ word, line: song.lines[lineIndex], lineIndex, button, allowed, save });
    },
    [player, signedIn, song.lines],
  );
  const lookUpAt = useCallback(
    (button: HTMLElement, save = false) => {
      const lineIndex = song.lines.findIndex((line) => line.tokens.some((token) => token.id === button.dataset.word));
      const word = song.lines[lineIndex]?.tokens.find((token) => token.id === button.dataset.word);
      if (!word) return;
      lookUp(lineIndex, word, button, save);
    },
    [lookUp, song.lines],
  );
  const holdWord = useCallback((button: HTMLElement) => lookUpAt(button), [lookUpAt]);
  const pressAndHold = usePressAndHold(holdWord);

  // signed in from the lookup limit: the word they wanted opens, on the same line
  useEffect(() => {
    if (signingIn || account === undefined) return;
    const wanted = wordAfterLogin.take(); // also for a guest who closed the popup: then it's forgotten
    const button = signedIn && wanted && document.querySelector<HTMLElement>(`[data-word="${CSS.escape(wanted.tokenId)}"]`);
    if (!button) return;
    button.scrollIntoView({ block: "center" });
    // after the popup has given back the focus
    const timer = setTimeout(() => lookUpAt(button, wanted.save));
    return () => clearTimeout(timer);
  }, [account, signedIn, signingIn, lookUpAt]);

  const toggle = useCallback(() => {
    player.toggle();
    setLookedUp(null);
  }, [player]);

  // Space plays and pauses anywhere on the song page, unless a control has focus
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

  const hasGenders = song.lines.some((line) => line.tokens.some((word) => word.gender));
  const controls = {
    player,
    state,
    onToggle: toggle,
    onSeek: (seconds: number) => {
      player.seekTo(seconds);
      setLookedUp(null);
      setStarted(true);
      follow();
    },
    translations: hasTranslations ? translations : null,
  };
  const card = lookedUp && (
    <WordCard
      key={lookedUp.word.id}
      place={wide ? "cover" : "line"}
      lookedUp={lookedUp}
      signedIn={signedIn}
      onClose={closeCard}
      onSignIn={(step, save) => {
        wordAfterLogin.keep({ tokenId: lookedUp.word.id, save });
        setLookedUp(null); // still paused for this word, which opens again after the login
        openAuth({ name: step });
      }}
      onHear={() => player.replayLine(lookedUp.lineIndex)}
    />
  );

  return (
    <>
      <AmbientGlow slug={song.slug} />
      <div className="relative lg:grid lg:grid-cols-[var(--width-song)_minmax(0,1fr)] lg:gap-x-[clamp(56px,7vw,112px)]">
        {wide ? (
          <SongColumn song={song} card={card}>
            <SongControls {...controls} hasGenders={hasGenders} />
          </SongColumn>
        ) : (
          <SongTopBar song={song} hasGenders={hasGenders} />
        )}

        <div className="mx-auto w-full max-w-160 lg:max-w-none">
          {/* room above the first line, so it can rest in the middle too */}
          <div aria-hidden className={cn("transition-[height] duration-(--duration-slow) ease-out", started ? "h-[50vh]" : "h-6 lg:h-[12vh]")} />
          <ol ref={listRef} lang="de" aria-label="Lyrics" {...pressAndHold} className="flex flex-col">
            {song.lines.map((line, i) => (
              <LineView
                key={line.index}
                line={line}
                width={textWidths[i]}
                active={i === activeLine}
                distance={resting ? 0 : Math.abs(i - Math.max(lastLine, 0))}
                showTranslation={(showTranslations && (resting || i === activeLine)) || revealed?.line === i}
                onPlay={(revealTranslation) => playFrom(i, revealTranslation)}
                onLookUp={(word, button) => (word.id === lookedUp?.word.id ? closeCard() : lookUp(i, word, button))}
                lookedUpId={lookedUp?.lineIndex === i ? lookedUp.word.id : undefined}
                card={!wide && lookedUp?.lineIndex === i && card}
                ref={i === activeLine ? (el) => void (activeLineRef.current = el) : undefined}
              />
            ))}
          </ol>
          {/* room under the last line, so it can rest in the middle */}
          <div aria-hidden className="h-[50vh]" />
        </div>
      </div>

      <OutsidePage>
        {!wide && <SongPlayerBar {...controls} />}

        {/* what floats above the player: one place, so nothing covers anything else */}
        <div className="pointer-events-none fixed inset-x-4 bottom-[calc(var(--space-bottom)+var(--player-space)+16px)] z-20 flex flex-col items-center gap-2 md:left-(--sidebar-space)">
          {state.failed && (
            <div
              role="alert"
              className="pointer-events-auto flex items-center gap-4 rounded-md border border-hairline bg-card py-2 pr-2 pl-4 text-label text-ink shadow-overlay"
            >
              We couldn&apos;t play this song.
              <button
                type="button"
                onClick={player.retry}
                className="inline-flex h-(--size-control) shrink-0 items-center rounded-pill bg-violet px-6 text-label text-ink"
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
                className="pointer-events-auto rounded-pill bg-card px-6 py-3 text-label text-ink shadow-overlay"
              >
                Back to the song
              </motion.button>
            )}
          </AnimatePresence>
        </div>
      </OutsidePage>
    </>
  );
}
