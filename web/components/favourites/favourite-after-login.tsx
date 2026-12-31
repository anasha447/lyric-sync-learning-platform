"use client";

import { Heart, HeartOff } from "lucide-react";
import { useEffect } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { useToast } from "@/components/toast";
import { useAccount } from "@/lib/auth/use-session";
import { favouriteAfterLogin } from "@/lib/favourites/after-login";
import { useSetFavourite } from "@/lib/favourites/favourites";

/** Adds the song whose heart a guest pressed, on whatever page they are once they have signed in. */
export function FavouriteAfterLogin() {
  const account = useAccount();
  const { isOpen } = useAuthDialog();
  const toast = useToast();
  const { mutate } = useSetFavourite((text) => toast({ icon: HeartOff, text }));

  useEffect(() => {
    if (isOpen || account === undefined) return;
    const song = favouriteAfterLogin.take(); // also for a guest who closed the popup: then it's forgotten
    if (!song || !account) return;
    mutate({ song, wanted: true }, { onSuccess: () => toast({ icon: Heart, text: "Added to your favourites" }) });
  }, [account, isOpen, mutate, toast]);
  return null;
}
