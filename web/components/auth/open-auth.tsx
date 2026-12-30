"use client";

import { useRouter } from "next/navigation";
import { useEffect, useRef } from "react";
import { returnPath } from "@/lib/auth/return-path";
import { useAuthDialog } from "./auth-dialog";
import type { AuthStep } from "./auth-steps";

export type AuthPage = "sign-up" | "log-in" | "reset" | "confirm";

const GOOGLE_NOTICES: Record<string, string> = {
  cancelled: "You stopped the login with Google. Nothing has changed.",
  unconfirmed: "Google hasn't confirmed this email address yet. Use your password, or confirm the address at Google first.",
  failed: "The login with Google didn't work. Try again, or use your email.",
};

function stepOf(page: AuthPage): AuthStep {
  if (page === "sign-up") return { name: "sign-up" };
  if (page === "log-in") {
    const google = new URLSearchParams(location.search).get("google");
    return google === "connect" ? { name: "connect" } : { name: "log-in", notice: GOOGLE_NOTICES[google ?? ""] };
  }
  return { name: page, token: new URLSearchParams(location.hash.slice(1)).get("token") ?? "" };
}

/** An address that mails or Google lead to: opens the popup, then goes to the page that belongs behind it. */
export function OpenAuth({ page }: { page: AuthPage }) {
  const { openAuth } = useAuthDialog();
  const router = useRouter();
  const opened = useRef(false);
  useEffect(() => {
    if (opened.current) return;
    opened.current = true;
    openAuth(stepOf(page));
    // replace: the link with its secret doesn't stay in the history
    router.replace(returnPath(new URLSearchParams(location.search).get("returnTo")));
  }, [openAuth, page, router]);
  return null;
}
