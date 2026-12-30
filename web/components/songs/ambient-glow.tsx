"use client";

import { motion } from "motion/react";
import { artworkFor } from "@/lib/artwork";
import { duration } from "@/lib/motion";

/**
 * A soft radial light in the cover's main colour behind the header: top-centre, 70 % of the
 * viewport wide, 35 % strong, heavily blurred, fading into night. It fades in over
 * duration-ambient, so moving between songs crossfades the light.
 */
export function AmbientGlow({ slug }: { slug: string }) {
  const { from } = artworkFor(slug);
  return (
    <div aria-hidden className="absolute inset-x-0 top-0">
      <motion.div
        key={slug}
        initial={{ opacity: 0 }}
        animate={{ opacity: 0.35, transition: { duration: duration.ambient } }}
        className="pointer-events-none absolute -top-24 left-1/2 aspect-[2/1] w-[70vw] -translate-x-1/2 rounded-pill blur-3xl"
        style={{ background: `radial-gradient(closest-side, var(--color-${from}), transparent)` }}
      />
    </div>
  );
}
