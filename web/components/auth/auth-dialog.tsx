"use client";

import { X } from "lucide-react";
import { AnimatePresence, motion } from "motion/react";
import { createContext, useCallback, useContext, useEffect, useId, useMemo, useRef, useState, type KeyboardEvent, type ReactNode } from "react";
import { keepTabInside } from "@/lib/focus";
import { duration, ease, springSoft } from "@/lib/motion";
import { useMediaQuery } from "@/lib/use-media-query";
import { AuthStepView, type AuthStep } from "./auth-steps";

type AuthDialog = { isOpen: boolean; openAuth: (step: AuthStep) => void };

const AuthDialogContext = createContext<AuthDialog>({ isOpen: false, openAuth: () => {} });

/** Opens the login popup over whatever page the learner is on. */
export const useAuthDialog = () => useContext(AuthDialogContext);

export function AuthDialogProvider({ children }: { children: ReactNode }) {
  const [step, setStep] = useState<AuthStep | null>(null);
  const close = useCallback(() => setStep(null), []);
  const value = useMemo(() => ({ isOpen: step !== null, openAuth: setStep }), [step]);
  return (
    <AuthDialogContext value={value}>
      {children}
      <AnimatePresence>{step && <Dialog key="auth" step={step} go={setStep} close={close} />}</AnimatePresence>
    </AuthDialogContext>
  );
}

/** The page behind stays where it is, also when its scrollbar goes. */
function useStillPage() {
  useEffect(() => {
    const { style, clientWidth } = document.documentElement;
    const scrollbar = window.innerWidth - clientWidth;
    style.overflow = "hidden";
    document.body.style.paddingRight = `${scrollbar}px`;
    return () => {
      style.overflow = "";
      document.body.style.paddingRight = "";
    };
  }, []);
}

/** DESIGN.md → Components → Login popup. */
function Dialog({ step, go, close }: { step: AuthStep; go: (step: AuthStep) => void; close: () => void }) {
  const titleId = useId();
  const ref = useRef<HTMLDivElement>(null);
  const wide = useMediaQuery("(min-width: 768px)");
  const [email, setEmail] = useState("");
  useStillPage();

  useEffect(() => {
    const before = document.activeElement as HTMLElement | null;
    return () => before?.focus({ preventScroll: true });
  }, []);
  // each step starts at its top, read out by its title. No field gets the focus: on phones the keyboard would cover the form
  useEffect(() => {
    ref.current?.focus({ preventScroll: true });
    ref.current?.scrollTo(0, 0);
  }, [step.name]);

  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    event.stopPropagation(); // Space must not start the song behind
    if (event.key === "Escape") close();
    keepTabInside(event);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center md:items-center md:p-6">
      <motion.div
        aria-hidden
        onClick={close}
        initial={{ opacity: 0 }}
        animate={{ opacity: 1, transition: { duration: duration.standard, ease: ease.out } }}
        exit={{ opacity: 0, transition: { duration: duration.exit, ease: ease.in } }}
        className="absolute inset-0 bg-page/60 backdrop-blur-[8px]"
      />
      <motion.div
        ref={ref}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
        onKeyDown={onKeyDown}
        initial={{ opacity: 0, y: 24 }}
        animate={{ opacity: 1, y: 0, transition: springSoft }}
        exit={{ opacity: 0, y: wide ? 0 : 24, transition: { duration: duration.exit, ease: ease.in } }}
        className="relative max-h-[calc(100dvh-24px)] w-full overflow-y-auto overscroll-contain rounded-t-xl border border-hairline bg-frame px-6 pt-8 pb-[calc(env(safe-area-inset-bottom)+24px)] shadow-overlay outline-none md:max-h-full md:max-w-(--width-dialog) md:rounded-xl md:p-8"
      >
        <button
          type="button"
          onClick={close}
          aria-label="Close"
          className="absolute top-3 right-3 inline-flex size-(--size-icon) items-center justify-center rounded-pill text-ink-muted hover:text-ink"
        >
          <X size={20} strokeWidth={1.5} aria-hidden />
        </button>
        <div key={step.name} className="flex flex-col gap-6">
          <AuthStepView step={step} titleId={titleId} email={email} setEmail={setEmail} go={go} close={close} />
        </div>
      </motion.div>
    </div>
  );
}
