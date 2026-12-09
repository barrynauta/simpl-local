import { rolesOf } from './auth.service';
import { formatDateTime, t } from './texts';
import { getConfig, loadConfig } from './config';

describe('rolesOf', () => {
  it('reads realm roles and offboarding-be client roles', () => {
    expect(rolesOf({ realm_access: { roles: ['IATTR_M'] } })).toEqual(['IATTR_M']);
    expect(rolesOf({ resource_access: { 'offboarding-be': { roles: ['IATTR_M'] }, other: { roles: ['X'] } } })).toEqual(
      ['IATTR_M']
    );
    expect(
      rolesOf({ realm_access: { roles: ['A'] }, resource_access: { 'offboarding-be': { roles: ['A', 'B'] } } })
    ).toEqual(['A', 'B']);
    expect(rolesOf(undefined)).toEqual([]);
  });
});

describe('texts', () => {
  it('fills placeholders and shows a missing key as itself', () => {
    expect(t('offb.result.statusNow', { status: 'Active' })).toBe('Status now: Active');
    expect(t('no.such.key')).toBe('no.such.key');
    expect(t('offb.confirm.title', {})).toBe('Off-board ?');
  });
  it('formats dates', () => {
    expect(formatDateTime('')).toBe('');
    expect(formatDateTime('nonsense')).toBe('nonsense');
    expect(formatDateTime('2026-12-04T10:15:34Z')).toContain('2026');
  });
});

describe('config', () => {
  afterEach(() => jest.restoreAllMocks());
  it('reads config.json at start', async () => {
    global.fetch = jest
      .fn()
      .mockResolvedValue({ ok: true, json: async () => ({ realm: 'r', apiBase: '/x' }) }) as never;
    const c = await loadConfig();
    expect(c.realm).toBe('r');
    expect(getConfig().apiBase).toBe('/x');
    expect(getConfig().clientId).toBe('offboarding-ui');
  });
  it('fails when the file is missing', async () => {
    global.fetch = jest.fn().mockResolvedValue({ ok: false, status: 404 }) as never;
    await expect(loadConfig()).rejects.toThrow('404');
  });
});
