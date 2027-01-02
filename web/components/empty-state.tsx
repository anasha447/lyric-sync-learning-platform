import type { LucideIcon } from "lucide-react";
import Link from "next/link";
import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

export const mainButton =
  "inline-flex h-12 items-center rounded-pill bg-violet px-8 font-display text-title text-ink transition-[filter] duration-(--duration-instant) hover:brightness-107 active:brightness-90";

type Props = {
  /** The page's own sign, in its colour from the menu. */
  icon: LucideIcon;
  color: string;
  line: string;
  /** The line is the page's title, where nothing else names the page. */
  isHeading?: boolean;
  /** What happens then, if the line alone doesn't say it. */
  note?: string;
  action: { label: string; disabled?: boolean } & ({ href: string } | { onClick: () => void });
  /** Something quieter below the button. */
  children?: ReactNode;
};

/** A page without anything yet, in the middle of the screen (DESIGN.md → Components → Empty and error states). */
export function EmptyState({ icon, color, line, isHeading, note, action, children }: Props) {
  const Line = isHeading ? "h1" : "p";
  return (
    // the page's own top is 11 rem on a PC and 6 rem on a phone: the rest is the room to be in the middle of
    <div className="flex min-h-[calc(100dvh-var(--player-space)-var(--space-bottom)-9rem)] flex-col items-center justify-center pb-[6vh] text-center md:min-h-[calc(100dvh-var(--player-space)-12rem)]">
      <Sign icon={icon} color={color} />
      <Line className="mt-8 short:mt-4 max-w-96 font-display text-headline text-balance text-ink md:text-[1.625rem]">{line}</Line>
      {note && <p className="mt-2.5 max-w-88 text-reading text-balance text-ink-muted">{note}</p>}
      <div className="mt-8 short:mt-5">
        {"href" in action ? (
          <Link href={action.href} className={mainButton}>
            {action.label}
          </Link>
        ) : (
          <button type="button" onClick={action.onClick} disabled={action.disabled} className={cn(mainButton, "disabled:opacity-40")}>
            {action.label}
          </button>
        )}
      </div>
      {children && <div className="mt-6 short:mt-4">{children}</div>}
    </div>
  );
}

/** The sign in a soft light, with rings around it like a sound that fades. */
function Sign({ icon: Icon, color }: Pick<Props, "icon" | "color">) {
  return (
    <div aria-hidden className={cn("relative flex size-44 short:size-28 items-center justify-center", color)}>
      <span className="absolute inset-0 rounded-pill bg-[radial-gradient(closest-side,currentColor,transparent)] opacity-22" />
      <span className="absolute inset-1 rounded-pill border border-current opacity-10" />
      <span className="absolute inset-7 short:inset-4 rounded-pill border border-current opacity-20" />
      <span className="relative flex size-20 items-center justify-center rounded-pill bg-card short:size-14">
        <Icon size={32} strokeWidth={1.5} />
      </span>
    </div>
  );
}
