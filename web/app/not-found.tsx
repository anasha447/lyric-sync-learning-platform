import { Music } from "lucide-react";
import { EmptyState } from "@/components/empty-state";
import { PageLights } from "@/components/songs/ambient-glow";

export default function NotFound() {
  return (
    <section className="relative isolate">
      <PageLights />
      <EmptyState
        isHeading
        icon={Music}
        color="text-violet-light"
        line="This page isn't playing."
        note="The link may be old, or the song isn't published."
        action={{ label: "Go home", href: "/home" }}
      />
    </section>
  );
}
