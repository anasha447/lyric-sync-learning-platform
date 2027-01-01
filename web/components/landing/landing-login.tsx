"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { useAccount } from "@/lib/auth/use-session";

/**
 * Opens the login popup. It is a link, so a click also works before the page is ready.
 * Somebody who is signed in, now or already before, belongs on Home.
 */
export function LandingLogin({ className }: { className?: string }) {
  const { openAuth } = useAuthDialog();
  const router = useRouter();
  const signedIn = Boolean(useAccount());
  useEffect(() => {
    if (signedIn) router.replace("/home");
  }, [signedIn, router]);
  return (
    <a
      href="/login?returnTo=%2F"
      onClick={(event) => {
        event.preventDefault();
        openAuth({ name: "log-in" });
      }}
      className={className}
    >
      Log in
    </a>
  );
}
