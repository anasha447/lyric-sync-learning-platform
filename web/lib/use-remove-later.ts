"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import type { LucideIcon } from "lucide-react";
import { useToast } from "@/components/toast";
import { ApiError, sendJson } from "./api";
import { LEARNER } from "./auth/use-session";

/** As long as the toast with Undo is there. */
const UNDO_MS = 7_000;

type Removal = {
  id: string;
  path: string;
  /** What the toast calls it: "die Stadt". */
  name: string;
  icon: LucideIcon;
  /** The server has removed it: take it out of what the browser keeps. */
  onRemoved: () => void;
};

/**
 * Takes something out of one of the learner's lists. The page hides it at once, but the server hears
 * of it only when Undo is over, so Undo brings it back to its place with everything that belongs to it.
 */
export function useRemoveLater(list: string) {
  const client = useQueryClient();
  const toast = useToast();
  const key = [...LEARNER, "removed", list] as const;
  const { data: gone } = useQuery<string[]>({ queryKey: key, queryFn: () => [], enabled: false, initialData: [], gcTime: Infinity });

  const remove = ({ id, path, name, icon, onRemoved }: Removal) => {
    const bringBack = () => client.setQueryData<string[]>(key, (ids = []) => ids.filter((other) => other !== id));
    const send = () => {
      stopWaiting();
      // keepalive: the page may be closing
      sendJson("DELETE", path, {}, { keepalive: true })
        .catch((error) => {
          if (!(error instanceof ApiError) || error.status !== 404) throw error; // 404: another tab was faster
        })
        .then(onRemoved, () => toast({ icon, text: "We couldn't remove that. Try again." }))
        .then(bringBack); // it can be added again later
    };
    const timer = setTimeout(send, UNDO_MS);
    window.addEventListener("pagehide", send);
    const stopWaiting = () => {
      clearTimeout(timer);
      window.removeEventListener("pagehide", send);
    };

    client.setQueryData<string[]>(key, (ids = []) => [...ids, id]);
    const undo = () => {
      stopWaiting();
      bringBack();
    };
    toast({ icon, text: `${name} is removed`, action: { label: "Undo", onClick: undo } });
  };
  return { gone, remove };
}
