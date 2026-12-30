"use client";

import { QueryClientProvider } from "@tanstack/react-query";
import { MotionConfig } from "motion/react";
import { AuthDialogProvider } from "@/components/auth/auth-dialog";
import { useState, type ReactNode } from "react";
import { makeQueryClient } from "@/lib/query-client";

export function Providers({ children }: { children: ReactNode }) {
  const [queryClient] = useState(makeQueryClient);
  return (
    <QueryClientProvider client={queryClient}>
      {/* "user": Motion follows the OS reduced-motion setting everywhere. */}
      <MotionConfig reducedMotion="user">
        <AuthDialogProvider>{children}</AuthDialogProvider>
      </MotionConfig>
    </QueryClientProvider>
  );
}
