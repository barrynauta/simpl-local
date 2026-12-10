# Installation guide

The Offboarding UI is a container image: nginx on port 8080 with the built Angular application.

## Build

    docker build -t offboarding-fe work/offboarding-fe

The build installs the packages with `yarn install --frozen-lockfile`, runs the Jest tests with coverage and builds the application. It needs network access to the npm registry.

## Run

    docker run -p 4733:8080 --network <network with backend and stubs> offboarding-fe

nginx proxies `/v1/` to `http://backend:8080/v1/` and `/tier1/v2/` to `http://stubs:8080/idp/tier1/v2/`. The names are looked up again every 10 seconds.

## Needed around it

- Keycloak with realm `simpl` and the public client `offboarding-ui` (authorization code with PKCE), redirect URI `http://<host>:4733/*`.
- The Offboarding service (`backend`) and the Identity Provider (`stubs`).

## Development

    yarn install
    yarn start     # ng serve on port 4733
    yarn test:cov  # Jest with coverage in coverage/
    yarn lint
