/** The single error shape returned by the backend (PRD 14.10). */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
    readonly fieldErrors: Record<string, string> = {},
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

export interface Health {
  status: string;
}

export interface ApiClient {
  getHealth(): Promise<Health>;
}

export function createApiClient(baseUrl: string, fetchFn: typeof fetch = (...args) => fetch(...args)): ApiClient {
  const root = baseUrl.replace(/\/+$/, '');

  async function request<T>(path: string): Promise<T> {
    const response = await fetchFn(`${root}${path}`, { headers: { Accept: 'application/json' } });
    const body = await response.json().catch(() => null);
    if (!response.ok) {
      throw new ApiError(
        response.status,
        body?.code ?? 'UNKNOWN',
        body?.message ?? `Request failed with status ${response.status}`,
        body?.fieldErrors,
      );
    }
    return body as T;
  }

  return { getHealth: () => request<Health>('/actuator/health') };
}
