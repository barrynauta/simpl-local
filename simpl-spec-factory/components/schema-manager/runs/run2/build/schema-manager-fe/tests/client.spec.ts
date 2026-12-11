import { describe, expect, it } from 'vitest';
import { ApiError, request } from '../src/api/client';
import { formErrorMessage } from '../src/api/messages';
import { setConfig } from '../src/config';
import { fakeSession, json, mockFetch, problem } from './helpers';

describe('API client', () => {
  it('sends the bearer token and the Accept header to the API base', async () => {
    fakeSession();
    const calls = mockFetch(() => json({ ok: true }));
    await request('/schemas');
    expect(calls[0].url).toBe('/v1/schemas');
    const headers = calls[0].init.headers as Record<string, string>;
    expect(headers.Authorization).toBe('Bearer test-token');
    expect(headers.Accept).toBe('application/json');
  });

  it('sends no Authorization header without a session', async () => {
    const calls = mockFetch(() => json({}));
    await request('/schemas', { contentType: 'application/json', method: 'PATCH', body: '{}' });
    const headers = calls[0].init.headers as Record<string, string>;
    expect(headers.Authorization).toBeUndefined();
    expect(headers['Content-Type']).toBe('application/json');
  });

  it('reports a dependency that is down as a network error', async () => {
    mockFetch(() => {
      throw new TypeError('Failed to fetch');
    });
    const error = await request('/schemas').catch((e: unknown) => e);
    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).kind).toBe('network');
    expect(formErrorMessage(error, 'create')).toEqual({
      summary: 'Service unavailable',
      lines: ['The Schema Manager cannot be reached. Please try again later.'],
    });
  });

  it('reports a slow answer as a timeout', async () => {
    setConfig({ requestTimeoutMs: 20 });
    mockFetch(
      (_url, init) =>
        new Promise<Response>((_resolve, reject) => {
          init.signal?.addEventListener('abort', () => reject(new DOMException('aborted', 'AbortError')));
        }),
    );
    const error = (await request('/schemas').catch((e: unknown) => e)) as ApiError;
    expect(error.kind).toBe('timeout');
    expect(formErrorMessage(error, 'version')).toEqual({
      summary: 'Request timed out',
      lines: ['The Schema Manager did not answer in time. Please try again later.'],
    });
  });

  it('turns a 5xx into a problem error', async () => {
    mockFetch(() => problem('internalServerError', 500, 'Internal Server Error'));
    const error = (await request('/schemas').catch((e: unknown) => e)) as ApiError;
    expect(error.kind).toBe('problem');
    expect(error.status).toBe(500);
    expect(error.problem?.code).toBe('internalServerError');
  });

  it('handles a 502 from the proxy without a JSON body', async () => {
    mockFetch(() => new Response('<html>Bad Gateway</html>', { status: 502 }));
    const error = (await request('/schemas').catch((e: unknown) => e)) as ApiError;
    expect(error.problem?.code).toBe('internalServerError');
    expect(error.problem?.detail).toBe('');
    expect(error.status).toBe(502);
  });

  it('sends the user to the login page on 401 (expired session)', async () => {
    const session = fakeSession();
    mockFetch(() => problem('unauthorized', 401, 'Invalid or expired token'));
    const error = (await request('/schemas').catch((e: unknown) => e)) as ApiError;
    expect(error.kind).toBe('unauthorized');
    expect(session.login).toHaveBeenCalledOnce();
  });
});
