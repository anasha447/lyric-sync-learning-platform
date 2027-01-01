"use client";

import { motion, useReducedMotion } from "motion/react";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { pageTransition } from "@/lib/motion";

/**
 * Pages fade in and rise 8 px; with reduced motion they only crossfade (DESIGN.md → Motion).
 * The landing page is there at once: it is often the first thing a visitor loads.
 */
export function PageTransition({ children }: { children: ReactNode }) {
  const reduce = useReducedMotion() ?? false;
  const landing = usePathname() === "/";
  const t = pageTransition(reduce);
  if (landing) return children;
  return (
    <motion.div initial={t.initial} animate={t.animate}>
      {children}
    </motion.div>
  );
}
