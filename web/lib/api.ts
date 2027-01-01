/** What our services say about an error (RFC 9457). */
export type Problem = { detail?: string; errors?: { field: string; message: string }[] };

/** Thrown for any non-2xx answer, so screens can tell a missing song (404) from a failure a retry can fix. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly problem: Problem = {},
  ) {
    super(`API request failed with ${status}`);
    this.name = "ApiError";
  }
}

/** Same origin: the edge (production) or the Vite proxy (development) sends /api to the backend. */
export async function getJson<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, { ...init, headers: { Accept: "application/json", ...init?.headers } });
  if (!response.ok) throw new ApiError(response.status, await problemOf(response));
  return (await response.json()) as T;
}

/** Sends JSON; for answers without a body the result is undefined. */
export async function sendJson<T = void>(method: "POST" | "PATCH" | "PUT" | "DELETE", path: string, body: unknown = {}, init?: Pick<RequestInit, "keepalive">): Promise<T> {
  const response = await fetch(path, {
    ...init,
    method,
    headers: { Accept: "application/json", "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  if (!response.ok) throw new ApiError(response.status, await problemOf(response));
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

/** Something in between, like a proxy, may answer without our JSON. */
async function problemOf(response: Response): Promise<Problem> {
  try {
    return ((await response.json()) as Problem | null) ?? {};
  } catch {
    return {};
  }
}

export const isNotFound = (error: unknown) => error instanceof ApiError && error.status === 404;
