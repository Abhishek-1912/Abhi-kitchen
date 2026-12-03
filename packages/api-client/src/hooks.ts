import { useQuery } from '@tanstack/react-query';
import type { ApiClient } from './client';

export function useHealth(client: ApiClient) {
  return useQuery({ queryKey: ['health'], queryFn: () => client.getHealth(), refetchInterval: 10_000, retry: false });
}
