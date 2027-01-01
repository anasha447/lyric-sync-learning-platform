import { cn } from "@/lib/utils";

/** The logo for dark backgrounds (DESIGN.md → Logo). Decorative: the name always stands next to it. */
export function Logo({ className }: { className?: string }) {
  return <img src="/brand/deutify-logo-on-dark.svg" alt="" width={1940} height={1690} className={cn("h-auto", className)} />;
}
