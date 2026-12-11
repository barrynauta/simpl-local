import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting, TestRequest } from '@angular/common/http/testing';
import { provideZoneChangeDetection, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Routes } from '@angular/router';
import { AppConfig, APP_CONFIG, DEFAULT_CONFIG } from '../app/core/config';
import { AuthService, Realm } from '../app/core/auth.service';

export const API = 'http://api.test';

export const TEST_CONFIG: AppConfig = { ...DEFAULT_CONFIG, apiUrl: API };

export const APPLICANT_V1 = `${API}/onboardingApplicantApi/v1`;
export const APPLICANT_T1 = `${API}/onboardingApplicantApi/tier1/v2`;
export const MANAGEMENT_V1 = `${API}/onboardingManagementApi/v1`;
export const IDENTITY_T1 = `${API}/identityApplicantApi/tier1/v2`;
export const SAP_T1 = `${API}/sapApi/tier1/v2`;

export interface AuthStubOptions {
  eidasUser?: boolean;
  roles?: string[];
  realm?: Realm | null;
  authenticated?: boolean;
}

/** A stand-in for AuthService with fixed claims. */
export function authStub(o: AuthStubOptions = {}) {
  const roles = o.roles ?? [];
  return {
    activeRealm: signal<Realm | null>(o.realm ?? 'applicant'),
    isEidasUser: () => !!o.eidasUser,
    hasRole: (_r: Realm, role: string) => roles.includes(role),
    roles: () => roles,
    username: () => 'tester',
    isAuthenticated: () => o.authenticated ?? true,
    init: vi.fn(async () => o.authenticated ?? true),
    login: vi.fn(async () => undefined),
    logout: vi.fn(async () => undefined),
    token: vi.fn(async () => 'token'),
  };
}

export function configure(opts: { config?: Partial<AppConfig>; auth?: AuthStubOptions; routes?: Routes } = {}) {
  const auth = authStub(opts.auth);
  TestBed.configureTestingModule({
    providers: [
      provideZoneChangeDetection(),
      provideHttpClient(),
      provideHttpClientTesting(),
      provideRouter(opts.routes ?? []),
      { provide: APP_CONFIG, useValue: { ...TEST_CONFIG, ...(opts.config ?? {}) } },
      { provide: AuthService, useValue: auth },
    ],
  });
  return { auth, http: TestBed.inject(HttpTestingController) };
}

/** Lets pending promises run, then renders. */
export async function settle<T>(f: ComponentFixture<T>, rounds = 3): Promise<void> {
  for (let i = 0; i < rounds; i++) {
    f.detectChanges();
    await f.whenStable();
    await new Promise((r) => setTimeout(r, 0));
  }
  f.detectChanges();
}

export function problem(status: number, type: string, detail?: string, title?: string) {
  return {
    body: { type, status, ...(title ? { title } : {}), ...(detail ? { detail } : {}) },
    opts: { status, statusText: 'Error', headers: { 'Content-Type': 'application/problem+json' } },
  };
}

export function flushProblem(req: TestRequest, status: number, type: string, detail?: string): void {
  const p = problem(status, type, detail);
  req.flush(p.body, p.opts);
}

export function text(el: HTMLElement): string {
  return (el.textContent ?? '').replace(/\s+/g, ' ').trim();
}

export function byText<T extends HTMLElement = HTMLElement>(root: HTMLElement, selector: string, t: string): T | undefined {
  return [...root.querySelectorAll<T>(selector)].find((e) => text(e) === t || text(e).includes(t));
}

export function button(root: HTMLElement, label: string): HTMLButtonElement | undefined {
  return [...root.querySelectorAll<HTMLButtonElement>('button')].find(
    (b) => text(b) === label || b.getAttribute('aria-label') === label,
  );
}

/** Matches a request by method and URL path (ignoring the query). */
export function expectReq(http: HttpTestingController, method: string, url: string): TestRequest {
  return http.expectOne((r) => r.method === method && r.url === url, `${method} ${url}`);
}

export function makeRequest(over: Record<string, unknown> = {}) {
  return {
    id: 'r1',
    organization: 'Acme Corp',
    contactEmail: 'contact@acme.test',
    status: { value: 'IN_REVIEW', label: 'IN REVIEW' },
    participantType: { id: 'pt1', value: 'CONSUMER', label: 'Consumer' },
    applicant: { username: 'applicant1', email: 'applicant1@acme.test', firstName: 'Ann', lastName: 'Smith' },
    expirationTimeframe: 30,
    expirationTimeframeTimeUnit: 'DAY',
    creationTimestamp: '2026-12-01T10:00:00Z',
    updateTimestamp: '2026-12-02T10:00:00Z',
    lastStatusUpdateTimestamp: '2026-12-02T10:00:00Z',
    comments: [],
    identityAttributes: [],
    documents: [
      {
        id: 'd1',
        documentTemplate: { id: 't1', name: 'Statute', description: 'Company statute', mandatory: true, mimeType: { value: 'application/pdf' }, type: 'UPLOAD' },
        filename: 'statute.pdf',
        hasContent: true,
        ruleExecutions: [{ name: 'Presence', status: 'SUCCESS' }],
      },
    ],
    ...over,
  };
}

/** Captures files the UI saves through an anchor download (saveBlob). */
export function captureDownloads(): { blob: Blob; name: string }[] {
  const saved: { blob: Blob; name: string }[] = [];
  let last: Blob | null = null;
  Object.assign(URL, {
    createObjectURL: (b: Blob) => {
      last = b;
      return 'blob:test';
    },
    revokeObjectURL: () => undefined,
  });
  vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (this: HTMLAnchorElement) {
    if (this.download && last) {
      saved.push({ blob: last, name: this.download });
    }
  });
  return saved;
}
