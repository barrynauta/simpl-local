import { flushPromises, mount } from '@vue/test-utils';
import { createMemoryHistory } from 'vue-router';
import { vi } from 'vitest';
import App from '../src/App.vue';
import { ADMIN_ROLE, setSession, VIEWER_ROLE, type Session } from '../src/auth';
import { installPlugins } from '../src/plugins';
import { createAppRouter } from '../src/router';

export type Handler = (url: string, init: RequestInit) => Response | Promise<Response>;

export interface FetchCall {
  url: string;
  init: RequestInit;
}

/** Replaces fetch; returns the list of calls. */
export function mockFetch(handler: Handler): FetchCall[] {
  const calls: FetchCall[] = [];
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string, init: RequestInit = {}) => {
      calls.push({ url, init });
      return handler(url, init);
    }),
  );
  return calls;
}

export function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': status >= 400 ? 'application/problem+json' : 'application/json' },
  });
}

export const HREF: Record<string, string> = {
  badRequest: 'https://www.belgif.be/specification/rest/api-guide/problems/badRequest.html',
  unauthorized: 'https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/401',
  forbidden: 'https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/403',
  notFound: 'https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/404',
  methodNotAllowed: 'https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/405',
  notAcceptable: 'https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/406',
  conflict: 'https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/409',
  unsupportedMediaType: 'https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/415',
  internalServerError: 'https://www.belgif.be/specification/rest/api-guide/problems/internalServerError.html',
};

export function problem(
  code: string,
  status: number,
  detail: string,
  title = 'ignored',
  namespace = 'simpl',
  issues?: unknown[],
): Response {
  return json(
    {
      type: `urn:problem-type:${namespace}:${code}`,
      href: HREF[code],
      title,
      status,
      detail,
      instance: 'urn:uuid:123e4567-e89b-12d3-a456-426614174000',
      ...(issues ? { issues } : {}),
    },
    status,
  );
}

export function fakeSession(roles: string[] = [ADMIN_ROLE]): Session & { login: ReturnType<typeof vi.fn> } {
  const value = {
    token: async () => 'test-token',
    roles: () => roles,
    username: () => 'ga-admin',
    login: vi.fn(),
    logout: vi.fn(),
  };
  setSession(value);
  return value;
}

export const viewerRoles = [VIEWER_ROLE];

/** Mounts the whole app at a path, with a memory router. */
export async function mountApp(path: string) {
  const router = createAppRouter(createMemoryHistory());
  await router.push(path);
  await router.isReady();
  const wrapper = mount(App, {
    attachTo: document.body,
    global: { plugins: [{ install: installPlugins }, router] },
  });
  await flushPromises();
  return { wrapper, router };
}

export function pageOf<T>(items: T[], extra: Record<string, unknown> = {}) {
  return {
    page: 1,
    totalPages: items.length === 0 ? 0 : 1,
    total: items.length,
    pageSize: 20,
    next: null,
    metadata: items,
    ...extra,
  };
}

export function ttlFile(name = 'schema.ttl'): File {
  return new File(['@prefix sh: <http://www.w3.org/ns/shacl#> .'], name, { type: 'text/turtle' });
}

export async function chooseFile(input: Element, file: File): Promise<void> {
  Object.defineProperty(input, 'files', { value: [file], configurable: true });
  input.dispatchEvent(new Event('change'));
  await flushPromises();
}
