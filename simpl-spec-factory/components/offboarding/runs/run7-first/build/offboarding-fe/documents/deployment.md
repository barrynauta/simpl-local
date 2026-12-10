# Deployment guide

## Configuration

The container writes `/config.json` at start from these environment variables:

| Variable | Default | Meaning |
|---|---|---|
| KEYCLOAK_URL | http://localhost:8483 | Keycloak base URL, also allowed in the Content-Security-Policy `connect-src` |
| KEYCLOAK_REALM | simpl | realm |
| KEYCLOAK_CLIENT_ID | offboarding-ui | public client |
| API_BASE | /v1 | base path of the Offboarding API |
| IDP_BASE | /tier1/v2 | base path of the Identity Provider |

## Helm

The chart in `charts/` runs one pod as user 101 and sets the variables from `values.yaml`.

## Module federation

The routes are exposed as `./Routes` of the remote `offboardingFe` (see `webpack.config.js`) for the Simpl shell. The stack of this build has no shell, so the application also runs standalone: `src/main.ts` boots it with the same routes.

## Health

`wget -qO- http://localhost:8080/` answers 200 when nginx runs.
