import { Bookmark, Play } from "lucide-react";
import Link from "next/link";
import type { ReactNode } from "react";
import { Logo } from "@/components/logo";
import { cn } from "@/lib/utils";
import { HeroSong } from "./hero-song";
import { LandingAccount } from "./landing-account";
import { LandingSongs } from "./landing-songs";

const wide = "mx-auto w-full max-w-(--width-landing) px-5 md:px-8";
const navLink = "inline-flex h-11 items-center text-body text-ink transition-colors duration-(--duration-instant) hover:text-violet-light";

/** The public front door (DESIGN.md → Layout → Landing page). */
export function LandingPage() {
  return (
    <div className="relative">
      <Glow className="-top-65 left-[calc(50%-840px)] h-250 w-275 from-violet/50" />
      <Glow className="top-10 left-[calc(50%-100px)] h-225 w-250 from-teal/35" />
      <header className={cn(wide, "relative flex h-15 items-center justify-between md:h-18")}>
        <p className="flex items-center gap-2.5 font-display text-headline text-ink">
          <Logo className="w-10 md:w-11" />
          Deutify
        </p>
        <nav aria-label="Main" className="flex items-center gap-4 md:gap-7">
          <a href="#songs" className={cn(navLink, "max-md:hidden")}>
            Songs
          </a>
          <LandingAccount linkClass={navLink} />
        </nav>
      </header>

      <section aria-labelledby="promise" className="relative flex flex-col items-center gap-3 pt-6 pb-9 text-center md:gap-3.5 md:pt-11 md:pb-10">
        <h1 id="promise" className="font-display text-hero text-ink max-md:max-w-72">
          Learn German with songs.
        </h1>
        <p className="max-w-80 text-reading text-balance text-ink-muted md:max-w-120">
          Listen to German songs and follow along with synced lyrics and instant translations.
        </p>
        <div className="mt-2 flex flex-col items-center gap-3">
          <StartListening />
          <p className="text-label text-ink-muted">Listen and learn for free.</p>
        </div>
        <HeroSong />
      </section>

      <Section title="Every word explains itself" lines={["Open any word to see its meaning and its article.", "The song waits for you."]}>
        <div className={cn(wide, "flex flex-col items-center justify-center gap-5 md:flex-row md:gap-12")}>
          <p lang="de" className="font-display text-lyric-active text-ink">
            und die <span className="text-gender-die">Stadt</span> wird leise
          </p>
          <WordExample />
        </div>
      </Section>

      <Section title="Replay the moment" lines={["A saved word comes back with the line where you first heard it."]}>
        <div className={cn(wide, "flex justify-center")}>
          <ReviewExample />
        </div>
      </Section>

      <Section id="songs" title="Pick a song to listen to" lines={["From first words to longer stories, A1 to B2."]}>
        <div className="mx-auto w-full max-w-(--width-landing) md:px-8">
          <LandingSongs />
        </div>
      </Section>

      <section aria-labelledby="heart" className="relative mx-auto flex max-w-161 flex-col items-center gap-4 px-8 py-16 text-center md:py-24">
        <h2 id="heart" className="font-display text-statement text-balance text-ink">
          A language belongs in your heart, not just your head.
        </h2>
        <p className="text-reading text-pretty text-ink-muted">
          Surround yourself with songs you actually feel, and German stops feeling like study. <span className="text-violet-light">Deutify</span> is the
          quiet bridge between melody and memory.
        </p>
      </section>

      <section aria-labelledby="start" className={cn(wide, "relative flex flex-col items-center gap-5 pt-8 pb-16 text-center md:pt-14 md:pb-24")}>
        <h2 id="start" className="font-display text-section text-balance text-ink">
          Your first song is waiting
        </h2>
        <StartListening />
      </section>

      <footer className="relative bg-frame">
        <p className={cn(wide, "py-8 text-body text-ink-muted")}>Deutify. Learn German with songs.</p>
      </footer>
    </div>
  );
}

function Glow({ className }: { className: string }) {
  return <div aria-hidden className={cn("pointer-events-none absolute bg-radial-[closest-side] to-transparent", className)} />;
}

function StartListening() {
  return (
    <Link
      href="/home"
      prefetch={false}
      className="inline-flex h-12 items-center rounded-pill bg-violet px-6.5 font-display text-title text-ink transition-colors duration-(--duration-instant) hover:bg-violet/90"
    >
      Start listening
    </Link>
  );
}

function Section({ id, title, lines, children }: { id?: string; title: string; lines: string[]; children: ReactNode }) {
  return (
    <section id={id} aria-label={title} className="relative flex flex-col gap-6 py-8 text-center md:gap-9 md:py-14">
      <div className={cn(wide, "flex flex-col items-center gap-2.5")}>
        <h2 className="font-display text-section text-balance text-ink">{title}</h2>
        <p className="max-w-135 text-reading text-balance text-ink-muted">
          {lines.map((line) => (
            <span key={line} className="block">
              {line}
            </span>
          ))}
        </p>
      </div>
      {children}
    </section>
  );
}

const exampleCard = "w-full rounded-lg border border-hairline bg-card text-left";
const press = "cursor-pointer transition duration-(--duration-instant) active:scale-[0.97]";
const exampleButton = `inline-flex h-11 items-center justify-center rounded-pill border ${press}`;

/* Two examples of the app. Their buttons can be pressed, but do nothing: there is nothing to save or to answer yet. */

function WordExample() {
  return (
    <div role="group" aria-label="Example of a word card" className={cn(exampleCard, "flex max-w-75 flex-col items-start gap-2.5 p-5")}>
      <p lang="de" className="font-display text-headline text-gender-die">die Stadt</p>
      <p className="text-body text-ink-muted">noun, feminine</p>
      <p className="text-reading text-teal-light">city, town</p>
      <p className="text-body text-ink-muted">
        Plural: <span lang="de">die Städte</span>
      </p>
      <button type="button" className={cn(exampleButton, "gap-2 border-teal-light px-4 text-label text-teal-light hover:bg-teal-light/10")}>
        <Bookmark size={16} strokeWidth={1.75} aria-hidden />
        Save word
      </button>
    </div>
  );
}

function ReviewExample() {
  return (
    <div role="group" aria-label="Example of a review card" className={cn(exampleCard, "flex max-w-85 flex-col gap-4.5 p-6")}>
      <p lang="de" className="font-display text-headline text-gender-das">das Lied</p>
      <div className="flex items-center gap-3.5">
        <button type="button" aria-label="Play this line" className={cn("inline-flex size-11 shrink-0 items-center justify-center rounded-pill bg-sound text-on-sound", press)}>
          <Play size={20} strokeWidth={1.5} fill="currentColor" aria-hidden />
        </button>
        <p lang="de" className="font-display text-lyric text-ink">
          Ich höre dein Lied
        </p>
      </div>
      <div className="flex gap-2.5">
        {["Hard", "Easy"].map((answer) => (
          <button key={answer} type="button" className={cn(exampleButton, "flex-1 border-hairline-strong font-display text-title text-ink hover:bg-ink/5")}>
            {answer}
          </button>
        ))}
      </div>
    </div>
  );
}
