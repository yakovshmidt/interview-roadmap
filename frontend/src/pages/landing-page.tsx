import { useEffect, useRef } from 'react';
import { Link } from 'react-router';

import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function LandingPage() {
  useDocumentTitle('Blueprint');
  const headingRef = useRef<HTMLHeadingElement>(null);

  useEffect(() => {
    headingRef.current?.focus();
  }, []);

  return (
    <>
      <SiteHeader />
      <main>
        <section className="landing-hero" aria-labelledby="landing-title">
          <p className="article-kicker">Blueprint community</p>
          <h1 id="landing-title" ref={headingRef} tabIndex={-1}>
            Move your career <span>forward.</span>
          </h1>
          <p className="landing-lead">
            Blueprint is a community for IT professionals who are serious about their career growth
            and ready to move to the next chapter of their career.
          </p>
          <div className="landing-actions">
            <Link className="primary-link" to="/login">
              Login
            </Link>
            <span className="secondary-action" aria-disabled="true">
              Community applications coming soon
            </span>
          </div>
        </section>

        <div className="landing-sections">
          <section id="community" tabIndex={-1} aria-labelledby="community-title">
            <p className="article-kicker">Community</p>
            <h2 id="community-title">Grow alongside experienced professionals.</h2>
            <p>
              A focused space for career conversations, shared experience, and practical support.
              The application flow will be added when the community form is ready.
            </p>
          </section>
          <section id="consulting" tabIndex={-1} aria-labelledby="consulting-title">
            <p className="article-kicker">Career support</p>
            <h2 id="consulting-title">Prepare for your next professional step.</h2>
            <p>
              Interview preparation tracks and consulting information will live here without pricing
              or payment flows in the current version.
            </p>
          </section>
        </div>
      </main>
    </>
  );
}
