import { errorMessage } from '@abhikitchen/api-client';
import type { ReactNode } from 'react';
import { ErrorState, Loading } from './states';

interface Result<T> {
  data: T | undefined;
  error: unknown;
  refetch(): unknown;
}

/** Loading and error states for a screen that cannot show anything without its data (PRD 15.5). */
export function QueryView<T>({ query, children }: { query: Result<T>; children(data: T): ReactNode }) {
  if (query.data !== undefined) return <>{children(query.data)}</>;
  if (query.error) return <ErrorState message={errorMessage(query.error)} onRetry={() => void query.refetch()} />;
  return <Loading />;
}
