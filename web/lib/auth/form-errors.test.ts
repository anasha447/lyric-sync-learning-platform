import { describe, expect, it } from "vitest";
import { ApiError } from "@/lib/api";
import { formErrors } from "./form-errors";

describe("formErrors", () => {
  it("puts each message at its field, the first one of each", () => {
    const error = new ApiError(422, {
      errors: [
        { field: "password", message: "Add 2 more letters." },
        { field: "password", message: "Add 1 more number." },
        { field: "email", message: "This doesn't look like an email address." },
      ],
    });
    expect(formErrors(error)).toEqual({
      fields: { password: "Add 2 more letters. Add 1 more number.", email: "This doesn't look like an email address." },
    });
  });

  it("puts a used email at the email field", () => {
    const detail = "This email already has an account. Log in instead.";
    expect(formErrors(new ApiError(409, { detail }))).toEqual({ fields: { email: detail } });
  });

  it("shows other answers above the form, in the words of the service", () => {
    const detail = "Too many tries. Wait 5 seconds and try again.";
    expect(formErrors(new ApiError(429, { detail }))).toEqual({ fields: {}, form: detail });
  });

  it("has its own words when there is no answer, or one that isn't ours", () => {
    const form = "We couldn't reach lyricsync. Check your connection and try again.";
    expect(formErrors(new TypeError("Failed to fetch"))).toEqual({ fields: {}, form });
    expect(formErrors(new ApiError(502))).toEqual({ fields: {}, form });
  });
});
