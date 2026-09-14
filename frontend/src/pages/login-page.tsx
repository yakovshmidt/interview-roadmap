import { type SyntheticEvent, useId, useState } from 'react';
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
  const [rememberMe, setRememberMe] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const statusId = useId();

  useDocumentTitle(`${mode === 'sign-in' ? 'Sign in' : 'Create account'} | Blueprint`);

  function changeMode(nextMode: LoginMode) {
    setMode(nextMode);
    setError(null);
    setPassword('');
    setConfirmPassword('');
  }

  async function submit(event: SyntheticEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);

    if (mode === 'sign-up' && password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setSubmitting(true);
    try {
      const loginIdentifier = mode === 'sign-up' ? username : identifier;
      if (mode === 'sign-up') {
        await registerWithCredentials({ username, email, password });
      }
      const session = await signInWithCredentials(loginIdentifier, password, rememberMe);
      queryClient.setQueryData(['session'], session);
      await navigate(
        session.authenticated && session.status === 'SUSPENDED' ? '/access-unavailable' : '/',
      );
    } catch (caught) {
      if (caught instanceof AuthApiError && caught.status === 409) {
        setError('That username or email is already registered.');
      } else if (caught instanceof AuthApiError && caught.status === 401) {
        setError('Incorrect username, email, or password.');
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
            aria-describedby={error ? statusId : undefined}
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
                    value={username}
                  />
                  <small>3–40 characters: letters, numbers, dots, dashes, or underscores.</small>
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
                  autoComplete="new-password"
                  id="registration-confirm-password"
                  maxLength={128}
                  minLength={12}
                  name="confirm-password"
                  onChange={(event) => {
                    setConfirmPassword(event.target.value);
                  }}
                  required
                  type="password"
                  value={confirmPassword}
                />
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
              <span aria-hidden="true">GH</span>
            </button>
            <button
              aria-label="Apple sign-in — coming soon"
              className="social-login-button"
              disabled
              title="Apple — coming soon"
              type="button"
            >
              <span aria-hidden="true">●</span>
            </button>
            <button
              aria-label="LinkedIn sign-in — coming soon"
              className="social-login-button"
              disabled
              title="LinkedIn — coming soon"
              type="button"
            >
              <span aria-hidden="true">in</span>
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
