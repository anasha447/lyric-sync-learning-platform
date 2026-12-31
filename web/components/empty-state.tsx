import Link from "next/link";

const button =
  "inline-flex h-(--size-control) items-center rounded-pill bg-violet px-6 text-label text-ink transition-colors duration-(--duration-instant) hover:bg-violet/90";

/** One line and one action (DESIGN.md → Components → Empty and error states). */
export function EmptyState({ line, action }: { line: string; action?: { label: string } & ({ href: string } | { onClick: () => void }) }) {
  return (
    <div className="flex flex-col items-start gap-4 rounded-lg border border-hairline bg-frame p-6">
      <p className="text-body text-ink-muted">{line}</p>
      {action &&
        ("href" in action ? (
          <Link href={action.href} className={button}>
            {action.label}
          </Link>
        ) : (
          <button type="button" onClick={action.onClick} className={button}>
            {action.label}
          </button>
        ))}
    </div>
  );
}
