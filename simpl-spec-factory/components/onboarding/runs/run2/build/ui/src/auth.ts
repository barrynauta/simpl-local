import Keycloak from 'keycloak-js'
import { reactive } from 'vue'
import { config } from './config'

// Keycloak login with the public client onboarding-fe and PKCE (E1, D3, D66).
export const keycloak = new Keycloak({
  url: config.keycloakUrl,
  realm: config.keycloakRealm,
  clientId: config.keycloakClientId,
})

export const session = reactive({
  ready: false,
  authenticated: false,
  username: '',
  name: '',
  email: '',
  authProvider: 'SIMPL_AUTH',
  roles: [] as string[],
})

const NON_SIMPL = ['offline_access', 'uma_authorization']

function refreshSession() {
  const t = keycloak.tokenParsed as Record<string, unknown> | undefined
  session.authenticated = !!keycloak.authenticated
  if (!t) return
  session.username = String(t.preferred_username ?? '')
  session.name = [t.given_name, t.family_name].filter(Boolean).join(' ')
  session.email = String(t.email ?? '')
  session.authProvider = String(t.authProvider ?? 'SIMPL_AUTH').toUpperCase()
  const realm = (t.realm_access as { roles?: string[] } | undefined)?.roles ?? []
  session.roles = realm.filter((r) => !NON_SIMPL.includes(r) && !r.startsWith('default-roles-'))
}

export async function initAuth() {
  try {
    await keycloak.init({ pkceMethod: 'S256', checkLoginIframe: false, responseMode: 'fragment' })
  } catch {
    // Keycloak unreachable: the public page still shows; protected pages retry the login.
  }
  refreshSession()
  keycloak.onAuthSuccess = refreshSession
  keycloak.onAuthRefreshSuccess = refreshSession
  keycloak.onTokenExpired = () => {
    keycloak.updateToken(30).catch(() => login())
  }
  session.ready = true
}

export function login(path?: string) {
  const target = path ?? window.location.pathname + window.location.search
  return keycloak.login({ redirectUri: window.location.origin + target })
}

export function logout() {
  return keycloak.logout({ redirectUri: window.location.origin + '/' })
}

/** Forces a new token after the server changed the caller's roles (APPLICANT assigned at creation, D14). */
export async function refreshRoles() {
  try {
    await keycloak.updateToken(-1)
    refreshSession()
  } catch {
    /* keep the old token */
  }
}

export async function token(): Promise<string | undefined> {
  if (!keycloak.authenticated) return undefined
  try {
    await keycloak.updateToken(20)
  } catch {
    await login()
  }
  return keycloak.token
}

export const hasRole = (r: string) => session.roles.includes(r)
export const isNotary = () => hasRole('NOTARY')
export const isManager = () => hasRole('T2IAA_M')
/** A person who may act as applicant: APPLICANT, or no Simpl role at all (D14). */
export const isApplicantLike = () => hasRole('APPLICANT') || session.roles.length === 0
