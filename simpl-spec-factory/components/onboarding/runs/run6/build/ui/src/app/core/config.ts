import { InjectionToken } from '@angular/core';

/**
 * Runtime configuration. Written at container start by docker-entrypoint.sh into
 * /assets/config.json from environment variables (decision D68), read before bootstrap.
 */
export interface AppConfig {
  eidasEnabled: boolean;
  keycloakUrl: string;
  keycloakRealm: string;
  keycloakManagementRealm: string;
  keycloakClientId: string;
  apiUrl: string;
  applicantApiPrefix: string;
  managementApiPrefix: string;
  identityApiPrefix: string;
  sapApiPrefix: string;
  requestTimeoutMs: number;
}

export const APP_CONFIG = new InjectionToken<AppConfig>('APP_CONFIG');

export const DEFAULT_CONFIG: AppConfig = {
  eidasEnabled: false,
  keycloakUrl: 'http://localhost:8396/auth',
  keycloakRealm: 'onboarding',
  keycloakManagementRealm: 'authority',
  keycloakClientId: 'frontend-cli',
  apiUrl: 'http://localhost:8396',
  applicantApiPrefix: '/onboardingApplicantApi',
  managementApiPrefix: '/onboardingManagementApi',
  identityApiPrefix: '/identityApplicantApi',
  sapApiPrefix: '/sapApi',
  requestTimeoutMs: 30000,
};

type RawConfig = Record<string, unknown>;

function str(raw: RawConfig, key: string, fallback: string): string {
  const v = raw[key];
  return typeof v === 'string' ? v : fallback;
}

function trimSlash(v: string): string {
  return v.replace(/\/+$/, '');
}

export function parseBoolean(v: unknown, fallback: boolean): boolean {
  if (typeof v === 'boolean') {
    return v;
  }
  if (typeof v === 'string') {
    const s = v.trim().toLowerCase();
    if (['true', '1', 'yes', 'on'].includes(s)) {
      return true;
    }
    if (['false', '0', 'no', 'off', ''].includes(s)) {
      return false;
    }
  }
  return fallback;
}

/** Normalises the raw JSON written by the entrypoint (keys are the environment variable names). */
export function normaliseConfig(raw: RawConfig): AppConfig {
  const d = DEFAULT_CONFIG;
  const timeout = Number(raw['REQUEST_TIMEOUT_MS']);
  return {
    eidasEnabled: parseBoolean(raw['EIDAS_ENABLED'], d.eidasEnabled),
    keycloakUrl: trimSlash(str(raw, 'KEYCLOAK_URL', d.keycloakUrl)),
    keycloakRealm: str(raw, 'KEYCLOAK_REALM', d.keycloakRealm),
    keycloakManagementRealm: str(raw, 'KEYCLOAK_MANAGEMENT_REALM', d.keycloakManagementRealm),
    keycloakClientId: str(raw, 'KEYCLOAK_CLIENT_ID', d.keycloakClientId),
    apiUrl: trimSlash(str(raw, 'API_URL', d.apiUrl)),
    applicantApiPrefix: trimSlash(str(raw, 'APPLICANT_API_PREFIX', d.applicantApiPrefix)),
    managementApiPrefix: trimSlash(str(raw, 'MANAGEMENT_API_PREFIX', d.managementApiPrefix)),
    identityApiPrefix: trimSlash(str(raw, 'IDENTITY_API_PREFIX', d.identityApiPrefix)),
    sapApiPrefix: trimSlash(str(raw, 'SAP_API_PREFIX', d.sapApiPrefix)),
    requestTimeoutMs: Number.isFinite(timeout) && timeout > 0 ? timeout : d.requestTimeoutMs,
  };
}

export async function loadRuntimeConfig(fetchFn: typeof fetch = fetch): Promise<AppConfig> {
  try {
    const res = await fetchFn('assets/config.json', { cache: 'no-store' });
    if (!res.ok) {
      return DEFAULT_CONFIG;
    }
    return normaliseConfig((await res.json()) as RawConfig);
  } catch {
    return DEFAULT_CONFIG;
  }
}

/** Base URLs of the generated API clients (plain concatenation, D68 and the eIDAS-off stack). */
export function apiBases(c: AppConfig) {
  return {
    applicantV1: `${c.apiUrl}${c.applicantApiPrefix}/v1`,
    applicantTier1: `${c.apiUrl}${c.applicantApiPrefix}/tier1/v2`,
    managementV1: `${c.apiUrl}${c.managementApiPrefix}/v1`,
    identityTier1: `${c.apiUrl}${c.identityApiPrefix}/tier1/v2`,
    sapTier1: `${c.apiUrl}${c.sapApiPrefix}/tier1/v2`,
  };
}
