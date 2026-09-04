import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function PendingPage() {
  useDocumentTitle('Access pending | Interview Roadmap');

  return (
    <>
      <SiteHeader />
      <main className="not-found-page">
        <p className="article-kicker">Access request received</p>
        <h1 tabIndex={-1}>Your account is waiting for approval.</h1>
        <p>
          You can close this page. Access will become available after an administrator approves your
          account.
        </p>
        <p>Sign out to return to the public roadmap.</p>
      </main>
    </>
  );
}
