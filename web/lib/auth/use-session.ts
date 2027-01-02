"use client";

import { useQuery, useQueryClient, type QueryClient } from "@tanstack/react-query";
import { ApiError, getJson, sendJson } from "@/lib/api";
import { markHintSeen, type Hint } from "@/lib/words/hints";
import { forgetSignIn, guestAnswers, mayBeSignedIn, rememberSignIn } from "./guest";

export type Account = { email: string; emailVerified: boolean; role: "LEARNER" | "ADMIN" };
export type Learner = { displayName: string | null; level: string | null; timezone?: string; hintsSeen: string[] };

const SESSION = ["session"] as const;
/** Everything about the learner has a key that starts like this, and goes when somebody signs in or out. */
export const LEARNER = ["learner"] as const;
/** The access token lives 15 minutes; a new one comes before that, so nobody notices. */
const RENEW_MS = 12 * 60_000;

async function renew(): Promise<Account | null> {
  if (!mayBeSignedIn()) return null;
  try {
    return await sendJson<Account>("POST", "/api/auth/refresh");
  } catch (error) {
    if (!(error instanceof ApiError) || error.status !== 401) throw error;
    forgetSignIn();
    return null;
  }
}

/** Who is here: an account, null for a guest, undefined while we don't know yet. */
export function useAccount(): Account | null | undefined {
  const { data, isError } = useQuery({
    queryKey: SESSION,
    queryFn: renew,
    staleTime: RENEW_MS,
    gcTime: Infinity,
    refetchInterval: ({ state }) => (state.data ? RENEW_MS : false),
    refetchIntervalInBackground: true, // a song can play for long in a hidden tab
    refetchOnWindowFocus: true, // and a laptop can sleep
  });
  return data ?? (isError ? null : data);
}

async function loadLearner(client: QueryClient): Promise<Learner> {
  const answers = guestAnswers.waiting();
  if (answers) {
    try {
      const learner = await sendJson<Learner>("POST", "/api/me/guest-import", answers);
      guestAnswers.sent();
      // the songs the guest started are the learner's now
      void client.invalidateQueries({ queryKey: [...LEARNER, "started"] });
      return learner;
    } catch (error) {
      if (!(error instanceof ApiError) || error.status !== 422) throw error;
      guestAnswers.sent(); // it would be refused every time
    }
  }
  return getJson<Learner>("/api/me/learner");
}

/** A learner's day ends at their own midnight. Without this, at midnight UTC. */
function tellTimezone({ timezone }: Learner) {
  const here = Intl.DateTimeFormat().resolvedOptions().timeZone;
  if (timezone && here && timezone !== here) void sendJson("PATCH", "/api/me/learner", { timezone: here }).catch(() => {}); // the next visit tries again
}

/** The learner of this account; undefined for guests and while it loads. */
export function useLearner(): Learner | undefined {
  const client = useQueryClient();
  const account = useAccount();
  const { data } = useQuery({
    queryKey: [...LEARNER, "profile"],
    enabled: Boolean(account),
    queryFn: async () => {
      const learner = await loadLearner(client);
      learner.hintsSeen.forEach((hint) => markHintSeen(hint as Hint)); // seen on another device
      tellTimezone(learner);
      return learner;
    },
  });
  return account ? data : undefined;
}

function signedIn(client: QueryClient, account: Account, displayName?: string) {
  rememberSignIn({ displayName });
  client.removeQueries({ queryKey: LEARNER });
  client.setQueryData(SESSION, account);
}

function signedOut(client: QueryClient) {
  forgetSignIn();
  client.setQueryData(SESSION, null);
  client.removeQueries({ queryKey: LEARNER });
}

/** Everything that changes who is signed in. Each one throws an ApiError if it's refused. */
export function useAuth() {
  const client = useQueryClient();
  return {
    signUp: async (form: { displayName: string; email: string; password: string; keepSignedIn: boolean }) => {
      const { displayName, ...credentials } = form;
      signedIn(client, await sendJson<Account>("POST", "/api/auth/signup", credentials), displayName);
    },
    logIn: async (form: { email: string; password: string; keepSignedIn: boolean }) =>
      signedIn(client, await sendJson<Account>("POST", "/api/auth/login", form)),
    connectGoogle: async (password: string) =>
      signedIn(client, await sendJson<Account>("POST", "/api/auth/google/link", { password })),
    resetPassword: async (form: { token: string; password: string; keepSignedIn: boolean }) =>
      signedIn(client, await sendJson<Account>("POST", "/api/auth/password/reset", form)),
    confirmEmail: async (token: string) => {
      await sendJson("POST", "/api/auth/verify-email", { token });
      client.setQueryData<Account | null>(SESSION, (account) => account && { ...account, emailVerified: true });
    },
    signOut: async (everywhere: boolean) => {
      try {
        await sendJson("POST", everywhere ? "/api/auth/logout-all" : "/api/auth/logout");
      } catch (error) {
        // already signed out on the server is what we want
        if (!(error instanceof ApiError) || error.status !== 401) throw error;
      }
      signedOut(client);
    },
  };
}

/** Whether the server can log people in with Google. */
export function useGoogleLogin(): boolean {
  const { data } = useQuery({
    queryKey: ["login-options"],
    queryFn: () => getJson<{ google: boolean }>("/api/auth/options"),
    staleTime: Infinity,
  });
  return data?.google ?? false;
}

/** Leaves for Google and comes back to this page. */
export function continueWithGoogle({ keepSignedIn, displayName }: { keepSignedIn: boolean; displayName?: string }) {
  rememberSignIn({ displayName });
  const back = new URLSearchParams({ returnTo: location.pathname + location.search, keepSignedIn: String(keepSignedIn) });
  location.assign(`/api/auth/google?${back}`);
}
