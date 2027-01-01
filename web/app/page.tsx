import type { Metadata } from "next";
import { LandingPage } from "@/components/landing/landing-page";

export const metadata: Metadata = { title: { absolute: "Deutify: learn German with songs" } };

export default function Page() {
  return <LandingPage />;
}
