import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function AccessUnavailablePage() {
  useDocumentTitle('Access unavailable | Interview Roadmap');

  return (
    <>
      <SiteHeader />
      <main className="not-found-page">
        <p className="article-kicker">Access unavailable</p>
        <h1 tabIndex={-1}>This account cannot access the learning area.</h1>
        <p>Contact the administrator if you believe the account status should be changed.</p>
        <p>Sign out to return to the public roadmap.</p>
      </main>
    </>
  );
}
