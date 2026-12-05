import { reactive } from 'vue'
import { UserManager, WebStorageStateStore, type User } from 'oidc-client-ts'

export interface AppConfig { issuer: string; clientId: string; apiBase: string; idpBase: string }

export const config: AppConfig = { issuer: '', clientId: '', apiBase: '/v1', idpBase: '/tier1/v2' }
export const session = reactive<{ user: User | null }>({ user: null })
let manager: UserManager

/** Runtime configuration from config.json, written at container start (E109). */
export async function loadConfig(): Promise<void> {
  const res = await fetch('/config.json', { cache: 'no-store' })
  Object.assign(config, await res.json())
  manager = new UserManager({
    authority: config.issuer,
    client_id: config.clientId,
    redirect_uri: window.location.origin + '/callback',
    post_logout_redirect_uri: window.location.origin + '/',
    response_type: 'code',
    scope: 'openid',
    automaticSilentRenew: true,
    userStore: new WebStorageStateStore({ store: window.sessionStorage }),
  })
  manager.events.addUserLoaded((u) => { session.user = u })
  manager.events.addUserUnloaded(() => { session.user = null })
}

export async function loadUser(): Promise<User | null> {
  let u = await manager.getUser()
  if (u && u.expired) {
    try { u = await manager.signinSilent() } catch { u = null }
  }
  session.user = u
  return u
}

export function login(returnTo: string): Promise<void> {
  return manager.signinRedirect({ state: returnTo })
}

export async function completeLogin(): Promise<string> {
  const u = await manager.signinRedirectCallback()
  session.user = u
  return typeof u.state === 'string' && u.state.startsWith('/') ? u.state : '/identity-provider/participants'
}

export function logout(): Promise<void> {
  return manager.signoutRedirect()
}

export function accessToken(): string | undefined {
  return session.user?.access_token
}

function claims(): Record<string, unknown> {
  const tok = accessToken()
  if (!tok) return {}
  try {
    const part = tok.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(decodeURIComponent(escape(atob(part))))
  } catch { return {} }
}

/** Realm roles of the token (AD-11). */
export function roles(): string[] {
  const ra = claims().realm_access as { roles?: unknown } | undefined
  return Array.isArray(ra?.roles) ? (ra!.roles as unknown[]).filter((r): r is string => typeof r === 'string') : []
}

/** Role IATTR_M: may off-board and use the credential actions. Every other user sees the read-only view (C20). */
export function isOperator(): boolean { return roles().includes('IATTR_M') }
export function subject(): string { return String(claims().sub ?? '') }
export function userName(): string {
  const c = claims()
  return String(c.preferred_username ?? c.name ?? c.sub ?? '')
}
export function shownRole(): string {
  const r = roles()
  return r.includes('IATTR_M') ? 'IATTR_M' : (r.find((x) => ['NOTARY', 'T1UAR_M', 'SD_PUBLISHER'].includes(x)) ?? '')
}
