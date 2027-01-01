import type { Metadata } from "next";
import { HomeScreen } from "@/components/home/home-screen";

export const metadata: Metadata = { title: "Home" };

/** Songs are fetched in the browser, so the Worker's render stays light (ADR-0012). */
export default function HomePage() {
  return <HomeScreen />;
}
