import { ApiError } from "@/lib/api";

export type FormErrors = { fields: Record<string, string>; form?: string };

/** Turns a failed request into sentences for the form (DESIGN.md → Inputs). Never a raw code. */
export function formErrors(error: unknown): FormErrors {
  if (error instanceof ApiError) {
    const { detail, errors } = error.problem;
    if (errors?.length) {
      const fields: Record<string, string> = {};
      for (const { field, message } of errors) fields[field] = fields[field] ? `${fields[field]} ${message}` : message;
      return { fields };
    }
    if (error.status === 409 && detail) return { fields: { email: detail } };
    if (detail) return { fields: {}, form: detail };
  }
  return { fields: {}, form: "We couldn't reach lyricsync. Check your connection and try again." };
}
