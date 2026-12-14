import Keycloak from 'keycloak-js';

export interface AppConfig {
  issuer: string;
  clientId: string;
  apiUrl: string;
  idpTier1Url: string;
}

let config: AppConfig = { issuer: '', clientId: 'offboarding-ui', apiUrl: '/v1', idpTier1Url: '/tier1/v2' };
let keycloak: Keycloak | null = null;

export async function loadConfig(): Promise<AppConfig> {
  try {
    const res = await fetch('/config.json');
    config = (await res.json()) as AppConfig;
  } catch {
    // fall back to defaults (config.json is written at container start, E109).
  }
  return config;
}

export function getConfig(): AppConfig {
  return config;
}

export async function initKeycloak(): Promise<void> {
  // config.issuer is the full issuer (https://host/realms/simpl); keycloak-js wants the bare
  // server base url plus a separate realm, otherwise it doubles /realms/simpl.
  const baseUrl = new URL(config.issuer).origin;
  keycloak = new Keycloak({ url: baseUrl, realm: 'simpl', clientId: config.clientId });
  await keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
}

export function isAuthenticated(): boolean {
  return !!keycloak && !!keycloak.authenticated;
}

export function hasRole(role: string): boolean {
  return !!keycloak && (keycloak.hasRealmRole(role) || keycloak.hasResourceRole(role, 'offboarding-be'));
}

export function userId(): string {
  return keycloak?.tokenParsed?.sub ?? '';
}

export function userName(): string {
  return keycloak?.tokenParsed?.['preferred_username'] ?? '';
}

export function bearerToken(): string {
  return keycloak?.token ?? '';
}

export async function login(): Promise<void> {
  await keycloak?.login({ redirectUri: window.location.origin + '/identity-provider/participants' });
}

export async function logout(): Promise<void> {
  await keycloak?.logout({ redirectUri: window.location.origin });
}
