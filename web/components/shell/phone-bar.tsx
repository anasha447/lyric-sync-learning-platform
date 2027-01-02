"use client";

import { Menu, Search, X } from "lucide-react";
import { AnimatePresence, motion } from "motion/react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useCallback, useEffect, useRef, useState, type KeyboardEvent, type MouseEvent } from "react";
import { Logo } from "@/components/logo";
import { SEARCH_HASH } from "@/components/songs/search-field";
import { keepTabInside } from "@/lib/focus";
import { duration, ease } from "@/lib/motion";
import { useReviewCounts } from "@/lib/review/reviews";
import { useMediaQuery } from "@/lib/use-media-query";
import { useStillPage } from "@/lib/use-still-page";
import { cn } from "@/lib/utils";
import { AccountCard } from "./account-card";
import { pageName } from "./nav";
import { NavList } from "./nav-list";

const round = "inline-flex size-11 shrink-0 items-center justify-center rounded-pill text-ink";

/** Phones: the bar at the top with the menu button and the page's name (DESIGN.md → Layout → App shell). */
export function PhoneBar() {
  const pathname = usePathname();
  const name = pageName(pathname);
  const [open, setOpen] = useState(false);
  const close = useCallback(() => setOpen(false), []);
  const button = useRef<HTMLButtonElement>(null);
  const counts = useReviewCounts();
  const due = counts.cards + counts.gaps;
  const label = due > 0 ? `Menu, ${due} ${due === 1 ? "review" : "reviews"} due` : "Menu";

  return (
    <div className="sticky top-0 z-30 flex h-14 items-center gap-1 bg-page/82 px-1.5 backdrop-blur-[20px] md:hidden">
      <button ref={button} type="button" aria-label={label} aria-haspopup="dialog" aria-expanded={open} onClick={() => setOpen(true)} className={cn(round, "relative")}>
        <Menu size={22} strokeWidth={1.5} aria-hidden />
        {due > 0 && <span aria-hidden className="absolute top-2 right-2 size-2 rounded-pill bg-sound" />}
      </button>
      <p className="truncate font-display text-title text-ink">{name}</p>
      {pathname === "/home" && (
        <Link href={`/library${SEARCH_HASH}`} aria-label="Search songs" className={cn(round, "ml-auto")}>
          <Search size={22} strokeWidth={1.5} aria-hidden />
        </Link>
      )}
      <AnimatePresence
        // the focus goes back, unless the login popup has it by now
        onExitComplete={() => document.activeElement === document.body && button.current?.focus({ preventScroll: true })}
      >
        {open && <PhoneMenu key="menu" close={close} />}
      </AnimatePresence>
    </div>
  );
}

function PhoneMenu({ close }: { close: () => void }) {
  const ref = useRef<HTMLDivElement>(null);
  const wide = useMediaQuery("(min-width: 768px)");
  useStillPage();
  useEffect(() => ref.current?.focus({ preventScroll: true }), []);
  // a phone that is turned may have room for the sidebar
  useEffect(() => {
    if (wide) close();
  }, [wide, close]);

  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    if (event.key === "Escape") close();
    keepTabInside(event);
  };
  // whatever leads somewhere else closes the menu: a page, or the login popup
  const onClick = (event: MouseEvent) => {
    if ((event.target as HTMLElement).closest("a, [aria-haspopup]")) close();
  };

  return (
    // as high as the screen, not as the bar it opens from: the bar's blur makes it the reference for `fixed`
    <div className="absolute inset-x-0 top-0 h-dvh">
      <motion.div
        aria-hidden
        onClick={close}
        initial={{ opacity: 0 }}
        animate={{ opacity: 1, transition: { duration: duration.standard, ease: ease.out } }}
        exit={{ opacity: 0, transition: { duration: duration.exit, ease: ease.in } }}
        className="absolute inset-0 bg-page/72"
      />
      <motion.div
        ref={ref}
        role="dialog"
        aria-modal="true"
        aria-label="Menu"
        tabIndex={-1}
        data-open=""
        onKeyDown={onKeyDown}
        onClick={onClick}
        initial={{ x: "-100%" }}
        animate={{ x: 0, transition: { duration: duration.standard, ease: ease.out } }}
        exit={{ x: "-100%", transition: { duration: duration.exit, ease: ease.in } }}
        className="group/sidebar absolute inset-y-0 left-0 flex w-[280px] max-w-[82vw] flex-col overflow-hidden rounded-r-xl bg-frame pb-(--space-bottom) whitespace-nowrap shadow-overlay outline-none"
      >
        <div className="flex h-16 shrink-0 items-center justify-between pr-2 pl-5">
          <p className="flex items-center gap-2.5 font-display text-title text-ink">
            <Logo className="w-8" />
            Deutify
          </p>
          <button type="button" onClick={close} aria-label="Close the menu" className={round}>
            <X size={20} strokeWidth={1.5} aria-hidden />
          </button>
        </div>
        <NavList open />
        <AccountCard />
      </motion.div>
    </div>
  );
}
