# Google login next to email and password, linked only with proof

Accounts can be used with Google (OpenID Connect) or with an email and password. Both ways end in the same two cookies of our own ([ADR-0006](0006-own-identity-service.md)); Google's tokens are never stored. A Google user is recognised by Google's permanent id (`sub`), not by the email address, which can change its owner. If the email already belongs to an account with a password, that password is asked for once before Google is connected, so nobody gets into an account through an address alone.

## Considered Options

- **Join accounts by email automatically:** one click less, but whoever registers a stranger's address first, or gets an old address later, could share the account.
- **Two separate accounts:** safe, but the learner's saved words would be split in two.
- **A hosted login service:** less code, but one more company that gets every learner's data, and ADR-0006 already decided for our own service.

## Consequences

- An account may have no password. "Forgot password" also lets a Google learner set one, because the mail proves the address.
- The Google button uses our own copy of the logo; no script or picture loads from Google on our pages ([ADR-0010](0010-no-external-calls-at-runtime.md)). The browser goes to Google only after a click.
- Google is named in the privacy page, and its brand check needs the final domain.
