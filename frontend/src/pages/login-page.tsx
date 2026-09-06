import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function LoginPage() {
  useDocumentTitle('Login | Interview Roadmap');

  return (
    <>
      <SiteHeader />
      <main className="login-page">
        <section aria-labelledby="login-title">
          <p className="article-kicker">Interview Roadmap</p>
          <h1 id="login-title" tabIndex={-1}>
            Welcome back.
          </h1>
          <p className="login-introduction">Sign in to continue to your Preparation Track.</p>

          <section className="credentials-preview" aria-labelledby="credentials-title">
            <h2 id="credentials-title">Email and password</h2>
            <p>
              Secure registration, password recovery, and Remember me will be added together in the
              next authentication step.
            </p>
          </section>

          <div className="login-divider" aria-hidden="true">
            <span>or</span>
          </div>

          <div className="google-login">
            <p>Use your existing Google account</p>
            <a className="google-login-button" href="/oauth2/authorization/google">
              <span className="google-mark" aria-hidden="true">
                G
              </span>
              <span>Continue with Google</span>
            </a>
          </div>
        </section>
      </main>
    </>
  );
}
