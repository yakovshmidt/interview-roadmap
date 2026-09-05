import type { ReactNode } from 'react';
import { Link } from 'react-router';

import { AuthControls } from '../features/auth/auth-controls';

type SiteHeaderProps = {
  readonly children?: ReactNode;
};

export function SiteHeader({ children }: SiteHeaderProps) {
  return (
    <header className="site-header">
      <Link className="brand" to="/" aria-label="Interview Roadmap home">
        Interview <span>Roadmap</span>
      </Link>
      <nav className="header-navigation" aria-label="Primary navigation">
        <Link className="header-link" to="/#algorithms">
          Algorithms
        </Link>
      </nav>
      <div className="header-actions">
        {children}
        <AuthControls />
      </div>
    </header>
  );
}
