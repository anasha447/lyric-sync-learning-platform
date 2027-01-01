const POPUP_PAGES = /^\/(login|signup|verify-email|reset-password)([/?#]|$)/;

/**
 * Where to go once the popup is open: only a page of our own site. "//evil.example" and
 * "/\\evil.example" look like a path, but browsers read them as another website.
 */
export function returnPath(path: string | null): string {
  if (!path || !/^\/(?![/\\])[\x21-\x5b\x5d-\x7e]*$/.test(path)) return "/home";
  return path.startsWith("/api/") || POPUP_PAGES.test(path) ? "/home" : path;
}
