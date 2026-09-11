import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function AccessUnavailablePage() {
  useDocumentTitle('Access unavailable | Blueprint');

  return (
    <>
      <SiteHeader />
      <main className="not-found-page">
        <p className="article-kicker">Access unavailable</p>
        <h1 tabIndex={-1}>Account suspended</h1>
        <p>Ask an administrator to restore your access.</p>
      </main>
    </>
  );
}
