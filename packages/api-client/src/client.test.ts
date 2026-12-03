import { describe, expect, it } from 'vitest';
import { ApiError, createApiClient } from './client';

const respond = (status: number, body: unknown) =>
  (async () => new Response(JSON.stringify(body), { status })) as typeof fetch;

describe('createApiClient', () => {
  it('calls the health endpoint without a double slash', async () => {
    let url = '';
    const client = createApiClient('http://api.test/', (async (input: string) => {
      url = input;
      return new Response('{"status":"UP"}');
    }) as typeof fetch);
    await expect(client.getHealth()).resolves.toEqual({ status: 'UP' });
    expect(url).toBe('http://api.test/actuator/health');
  });

  it('maps backend errors to ApiError', async () => {
    const client = createApiClient('http://api.test', respond(401, { code: 'UNAUTHORIZED', message: 'Sign in' }));
    await expect(client.getHealth()).rejects.toMatchObject({ status: 401, code: 'UNAUTHORIZED', message: 'Sign in' });
    await expect(client.getHealth()).rejects.toBeInstanceOf(ApiError);
  });
});
