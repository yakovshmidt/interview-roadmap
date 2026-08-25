import { QueryClientProvider } from '@tanstack/react-query';
import { Outlet } from 'react-router';

import { queryClient } from './query-client';
import { RouteFocus } from './route-focus';

export function RouteLayout() {
  return (
    <QueryClientProvider client={queryClient}>
      <RouteFocus />
      <Outlet />
    </QueryClientProvider>
  );
}
