import { InjectionToken } from '@angular/core';

/** Test-only identity used by the e2e suite instead of Keycloak (see UI-NOTES.md). */
export interface TestAuthConfig {
  readonly username: string;
  readonly roles: readonly string[];
  readonly idp?: string;
  readonly token?: string;
}

/** Runtime configuration, read from /config.json before the app starts (D68). */
export interface AppConfig {
  readonly eidasEnabled: boolean;
  readonly keycloakUrl: string;
  readonly applicantRealm: string;
  readonly managementRealm: string;
  readonly keycloakClientId: string;
  readonly applicantApiUrl: string;
  readonly managementApiUrl: string;
  readonly idpApiUrl: string;
  readonly sapApiUrl: string;
  readonly uiBaseUrl: string;
  readonly requestTimeoutMs: number;
  readonly testAuth?: TestAuthConfig;
}

export const DEFAULT_CONFIG: AppConfig = {
  eidasEnabled: false,
  keycloakUrl: 'http://localhost:8396/auth',
  applicantRealm: 'onboarding',
  managementRealm: 'authority',
  keycloakClientId: 'frontend-cli',
  applicantApiUrl: 'http://localhost:8396/onboardingApplicantApi',
  managementApiUrl: 'http://localhost:8396/onboardingManagementApi',
  idpApiUrl: 'http://localhost:8396/identityApplicantApi',
  sapApiUrl: 'http://localhost:8396/sapApi',
  uiBaseUrl: 'http://localhost:4633',
  requestTimeoutMs: 30000,
};

export const APP_CONFIG = new InjectionToken<AppConfig>('APP_CONFIG');

type RawConfig = Record<string, unknown>;

function asString(value: unknown, fallback: string): string {
  if (typeof value === 'string' && value.trim() !== '') {
    return value.trim();
  }
  return fallback;
}

function asUrl(value: unknown, fallback: string): string {
  return asString(value, fallback).replace(/\/+$/u, '');
}

function asBoolean(value: unknown, fallback: boolean): boolean {
  if (typeof value === 'boolean') {
    return value;
  }
  if (typeof value === 'string') {
    const normalised = value.trim().toLowerCase();
    if (normalised === 'true') {
      return true;
    }
    if (normalised === 'false') {
      return false;
    }
  }
  return fallback;
}

function asPositiveInt(value: unknown, fallback: number): number {
  const parsed = typeof value === 'number' ? value : Number(value);
  return Number.isInteger(parsed) && parsed > 0 ? parsed : fallback;
}

function asTestAuth(value: unknown): TestAuthConfig | undefined {
  if (value === null || typeof value !== 'object') {
    return undefined;
  }
  const raw = value as RawConfig;
  const roles = Array.isArray(raw['roles']) ? raw['roles'].filter((r): r is string => typeof r === 'string') : [];
  return {
    username: asString(raw['username'], 'test-user'),
    roles,
    idp: typeof raw['idp'] === 'string' ? raw['idp'] : undefined,
    token: typeof raw['token'] === 'string' ? raw['token'] : 'test-token',
  };
}

/**
 * Turns the raw JSON of /config.json into a complete AppConfig.
 * Unknown keys are ignored, missing or invalid values take the defaults.
 * 'testAuth' is kept only when the build allows it (e2e build), never in production.
 */
export function parseConfig(raw: unknown, allowTestAuth: boolean): AppConfig {
  const source: RawConfig = raw !== null && typeof raw === 'object' ? (raw as RawConfig) : {};
  const config: AppConfig = {
    eidasEnabled: asBoolean(source['eidasEnabled'], DEFAULT_CONFIG.eidasEnabled),
    keycloakUrl: asUrl(source['keycloakUrl'], DEFAULT_CONFIG.keycloakUrl),
    applicantRealm: asString(source['applicantRealm'], DEFAULT_CONFIG.applicantRealm),
    managementRealm: asString(source['managementRealm'], DEFAULT_CONFIG.managementRealm),
    keycloakClientId: asString(source['keycloakClientId'], DEFAULT_CONFIG.keycloakClientId),
    applicantApiUrl: asUrl(source['applicantApiUrl'], DEFAULT_CONFIG.applicantApiUrl),
    managementApiUrl: asUrl(source['managementApiUrl'], DEFAULT_CONFIG.managementApiUrl),
    idpApiUrl: asUrl(source['idpApiUrl'], DEFAULT_CONFIG.idpApiUrl),
    sapApiUrl: asUrl(source['sapApiUrl'], DEFAULT_CONFIG.sapApiUrl),
    uiBaseUrl: asUrl(source['uiBaseUrl'], DEFAULT_CONFIG.uiBaseUrl),
    requestTimeoutMs: asPositiveInt(source['requestTimeoutMs'], DEFAULT_CONFIG.requestTimeoutMs),
  };
  const testAuth = allowTestAuth ? asTestAuth(source['testAuth']) : undefined;
  return testAuth ? { ...config, testAuth } : config;
}

/** Loads /config.json (written by the container entrypoint). Falls back to the defaults on any failure. */
export async function loadRuntimeConfig(
  fetchFn: (input: string, init?: RequestInit) => Promise<Response>,
  allowTestAuth: boolean,
): Promise<AppConfig> {
  try {
    const response = await fetchFn('/config.json', { cache: 'no-store' });
    if (!response.ok) {
      return parseConfig({}, allowTestAuth);
    }
    const body: unknown = await response.json();
    return parseConfig(body, allowTestAuth);
  } catch {
    return parseConfig({}, allowTestAuth);
  }
}
