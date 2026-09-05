import { useEffect, useRef } from 'react';

import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

const communityApplicationUrl = 'https://forms.gle/RgAGoMB6h6xy8tnX6';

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
            <a className="primary-link" href={communityApplicationUrl}>
              Join the Community
            </a>
          </div>
        </section>

        <div className="landing-community">
          <section aria-labelledby="community-title">
            <p className="article-kicker">Inside Blueprint</p>
            <h2 id="community-title">A focused community built around professional growth.</h2>
            <p className="landing-community-intro">
              Blueprint brings together carefully selected IT professionals with clear goals for the
              next stage of their careers. Conversations happen in focused Slack groups, so it is
              easy to find relevant people and practical support.
            </p>

            <ul className="community-groups">
              <li>
                <h3>Local connections</h3>
                <p>Connect with professionals in country and city groups.</p>
              </li>
              <li>
                <h3>Professional circles</h3>
                <p>Share experience in Backend, Frontend, DevOps, QA, Mobile, and other groups.</p>
              </li>
              <li>
                <h3>Growth together</h3>
                <p>Prepare for interviews, practise English, and discuss the next career step.</p>
              </li>
            </ul>
          </section>

          <section className="community-faq" aria-labelledby="faq-title">
            <h2 id="faq-title">Frequently asked questions</h2>
            <details>
              <summary>Who is Blueprint for?</summary>
              <p>
                IT professionals who have a clear growth goal, value thoughtful conversations, and
                are ready to contribute their own experience.
              </p>
            </details>
            <details>
              <summary>What happens inside the community?</summary>
              <p>
                Members meet in focused Slack groups for locations, specializations, interview
                preparation, English practice, and other professional topics.
              </p>
            </details>
            <details>
              <summary>How do I join?</summary>
              <p>
                Complete the short application form. Applications are reviewed to keep the community
                useful and focused.
              </p>
            </details>
          </section>

          <a className="primary-link" href={communityApplicationUrl}>
            Join the Community
          </a>
        </div>
      </main>
    </>
  );
}
