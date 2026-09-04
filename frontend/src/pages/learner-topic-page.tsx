import { useEffect, useRef } from 'react';
import { Navigate, useParams } from 'react-router';

import { useAuthSession } from '../features/auth/auth-session';
import { ArraysAndListsPage } from './arrays-and-lists-page';
import { NotFoundPage } from './not-found-page';
import { ReadingOnlyTopicPage } from './reading-only-topic-page';

export function LearnerTopicPage() {
  const { trackKey, topicKey } = useParams();
  const sessionQuery = useAuthSession();
  const stateHeadingRef = useRef<HTMLHeadingElement>(null);

  useEffect(() => {
    if (sessionQuery.isError) {
      window.requestAnimationFrame(() => stateHeadingRef.current?.focus());
    }
  }, [sessionQuery.isError]);

  if (sessionQuery.isPending) {
    return (
      <main className="content-state" aria-busy="true">
        <h1 ref={stateHeadingRef} tabIndex={-1}>
          Checking topic access
        </h1>
      </main>
    );
  }
  if (sessionQuery.isError) {
    return (
      <main className="content-state" role="alert">
        <h1 ref={stateHeadingRef} tabIndex={-1}>
          Topic access unavailable
        </h1>
        <button type="button" onClick={() => void sessionQuery.refetch()}>
          Try again
        </button>
      </main>
    );
  }
  if (!sessionQuery.data.authenticated) {
    return <Navigate replace to="/login" />;
  }
  if (sessionQuery.data.status !== 'ACTIVE') {
    return (
      <Navigate
        replace
        to={sessionQuery.data.status === 'PENDING' ? '/pending' : '/access-unavailable'}
      />
    );
  }
  if (trackKey !== 'algorithms' || topicKey === undefined) {
    return <NotFoundPage />;
  }

  const contentAccess = { kind: 'learner', userId: sessionQuery.data.userId } as const;
  return topicKey === 'arrays-and-lists' ? (
    <ArraysAndListsPage contentAccess={contentAccess} />
  ) : (
    <ReadingOnlyTopicPage contentAccess={contentAccess} />
  );
}
