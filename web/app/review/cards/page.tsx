import type { Metadata } from "next";
import { ReviewScreen } from "@/components/review/review-screen";

export const metadata: Metadata = { title: "Word cards" };

export default function WordCardsPage() {
  return <ReviewScreen exercise="cards" />;
}
