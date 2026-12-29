"use client";

import type { ReactNode } from "react";
import { createPortal } from "react-dom";

/**
 * For what is fixed to the screen, like the player. While a page rises in (PageTransition), its
 * transform makes the page the reference for everything fixed inside it, so the player would jump.
 * This puts the children next to the page instead, still inside <main>, so the Tab order stays the same.
 *
 * Only for content that appears after loading data: there is no document while the server renders.
 */
export function OutsidePage({ children }: { children: ReactNode }) {
  return createPortal(children, document.getElementById("main") ?? document.body);
}
