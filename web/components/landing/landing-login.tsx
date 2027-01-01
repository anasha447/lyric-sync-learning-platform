"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { useAccount } from "@/lib/auth/use-session";

/** Opens the login popup. Somebody who is signed in, now or already before, belongs on Home. */
export function LandingLogin({ className }: { className?: string }) {
  const { openAuth } = useAuthDialog();
  const router = useRouter();
  const signedIn = Boolean(useAccount());
  useEffect(() => {
    if (signedIn) router.replace("/home");
  }, [signedIn, router]);
  return (
    <button type="button" onClick={() => openAuth({ name: "log-in" })} className={className}>
      Log in
    </button>
  );
}
