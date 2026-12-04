// Runtime configuration, written by the container at start (D68), never baked in at build time.
const cfg = window.__ONBOARDING_CONFIG__ ?? {
  keycloakUrl: 'http://localhost:8393',
  keycloakRealm: 'simpl',
  keycloakClientId: 'onboarding-fe',
  eidasEnabled: true,
}
export const config = { ...cfg, eidasEnabled: String(cfg.eidasEnabled) === 'true' }
