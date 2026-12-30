"use client";

import Link from "next/link";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { filled, outlined } from "@/components/auth/styles";
import { useAccount, useLearner } from "@/lib/auth/use-session";

/** Bottom of the sidebar (DESIGN.md → Components → Account block). Streak, goal and level come with FE-5.8 and FE-6.1. */
export function AccountBlock() {
  const account = useAccount();
  const learner = useLearner();
  if (account === undefined) return <div aria-hidden className="h-11" />;
  if (!account) return <GuestBlock />;
  return (
    <Link href="/profile" className="flex min-h-11 flex-col justify-center gap-1 rounded-md">
      <span className="truncate font-display text-title text-ink">{learner?.displayName ?? "Your account"}</span>
      <span className="truncate text-label text-ink-muted">{account.emailVerified ? account.email : "Confirm your email"}</span>
    </Link>
  );
}

export function GuestBlock() {
  const { openAuth } = useAuthDialog();
  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-1">
        <p className="font-display text-title text-ink">Guest</p>
        <p className="text-label text-ink-muted">5 new words a day. Sign up for more.</p>
      </div>
      <div className="flex flex-col gap-2">
        <button type="button" aria-haspopup="dialog" onClick={() => openAuth({ name: "sign-up" })} className={filled}>
          Sign up
        </button>
        <button type="button" aria-haspopup="dialog" onClick={() => openAuth({ name: "log-in" })} className={outlined}>
          Log in
        </button>
      </div>
    </div>
  );
}
