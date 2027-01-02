import { redirect } from "next/navigation";

/** Review has no page of its own: the menu opens its two exercises. */
export default function ReviewPage() {
  redirect("/review/cards");
}
