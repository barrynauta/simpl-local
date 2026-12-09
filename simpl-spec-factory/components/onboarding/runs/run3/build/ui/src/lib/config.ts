/** Runtime configuration written by the container at start (decision D68). */
export interface RuntimeConfig {
  keycloakUrl: string;
  keycloakRealm: string;
  keycloakClientId: string;
  eidasEnabled: boolean;
  apiBaseUrl: string;
  identityAttributesUrl: string;
}

export const config: RuntimeConfig = {
  keycloakUrl: 'http://localhost:8393',
  keycloakRealm: 'simpl',
  keycloakClientId: 'onboarding-fe',
  eidasEnabled: true,
  apiBaseUrl: '',
  identityAttributesUrl: '',
};

export async function loadConfig(): Promise<void> {
  const res = await fetch('/config.json', { cache: 'no-store' });
  if (!res.ok) throw new Error('The runtime configuration could not be loaded');
  const raw = (await res.json()) as Partial<Record<keyof RuntimeConfig, unknown>>;
  config.keycloakUrl = String(raw.keycloakUrl ?? config.keycloakUrl);
  config.keycloakRealm = String(raw.keycloakRealm ?? config.keycloakRealm);
  config.keycloakClientId = String(raw.keycloakClientId ?? config.keycloakClientId);
  config.eidasEnabled = raw.eidasEnabled === true || raw.eidasEnabled === 'true';
  config.apiBaseUrl = String(raw.apiBaseUrl ?? '');
  config.identityAttributesUrl = String(raw.identityAttributesUrl ?? '');
}
