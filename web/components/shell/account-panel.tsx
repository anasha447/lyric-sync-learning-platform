"use client";

import { useState } from "react";
import { SendMailAgain } from "@/components/auth/auth-steps";
import { outlined, textButton } from "@/components/auth/styles";
import { useAccount, useAuth, useLearner } from "@/lib/auth/use-session";
import { GuestBlock } from "./guest-block";

/** The account on Profile: who it is, the reminder until the email is confirmed, and signing out. */
export function AccountPanel() {
  const account = useAccount();
  const learner = useLearner();
  const { signOut } = useAuth();
  const [mailSent, setMailSent] = useState(false);
  const [state, setState] = useState<"idle" | "working" | "failed">("idle");

  if (account === undefined) return <div aria-hidden className="skeleton h-24 rounded-md" />;
  if (!account) return <GuestBlock />;

  const leave = (everywhere: boolean) => {
    setState("working");
    signOut(everywhere).then(
      () => setState("idle"),
      () => setState("failed"),
    );
  };
  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-col gap-1">
        <p className="font-display text-title break-words text-ink">{learner?.displayName ?? account.email.split("@")[0]}</p>
        <p className="text-label break-words text-ink-muted">{account.email}</p>
      </div>
      {!account.emailVerified && (
        <div className="flex flex-col gap-4 rounded-md border border-hairline-strong bg-night p-4">
          <p role="status" className="text-body text-ink">
            {mailSent ? `A new mail is on its way to ${account.email}.` : "Confirm your email with the button in our mail. You need it if you forget your password."}
          </p>
          {!mailSent && <SendMailAgain onSent={() => setMailSent(true)} />}
        </div>
      )}
      <div className="flex flex-col items-center gap-4">
        <button type="button" disabled={state === "working"} onClick={() => leave(false)} className={outlined}>
          Sign out
        </button>
        <button type="button" disabled={state === "working"} onClick={() => leave(true)} className={textButton}>
          Sign out on every device
        </button>
        {state === "failed" && <p role="alert" className="text-label text-error">Signing out didn&apos;t work. Try again.</p>}
      </div>
    </div>
  );
}
