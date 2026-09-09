import { Link } from 'react-router';

import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function NotFoundPage() {
  useDocumentTitle('Page not found | Blueprint');

  return (
    <>
      <SiteHeader />
      <main className="not-found-page">
        <p className="article-kicker">404</p>
        <h1 tabIndex={-1}>Page not found</h1>
        <p>This page may have moved or may not be available.</p>
        <Link to="/">Back to Blueprint</Link>
      </main>
    </>
  );
}
