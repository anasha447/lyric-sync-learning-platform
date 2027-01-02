"use client";

import { motion } from "motion/react";
import { artworkFor } from "@/lib/artwork";
import { duration } from "@/lib/motion";

/**
 * Two wide, soft lights in the cover's colours behind the song page. They stay in place while the
 * lyrics move over them, and fade in over duration-ambient.
 */
export function AmbientGlow({ slug }: { slug: string }) {
  return (
    <div aria-hidden className="pointer-events-none sticky top-0 h-0 max-lg:-mt-8">
      <Lights slug={slug} />
    </div>
  );
}

const light = (colour: string) => ({ background: `radial-gradient(closest-side, var(--color-${colour}), transparent)` });

/** The quiet light behind a page without a song of its own. Its parent needs `relative isolate`. */
export function PageLights() {
  return (
    <div aria-hidden className="pointer-events-none absolute inset-x-0 top-0 -z-10">
      <div className="absolute -top-50 -left-60 h-190 w-180 opacity-24 lg:-left-40 lg:h-205 lg:w-250" style={light("violet")} />
      <div className="absolute top-10 -right-60 h-175 w-170 opacity-14 lg:-top-20 lg:-right-50 lg:w-190" style={light("teal")} />
    </div>
  );
}

export function Lights({ slug }: { slug: string }) {
  const { from, to } = artworkFor(slug);
  return (
    <motion.div key={slug} initial={{ opacity: 0 }} animate={{ opacity: 1, transition: { duration: duration.ambient } }}>
      <div className="absolute -top-50 -left-60 h-180 w-180 opacity-35 lg:-top-45 lg:h-245 lg:w-265" style={light(from)} />
      <div className="absolute top-95 -right-20 h-105 w-120 opacity-15 lg:top-60 lg:h-190 lg:w-250" style={light(to)} />
    </motion.div>
  );
}
