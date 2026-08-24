import { Outlet } from 'react-router';

import { RouteFocus } from './route-focus';

export function RouteLayout() {
  return (
    <>
      <RouteFocus />
      <Outlet />
    </>
  );
}
