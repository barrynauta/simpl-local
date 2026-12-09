import Keycloak from 'keycloak-js'
import type { UiConfig } from './config'

export const OPERATOR_ROLE = 'IATTR_M'
const IGNORED_ROLES = ['offline_access', 'uma_authorization']

export interface Session {
  token(): Promise<string | undefined>
  roles: string[]
  userId: string
  userName: string
  login(): void
}

let current: Session = {
  token: async () => undefined,
  roles: [],
  userId: '',
  userName: '',
  login: () => undefined,
}

export function session(): Session {
  return current
}

export function setSession(value: Session): void {
  current = value
}

export function isOperator(value: Session = current): boolean {
  return value.roles.includes(OPERATOR_ROLE)
}

/** The role shown in the user line: IATTR_M for an operator, else the first other role (for example NOTARY). */
export function displayRole(value: Session = current): string {
  if (isOperator(value)) return OPERATOR_ROLE
  return value.roles.find((role) => !IGNORED_ROLES.includes(role) && !role.startsWith('default-roles')) ?? ''
}

interface TokenClaims {
  sub?: string
  preferred_username?: string
  name?: string
  realm_access?: { roles?: string[] }
  resource_access?: Record<string, { roles?: string[] }>
}

/** Roles from realm_access.roles and resource_access['offboarding-be'].roles. */
export function rolesFromClaims(claims: TokenClaims | undefined): string[] {
  const roles = new Set<string>()
  for (const role of claims?.realm_access?.roles ?? []) roles.add(role)
  for (const role of claims?.resource_access?.['offboarding-be']?.roles ?? []) roles.add(role)
  return [...roles]
}

export function splitIssuer(issuer: string): { url: string; realm: string } {
  const match = issuer.replace(/\/+$/, '').match(/^(.*)\/realms\/([^/]+)$/)
  if (!match) throw new Error(`issuer ${issuer} does not name a realm`)
  return { url: match[1], realm: match[2] }
}

/** Keycloak login: authorization code with PKCE (S256), public client. */
export async function startKeycloak(cfg: UiConfig): Promise<Session> {
  const { url, realm } = splitIssuer(cfg.issuer)
  const keycloak = new Keycloak({ url, realm, clientId: cfg.clientId })
  await keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false })
  const claims = keycloak.tokenParsed as TokenClaims | undefined
  const value: Session = {
    async token() {
      try {
        await keycloak.updateToken(30)
      } catch {
        // an ended session answers 401, which the UI shows
      }
      return keycloak.token
    },
    roles: rolesFromClaims(claims),
    userId: claims?.sub ?? '',
    userName: claims?.preferred_username ?? claims?.name ?? claims?.sub ?? '',
    login() {
      keycloak.clearToken()
      void keycloak.login({ prompt: 'login' })
    },
  }
  setSession(value)
  return value
}
