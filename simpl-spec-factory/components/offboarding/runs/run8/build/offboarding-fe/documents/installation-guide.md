# Installation guide

## Build from source

Needs Node 24 and yarn 1.22.

    yarn install --frozen-lockfile
    yarn test --coverage   # Jest unit tests, coverage report in coverage/
    yarn lint
    yarn build             # production bundle in dist/offboarding-fe

## Build the container image

    docker build -t offboarding-fe:1.0.0 .

The image serves the app with unprivileged nginx (user 101) on port 8080. `/healthz` answers 200.

## Configuration (environment variables of the container)

| Variable | Default | Meaning |
|---|---|---|
| KEYCLOAK_URL | http://localhost:8483 | Keycloak base URL as the browser reaches it |
| KEYCLOAK_REALM | simpl | Realm |
| KEYCLOAK_CLIENT_ID | offboarding-ui | Public client, authorization code with PKCE |
| API_BASE | /v1 | Base path of the Offboarding API as the browser calls it |
| IDP_BASE | /tier1/v2 | Base path of the Identity Provider Tier 1 API |
| BACKEND_UPSTREAM | http://backend:8080 | Where nginx sends /v1/ |
| IDP_UPSTREAM | http://stubs:8080 | Where nginx sends /tier1/v2/ (rewritten to /idp/tier1/v2/) |

At start the entrypoint writes `/config.json` (read by the app before it starts) and the nginx configuration
(Content-Security-Policy allows the Keycloak URL).
