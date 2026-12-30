import { act, renderHook } from "@testing-library/react";
import { beforeEach, expect, it } from "vitest";
import { useGenderLetters } from "./gender-letters";

beforeEach(() => localStorage.clear());

it("the letters are off at first, and the browser remembers the choice", () => {
  const first = renderHook(() => useGenderLetters());
  const second = renderHook(() => useGenderLetters());
  expect(first.result.current[0]).toBe(false);
  act(() => first.result.current[1]());
  expect(first.result.current[0]).toBe(true);
  expect(second.result.current[0]).toBe(true);
  expect(renderHook(() => useGenderLetters()).result.current[0]).toBe(true);
  act(() => second.result.current[1]());
  expect(first.result.current[0]).toBe(false);
});
