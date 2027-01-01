import { Bookmark, GalleryVerticalEnd, Heart, House, Library, type LucideIcon } from "lucide-react";

export type NavItem = { href: string; label: string; icon: LucideIcon; color: string };
export type NavGroup = { label?: string; items: NavItem[] };

/** The sidebar and the phone's menu (DESIGN.md → Navigation). */
export const navGroups: NavGroup[] = [
  {
    items: [
      { href: "/home", label: "Home", icon: House, color: "text-violet-light" },
      { href: "/library", label: "Library", icon: Library, color: "text-violet-light" },
      { href: "/favourites", label: "Favourites", icon: Heart, color: "text-heart" },
    ],
  },
  {
    label: "Learn",
    items: [
      { href: "/review", label: "Review", icon: GalleryVerticalEnd, color: "text-sound" },
      { href: "/vocabulary", label: "Saved words", icon: Bookmark, color: "text-gender-der" },
    ],
  },
];

/** An item also stands for its sub-pages (/library/a2). */
export function isActive(pathname: string, href: string): boolean {
  return pathname === href || pathname.startsWith(`${href}/`);
}

/** What the phone's top bar calls this page; a page without an entry in the menu has the site's name. */
export function pageName(pathname: string): string {
  if (isActive(pathname, "/profile")) return "Profile";
  return navGroups.flatMap(({ items }) => items).find(({ href }) => isActive(pathname, href))?.label ?? "Deutify";
}
