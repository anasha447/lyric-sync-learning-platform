import type { ComponentProps } from "react";
import { cn } from "@/lib/utils";

/** One choice of a filter row. Only the chosen one has a fill, so the songs or words below stay the loudest. */
export function FilterPill({ chosen, outlined = false, className, ...props }: ComponentProps<"button"> & { chosen: boolean; outlined?: boolean }) {
  return (
    <button
      type="button"
      className={cn(
        "inline-flex h-(--size-control) shrink-0 items-center rounded-pill border border-transparent px-2.5 text-label whitespace-nowrap transition-colors duration-(--duration-instant) md:px-4",
        chosen ? "bg-violet text-ink" : "text-ink-muted hover:text-ink",
        outlined && !chosen && "border-hairline-strong text-ink hover:bg-card/50",
        className,
      )}
      {...props}
    />
  );
}

/** Phones swipe a row that is too long; the order beside it keeps its place. */
export const filterRow = "flex min-w-0 items-center overflow-x-auto [scrollbar-width:none] max-md:-ml-4 max-md:pr-2 max-md:pl-4 max-md:[mask-image:linear-gradient(90deg,#000_calc(100%-8px),transparent)]";
