import { Link } from 'react-router';

import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function NotFoundPage() {
  useDocumentTitle('Page not found | Interview Roadmap');

  return (
    <>
      <SiteHeader />
      <main className="not-found-page">
        <p className="article-kicker">404</p>
        <h1 tabIndex={-1}>This roadmap page does not exist.</h1>
        <p>The topic may not be part of the local prototype yet.</p>
        <Link to="/">Return to the Algorithms roadmap</Link>
      </main>
    </>
  );
}
