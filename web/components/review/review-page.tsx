import type { ReactNode } from "react";
import { PageLights } from "@/components/songs/ambient-glow";
import type { Exercise } from "@/lib/review/reviews";
import { cn } from "@/lib/utils";

type Progress = {
  place: number;
  total: number;
  /** A hard word, once more at the end. */
  again?: boolean;
  /** "free today" */
  note?: string;
};

/** The title and how far the round is; on a phone the top bar names the page. */
export function ReviewPage({ exercise, progress, children }: { exercise: Exercise; progress?: Progress; children: ReactNode }) {
  return (
    <div className="relative isolate flex flex-col gap-4 md:gap-10">
      <PageLights />
      <div className="flex items-center justify-between gap-6 max-md:contents md:min-h-7">
        <h1 className="font-display text-headline text-ink max-md:sr-only">{exercise === "cards" ? "Word cards" : "Fill the gap"}</h1>
        {progress && <RoundProgress {...progress} />}
      </div>
      {children}
    </div>
  );
}

function RoundProgress({ place, total, again = false, note }: Progress) {
  return (
    <div className="flex items-center gap-3.5 md:w-80">
      <span aria-hidden className="flex flex-1 gap-1">
        {Array.from({ length: total }, (_, i) => (
          <span key={i} className={cn("h-1 flex-1 rounded-pill transition-colors duration-(--duration-slow)", i < place ? "bg-violet-light" : "bg-ink/16")} />
        ))}
      </span>
      <span className="font-mono text-mono text-ink-muted">
        <span className="sr-only">Word </span>
        {again ? "once more" : `${place} of ${total}${note ? ` ${note}` : ""}`}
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
          <div className="flex w-full flex-col items-center gap-7 pt-3.5 md:pt-16">
            <div className="skeleton size-16 rounded-pill md:size-20" />
            <div className="skeleton h-9 w-72 max-w-full rounded-sm md:h-12 md:w-120" />
          </div>
        )}
      </div>
    </ReviewPage>
  );
}
