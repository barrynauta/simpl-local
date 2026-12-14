import { type Page, type Route, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

export const API = {
  applicant: 'http://mock.api/onboardingApplicantApi',
  management: 'http://mock.api/onboardingManagementApi',
  idp: 'http://mock.api/identityApplicantApi',
  sap: 'http://mock.api/sapApi',
} as const;

export type Persona = 'applicant' | 'eidasApplicant' | 'notary' | 'manager' | 'both' | 'other';

const PERSONAS: Record<Persona, { username: string; roles: string[]; idp?: string }> = {
  applicant: { username: 'applicant1', roles: ['APPLICANT'] },
  eidasApplicant: { username: 'eidas1', roles: ['APPLICANT'], idp: 'eidas' },
  notary: { username: 'notary1', roles: ['NOTARY'] },
  manager: { username: 'manager1', roles: ['T2IAA_M'] },
  both: { username: 'both1', roles: ['NOTARY', 'T2IAA_M'] },
  other: { username: 'other1', roles: [] },
};

export interface RecordedCall {
  readonly method: string;
  readonly url: URL;
  readonly body: unknown;
  readonly headers: Record<string, string>;
}

export interface MockAnswer {
  readonly status?: number;
  readonly json?: unknown;
  readonly body?: string;
  readonly contentType?: string;
  readonly delayMs?: number;
}

type Handler = (call: RecordedCall) => MockAnswer | Promise<MockAnswer>;

interface Entry {
  readonly method: string;
  readonly path: RegExp;
  readonly handler: Handler;
}

export function problem(status: number, type: string, title: string, detail?: string): MockAnswer {
  return {
    status,
    contentType: 'application/problem+json',
    json: { type: `urn:problem-type:simpl:${type}`, title, status, ...(detail ? { detail } : {}), instance: '/v1/x' },
  };
}

/** In-test backend: every call to http://mock.api is answered by a registered handler, else 404. */
export class MockBackend {
  readonly calls: RecordedCall[] = [];
  private readonly entries: Entry[] = [];

  constructor(private readonly page: Page) {}

  on(method: string, path: RegExp, handler: Handler | MockAnswer): this {
    const fn: Handler = typeof handler === 'function' ? handler : () => handler;
    this.entries.unshift({ method: method.toUpperCase(), path, handler: fn });
    return this;
  }

  callsTo(method: string, path: RegExp): RecordedCall[] {
    return this.calls.filter((c) => c.method === method.toUpperCase() && path.test(c.url.pathname));
  }

  async install(): Promise<void> {
    await this.page.route('http://mock.api/**', async (route: Route) => {
      const request = route.request();
      const url = new URL(request.url());
      let body: unknown = undefined;
      const raw = request.postData();
      if (raw) {
        try {
          body = JSON.parse(raw);
        } catch {
          body = raw;
        }
      }
      const call: RecordedCall = { method: request.method(), url, body, headers: request.headers() };
      if (request.method() === 'OPTIONS') {
        await route.fulfill({ status: 204, headers: corsHeaders() });
        return;
      }
      this.calls.push(call);
      const entry = this.entries.find((e) => e.method === call.method && e.path.test(url.pathname));
      const answer: MockAnswer = entry ? await entry.handler(call) : problem(404, 'notFound', 'Not Found', `No mock for ${call.method} ${url.pathname}`);
      if (answer.delayMs) {
        await new Promise((resolve) => setTimeout(resolve, answer.delayMs));
      }
      try {
        await route.fulfill({
          status: answer.status ?? 200,
          headers: corsHeaders(),
          contentType: answer.contentType ?? 'application/json',
          body: answer.json !== undefined ? JSON.stringify(answer.json) : (answer.body ?? ''),
        });
      } catch {
        // The page may have closed or the request was aborted by a timeout.
      }
    });
  }
}

function corsHeaders(): Record<string, string> {
  return {
    'access-control-allow-origin': '*',
    'access-control-allow-headers': '*',
    'access-control-allow-methods': 'GET,POST,PUT,PATCH,DELETE,OPTIONS',
  };
}

export interface SetupOptions {
  readonly persona?: Persona;
  readonly eidasEnabled?: boolean;
  readonly requestTimeoutMs?: number;
}

/** Serves /config.json with the test identity and mock API URLs, and installs the mock backend. */
export async function setup(page: Page, options: SetupOptions = {}): Promise<MockBackend> {
  const persona = PERSONAS[options.persona ?? 'applicant'];
  await page.route('**/config.json', async (route) => {
    await route.fulfill({
      contentType: 'application/json',
      body: JSON.stringify({
        eidasEnabled: options.eidasEnabled ?? true,
        keycloakUrl: 'http://mock.keycloak/auth',
        applicantRealm: 'onboarding',
        managementRealm: 'authority',
        keycloakClientId: 'frontend-cli',
        applicantApiUrl: API.applicant,
        managementApiUrl: API.management,
        idpApiUrl: API.idp,
        sapApiUrl: API.sap,
        uiBaseUrl: 'http://localhost',
        requestTimeoutMs: options.requestTimeoutMs ?? 10000,
        testAuth: { ...persona, token: `token-${persona.username}` },
      }),
    });
  });
  const mock = new MockBackend(page);
  await mock.install();
  return mock;
}

/** Runs axe (WCAG 2.1 A and AA) and expects no violations. */
export async function expectNoAxeViolations(page: Page): Promise<void> {
  const results = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']).analyze();
  const summary = results.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(' | ')}`);
  expect(summary).toEqual([]);
}
