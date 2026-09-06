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
            <h2 id="community-title">Focused Slack groups for practical career growth.</h2>
            <p className="landing-community-intro">
              Blueprint brings together carefully selected IT professionals with clear goals for the
              next stage of their careers. It is a place to exchange useful experience, find people
              who understand your situation, and get support when you are unsure where to ask.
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
              <summary>Does it cost anything to join?</summary>
              <p>
                No. Membership in the Blueprint community is completely free. Submit the short
                application form, and if the community is a good fit for you, you will be invited to
                join.
              </p>
            </details>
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
                Members exchange insights about relocation, interview preparation, the job market,
                English practice, and solving real career challenges. The community also hosts
                occasional workshops and group sessions.
              </p>
            </details>
            <details>
              <summary>How do I join?</summary>
              <p>
                Complete the short application form. Each application is reviewed, and people who
                match the community's purpose receive an invitation.
              </p>
            </details>
            <details>
              <summary>Who is welcome?</summary>
              <p>
                People of every nationality, gender, background, and appearance are welcome. We care
                about your professional goals, respectful participation, and willingness to help
                others grow.
              </p>
            </details>
          </section>
        </div>
      </main>
    </>
  );
}
