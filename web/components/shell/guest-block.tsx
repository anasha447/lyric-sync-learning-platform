"use client";

import { useAuthDialog } from "@/components/auth/auth-dialog";
import { filled, outlined } from "@/components/auth/styles";

/** Profile without an account. */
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
