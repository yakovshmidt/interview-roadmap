import { Navigate } from 'react-router';

import { SiteHeader } from '../components/site-header';
import { useAuthSession } from '../features/auth/auth-session';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function AccountPage() {
  useDocumentTitle('Account | Blueprint');
  const sessionQuery = useAuthSession();

  if (sessionQuery.isPending) {
    return <main className="status-page">Loading your account…</main>;
  }
  if (sessionQuery.isError) {
    return (
      <main className="status-page" role="alert">
        <h1>Account unavailable</h1>
        <button type="button" onClick={() => void sessionQuery.refetch()}>
          Try again
        </button>
      </main>
    );
  }
  if (!sessionQuery.data.authenticated) {
    return <Navigate to="/login" replace />;
  }

  return (
    <>
      <SiteHeader />
      <main className="account-page">
        <p className="article-kicker">Blueprint account</p>
        <h1>Account</h1>
        <section aria-labelledby="sign-in-method-title">
          <h2 id="sign-in-method-title">Sign-in method</h2>
          <p>Your account currently uses Google sign-in.</p>
          <p className="account-note">
            Email and password management will be added as one secure flow with verification and
            recovery.
          </p>
        </section>
      </main>
    </>
  );
}
