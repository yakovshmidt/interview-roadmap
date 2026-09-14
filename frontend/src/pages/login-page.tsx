import { type SyntheticEvent, useEffect, useId, useRef, useState } from 'react';
import { useNavigate } from 'react-router';

import { queryClient } from '../app/query-client';
import { SiteHeader } from '../components/site-header';
import {
  AuthApiError,
  registerWithCredentials,
  signInWithCredentials,
} from '../features/auth/auth-session';
import { useDocumentTitle } from '../features/navigation/use-document-title';

type LoginMode = 'sign-in' | 'sign-up';

export function LoginPage() {
  const navigate = useNavigate();
  const [mode, setMode] = useState<LoginMode>('sign-in');
  const [identifier, setIdentifier] = useState('');
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [confirmPasswordTouched, setConfirmPasswordTouched] = useState(false);
  const [rememberMe, setRememberMe] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const statusId = useId();
  const firstFieldRef = useRef<HTMLInputElement>(null);
  const passwordsMatch = password === confirmPassword;
  const showPasswordMatch = confirmPassword.length > 0 && passwordsMatch;
  const showPasswordMismatch =
    confirmPassword.length > 0 &&
    !passwordsMatch &&
    (confirmPasswordTouched || confirmPassword.length >= password.length);
  const passwordConfirmationId = `${statusId}-password-confirmation`;

  useDocumentTitle(`${mode === 'sign-in' ? 'Sign in' : 'Create account'} | Blueprint`);

  useEffect(() => {
    firstFieldRef.current?.focus();
  }, [mode]);

  function changeMode(nextMode: LoginMode) {
    setMode(nextMode);
    setError(null);
    setNotice(null);
    setPassword('');
    setConfirmPassword('');
    setConfirmPasswordTouched(false);
  }

  async function submit(event: SyntheticEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setNotice(null);

    if (mode === 'sign-up' && password !== confirmPassword) {
      setConfirmPasswordTouched(true);
      return;
    }

    setSubmitting(true);
    let registrationCompleted = false;
    try {
      const loginIdentifier = mode === 'sign-up' ? username : identifier;
      if (mode === 'sign-up') {
        await registerWithCredentials({ username, email, password, confirmPassword });
        registrationCompleted = true;
      }
      const session = await signInWithCredentials(loginIdentifier, password, rememberMe);
      queryClient.setQueryData(['session'], session);
      await navigate(
        session.authenticated && session.status === 'SUSPENDED' ? '/access-unavailable' : '/',
      );
    } catch (caught) {
      if (registrationCompleted) {
        setMode('sign-in');
        setIdentifier(username);
        setPassword('');
        setConfirmPassword('');
        setNotice('Account created. Sign in with your new password to continue.');
      } else if (caught instanceof AuthApiError && caught.status === 409) {
        setError('That username or email is already registered.');
      } else if (caught instanceof AuthApiError && caught.status === 401) {
        setError('Incorrect username, email, or password.');
      } else if (caught instanceof AuthApiError && caught.status === 429) {
        setError('Too many attempts. Wait a few minutes and try again.');
      } else {
        setError('We could not complete the request. Please try again.');
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <>
      <SiteHeader />
      <main className="login-page">
        <section className="login-card" aria-labelledby="login-title">
          <p className="article-kicker">Blueprint</p>
          <h1 id="login-title" tabIndex={-1}>
            {mode === 'sign-in' ? 'Sign in' : 'Create account'}
          </h1>
          <p className="login-introduction">
            {mode === 'sign-in'
              ? 'Continue your interview preparation.'
              : 'Create your Blueprint account.'}
          </p>

          <form
            aria-describedby={error || notice ? statusId : undefined}
            className="credential-form"
            onSubmit={(event) => {
              void submit(event);
            }}
          >
            {mode === 'sign-in' ? (
              <label htmlFor="login-identifier">
                <span>Username or email</span>
                <input
                  aria-label="Username or email"
                  autoComplete="username"
                  id="login-identifier"
                  name="identifier"
                  onChange={(event) => {
                    setIdentifier(event.target.value);
                  }}
                  required
                  ref={firstFieldRef}
                  value={identifier}
                />
              </label>
            ) : (
              <>
                <label htmlFor="registration-username">
                  <span>Username</span>
                  <input
                    aria-label="Username"
                    autoComplete="username"
                    id="registration-username"
                    maxLength={40}
                    minLength={3}
                    name="username"
                    onChange={(event) => {
                      setUsername(event.target.value);
                    }}
                    pattern="[A-Za-z0-9][A-Za-z0-9._-]*"
                    required
                    ref={firstFieldRef}
                    value={username}
                  />
                  <small>
                    3–40 characters. Start with a letter or number; then use letters, numbers, dots,
                    dashes, or underscores.
                  </small>
                </label>
                <label htmlFor="registration-email">
                  <span>Email</span>
                  <input
                    aria-label="Email"
                    autoComplete="email"
                    id="registration-email"
                    maxLength={320}
                    name="email"
                    onChange={(event) => {
                      setEmail(event.target.value);
                    }}
                    required
                    type="email"
                    value={email}
                  />
                </label>
              </>
            )}

            <label htmlFor="login-password">
              <span>Password</span>
              <input
                aria-label="Password"
                autoComplete={mode === 'sign-in' ? 'current-password' : 'new-password'}
                id="login-password"
                maxLength={128}
                minLength={mode === 'sign-up' ? 12 : undefined}
                name="password"
                onChange={(event) => {
                  setPassword(event.target.value);
                }}
                required
                type="password"
                value={password}
              />
              {mode === 'sign-up' ? <small>Use at least 12 characters.</small> : null}
            </label>

            {mode === 'sign-up' ? (
              <label htmlFor="registration-confirm-password">
                <span>Confirm password</span>
                <input
                  aria-label="Confirm password"
                  aria-describedby={
                    showPasswordMatch || showPasswordMismatch ? passwordConfirmationId : undefined
                  }
                  aria-invalid={showPasswordMismatch}
                  autoComplete="new-password"
                  id="registration-confirm-password"
                  maxLength={128}
                  minLength={12}
                  name="confirm-password"
                  onChange={(event) => {
                    setConfirmPassword(event.target.value);
                    setConfirmPasswordTouched(false);
                  }}
                  onBlur={() => {
                    setConfirmPasswordTouched(true);
                  }}
                  required
                  type="password"
                  value={confirmPassword}
                />
                {showPasswordMatch ? (
                  <small
                    className="password-confirmation password-confirmation-match"
                    id={passwordConfirmationId}
                    role="status"
                  >
                    Passwords match.
                  </small>
                ) : showPasswordMismatch ? (
                  <small
                    className="password-confirmation password-confirmation-mismatch"
                    id={passwordConfirmationId}
                    role="alert"
                  >
                    Passwords do not match.
                  </small>
                ) : null}
              </label>
            ) : null}

            <label className="remember-me-option">
              <input
                aria-label="Remember me"
                checked={rememberMe}
                name="remember-me"
                onChange={(event) => {
                  setRememberMe(event.target.checked);
                }}
                type="checkbox"
                value="true"
              />
              <span>Remember me</span>
            </label>

            {error ? (
              <p className="login-error" id={statusId} role="alert">
                {error}
              </p>
            ) : notice ? (
              <p className="login-notice" id={statusId} role="status">
                {notice}
              </p>
            ) : null}

            <button
              aria-label={mode === 'sign-in' ? 'Sign in' : 'Create account'}
              className="login-submit"
              disabled={submitting}
              type="submit"
            >
              {submitting ? 'Please wait…' : mode === 'sign-in' ? 'Sign in' : 'Create account'}
            </button>
          </form>

          <p className="login-mode-switch">
            {mode === 'sign-in' ? 'New to Blueprint?' : 'Already have an account?'}{' '}
            <button
              aria-label={mode === 'sign-in' ? 'Create account' : 'Sign in'}
              disabled={submitting}
              onClick={() => {
                changeMode(mode === 'sign-in' ? 'sign-up' : 'sign-in');
              }}
              type="button"
            >
              {mode === 'sign-in' ? 'Create account' : 'Sign in'}
            </button>
          </p>

          <div className="login-divider" aria-hidden="true">
            <span>or continue with</span>
          </div>

          <div className="social-login-options" aria-label="Social sign-in options">
            <form action="/oauth2/authorization/google" method="get">
              {rememberMe ? (
                <input
                  aria-label="Remember me for Google"
                  name="remember-me"
                  type="hidden"
                  value="true"
                />
              ) : null}
              <button
                aria-label="Continue with Google"
                className="social-login-button social-login-button-google"
                title="Google"
                type="submit"
              >
                <GoogleIcon />
              </button>
            </form>
            <button
              aria-label="GitHub sign-in — coming soon"
              className="social-login-button"
              disabled
              title="GitHub — coming soon"
              type="button"
            >
              <GitHubIcon />
            </button>
            <button
              aria-label="Apple sign-in — coming soon"
              className="social-login-button"
              disabled
              title="Apple — coming soon"
              type="button"
            >
              <AppleIcon />
            </button>
            <button
              aria-label="LinkedIn sign-in — coming soon"
              className="social-login-button"
              disabled
              title="LinkedIn — coming soon"
              type="button"
            >
              <LinkedInIcon />
            </button>
          </div>
          <p className="social-login-note">GitHub, Apple, and LinkedIn are coming soon.</p>
        </section>
      </main>
    </>
  );
}

function GoogleIcon() {
  return <span aria-hidden="true">G</span>;
}

function GitHubIcon() {
  return (
    <svg aria-hidden="true" className="social-login-icon" viewBox="0 0 24 24">
      <path d="M15 22v-4a5 5 0 0 0-1-3.5c3.3-.4 6.8-1.6 6.8-7A5.4 5.4 0 0 0 19.4 4a5 5 0 0 0-.1-3.5S18.2.1 15 1.8a13.4 13.4 0 0 0-7 0C4.8.1 3.7.5 3.7.5A5 5 0 0 0 3.6 4a5.4 5.4 0 0 0-1.4 3.7c0 5.4 3.5 6.6 6.8 7A5 5 0 0 0 8 18v4" />
      <path d="M8 19c-3 .9-3-1.5-4-2" />
    </svg>
  );
}

function AppleIcon() {
  return (
    <svg aria-hidden="true" className="social-login-icon" viewBox="0 0 24 24">
      <path d="M12 20.9c1.5 0 2.8 1.1 4 1.1 3 0 4-2 4-2s-3-2-3-7c0-2.5 1.5-3.5 1.5-3.5S16.5 8 15 8s-2.5 1-3 1-1.5-1-3-1-4 .5-4 5.5S7 22 9.5 22c1.5 0 1-1.1 2.5-1.1Z" />
      <path d="M10 2c1 .5 2 2 2 5" />
    </svg>
  );
}

function LinkedInIcon() {
  return (
    <svg aria-hidden="true" className="social-login-icon" viewBox="0 0 24 24">
      <path d="M16 8a6 6 0 0 1 6 6v7h-4v-7a2 2 0 0 0-4 0v7h-4v-7a6 6 0 0 1 6-6Z" />
      <path d="M2 9h4v12H2z" />
      <circle cx="4" cy="4" r="2" />
    </svg>
  );
}
