import Keycloak from 'keycloak-js'
import type { AppConfig } from './config'

export interface AuthUser {
  userName: string
  roles: string[]
  ids: string[]
}

export interface Auth {
  token(): Promise<string>
  login(): void
  user: AuthUser
}

const NOISE = ['offline_access', 'uma_authorization']

export function userFromToken(parsed: Record<string, unknown> | undefined): AuthUser {
  const p = parsed ?? {}
  const realm = (p.realm_access as { roles?: string[] } | undefined)?.roles ?? []
  const userName = String(p.preferred_username ?? p.name ?? p.email ?? p.sub ?? '')
  const ids = [p.sub, p.preferred_username, p.email, p.name].filter((x): x is string => typeof x === 'string')
  return { userName, roles: realm, ids }
}

export function displayRole(roles: string[]): string {
  if (roles.includes('IATTR_M')) return 'IATTR_M'
  if (roles.includes('NOTARY')) return 'NOTARY'
  const other = roles.filter((r) => !NOISE.includes(r) && !r.startsWith('default-roles-'))
  return other[0] ?? roles[0] ?? ''
}

export async function initAuth(cfg: AppConfig): Promise<Auth> {
  const kc = new Keycloak({ url: cfg.keycloakUrl, realm: cfg.realm, clientId: cfg.clientId })
  await kc.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false })
  const auth: Auth = {
    user: userFromToken(kc.tokenParsed as Record<string, unknown> | undefined),
    async token() {
      try {
        await kc.updateToken(30)
      } catch {
        void kc.login()
      }
      auth.user = userFromToken(kc.tokenParsed as Record<string, unknown> | undefined)
      return kc.token ?? ''
    },
    login() {
      void kc.login()
    },
  }
  return auth
}
