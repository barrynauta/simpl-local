import { describe, expect, it, vi } from 'vitest'
import { displayRole, isOperator, rolesFromClaims, splitIssuer } from '../src/lib/auth'
import { config, loadConfig } from '../src/lib/config'

describe('login and roles', () => {
  it('reads IATTR_M from realm_access or resource_access[offboarding-be]', () => {
    expect(rolesFromClaims({ realm_access: { roles: ['IATTR_M'] } })).toEqual(['IATTR_M'])
    expect(rolesFromClaims({ resource_access: { 'offboarding-be': { roles: ['IATTR_M'] } } })).toEqual(['IATTR_M'])
    expect(rolesFromClaims(undefined)).toEqual([])
    const base = { token: async () => 't', userId: 'u', userName: 'n', login: () => undefined }
    expect(isOperator({ ...base, roles: ['IATTR_M', 'NOTARY'] })).toBe(true)
    expect(displayRole({ ...base, roles: ['offline_access', 'default-roles-simpl', 'NOTARY'] })).toBe('NOTARY')
    expect(displayRole({ ...base, roles: [] })).toBe('')
  })
  it('splits the issuer into Keycloak url and realm', () => {
    expect(splitIssuer('http://localhost:8483/realms/simpl')).toEqual({ url: 'http://localhost:8483', realm: 'simpl' })
    expect(() => splitIssuer('http://localhost:8483')).toThrow()
  })
  it('reads /config.json at start and keeps defaults when it is missing', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response(JSON.stringify({ issuer: 'http://kc/realms/simpl', clientId: 'offboarding-ui', apiBase: '/v1', idpBase: '/tier1/v2' }))))
    expect((await loadConfig()).issuer).toBe('http://kc/realms/simpl')
    vi.stubGlobal('fetch', vi.fn(async () => { throw new TypeError('down') }))
    expect((await loadConfig()).issuer).toBe('http://kc/realms/simpl')
    expect(config().apiBase).toBe('/v1')
    vi.unstubAllGlobals()
  })
})
