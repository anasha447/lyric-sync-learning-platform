import type { Metadata } from "next";
import Link from "next/link";
import { AccountPanel } from "@/components/shell/account-panel";

export const metadata: Metadata = { title: "Profile" };

/** The account, and on phones Vocabulary, live here (DESIGN.md → Layout → App shell). */
export default function ProfilePage() {
  return (
    <section className="flex flex-col gap-6">
      <h1 className="font-display text-headline text-ink">Profile</h1>
      <div className="max-w-(--width-dialog) rounded-lg border border-hairline bg-frame p-6">
        <AccountPanel />
      </div>
      <Link href="/vocabulary" className="inline-flex min-h-11 items-center text-label text-violet-light hover:text-ink">
        Vocabulary
      </Link>
    </section>
  );
}
