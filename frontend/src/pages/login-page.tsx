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
            Login
          </h1>
          <p className="login-introduction">Choose how you want to continue.</p>

          <div className="login-options">
            <a className="login-option login-option-available" href="/oauth2/authorization/google">
              <span>
                <strong>Continue with Google</strong>
                <span className="login-option-description">
                  Use your Google account to sign in or register.
                </span>
              </span>
              <span aria-hidden="true">→</span>
            </a>

            <button
              className="login-option login-option-unavailable"
              type="button"
              aria-label="Email and password (coming soon)"
              disabled
            >
              <span>
                <strong>Email and password</strong>
                <span className="login-option-description">
                  Register or sign in with your credentials.
                </span>
              </span>
              <span className="login-coming-soon">Coming soon</span>
            </button>
          </div>
        </section>
      </main>
    </>
  );
}
