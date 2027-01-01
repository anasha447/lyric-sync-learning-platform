import { BookOpen, Heart, House, Layers, Library, User, type LucideIcon } from "lucide-react";

/** @property also another page that belongs to this one, where there is no link of its own */
export type NavItem = { href: string; label: string; icon: LucideIcon; also?: string };
export type NavGroup = { label?: string; items: (NavItem & { color: string })[] };

/** Sidebar on tablet and desktop (DESIGN.md → Navigation). No amber: that colour means sound. */
export const sidebarGroups: NavGroup[] = [
  {
    items: [
      { href: "/home", label: "Home", icon: House, color: "text-violet-light" },
      { href: "/library", label: "Library", icon: Library, color: "text-violet-light" },
      { href: "/favourites", label: "Favourites", icon: Heart, color: "text-teal-light" },
    ],
  },
  {
    label: "Learn",
    items: [
      { href: "/review", label: "Review", icon: Layers, color: "text-violet-light" },
      { href: "/vocabulary", label: "Vocabulary", icon: BookOpen, color: "text-violet-light" },
    ],
  },
];

/** Bottom tab bar on phones: Vocabulary moves into Profile, next to the account block. */
export const tabItems: NavItem[] = [
  { href: "/home", label: "Home", icon: House },
  { href: "/library", label: "Library", icon: Library, also: "/favourites" },
  { href: "/review", label: "Review", icon: Layers },
  { href: "/profile", label: "Profile", icon: User },
];

/** An item also stands for its sub-pages (/library/a2). */
export function isActive(pathname: string, href: string): boolean {
  return pathname === href || pathname.startsWith(`${href}/`);
}
