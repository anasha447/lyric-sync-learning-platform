"use client";

import { LogIn, LogOut, UserRound } from "lucide-react";
import Link from "next/link";
import { useState, type ReactNode } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { useAccount, useAuth, useLearner } from "@/lib/auth/use-session";
import { cn } from "@/lib/utils";
import { whenOpen } from "./use-sidebar";

/**
 * Bottom of the sidebar: who is here (DESIGN.md → Components → Account block). Closed, only the
 * picture. Streak, goal and level come with FE-5.8 and FE-6.1.
 */
export function AccountCard() {
  const account = useAccount();
  const learner = useLearner();
  const { signOut } = useAuth();
  const { openAuth } = useAuthDialog();
  const [failed, setFailed] = useState(false);
  const card = "m-2 flex shrink-0 items-center rounded-lg transition-colors duration-(--duration-instant) group-data-open/sidebar:bg-card";

  if (account === undefined) return <div aria-hidden className={cn(card, "h-14")} />;
  if (!account) {
    return (
      <button type="button" aria-haspopup="dialog" onClick={() => openAuth({ name: "sign-up" })} className={cn(card, "text-left")}>
        <Picture>
          <UserRound size={20} strokeWidth={1.5} aria-hidden />
        </Picture>
        <Who name="Guest" line="Sign up or log in" />
        <LogIn size={18} strokeWidth={1.5} aria-hidden className={cn("mr-4 shrink-0 text-ink-muted", whenOpen)} />
      </button>
    );
  }
  const name = learner?.displayName ?? account.email.split("@")[0];
  return (
    <div className={card}>
      <Link href="/profile" title="Profile" className="flex min-w-0 flex-1 items-center rounded-lg">
        <Picture>
          <span aria-hidden className="font-display text-title">
            {[...name][0]?.toUpperCase()}
          </span>
        </Picture>
        <Who name={name} line={failed ? "Signing out didn't work" : account.emailVerified ? account.email : "Confirm your email"} />
      </Link>
      <button
        type="button"
        onClick={() => signOut(false).then(() => setFailed(false), () => setFailed(true))}
        aria-label="Sign out"
        title="Sign out"
        className="mr-1 hidden size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted group-data-open/sidebar:inline-flex hover:text-ink"
      >
        <LogOut size={18} strokeWidth={1.5} aria-hidden />
      </button>
    </div>
  );
}

function Picture({ children }: { children: ReactNode }) {
  return (
    <span className="inline-flex size-12 shrink-0 items-center justify-center">
      <span className="inline-flex size-9 items-center justify-center rounded-pill bg-violet text-ink">{children}</span>
    </span>
  );
}

function Who({ name, line }: { name: string; line: string }) {
  return (
    <span className={cn("flex min-w-0 flex-1 flex-col py-2 pr-2 pl-1", whenOpen)}>
      <span className="truncate font-display text-body font-semibold text-ink">{name}</span>
      <span className="truncate text-label text-ink-muted">{line}</span>
    </span>
  );
}
