import { SiteHeader } from '../components/site-header';
import { useDocumentTitle } from '../features/navigation/use-document-title';

export function LoginPage() {
  useDocumentTitle('Sign in | Blueprint');

  return (
    <>
      <SiteHeader />
      <main className="login-page">
        <section aria-labelledby="login-title">
          <p className="article-kicker">Blueprint</p>
          <h1 id="login-title" tabIndex={-1}>
            Sign in
          </h1>
          <p className="login-introduction">Access your roadmap and account.</p>

          <section className="credentials-preview" aria-labelledby="credentials-title">
            <h2 id="credentials-title">Email and password</h2>
            <p>Coming soon.</p>
          </section>

          <div className="login-divider" aria-hidden="true">
            <span>or</span>
          </div>

          <form
            aria-label="Google sign-in"
            className="google-login"
            action="/oauth2/authorization/google"
            method="get"
          >
            <label className="remember-me-option">
              <input aria-label="Remember me" name="remember-me" type="checkbox" value="true" />
              <span>Remember me</span>
            </label>
            <button aria-label="Continue with Google" className="google-login-button" type="submit">
              <span className="google-mark" aria-hidden="true">
                G
              </span>
              <span>Continue with Google</span>
            </button>
          </form>
        </section>
      </main>
    </>
  );
}
