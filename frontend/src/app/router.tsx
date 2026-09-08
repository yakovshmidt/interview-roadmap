import { createBrowserRouter, type RouteObject } from 'react-router';

import { App } from '../app';
import { AccessUnavailablePage } from '../pages/access-unavailable-page';
import { AccountPage } from '../pages/account-page';
import { AdminUsersPage } from '../pages/admin-users-page';
import { ArraysAndListsPage } from '../pages/arrays-and-lists-page';
import { LoginErrorPage } from '../pages/login-error-page';
import { LoginPage } from '../pages/login-page';
import { LearnerTopicPage } from '../pages/learner-topic-page';
import { LandingPage } from '../pages/landing-page';
import { NotFoundPage } from '../pages/not-found-page';
import { ReadingOnlyTopicPage } from '../pages/reading-only-topic-page';
import { RouteLayout } from './route-layout';

export const appRoutes: RouteObject[] = [
  {
    Component: RouteLayout,
    children: [
      { index: true, Component: LandingPage },
      { path: 'roadmap', Component: App },
      { path: 'roadmap/:trackKey', Component: App },
      { path: 'login', Component: LoginPage },
      { path: 'login-error', Component: LoginErrorPage },
      { path: 'access-unavailable', Component: AccessUnavailablePage },
      { path: 'account', Component: AccountPage },
      { path: 'admin/users', Component: AdminUsersPage },
      { path: 'learn/:trackKey/topics/:topicKey', Component: LearnerTopicPage },
      { path: 'algorithms/arrays-and-lists', Component: ArraysAndListsPage },
      { path: 'algorithms/:topicKey', Component: ReadingOnlyTopicPage },
      { path: '*', Component: NotFoundPage },
    ],
  },
];

export const router = createBrowserRouter(appRoutes);
