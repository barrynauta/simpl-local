import { idpFromClaims, rolesFromClaims, usernameFromClaims } from './token-claims';
import { realmForPath } from './realm';

describe('rolesFromClaims', () => {
  it('reads client-roles as a list', () => {
    expect(rolesFromClaims({ 'client-roles': ['NOTARY', 'NOTARY', 3] })).toEqual(['NOTARY']);
  });
  it('reads client-roles as a map of client to list', () => {
    expect(rolesFromClaims({ 'client-roles': { a: ['NOTARY'], b: ['T2IAA_M'] } })).toEqual(['NOTARY', 'T2IAA_M']);
  });
  it('falls back to realm_access.roles', () => {
    expect(rolesFromClaims({ realm_access: { roles: ['APPLICANT'] } })).toEqual(['APPLICANT']);
  });
  it('gives no roles without claims', () => {
    expect(rolesFromClaims(undefined)).toEqual([]);
    expect(rolesFromClaims({})).toEqual([]);
  });
  it('reads username and idp', () => {
    expect(usernameFromClaims({ preferred_username: 'u' })).toBe('u');
    expect(usernameFromClaims({})).toBe('');
    expect(idpFromClaims({ idp: 'eidas' })).toBe('eidas');
    expect(idpFromClaims({ idp: 1 })).toBeUndefined();
  });
});

describe('realmForPath', () => {
  it('keeps the info page public', () => {
    expect(realmForPath('/onboarding/application/info')).toBeNull();
    expect(realmForPath('/')).toBeNull();
    expect(realmForPath('/access-denied')).toBeNull();
  });
  it('maps applicant pages to the applicant realm', () => {
    expect(realmForPath('/onboarding/application/onboarding-requests?page=1')).toBe('applicant');
  });
  it('maps administration and identity-provider pages to the management realm', () => {
    expect(realmForPath('/onboarding/administration')).toBe('management');
    expect(realmForPath('/onboarding/administration/abc')).toBe('management');
    expect(realmForPath('/identity-provider/onboarding-requests')).toBe('management');
    expect(realmForPath('/onboarding/administrationx')).toBeNull();
  });
});
