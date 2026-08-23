import { useEffect, useRef } from 'react';
import { useLocation } from 'react-router';

function focusLocationTarget(hash: string) {
  if (hash !== '') {
    try {
      const target = document.getElementById(decodeURIComponent(hash.slice(1)));

      if (target !== null) {
        target.focus();
        return;
      }
    } catch {
      // A malformed fragment should still leave the rendered page usable.
    }
  }

  document.querySelector<HTMLElement>('main h1[tabindex="-1"]')?.focus();
}

export function RouteFocus() {
  const { hash, pathname } = useLocation();
  const previousLocation = useRef<string | undefined>(undefined);

  useEffect(() => {
    const currentLocation = `${pathname}${hash}`;
    const isInitialLocation = previousLocation.current === undefined;
    previousLocation.current = currentLocation;

    if (isInitialLocation && hash === '') {
      return;
    }

    const frameId = window.requestAnimationFrame(() => {
      focusLocationTarget(hash);
    });

    return () => {
      window.cancelAnimationFrame(frameId);
    };
  }, [hash, pathname]);

  return null;
}
