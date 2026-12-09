import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { AuthService, RealmKind } from './auth.service';
import { landingGuard, roleGuard, startPageGuard } from './guards';

class FakeAuth {
  readonly authenticated = signal(false);
  readonly roles = signal<string[]>([]);
  readonly logins: { kind: RealmKind; path: string }[] = [];
  hasRole(r: string): boolean {
    return this.roles().includes(r);
  }
  async login(kind: RealmKind, path: string): Promise<void> {
    this.logins.push({ kind, path });
  }
}

describe('role based routing (D27)', () => {
  let auth: FakeAuth;
  const state = { url: '/onboarding/administration' } as RouterStateSnapshot;
  const route = {} as ActivatedRouteSnapshot;

  beforeEach(() => {
    auth = new FakeAuth();
    TestBed.configureTestingModule({ providers: [provideRouter([]), { provide: AuthService, useValue: auth }] });
  });

  function run<T>(fn: () => T): T {
    return TestBed.runInInjectionContext(fn);
  }
  function url(result: unknown): string {
    return TestBed.inject(Router).serializeUrl(result as UrlTree);
  }

  it('without a session starts the login in the realm of the page', () => {
    const res = run(() => roleGuard('NOTARY', 'management')(route, state));
    expect(res).toBe(false);
    expect(auth.logins).toEqual([{ kind: 'management', path: '/onboarding/administration' }]);
  });

  it('applicant pages log in to the onboarding realm', () => {
    run(() => roleGuard('APPLICANT', 'applicant')(route, { url: '/onboarding/application/onboarding-requests' } as RouterStateSnapshot));
    expect(auth.logins[0].kind).toBe('applicant');
  });

  it('with the role the page opens', () => {
    auth.authenticated.set(true);
    auth.roles.set(['NOTARY']);
    expect(run(() => roleGuard('NOTARY', 'management')(route, state))).toBe(true);
  });

  it('without the role the Access denied page is shown', () => {
    auth.authenticated.set(true);
    auth.roles.set(['T2IAA_M']);
    expect(url(run(() => roleGuard('NOTARY', 'management')(route, state)))).toBe('/access-denied');
  });

  it('APPLICANT cannot open the template pages', () => {
    auth.authenticated.set(true);
    auth.roles.set(['APPLICANT']);
    expect(url(run(() => roleGuard('T2IAA_M', 'management')(route, state)))).toBe('/access-denied');
  });

  it('landing sends each role to its page (D67)', () => {
    auth.authenticated.set(true);
    auth.roles.set(['APPLICANT']);
    expect(url(run(() => landingGuard(route, state)))).toBe('/onboarding/application/onboarding-requests');
    auth.roles.set(['NOTARY']);
    expect(url(run(() => landingGuard(route, state)))).toBe('/onboarding/administration');
    auth.roles.set(['T2IAA_M']);
    expect(url(run(() => landingGuard(route, state)))).toBe('/onboarding/administration/management/onboarding-procedures');
    auth.roles.set([]);
    expect(url(run(() => landingGuard(route, state)))).toBe('/access-denied');
  });

  it('landing without a session goes to the start page', () => {
    expect(url(run(() => landingGuard(route, state)))).toBe('/');
  });

  it('start page is public; with a session it forwards to the landing page', () => {
    expect(run(() => startPageGuard(route, state))).toBe(true);
    auth.authenticated.set(true);
    auth.roles.set(['APPLICANT']);
    expect(url(run(() => startPageGuard(route, state)))).toBe('/onboarding/application/onboarding-requests');
  });
});
