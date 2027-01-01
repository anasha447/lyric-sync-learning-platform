import { cn } from "@/lib/utils";

/** In place of a box: what scrolls under a bar at the edge blurs and fades away. */
export function SoftEdge({ at }: { at: "top" | "bottom" }) {
  return (
    <span
      aria-hidden
      className={cn(
        "pointer-events-none absolute inset-x-0 -z-10 bg-page/70 backdrop-blur-[20px]",
        at === "top" ? "top-0 -bottom-4 mask-b-from-70% mask-b-to-100%" : "-top-6 bottom-0 mask-t-from-75% mask-t-to-100%",
      )}
    />
  );
}
