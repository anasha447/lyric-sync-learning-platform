"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { useAccount } from "@/lib/auth/use-session";

/**
 * Sign up first, because most visitors have no account yet. Both open the popup; they are links,
 * so a click also works before the page is ready. Somebody who is signed in belongs on Home.
 */
export function LandingAccount({ linkClass }: { linkClass: string }) {
  const { openAuth } = useAuthDialog();
  const router = useRouter();
  const signedIn = Boolean(useAccount());
  useEffect(() => {
    if (signedIn) router.replace("/home");
  }, [signedIn, router]);

  const link = (name: "log-in" | "sign-up", address: string, label: string, className: string) => (
    <a
      href={`${address}?returnTo=%2F`}
      onClick={(event) => {
        event.preventDefault();
        openAuth({ name });
      }}
      className={className}
    >
      {label}
    </a>
  );
  return (
    <>
      {link("log-in", "/login", "Log in", linkClass)}
      {link(
        "sign-up",
        "/signup",
        "Sign up",
        "inline-flex h-11 items-center rounded-pill border border-violet-light/50 px-5 font-display text-title text-ink transition-colors duration-(--duration-instant) hover:border-violet-light",
      )}
    </>
  );
}
