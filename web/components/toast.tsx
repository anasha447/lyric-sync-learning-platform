"use client";

import type { LucideIcon } from "lucide-react";
import { AnimatePresence, motion } from "motion/react";
import { createContext, useContext, useEffect, useState, type ReactNode } from "react";
import { duration, ease, springSoft } from "@/lib/motion";

type Toast = { icon: LucideIcon; text: string };

const TOAST_MS = 3_000;

const ToastContext = createContext<(toast: Toast) => void>(() => {});

/** Shows one line at the bottom for a moment (DESIGN.md → Components → Toasts). A new one takes its place. */
export const useToast = () => useContext(ToastContext);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toast, setToast] = useState<Toast | null>(null);
  useEffect(() => {
    if (!toast) return;
    const timer = setTimeout(() => setToast(null), TOAST_MS);
    return () => clearTimeout(timer);
  }, [toast]);

  return (
    <ToastContext value={setToast}>
      {children}
      <div
        role="status"
        className="pointer-events-none fixed inset-x-4 bottom-[calc(var(--height-tab-bar)+var(--height-mini-player)+24px)] z-40 flex justify-center md:bottom-[calc(var(--height-player-bar)+16px)] md:left-(--sidebar-space)"
      >
        <AnimatePresence>
          {toast && (
            <motion.p
              key={toast.text}
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0, transition: springSoft }}
              exit={{ opacity: 0, transition: { duration: duration.exit, ease: ease.in } }}
              className="flex min-h-11 items-center gap-3 rounded-md border border-hairline bg-plum px-4 py-3 text-label text-ink shadow-overlay"
            >
              <toast.icon size={20} strokeWidth={1.5} aria-hidden className="shrink-0 text-teal-light" />
              {toast.text}
            </motion.p>
          )}
        </AnimatePresence>
      </div>
    </ToastContext>
  );
}
