# Onboarding UI

Vue 3, Vite and TypeScript, with PrimeVue 4 in unstyled mode (dialogs) and TailwindCSS 4. Login with keycloak-js
(realm `simpl`, public client `onboarding-fe`, PKCE S256). One image serves every environment; nginx serves the build
and proxies the API.

## Structure

- `ui/src/main.ts`: loads `/config.json`, starts Keycloak, mounts the app.
- `ui/src/lib/`: runtime config, auth (roles, token refresh, forced refresh after create), API client with problem
  details, labels and value sets of the UI digest, landing route (D67), rule and document drafts, the identity
  attribute catalogue.
- `ui/src/views/`: one component per page. `ui/src/components/`: dialogs, tabs, comments, the rule editor (recursive,
  depth at most 3) and the document template editor.
- `ui/docker/entrypoint.sh`: writes `config.json` and the nginx site from the environment, then starts nginx as user
  `nginx` on port 8080.

## Runtime configuration (D68)

| Variable | Default | Use |
|---|---|---|
| `API_UPSTREAM` | `http://backend:8080` | target of `/v1` and `/tier1`, resolved per request |
| `KEYCLOAK_URL` | `http://localhost:8393` | Keycloak base URL seen by the browser |
| `KEYCLOAK_REALM` | `simpl` | realm |
| `KEYCLOAK_CLIENT_ID` | `onboarding-fe` | public client |
| `ONBOARDING_EIDAS_ENABLED` | `true` | eIDAS switch of the UI (open point OP-14: the decisions set the default to true) |
| `IDENTITY_ATTRIBUTES_UPSTREAM` | empty | URL of the identity attribute catalogue of the Security Attributes Provider (OP-12); served as `/catalogue/identityAttributes` without the user token. Empty means the pages ask for a free text code |

`/healthz` answers 200. Every other unknown path serves `index.html` (single page app).

## Routes

| Path | Who |
|---|---|
| `/`, `/onboarding/application/info` | public start page |
| `/onboarding/application/request` | legacy entry, goes to the landing route |
| `/onboarding/application/additional-request` | redirect to the applicant list |
| `/onboarding/application/create-onboarding-request` | APPLICANT or no role |
| `/onboarding/application/onboarding-requests` | APPLICANT or no role |
| `/onboarding/application/onboarding-requests/{id}` | owner (aliases `/application/onboarding-requests/{id}`, `/onboarding/onboarding-requests/{id}`) |
| `/onboarding/administration` | NOTARY |
| `/onboarding/administration/{id}` | NOTARY (alias `/identity-provider/onboarding-requests/{id}`) |
| `/onboarding/administration/management/onboarding-procedures[/{templateId}]` | T2IAA_M |

A protected route without a session goes to the Keycloak login and returns to the same path. A user without the role
of the area sees the 'Access denied' page on the same URL.

## Choices on open points

- Tokens are kept in `sessionStorage` so a reload in the same tab keeps the session without a Keycloak round trip.
- OP-10: a requested slot is a mandatory document without a document template.
- OP-11: approving without identity attributes shows a warning with only a close button.
- OP-12: catalogue from `IDENTITY_ATTRIBUTES_UPSTREAM`, else free text codes.
- OP-16: rule execution labels `Not executed`, `Running`, `Success`, `Rejected`, `Fault`.
- A user with no role cannot read the templates (the API answers 403); the creation form then offers the four
  participant types without a preview.
- Child rules of a composite open inline (an outlined card) rather than in a side menu.
