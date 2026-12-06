import { describe, expect, it, vi } from 'vitest'
import { displayRole, userFromToken } from '../src/auth'
import { getConfig, loadConfig, setConfig } from '../src/config'
import { t } from '../src/texts'
import { credentialRules } from '../src/rules'
import { call, uuid } from '../src/api/http'
import { calls, login, mockFetch } from './helpers'

describe('auth helpers', () => {
  it('reads roles from realm_access.roles', () => {
    const u = userFromToken({ preferred_username: 'anna', sub: 's1', realm_access: { roles: ['offline_access', 'IATTR_M'] } })
    expect(u.userName).toBe('anna')
    expect(u.roles).toContain('IATTR_M')
    expect(displayRole(u.roles)).toBe('IATTR_M')
    expect(displayRole(['NOTARY', 'offline_access'])).toBe('NOTARY')
    expect(displayRole(['default-roles-simpl', 'OTHER'])).toBe('OTHER')
    expect(displayRole([])).toBe('')
    expect(userFromToken(undefined).roles).toEqual([])
  })
})

describe('config', () => {
  it('uses the defaults and reads /config.json', async () => {
    setConfig({})
    expect(getConfig()).toEqual({ keycloakUrl: 'http://localhost:8483', realm: 'simpl', clientId: 'offboarding-ui', apiBase: '/v1', idpBase: '/tier1/v2' })
    const f = vi.fn(async () => new Response(JSON.stringify({ keycloakUrl: 'http://kc', realm: 'r' }), { status: 200 }))
    const c = await loadConfig(f as unknown as typeof fetch)
    expect(c.keycloakUrl).toBe('http://kc')
    expect(c.apiBase).toBe('/v1')
    const bad = vi.fn(async () => {
      throw new Error('x')
    })
    expect((await loadConfig(bad as unknown as typeof fetch)).realm).toBe('simpl')
  })
})

describe('texts and rules', () => {
  it('fills placeholders and returns the key for a missing text', () => {
    expect(t('app.user', { userName: 'a', role: 'IATTR_M' })).toBe('a (IATTR_M)')
    expect(t('nope')).toBe('nope')
    expect(t('offb.confirm.title')).toContain('{organization}')
  })
  it('hides credential actions from read-only users', () => {
    const r = credentialRules('ACTIVE', { status: 'VALID' }, false)
    expect([r.revoke.show, r.suspend.show, r.reactivate.show, r.renew.show]).toEqual([false, false, false, false])
  })
  it('follows the status for the others', () => {
    const o = credentialRules('OFFBOARDING', { status: 'SUSPENDED' }, true)
    expect(o.revoke.disabled).toBe(false)
    expect(o.suspend.reason).toBe(t('participants.action.disabled.offboarding'))
    const d = credentialRules('OFFBOARDED', { status: 'REVOKED' }, true)
    expect(d.revoke.reason).toBe(t('participants.action.disabled.offboarded'))
    expect(d.renew.disabled).toBe(true)
    expect(credentialRules('ACTIVE', { status: 'SUSPENDED' }, true).reactivate.show).toBe(true)
  })
})

describe('http layer', () => {
  it('sends the bearer token, accept and a correlation id', async () => {
    login()
    mockFetch(() => ({ status: 200, body: { ok: true } }))
    await call('api', '/x', { query: { a: ['1', '2'], b: 3, c: undefined } })
    expect(calls[0].url).toBe('/v1/x?a=1&a=2&b=3')
    expect(calls[0].headers.Authorization).toBe('Bearer tok')
    expect(calls[0].headers.Accept).toBe('application/json')
    expect(calls[0].headers['X-Correlation-Id']).toMatch(/^[0-9a-f-]{36}$/)
    expect(uuid()).toMatch(/^[0-9a-f-]{36}$/)
  })
})
