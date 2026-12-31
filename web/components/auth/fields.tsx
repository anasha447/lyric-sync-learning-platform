"use client";

import { CircleAlert, Eye, EyeOff } from "lucide-react";
import { useId, useState, type InputHTMLAttributes, type ReactNode } from "react";
import { cn } from "@/lib/utils";

type FieldProps = Omit<InputHTMLAttributes<HTMLInputElement>, "id"> & {
  label: string;
  error?: string;
  hint?: string;
  /** Beside the label, like "Forgot password?". */
  aside?: ReactNode;
  /** Inside the field, at its end. */
  end?: ReactNode;
};

/** DESIGN.md → Components → Inputs / Fields. */
export function Field({ label, error, hint, aside, end, ...input }: FieldProps) {
  const id = useId();
  const note = error ?? hint;
  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center justify-between gap-4">
        <label htmlFor={id} className="text-label text-ink">
          {label}
        </label>
        {aside}
      </div>
      <div className="relative">
        <input
          {...input}
          id={id}
          aria-invalid={error ? true : undefined}
          aria-describedby={note ? `${id}-note` : undefined}
          className={cn(
            "h-(--size-control) w-full rounded-md border bg-page px-[14px] text-field text-ink focus:border-violet-light",
            end && "pr-12",
            error ? "border-error" : "border-hairline-strong",
          )}
        />
        {end}
      </div>
      {note && (
        <p id={`${id}-note`} className={cn("flex items-start gap-2 text-label", error ? "text-error" : "text-ink-muted")}>
          {error && <CircleAlert size={16} strokeWidth={1.5} aria-hidden className="shrink-0" />}
          {note}
        </p>
      )}
    </div>
  );
}

export function PasswordField(props: Omit<FieldProps, "type" | "end">) {
  const [shown, setShown] = useState(false);
  const Icon = shown ? EyeOff : Eye;
  return (
    <Field
      {...props}
      type={shown ? "text" : "password"}
      autoCapitalize="none"
      spellCheck={false}
      end={
        <button
          type="button"
          onClick={() => setShown(!shown)}
          aria-label={`${shown ? "Hide" : "Show"} ${props.label.toLowerCase()}`}
          className="absolute inset-y-0 right-0 inline-flex w-12 items-center justify-center rounded-md text-ink-muted hover:text-ink"
        >
          <Icon size={20} strokeWidth={1.5} aria-hidden />
        </button>
      }
    />
  );
}

export function KeepSignedIn({ checked, onChange }: { checked: boolean; onChange: (checked: boolean) => void }) {
  return (
    <label className="flex min-h-(--size-icon) cursor-pointer items-center gap-3 text-label text-ink">
      <input type="checkbox" checked={checked} onChange={(event) => onChange(event.target.checked)} className="size-5 accent-violet" />
      Keep me signed in
    </label>
  );
}
