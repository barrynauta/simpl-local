import { describe, expect, it, vi } from 'vitest'
import type Keycloak from 'keycloak-js'
import { KeycloakAuthProvider, authProvider, loadSettings, setAuthProvider } from '@/auth/auth'
import { createPinia, setActivePinia } from 'pinia'
import { useSessionStore } from '@/stores/session'
import { fakeAuth } from './setup'

function fakeKeycloak(overrides: Partial<Record<string, unknown>> = {}) {
  return {
    init: vi.fn(async () => true),
    updateToken: vi.fn(async () => true),
    login: vi.fn(async () => {}),
    logout: vi.fn(async () => {}),
    token: 'abc',
    tokenParsed: { realm_access: { roles: ['GA_SCHEMA_VIEWER'] }, preferred_username: 'ga-viewer' },
    ...overrides,
  } as unknown as Keycloak
}

describe('KeycloakAuthProvider', () => {
  it('starts a login-required session with PKCE S256', async () => {
    const keycloak = fakeKeycloak()
    const provider = new KeycloakAuthProvider(undefined, keycloak)
    expect(await provider.init()).toBe(true)
    expect(keycloak.init).toHaveBeenCalledWith({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    })
  })

  it('refreshes and returns the token, roles and user name', async () => {
    const keycloak = fakeKeycloak()
    const provider = new KeycloakAuthProvider(undefined, keycloak)
    expect(await provider.token()).toBe('abc')
    expect(keycloak.updateToken).toHaveBeenCalledWith(30)
    expect(provider.roles()).toEqual(['GA_SCHEMA_VIEWER'])
    expect(provider.username()).toBe('ga-viewer')
  })

  it('returns null when the session cannot be refreshed', async () => {
    const provider = new KeycloakAuthProvider(
      undefined,
      fakeKeycloak({ updateToken: vi.fn(async () => Promise.reject(new Error('expired'))) }),
    )
    expect(await provider.token()).toBeNull()
  })

  it('copes with a missing token', async () => {
    const provider = new KeycloakAuthProvider(
      undefined,
      fakeKeycloak({ token: undefined, tokenParsed: undefined }),
    )
    expect(await provider.token()).toBeNull()
    expect(provider.roles()).toEqual([])
    expect(provider.username()).toBe('')
  })

  it('logs in and out through Keycloak', async () => {
    const keycloak = fakeKeycloak()
    const provider = new KeycloakAuthProvider(undefined, keycloak)
    await provider.login()
    await provider.logout()
    expect(keycloak.login).toHaveBeenCalled()
    expect(keycloak.logout).toHaveBeenCalledWith({ redirectUri: window.location.origin + '/' })
  })

  it('creates a Keycloak provider by default', () => {
    setAuthProvider(undefined as never)
    expect(authProvider()).toBeInstanceOf(KeycloakAuthProvider)
    setAuthProvider(fakeAuth)
  })
})

describe('session store', () => {
  it('reads the roles of D27', async () => {
    setActivePinia(createPinia())
    const session = useSessionStore()
    fakeAuth.roleList = ['GA_SCHEMA_VIEWER']
    session.refresh()
    expect(session.isAdmin).toBe(false)
    expect(session.canRead).toBe(true)
    expect(session.username).toBe('ga-admin')
    fakeAuth.roleList = ['GA_SCHEMA_ADMIN']
    session.refresh()
    expect(session.isAdmin).toBe(true)
    await session.logout()
    expect(fakeAuth.logout).toHaveBeenCalled()
  })
})

describe('loadSettings', () => {
  const fallback = { url: 'http://kc.example', realm: 'r', clientId: 'c' }

  it('reads the runtime settings served at /config.json', async () => {
    const fetchFn = vi.fn(
      async () =>
        new Response(
          JSON.stringify({
            keycloakUrl: 'https://id.example',
            keycloakRealm: 'simpl',
            keycloakClientId: 'ui',
          }),
          { status: 200 },
        ),
    )
    const settings = await loadSettings(fetchFn as unknown as typeof fetch, fallback)
    expect(fetchFn).toHaveBeenCalledWith('/config.json', expect.anything())
    expect(settings).toEqual({ url: 'https://id.example', realm: 'simpl', clientId: 'ui' })
  })

  it('keeps the defaults for missing or empty values', async () => {
    const fetchFn = vi.fn(async () => new Response(JSON.stringify({ keycloakUrl: '' }), { status: 200 }))
    expect(await loadSettings(fetchFn as unknown as typeof fetch, fallback)).toEqual(fallback)
  })

  it('keeps the defaults when the file is missing', async () => {
    const fetchFn = vi.fn(async () => new Response('', { status: 404 }))
    expect(await loadSettings(fetchFn as unknown as typeof fetch, fallback)).toEqual(fallback)
  })

  it('keeps the defaults when the request fails', async () => {
    const fetchFn = vi.fn(async () => {
      throw new TypeError('network')
    })
    expect(await loadSettings(fetchFn as unknown as typeof fetch, fallback)).toEqual(fallback)
  })
})
