import { useMutation, useQuery, useQueryClient, type QueryClient } from '@tanstack/react-query';

export type AccountStatus = 'ACTIVE' | 'SUSPENDED';

export type AuthSession =
  | {
      readonly authenticated: false;
      readonly userId: null;
      readonly status: null;
      readonly administrator: false;
    }
  | {
      readonly authenticated: true;
      readonly userId: string;
      readonly status: AccountStatus;
      readonly administrator: boolean;
    };

type CsrfToken = {
  readonly token: string;
  readonly headerName: string;
};

export class AuthApiError extends Error {
  constructor(
    readonly status: number,
    action: string,
  ) {
    super(`${action} failed with ${String(status)}`);
  }
}

const anonymousSession: AuthSession = {
  authenticated: false,
  userId: null,
  status: null,
  administrator: false,
};

export function retirePrivilegedSession(queryClient: QueryClient) {
  queryClient.removeQueries({ queryKey: ['admin'] });
  queryClient.setQueryData(['session'], anonymousSession);
  void queryClient.invalidateQueries({ queryKey: ['session'], exact: true });
}

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

function isAccountStatus(value: unknown): value is AccountStatus {
  return value === 'ACTIVE' || value === 'SUSPENDED';
}

function parseAuthSession(value: unknown): AuthSession {
  if (typeof value !== 'object' || value === null) {
    throw new Error('Session response does not match the authentication contract');
  }

  const session = value as Record<string, unknown>;
  if (
    session.authenticated === false &&
    session.userId === null &&
    session.status === null &&
    session.administrator === false
  ) {
    return anonymousSession;
  }
  if (
    session.authenticated === true &&
    typeof session.userId === 'string' &&
    uuidPattern.test(session.userId) &&
    isAccountStatus(session.status) &&
    typeof session.administrator === 'boolean'
  ) {
    return {
      authenticated: true,
      userId: session.userId,
      status: session.status,
      administrator: session.administrator,
    };
  }

  throw new Error('Session response does not match the authentication contract');
}

function parseCsrfToken(value: unknown): CsrfToken {
  if (typeof value !== 'object' || value === null) {
    throw new Error('CSRF response does not match the authentication contract');
  }

  const csrfToken = value as Record<string, unknown>;
  if (typeof csrfToken.token !== 'string' || typeof csrfToken.headerName !== 'string') {
    throw new Error('CSRF response does not match the authentication contract');
  }
  return { token: csrfToken.token, headerName: csrfToken.headerName };
}

export async function fetchSession(): Promise<AuthSession> {
  const response = await fetch('/api/v1/auth/session', { credentials: 'same-origin' });
  if (!response.ok) {
    throw new Error(`Session request failed with ${String(response.status)}`);
  }
  return parseAuthSession(await response.json());
}

export type CredentialRegistration = {
  readonly username: string;
  readonly email: string;
  readonly password: string;
  readonly confirmPassword: string;
};

export async function signInWithCredentials(
  identifier: string,
  password: string,
  rememberMe: boolean,
): Promise<AuthSession> {
  const csrfToken = await fetchCsrfToken();
  const body = new URLSearchParams({ identifier, password });
  if (rememberMe) {
    body.set('remember-me', 'true');
  }
  const response = await fetch('/api/v1/auth/login', {
    method: 'POST',
    credentials: 'same-origin',
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded',
      [csrfToken.headerName]: csrfToken.token,
    },
    body,
  });
  if (!response.ok) {
    throw new AuthApiError(response.status, 'Sign in');
  }
  return fetchSession();
}

export async function registerWithCredentials(registration: CredentialRegistration): Promise<void> {
  const csrfToken = await fetchCsrfToken();
  const response = await fetch('/api/v1/auth/registrations', {
    method: 'POST',
    credentials: 'same-origin',
    headers: {
      'Content-Type': 'application/json',
      [csrfToken.headerName]: csrfToken.token,
    },
    body: JSON.stringify(registration),
  });
  if (!response.ok) {
    throw new AuthApiError(response.status, 'Registration');
  }
}

export async function fetchCsrfToken(): Promise<CsrfToken> {
  const response = await fetch('/api/v1/auth/csrf', { credentials: 'same-origin' });
  if (!response.ok) {
    throw new AuthApiError(response.status, 'CSRF request');
  }
  return parseCsrfToken(await response.json());
}

async function logout(): Promise<void> {
  const csrfToken = await fetchCsrfToken();
  const response = await fetch('/api/v1/auth/logout', {
    method: 'POST',
    credentials: 'same-origin',
    headers: { [csrfToken.headerName]: csrfToken.token },
  });
  if (!response.ok) {
    throw new Error(`Logout request failed with ${String(response.status)}`);
  }
}

export function useAuthSession() {
  return useQuery({
    queryKey: ['session'],
    queryFn: fetchSession,
    staleTime: 30_000,
  });
}

export function useLogout() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: logout,
    onSuccess: () => {
      queryClient.removeQueries({ queryKey: ['admin'] });
      queryClient.removeQueries({ queryKey: ['tracks', 'mine'] });
      queryClient.removeQueries({ queryKey: ['learner-content'] });
      queryClient.removeQueries({ queryKey: ['topic-progress'] });
      queryClient.removeQueries({ queryKey: ['progress-summary'] });
      queryClient.removeQueries({ queryKey: ['roadmap-graph'] });
      queryClient.setQueryData(['session'], anonymousSession);
    },
  });
}
