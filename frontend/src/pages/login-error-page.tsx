import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function LoginErrorPage() {
  useDocumentTitle('Sign-in problem | Blueprint');

  return (
    <>
      <SiteHeader />
      <main className="not-found-page" role="alert">
        <p className="article-kicker">Sign-in problem</p>
        <h1 tabIndex={-1}>Google sign-in did not complete.</h1>
        <p>Try again. If the problem continues, contact the administrator.</p>
        <a href="/oauth2/authorization/google">Try Google sign-in again</a>
      </main>
    </>
  );
}
