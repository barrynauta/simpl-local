import Keycloak from 'keycloak-js'

/** Login through Keycloak, realm 'simpl', public client 'onboarding-fe', authorization code flow with PKCE (D26, E1). */
export const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8393',
  realm: 'simpl',
  clientId: 'onboarding-fe',
})

export async function initAuth(): Promise<void> {
  await keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false })
  setInterval(() => {
    keycloak.updateToken(60).catch(() => keycloak.login())
  }, 30000)
}

export function roles(): string[] {
  const parsed = keycloak.tokenParsed as { realm_access?: { roles?: string[] } } | undefined
  return parsed?.realm_access?.roles ?? []
}

export function hasRole(role: string): boolean {
  return roles().includes(role)
}

export function username(): string {
  return (keycloak.tokenParsed as { preferred_username?: string } | undefined)?.preferred_username ?? ''
}

export function authProvider(): string {
  return (keycloak.tokenParsed as { authProvider?: string } | undefined)?.authProvider ?? 'SIMPL_AUTH'
}
