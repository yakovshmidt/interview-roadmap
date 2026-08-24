import { createBrowserRouter, type RouteObject } from 'react-router';

import { App } from '../app';
import { ArraysAndListsPage } from '../pages/arrays-and-lists-page';
import { NotFoundPage } from '../pages/not-found-page';
import { RouteLayout } from './route-layout';

export const appRoutes: RouteObject[] = [
  {
    Component: RouteLayout,
    children: [
      { index: true, Component: App },
      { path: 'algorithms/arrays-and-lists', Component: ArraysAndListsPage },
      { path: '*', Component: NotFoundPage },
    ],
  },
];

export const router = createBrowserRouter(appRoutes);
