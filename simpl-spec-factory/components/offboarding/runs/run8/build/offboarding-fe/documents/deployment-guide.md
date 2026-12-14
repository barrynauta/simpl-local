# Deployment guide

## Docker Compose

See the compose snippet in UI-NOTES.md. The service must share a user-defined network with the backend and the
Identity Provider, because nginx resolves them through the Docker DNS at 127.0.0.11 at request time (E119).

## Kubernetes (Helm)

    helm install offboarding-fe charts/offboarding-fe \
      --set config.keycloakUrl=https://keycloak.example \
      --set config.backendUpstream=http://offboarding-be:8080 \
      --set config.idpUpstream=http://identity-provider:8080

## As a micro-frontend of the Simpl shell

The build publishes `remoteEntry.js` with the exposed module `./Routes` (the routes
`identity-provider/participants` and `identity-provider/participants/:participantId`). The shell loads it with
`loadRemoteModule({ type: 'module' | 'script', remoteEntry: '<url>/remoteEntry.js', exposedModule: './Routes' })`
and must provide Keycloak (keycloak-angular `provideKeycloak`), `HttpClient` with the bearer interceptor, and the
`APP_CONFIG` values `apiBase` and `idpBase`.

## Keycloak client

Public client `offboarding-ui`, standard flow, PKCE S256, valid redirect URI `<ui-url>/*`, web origin `<ui-url>`.
Tokens carry IATTR_M in `realm_access.roles` or as a client role of `offboarding-be`.
