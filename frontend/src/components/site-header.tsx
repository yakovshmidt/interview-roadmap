import type { ReactNode } from 'react';
import { Link } from 'react-router';

import { AuthControls } from '../features/auth/auth-controls';

type SiteHeaderProps = {
  readonly children?: ReactNode;
};

export function SiteHeader({ children }: SiteHeaderProps) {
  return (
    <header className="site-header">
      <Link className="brand" to="/" aria-label="Blueprint home">
        Blue<span>print</span>
      </Link>
      <div className="header-actions">
        {children}
        <AuthControls />
      </div>
    </header>
  );
}
