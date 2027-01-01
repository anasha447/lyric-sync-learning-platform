"use client";

import { QueryClientProvider } from "@tanstack/react-query";
import { MotionConfig } from "motion/react";
import { AuthDialogProvider } from "@/components/auth/auth-dialog";
import { FavouriteAfterLogin } from "@/components/favourites/favourite-after-login";
import { ToastProvider } from "@/components/toast";
import { PlayingSongProvider } from "@/lib/player/playing-song";
import { useState, type ReactNode } from "react";
import { makeQueryClient } from "@/lib/query-client";

export function Providers({ children }: { children: ReactNode }) {
  const [queryClient] = useState(makeQueryClient);
  return (
    <QueryClientProvider client={queryClient}>
      {/* "user": Motion follows the OS reduced-motion setting everywhere. */}
      <MotionConfig reducedMotion="user">
        <ToastProvider>
          <AuthDialogProvider>
            <PlayingSongProvider>{children}</PlayingSongProvider>
            <FavouriteAfterLogin />
          </AuthDialogProvider>
        </ToastProvider>
      </MotionConfig>
    </QueryClientProvider>
  );
}
