import Keycloak from 'keycloak-js'

export interface Config {
  keycloakUrl: string
  realm: string
  clientId: string
  apiBase: string
  idpBase: string
  requestTimeoutMs: number
}

export const session = {
  config: null as Config | null,
  keycloak: null as Keycloak | null,
  userId: '',
  userName: '',
  roles: [] as string[],
}

export function isOperator(): boolean {
  return session.roles.includes('IATTR_M')
}

/** Login with the authorization code flow and PKCE (E109). */
export async function login(config: Config): Promise<void> {
  session.config = config
  const kc = new Keycloak({ url: config.keycloakUrl, realm: config.realm, clientId: config.clientId })
  await kc.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false })
  session.keycloak = kc
  const parsed = (kc.tokenParsed ?? {}) as Record<string, unknown>
  session.userId = String(parsed.sub ?? '')
  session.userName = String(parsed.preferred_username ?? parsed.sub ?? '')
  const realmAccess = parsed.realm_access as { roles?: string[] } | undefined
  session.roles = realmAccess?.roles ?? []
}

export async function token(): Promise<string | undefined> {
  const kc = session.keycloak
  if (!kc) return undefined
  try {
    await kc.updateToken(30)
  } catch {
    return kc.token
  }
  return kc.token
}

export function relogin(): void {
  session.keycloak?.login()
}
