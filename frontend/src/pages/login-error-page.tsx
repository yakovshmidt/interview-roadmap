import { Link } from 'react-router';

import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function LoginErrorPage() {
  useDocumentTitle('Sign-in problem | Interview Roadmap');

  return (
    <>
      <SiteHeader />
      <main className="not-found-page" role="alert">
        <p className="article-kicker">Sign-in problem</p>
        <h1 tabIndex={-1}>Google sign-in did not complete.</h1>
        <p>Please try signing in again. If the problem continues, contact the administrator.</p>
        <Link to="/">Return to the public roadmap</Link>
      </main>
    </>
  );
}
