import type { Metadata } from "next";
import { ReviewScreen } from "@/components/review/review-screen";

export const metadata: Metadata = { title: "Fill the gap" };

export default function FillTheGapPage() {
  return <ReviewScreen exercise="gaps" />;
}
