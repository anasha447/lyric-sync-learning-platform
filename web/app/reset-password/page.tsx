import type { Metadata } from "next";
import { OpenAuth } from "@/components/auth/open-auth";

export const metadata: Metadata = { title: "Set a new password", robots: { index: false }, referrer: "no-referrer" };

export default function Page() {
  return <OpenAuth page="reset" />;
}
