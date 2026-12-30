import type { Metadata } from "next";
import { OpenAuth } from "@/components/auth/open-auth";

export const metadata: Metadata = { title: "Confirm your email", robots: { index: false }, referrer: "no-referrer" };

export default function Page() {
  return <OpenAuth page="confirm" />;
}
