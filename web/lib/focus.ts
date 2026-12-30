import type { KeyboardEvent } from "react";

const STOPS = "button:not(:disabled), input:not(:disabled), a[href], [tabindex='0']";

/** For a modal sheet's `onKeyDown`: the page behind is out of reach, so Tab goes round inside. */
export function keepTabInside(event: KeyboardEvent<HTMLElement>): void {
  if (event.key !== "Tab") return;
  const sheet = event.currentTarget;
  const stops = [...sheet.querySelectorAll<HTMLElement>(STOPS)];
  const first = stops[0];
  const last = stops[stops.length - 1];
  const focused = document.activeElement;
  if (event.shiftKey ? focused !== first && focused !== sheet : focused !== last) return;
  event.preventDefault();
  (event.shiftKey ? last : first)?.focus();
}
