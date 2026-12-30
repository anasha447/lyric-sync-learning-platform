import type { ReactNode } from "react";

/** Shows what a page will hold before anything is saved (DESIGN.md → Empty and error states). A picture, not a control. */
export function Example({ children }: { children: ReactNode }) {
  return (
    <figure className="flex w-full max-w-(--width-dialog) flex-col gap-3">
      <figcaption className="text-label text-ink-muted">Example</figcaption>
      <div className="rounded-lg border border-dashed border-hairline-strong bg-plum/50 p-6">{children}</div>
    </figure>
  );
}
