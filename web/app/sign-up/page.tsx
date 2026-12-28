import type { Metadata } from "next";
import { EmptyState } from "@/components/empty-state";

export const metadata: Metadata = { title: "Sign up" };

/** Placeholder until the auth pages (FE-5.6), so the word card's links lead somewhere. */
export default function SignUpPage() {
  return (
    <div className="flex flex-col gap-6">
      <h1 className="font-display text-headline text-ink">Sign up</h1>
      <EmptyState
        line="Accounts are on their way. Until then, you get 5 new words every day."
        action={{ label: "Browse songs", href: "/library" }}
      />
    </div>
  );
}
