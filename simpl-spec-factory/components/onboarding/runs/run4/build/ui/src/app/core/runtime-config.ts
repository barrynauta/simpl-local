import { InjectionToken } from '@angular/core';

/**
 * Runtime configuration (decision D68): written by the container at start from environment
 * variables into /runtime-config.json and read before Angular bootstraps. One image serves
 * every environment.
 */
export interface RuntimeConfig {
  eidasEnabled: boolean;
  keycloakUrl: string;
  keycloakRealm: string;
  keycloakManagementRealm: string;
  keycloakClientId: string;
  apiUrl: string;
  apiApplicantPrefix: string;
  apiManagementPrefix: string;
  idpApiUrl: string;
  /** Milliseconds before an API call is abandoned and the "service unavailable" text is shown. */
  requestTimeoutMs: number;
}

export const DEFAULT_CONFIG: RuntimeConfig = {
  eidasEnabled: false,
  keycloakUrl: 'http://localhost:8396/auth',
  keycloakRealm: 'onboarding',
  keycloakManagementRealm: 'authority',
  keycloakClientId: 'frontend-cli',
  apiUrl: 'http://localhost:8396',
  apiApplicantPrefix: '/onboardingApplicantApi',
  apiManagementPrefix: '/onboardingManagementApi',
  idpApiUrl: 'http://localhost:8396/identityApplicantApi',
  requestTimeoutMs: 30000,
};

export const RUNTIME_CONFIG = new InjectionToken<RuntimeConfig>('RUNTIME_CONFIG');

function asBool(v: unknown, fallback: boolean): boolean {
  if (typeof v === 'boolean') return v;
  if (typeof v === 'string') {
    const s = v.trim().toLowerCase();
    if (s === 'true' || s === '1' || s === 'yes') return true;
    if (s === 'false' || s === '0' || s === 'no' || s === '') return false;
  }
  return fallback;
}

function asString(v: unknown, fallback: string, allowEmpty = false): string {
  if (typeof v !== 'string') return fallback;
  if (v === '' && !allowEmpty) return fallback;
  return v;
}

function trimSlash(s: string): string {
  return s.replace(/\/+$/, '');
}

/** Merges a raw (possibly partial or malformed) config object over the defaults. */
export function normaliseConfig(raw: unknown): RuntimeConfig {
  const r = (raw && typeof raw === 'object' ? raw : {}) as Record<string, unknown>;
  const timeout = Number(r['requestTimeoutMs']);
  return {
    eidasEnabled: asBool(r['eidasEnabled'], DEFAULT_CONFIG.eidasEnabled),
    keycloakUrl: trimSlash(asString(r['keycloakUrl'], DEFAULT_CONFIG.keycloakUrl)),
    keycloakRealm: asString(r['keycloakRealm'], DEFAULT_CONFIG.keycloakRealm),
    keycloakManagementRealm: asString(r['keycloakManagementRealm'], DEFAULT_CONFIG.keycloakManagementRealm),
    keycloakClientId: asString(r['keycloakClientId'], DEFAULT_CONFIG.keycloakClientId),
    apiUrl: trimSlash(asString(r['apiUrl'], DEFAULT_CONFIG.apiUrl)),
    // Both prefixes may be set to the empty string (backend called directly, D68 second UI).
    apiApplicantPrefix: trimSlash(asString(r['apiApplicantPrefix'], DEFAULT_CONFIG.apiApplicantPrefix, true)),
    apiManagementPrefix: trimSlash(asString(r['apiManagementPrefix'], DEFAULT_CONFIG.apiManagementPrefix, true)),
    idpApiUrl: trimSlash(asString(r['idpApiUrl'], DEFAULT_CONFIG.idpApiUrl)),
    requestTimeoutMs: Number.isFinite(timeout) && timeout > 0 ? timeout : DEFAULT_CONFIG.requestTimeoutMs,
  };
}

export async function loadRuntimeConfig(url = '/runtime-config.json'): Promise<RuntimeConfig> {
  try {
    const res = await fetch(url, { cache: 'no-store' });
    if (!res.ok) return DEFAULT_CONFIG;
    return normaliseConfig(await res.json());
  } catch {
    return DEFAULT_CONFIG;
  }
}
