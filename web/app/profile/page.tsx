import type { Metadata } from "next";
import { AccountPanel } from "@/components/shell/account-panel";

export const metadata: Metadata = { title: "Profile" };

/** The account (DESIGN.md → Components → Account block). */
export default function ProfilePage() {
  return (
    <section className="flex flex-col gap-6">
      <h1 className="font-display text-headline text-ink max-md:sr-only">Profile</h1>
      <div className="max-w-(--width-dialog) rounded-lg border border-hairline bg-frame p-6">
        <AccountPanel />
      </div>
    </section>
  );
}
