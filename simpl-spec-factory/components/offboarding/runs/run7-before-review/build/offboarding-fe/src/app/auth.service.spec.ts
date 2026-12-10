import { TestBed } from '@angular/core/testing';
import { AuthService, SESSION, rolesOf } from './auth.service';
import { session } from './testing';

function make(s = session()) {
  TestBed.configureTestingModule({ providers: [{ provide: SESSION, useValue: s }] });
  return TestBed.inject(AuthService);
}

describe('roles and session', () => {
  it('reads IATTR_M from the realm roles', () => {
    expect(make(session(['IATTR_M'])).isOperator()).toBe(true);
  });
  it('reads IATTR_M from the client roles of offboarding-be (E114)', () => {
    const s = session([], { resource_access: { 'offboarding-be': { roles: ['IATTR_M'] } } });
    expect(make(s).isOperator()).toBe(true);
  });
  it('does not take roles of another client', () => {
    expect(rolesOf({ resource_access: { other: { roles: ['IATTR_M'] } } })).toEqual([]);
  });
  it('treats NOTARY and others without IATTR_M as read-only (U23)', () => {
    expect(make(session(['NOTARY'])).isOperator()).toBe(false);
  });
  it('survives a token without claims', () => {
    expect(rolesOf(undefined)).toEqual([]);
    expect(rolesOf({ realm_access: { roles: 'x' } })).toEqual([]);
  });
  it('names the user and the role for the header', () => {
    const auth = make(session(['offline_access', 'NOTARY']));
    expect(auth.userName()).toBe('operator2');
    expect(auth.roleLabel()).toBe('NOTARY');
    expect(auth.subject()).toBe('user-op2');
  });
  it('shows IATTR_M first, and the plain roles when none is known', () => {
    expect(make(session(['NOTARY', 'IATTR_M'])).roleLabel()).toBe('IATTR_M');
    TestBed.resetTestingModule();
    expect(make(session(['offline_access', 'custom'])).roleLabel()).toBe('custom');
  });
  it('falls back to the name or the subject when there is no user name', () => {
    const s = session();
    s.tokenParsed = { sub: 'abc' };
    expect(make(s).userName()).toBe('abc');
  });
  it('returns the refreshed token, or the old one when the refresh fails', async () => {
    const s = session();
    const auth = make(s);
    expect(await auth.freshToken()).toBe('tok');
    s.updateToken = () => Promise.reject(new Error('expired'));
    expect(await auth.freshToken()).toBe('tok');
  });
  it('goes to the Keycloak login and comes back to this page (D129)', async () => {
    const s = session();
    await make(s).login();
    expect(s.login).toHaveBeenCalledWith({ redirectUri: window.location.href });
  });
  it('exposes the token', () => {
    expect(make().token).toBe('tok');
  });
});
