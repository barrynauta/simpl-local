import Keycloak from 'keycloak-js'

/** Roles of the Schema Manager (D27), read from realm_access.roles (D39). */
export const ADMIN_ROLE = 'GA_SCHEMA_ADMIN'
export const VIEWER_ROLE = 'GA_SCHEMA_VIEWER'

/** What the UI needs from the identity provider; replaced by a fake in tests. */
export interface AuthProvider {
  /** Starts the session: redirects to the login page when there is none. */
  init(): Promise<boolean>
  /** A valid access token, refreshed when it is about to expire; null when the session is gone. */
  token(): Promise<string | null>
  roles(): string[]
  username(): string
  login(): Promise<void>
  logout(): Promise<void>
}

export interface KeycloakSettings {
  url: string
  realm: string
  clientId: string
}

export const defaultSettings: KeycloakSettings = {
  url: import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8293',
  realm: import.meta.env.VITE_KEYCLOAK_REALM ?? 'simpl',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID ?? 'schema-manager-ui',
}

/**
 * Reads the runtime settings the container serves at /config.json (filled from its environment).
 * Falls back to the build-time defaults when the file is missing or incomplete.
 */
export async function loadSettings(
  fetchFn: typeof fetch = fetch,
  fallback: KeycloakSettings = defaultSettings,
): Promise<KeycloakSettings> {
  try {
    const response = await fetchFn('/config.json', { headers: { Accept: 'application/json' } })
    if (!response.ok) {
      return fallback
    }
    const body = (await response.json()) as Record<string, unknown>
    const pick = (key: string, value: string): string =>
      typeof body[key] === 'string' && body[key] !== '' ? (body[key] as string) : value
    return {
      url: pick('keycloakUrl', fallback.url),
      realm: pick('keycloakRealm', fallback.realm),
      clientId: pick('keycloakClientId', fallback.clientId),
    }
  } catch {
    return fallback
  }
}

/** Login with Keycloak: authorization code flow with PKCE (S256), public client. */
export class KeycloakAuthProvider implements AuthProvider {
  private readonly keycloak: Keycloak

  constructor(settings: KeycloakSettings = defaultSettings, keycloak?: Keycloak) {
    this.keycloak = keycloak ?? new Keycloak(settings)
  }

  init(): Promise<boolean> {
    return this.keycloak.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    })
  }

  async token(): Promise<string | null> {
    try {
      await this.keycloak.updateToken(30)
      return this.keycloak.token ?? null
    } catch {
      return null
    }
  }

  roles(): string[] {
    return this.keycloak.tokenParsed?.realm_access?.roles ?? []
  }

  username(): string {
    const parsed = this.keycloak.tokenParsed as { preferred_username?: string } | undefined
    return parsed?.preferred_username ?? ''
  }

  async login(): Promise<void> {
    await this.keycloak.login({ redirectUri: window.location.href })
  }

  async logout(): Promise<void> {
    await this.keycloak.logout({ redirectUri: window.location.origin + '/' })
  }
}

let provider: AuthProvider | null = null

export function setAuthProvider(next: AuthProvider): void {
  provider = next
}

export function authProvider(): AuthProvider {
  if (!provider) {
    provider = new KeycloakAuthProvider()
  }
  return provider
}
