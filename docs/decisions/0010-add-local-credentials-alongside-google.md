# ADR 0010: Add local credentials alongside Google

- Status: Accepted
- Date: 2026-09-14

## Context

Blueprint originally supported only Google OpenID Connect. Learners also need a conventional
username-and-password option without weakening the existing opaque, server-side session model or
letting application operators recover user passwords.

An email entered during local registration is not provider-verified. It therefore cannot safely
bootstrap an administrator or automatically attach credentials to an existing Google account.

## Decision

Blueprint supports two independent authentication methods: Google OIDC and local credentials.
Local registration requires a unique case-insensitive username, a normalized email that is unique
among local accounts, and a password of 12–128 characters. The database stores only a salted PBKDF2
hash in a separate `local_credential` row; neither APIs, sessions, nor logs contain the submitted
password or stored hash.

Successful credential login creates the same PostgreSQL-backed Spring Security session used by
Google. The existing optional 30-day `Remember me` behavior applies to both methods. Registration
and login require a cookie-backed CSRF token obtained from the same-origin authentication bootstrap
endpoint. This pre-authentication token does not allocate a JDBC session. Global and per-client
limits constrain CSRF bootstrap, login, and registration traffic, and login also has a
process-private keyed-identifier limit. Authentication mutations require a bounded, declared body
length. The in-process limiter bounds its key memory and the number of concurrent password
operations. Authentication failures remain generic so they do not reveal whether a username or
email exists.

Local registration does not verify email ownership, grant administrator status, or auto-link an
existing Google account with the same email. Those operations require a later authenticated
account-management and email-verification flow. Apple, GitHub, and LinkedIn are presented only as
disabled future options.

## Consequences

- Users can register and sign in without Google.
- Passwords are one-way hashed and absent from the persisted session principal.
- Existing Google login and administrator bootstrapping remain unchanged.
- An unverified local email cannot reserve or attach to a verified Google identity. The two accounts
  may coexist until an explicit verified linking flow exists.
- Until email verification exists, a conflict response can reveal whether a local username or
  unverified email is registered. This MVP privacy tradeoff is accepted behind the strict
  registration rate limit and must be removed with the verification flow.
- Password reset, password changes, provider linking, CAPTCHA, and email verification remain out of
  scope until their delivery and recovery dependencies are defined.
