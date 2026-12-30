"use client";

import { CircleAlert } from "lucide-react";
import { useEffect, useRef, useState, type FormEvent, type ReactNode } from "react";
import { ApiError, sendJson } from "@/lib/api";
import { formErrors, type FormErrors } from "@/lib/auth/form-errors";
import { continueWithGoogle, useAccount, useAuth, useGoogleLogin } from "@/lib/auth/use-session";
import { Field, KeepSignedIn, PasswordField } from "./fields";
import { GoogleButton } from "./google-button";
import { filled, outlined, textButton } from "./styles";

export type AuthStep =
  | { name: "sign-up" }
  | { name: "log-in"; notice?: string }
  | { name: "forgot" }
  | { name: "mail-sent"; reason: "sign-up" | "forgot" }
  | { name: "reset"; token: string }
  | { name: "confirm"; token: string }
  | { name: "connect" };

type StepProps = {
  titleId: string;
  /** Kept while the learner moves between the steps. */
  email: string;
  setEmail: (email: string) => void;
  go: (step: AuthStep) => void;
  close: () => void;
};

export function AuthStepView({ step, ...props }: StepProps & { step: AuthStep }) {
  switch (step.name) {
    case "sign-up":
      return <SignUp {...props} />;
    case "log-in":
      return <LogIn {...props} notice={step.notice} />;
    case "forgot":
      return <Forgot {...props} />;
    case "mail-sent":
      return <MailSent {...props} reason={step.reason} />;
    case "reset":
      return <Reset {...props} token={step.token} />;
    case "confirm":
      return <Confirm {...props} token={step.token} />;
    case "connect":
      return <Connect {...props} />;
  }
}

function Heading({ titleId, title, children }: { titleId: string; title: string; children?: ReactNode }) {
  return (
    <div className="flex flex-col gap-2 px-8 text-center">
      <h2 id={titleId} className="font-display text-headline text-ink">
        {title}
      </h2>
      {children && <p className="text-body break-words text-ink-muted">{children}</p>}
    </div>
  );
}

function Notice({ children }: { children: ReactNode }) {
  return (
    <p role="alert" className="flex items-start gap-3 rounded-md border border-hairline-strong bg-night p-4 text-label text-ink">
      <CircleAlert size={18} strokeWidth={1.5} aria-hidden className="shrink-0 text-error" />
      {children}
    </p>
  );
}

const NO_ERRORS: FormErrors = { fields: {} };

/** One request at a time; what went wrong lands at its field, and the first wrong field gets the focus. */
function useForm(send: () => Promise<void>, check: () => Record<string, string | false>) {
  const [errors, setErrors] = useState(NO_ERRORS);
  const [sending, setSending] = useState(false);
  const formRef = useRef<HTMLFormElement>(null);
  useEffect(() => {
    if (errors !== NO_ERRORS) formRef.current?.querySelector<HTMLElement>("[aria-invalid]")?.focus();
  }, [errors]);

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (sending) return;
    const missing = Object.entries(check()).filter((entry): entry is [string, string] => Boolean(entry[1]));
    if (missing.length > 0) return setErrors({ fields: Object.fromEntries(missing) });
    setErrors(NO_ERRORS);
    setSending(true);
    try {
      await send();
    } catch (error) {
      setErrors(formErrors(error));
    } finally {
      setSending(false);
    }
  };
  return { errors, sending, form: { ref: formRef, onSubmit, noValidate: true, className: "flex flex-col gap-4" } };
}

function Submit({ sending, children, busy }: { sending: boolean; children: string; busy: string }) {
  return (
    <button type="submit" disabled={sending} className={filled}>
      {sending ? busy : children}
    </button>
  );
}

function OtherForm({ question, action, onClick }: { question: string; action: string; onClick: () => void }) {
  return (
    <p className="text-center text-label text-ink-muted">
      {question}{" "}
      <button type="button" onClick={onClick} className={`${textButton} font-semibold`}>
        {action}
      </button>
    </p>
  );
}

const noEmail = (email: string) => !email.trim() && "Enter your email.";
const noPassword = (password: string) => !password && "Enter a password.";
const PASSWORD_RULE = "At least 6 letters and 2 numbers.";

function SignUp({ titleId, email, setEmail, go }: StepProps) {
  const { signUp } = useAuth();
  const google = useGoogleLogin();
  const [displayName, setDisplayName] = useState("");
  const [password, setPassword] = useState("");
  const [again, setAgain] = useState("");
  const [keepSignedIn, setKeepSignedIn] = useState(true);
  const { errors, sending, form } = useForm(
    async () => {
      await signUp({ displayName, email: email.trim(), password, keepSignedIn });
      go({ name: "mail-sent", reason: "sign-up" });
    },
    () => ({ email: noEmail(email), password: noPassword(password), again: password !== again && "The passwords aren't the same." }),
  );
  return (
    <>
      <Heading titleId={titleId} title="Sign up">
        Look up as many words as you like.
      </Heading>
      {google && <GoogleButton onClick={() => continueWithGoogle({ keepSignedIn, displayName })} />}
      <form {...form}>
        {errors.form && <Notice>{errors.form}</Notice>}
        <Field label="Name (optional)" name="name" autoComplete="given-name" maxLength={30} value={displayName} onChange={(e) => setDisplayName(e.target.value)} />
        <Field label="Email" name="email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} error={errors.fields.email} />
        <PasswordField label="Password" name="password" autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} error={errors.fields.password} hint={PASSWORD_RULE} />
        <PasswordField label="Confirm password" name="again" autoComplete="new-password" value={again} onChange={(e) => setAgain(e.target.value)} error={errors.fields.again} />
        <KeepSignedIn checked={keepSignedIn} onChange={setKeepSignedIn} />
        <Submit sending={sending} busy="Signing up…">
          Sign up
        </Submit>
      </form>
      <OtherForm question="Already have an account?" action="Log in" onClick={() => go({ name: "log-in" })} />
    </>
  );
}

function LogIn({ titleId, email, setEmail, go, close, notice }: StepProps & { notice?: string }) {
  const { logIn } = useAuth();
  const google = useGoogleLogin();
  const [password, setPassword] = useState("");
  const [keepSignedIn, setKeepSignedIn] = useState(true);
  const { errors, sending, form } = useForm(
    async () => {
      await logIn({ email: email.trim(), password, keepSignedIn });
      close();
    },
    () => ({ email: noEmail(email), password: !password && "Enter your password." }),
  );
  const message = errors.form ?? notice;
  return (
    <>
      <Heading titleId={titleId} title="Log in">
        Good to have you back.
      </Heading>
      {google && <GoogleButton onClick={() => continueWithGoogle({ keepSignedIn })} />}
      <form {...form}>
        {message && <Notice>{message}</Notice>}
        <Field label="Email" name="email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} error={errors.fields.email} />
        <PasswordField
          label="Password"
          name="password"
          autoComplete="current-password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          error={errors.fields.password}
          aside={
            <button type="button" onClick={() => go({ name: "forgot" })} className={textButton}>
              Forgot password?
            </button>
          }
        />
        <KeepSignedIn checked={keepSignedIn} onChange={setKeepSignedIn} />
        <Submit sending={sending} busy="Logging in…">
          Log in
        </Submit>
      </form>
      <OtherForm question="New here?" action="Sign up" onClick={() => go({ name: "sign-up" })} />
    </>
  );
}

function Forgot({ titleId, email, setEmail, go }: StepProps) {
  const { errors, sending, form } = useForm(
    async () => {
      await sendJson("POST", "/api/auth/password/forgot", { email: email.trim() });
      go({ name: "mail-sent", reason: "forgot" });
    },
    () => ({ email: noEmail(email) }),
  );
  return (
    <>
      <Heading titleId={titleId} title="Forgot your password?">
        We&apos;ll send you a link to set a new one.
      </Heading>
      <form {...form}>
        {errors.form && <Notice>{errors.form}</Notice>}
        <Field label="Email" name="email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} error={errors.fields.email} />
        <Submit sending={sending} busy="Sending…">
          Send the link
        </Submit>
      </form>
      <OtherForm question="Remember it?" action="Log in" onClick={() => go({ name: "log-in" })} />
    </>
  );
}

function MailSent({ titleId, email, close, reason }: StepProps & { reason: "sign-up" | "forgot" }) {
  return (
    <>
      {reason === "sign-up" ? (
        <Heading titleId={titleId} title="You're signed up">
          We&apos;ve sent a mail to {email}. Tap its button to confirm your email. You can go on right away.
        </Heading>
      ) : (
        <Heading titleId={titleId} title="Check your inbox">
          If {email} has an account, a mail with a link is on its way. The link works for 1 hour.
        </Heading>
      )}
      <button type="button" onClick={close} className={filled}>
        {reason === "sign-up" ? "Go on" : "Close"}
      </button>
    </>
  );
}

function Reset({ titleId, go, close, token }: StepProps & { token: string }) {
  const { resetPassword } = useAuth();
  const [password, setPassword] = useState("");
  const [again, setAgain] = useState("");
  const [keepSignedIn, setKeepSignedIn] = useState(true);
  const { errors, sending, form } = useForm(
    async () => {
      await resetPassword({ token, password, keepSignedIn });
      close();
    },
    () => ({ password: noPassword(password), again: password !== again && "The passwords aren't the same." }),
  );
  return (
    <>
      <Heading titleId={titleId} title="Set a new password">
        You&apos;ll be signed out on your other devices.
      </Heading>
      <form {...form}>
        {errors.form && <Notice>{errors.form}</Notice>}
        <PasswordField label="New password" name="password" autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} error={errors.fields.password} hint={PASSWORD_RULE} />
        <PasswordField label="Confirm password" name="again" autoComplete="new-password" value={again} onChange={(e) => setAgain(e.target.value)} error={errors.fields.again} />
        <KeepSignedIn checked={keepSignedIn} onChange={setKeepSignedIn} />
        <Submit sending={sending} busy="Saving…">
          Save and log in
        </Submit>
      </form>
      <OtherForm question="Link too old?" action="Send a new one" onClick={() => go({ name: "forgot" })} />
    </>
  );
}

/** Connecting Google needs the account's password once, so nobody gets in with a Google account alone (ADR-0014). */
function Connect({ titleId, go, close }: StepProps) {
  const { connectGoogle } = useAuth();
  const [password, setPassword] = useState("");
  const { errors, sending, form } = useForm(
    async () => {
      await connectGoogle(password);
      close();
    },
    () => ({ password: !password && "Enter your password." }),
  );
  return (
    <>
      <Heading titleId={titleId} title="Connect Google">
        This email already has an account. Enter its password once; from then on, Google is enough.
      </Heading>
      <form {...form}>
        {errors.form && <Notice>{errors.form}</Notice>}
        <PasswordField label="Password" name="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} error={errors.fields.password} />
        <Submit sending={sending} busy="Connecting…">
          Connect and log in
        </Submit>
      </form>
      <OtherForm question="Don't know it?" action="Set a new password" onClick={() => go({ name: "forgot" })} />
    </>
  );
}

function Confirm({ titleId, go, close, token }: StepProps & { token: string }) {
  const { confirmEmail } = useAuth();
  const account = useAccount();
  const [result, setResult] = useState<"working" | "done" | "mail" | FormErrors>("working");
  const asked = useRef(false);
  const confirm = () => {
    setResult("working");
    confirmEmail(token).then(
      () => setResult("done"),
      (error) => setResult({ ...formErrors(error), fields: error instanceof ApiError && error.status === 410 ? { token: "old" } : {} }),
    );
  };
  useEffect(() => {
    if (asked.current) return; // the link works once
    asked.current = true;
    confirm();
  });

  if (result === "working") return <Heading titleId={titleId} title="Confirming your email…" />;
  if (result === "done" || result === "mail") {
    return (
      <>
        <Heading titleId={titleId} title={result === "done" ? "Your email is confirmed" : "Check your inbox"}>
          {result === "done" ? "Your account is complete." : "A new mail is on its way."}
        </Heading>
        <button type="button" onClick={close} className={filled}>
          Go on
        </button>
      </>
    );
  }
  const old = Boolean(result.fields.token);
  return (
    <>
      <Heading titleId={titleId} title="We couldn't confirm your email">
        {result.form}
      </Heading>
      {!old ? (
        <button type="button" onClick={confirm} className={filled}>
          Try again
        </button>
      ) : account ? (
        <SendMailAgain onSent={() => setResult("mail")} />
      ) : (
        <button type="button" onClick={() => go({ name: "log-in" })} className={filled}>
          Log in to get a new mail
        </button>
      )}
    </>
  );
}

export function SendMailAgain({ onSent }: { onSent: () => void }) {
  const [state, setState] = useState<"idle" | "sending" | "failed">("idle");
  const send = () => {
    setState("sending");
    sendJson("POST", "/api/auth/verify-email/again").then(onSent, () => setState("failed"));
  };
  return (
    <div className="flex flex-col gap-2">
      <button type="button" onClick={send} disabled={state === "sending"} className={outlined}>
        {state === "sending" ? "Sending…" : "Send the mail again"}
      </button>
      {state === "failed" && <p role="alert" className="text-label text-error">That didn&apos;t work. Try again in a moment.</p>}
    </div>
  );
}
