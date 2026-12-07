import { reactive } from 'vue'
import { UserManager, WebStorageStateStore, type User } from 'oidc-client-ts'
import { setApiBases, setTokenProvider } from './api'

export interface RuntimeConfig {
  issuer: string
  clientId: string
  apiBase: string
  idpBase: string
}

export const session = reactive({
  sub: '',
  name: '',
  roles: [] as string[],
  roleLabel: '',
  canOffboard: false,
})

let manager: UserManager | null = null

export function decodeToken(token: string): any {
  try {
    const part = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const json = decodeURIComponent(
      atob(part).split('').map((c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0')).join(''),
    )
    return JSON.parse(json)
  } catch {
    return {}
  }
}

export function rolesOf(claims: any): string[] {
  const roles = new Set<string>()
  for (const r of claims?.realm_access?.roles ?? []) roles.add(r)
  for (const r of claims?.resource_access?.['offboarding-be']?.roles ?? []) roles.add(r)
  return [...roles]
}

export function applyClaims(claims: any): void {
  session.sub = claims.sub ?? ''
  session.name = claims.preferred_username ?? claims.name ?? claims.sub ?? ''
  session.roles = rolesOf(claims)
  session.canOffboard = session.roles.includes('IATTR_M')
  session.roleLabel = ['IATTR_M', 'NOTARY'].find((r) => session.roles.includes(r)) ?? session.roles[0] ?? ''
}

export async function login(): Promise<void> {
  await manager?.signinRedirect({ state: { path: location.pathname + location.search } })
}

async function validUser(): Promise<User | null> {
  if (!manager) return null
  const user = await manager.getUser()
  if (!user || user.expired) return null
  return user
}

/** Starts the login when needed. Returns false when the page is being redirected. */
export async function initAuth(cfg: RuntimeConfig): Promise<boolean> {
  setApiBases(cfg)
  manager = new UserManager({
    authority: cfg.issuer,
    client_id: cfg.clientId,
    redirect_uri: `${location.origin}/`,
    response_type: 'code',
    scope: 'openid',
    userStore: new WebStorageStateStore({ store: window.sessionStorage }),
    automaticSilentRenew: false,
  })
  const p = new URLSearchParams(location.search)
  if (p.has('code') && p.has('state')) {
    const user = await manager.signinRedirectCallback()
    const path = (user.state as any)?.path
    history.replaceState({}, '', typeof path === 'string' && path.startsWith('/') ? path : '/')
  }
  const user = await validUser()
  if (!user) {
    await login()
    return false
  }
  applyClaims(decodeToken(user.access_token))
  setTokenProvider(async () => {
    const u = await validUser()
    if (!u) {
      await login()
      return null
    }
    return u.access_token
  })
  return true
}
