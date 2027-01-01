"use client";

import { useEffect } from "react";

/** While a dialog is open, the page behind stays where it is, also when its scrollbar goes. */
export function useStillPage() {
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
