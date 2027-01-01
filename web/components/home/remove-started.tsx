"use client";

import { AlertCircle, X } from "lucide-react";
import { useToast } from "@/components/toast";
import { usePlayingSong } from "@/lib/player/playing-song";
import type { StartedSong } from "@/lib/started-songs";
import { useRemoveStarted } from "@/lib/use-started-songs";

/** Takes the song out of "Continue listening". It stays away until it is played again a day later. */
export function RemoveStarted({ entry }: { entry: StartedSong }) {
  const { current, close } = usePlayingSong();
  const toast = useToast();
  const { remove, restore } = useRemoveStarted(() => toast({ icon: AlertCircle, text: "We couldn't save that. Try again." }));
  return (
    <button
      type="button"
      aria-label={`Remove ${entry.song.title} from Continue listening`}
      title="Remove"
      onClick={() => {
        if (current?.song.id === entry.song.id) close();
        void remove(entry);
        toast({ icon: X, text: "Removed from Continue listening", action: { label: "Undo", onClick: () => void restore(entry) } });
      }}
      className="inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted transition-colors duration-(--duration-instant) hover:text-ink"
    >
      <X size={18} strokeWidth={1.5} aria-hidden />
    </button>
  );
}
