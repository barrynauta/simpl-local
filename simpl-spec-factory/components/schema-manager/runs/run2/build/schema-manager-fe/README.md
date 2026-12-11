# schema-manager-fe

User interface of the Simpl-Open Schema Manager: Vue 3, Vite, TypeScript, PrimeVue 4, Tailwind 4,
Pinia, Vue Router, Vue I18n and keycloak-js.

## Commands

| Command | What it does |
|---|---|
| `npm ci` | install the pinned dependencies |
| `npm run dev` | dev server on port 5173, proxies `/v1` to http://localhost:8296 |
| `npm run build` | type check and production build into `dist/` |
| `npm run test -- --coverage` | unit and component tests (vitest, jsdom) with coverage |
| `npm run format:check` | Prettier check |
| `npm run e2e` | checks against a running stack (BASE_URL, default http://localhost:4533) |

## Container

`docker build -t schema-manager-fe .` builds an nginx-unprivileged image listening on 8080 (user 101).

Environment:

| Variable | Default | Use |
|---|---|---|
| `API_UPSTREAM` | `http://schema-manager-be:8080` | backend; `/v1/...` is passed on unchanged |
| `DNS_RESOLVER` | `127.0.0.11` | resolver for the upstream name (Docker DNS) |
| `KEYCLOAK_URL` | `http://localhost:8293` | Keycloak base URL as the browser sees it |
| `KEYCLOAK_REALM` | `simpl` | realm |
| `KEYCLOAK_CLIENT_ID` | `schema-manager-ui` | public client, PKCE S256 |
| `API_BASE` | `/v1` | API path used by the browser |

Endpoints: `/` (SPA), `/config.json` (runtime settings), `/healthz` (`ok`), `/v1/*` (API proxy).
Roles: `GA_SCHEMA_ADMIN` sees the write actions; `GA_SCHEMA_VIEWER` reads only.

Licence: EUPL-1.2.
