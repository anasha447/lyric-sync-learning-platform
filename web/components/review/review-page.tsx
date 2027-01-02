import type { ReactNode } from "react";
import { PageLights } from "@/components/songs/ambient-glow";
import type { Exercise } from "@/lib/review/reviews";
import { cn } from "@/lib/utils";

type Progress = {
  place: number;
  total: number;
  /** "free today" */
  note?: string;
};

/** The title and how far the round is; on a phone the top bar names the page. On a PC everything fits the window. */
export function ReviewPage({ exercise, progress, children }: { exercise: Exercise; progress?: Progress; children: ReactNode }) {
  return (
    <div className="relative isolate flex flex-col gap-4 md:-mb-8 md:min-h-[calc(100dvh-var(--player-space)-3rem)] md:gap-6 short:gap-3">
      {/* on a PC the light ends with the window, or the page could be scrolled */}
      <div aria-hidden className="pointer-events-none absolute inset-x-0 -top-50 -bottom-4 -z-10 md:overflow-y-clip">
        <div className="relative top-50">
          <PageLights />
        </div>
      </div>
      <div className="flex items-center justify-between gap-6 max-md:contents md:min-h-7">
        <h1 className="font-display text-headline text-ink max-md:sr-only">{exercise === "cards" ? "Word cards" : "Fill the gap"}</h1>
        {progress && <RoundProgress {...progress} />}
      </div>
      <div className="md:flex md:flex-1 md:flex-col md:justify-center">{children}</div>
    </div>
  );
}

function RoundProgress({ place, total, note }: Progress) {
  return (
    <div className="flex items-center gap-3.5 md:w-80">
      <span aria-hidden className="flex flex-1 gap-1">
        {Array.from({ length: total }, (_, i) => (
          <span key={i} className={cn("h-1 flex-1 rounded-pill transition-colors duration-(--duration-slow)", i < place ? "bg-violet-light" : "bg-ink/16")} />
        ))}
      </span>
      <span className="font-mono text-mono text-ink-muted">
        <span className="sr-only">Word </span>
        {`${place} of ${total}${note ? ` ${note}` : ""}`}
      </span>
    </div>
  );
}

export function ReviewLoading({ exercise }: { exercise: Exercise }) {
  return (
    <ReviewPage exercise={exercise}>
      <div aria-busy="true" aria-label="Loading your words" className="flex justify-center">
        {exercise === "cards" ? (
          <div className="skeleton h-(--height-review-card) w-full rounded-xl md:w-130" />
        ) : (
          <div className="flex w-full flex-col items-center gap-7 pt-3.5 md:pt-0">
            <div className="skeleton size-16 rounded-pill md:size-20" />
            <div className="skeleton h-9 w-72 max-w-full rounded-sm md:h-12 md:w-120" />
          </div>
        )}
      </div>
    </ReviewPage>
  );
}
