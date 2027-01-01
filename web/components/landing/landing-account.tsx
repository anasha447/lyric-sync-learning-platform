"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { useAccount } from "@/lib/auth/use-session";

/**
 * Opens the popup at "Sign up", because most visitors have no account yet; "Log in" is inside it.
 * It is a link, so a click also works before the page is ready. Somebody who is signed in belongs on Home.
 */
export function LandingAccount() {
  const { openAuth } = useAuthDialog();
  const router = useRouter();
  const signedIn = Boolean(useAccount());
  useEffect(() => {
    if (signedIn) router.replace("/home");
  }, [signedIn, router]);
  return (
    <a
      href="/signup?returnTo=%2F"
      onClick={(event) => {
        event.preventDefault();
        openAuth({ name: "sign-up" });
      }}
      className="inline-flex h-11 items-center rounded-pill border border-violet-light/50 px-5 font-display text-title text-ink transition-colors duration-(--duration-instant) hover:border-violet-light"
    >
      Sign up
    </a>
  );
}
