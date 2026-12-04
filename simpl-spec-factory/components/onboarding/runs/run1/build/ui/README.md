# Onboarding UI

Vue 3 + Vite + TypeScript single page application, PrimeVue 5 in unstyled mode (InputText, Textarea) with TailwindCSS 4 for the look. Login with keycloak-js 26 against realm `simpl`, public client `onboarding-fe`, authorization code flow with PKCE (S256). Keycloak URL is `VITE_KEYCLOAK_URL` at build time, default `http://localhost:8393`.

## Build and run

- `docker compose build ui` builds a two-stage image: `npm ci` and `vite build` on `node:24-alpine`, then the static files on `nginxinc/nginx-unprivileged:alpine-slim` (uid 101, port 8080). Both images are pinned by digest; npm versions are exact in `package.json` and locked in `package-lock.json`.
- nginx serves the SPA (fallback to `index.html`), answers `GET /healthz` with `ok`, and proxies `/v1/` and `/tier1/` to `http://backend:8080`. Headers: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, a CSP with `script-src 'self'` and the Keycloak origin for `connect-src` and `frame-src`.
- Local development: `npm install && npm run dev` (Vite dev server; it does not proxy the API).
- Type check: `npm run typecheck`.

## Pages and role routing (decision D27)

| Path | Who | What |
|---|---|---|
| `/onboarding/application/onboarding-requests` | every user (landing page for APPLICANT and users with no role, D2) | own requests: organisation name, participant type, status, request date, last update date |
| `/onboarding/application/onboarding-requests/new` | APPLICANT or no role | create: organisation name, organisation contact email, participant type; only creates, then opens the detail page (D9) |
| `/onboarding/application/onboarding-requests/:id` | owner | status label, documents (upload, delete content, eIDAS fetch and view), comments, Submit, Delete with confirmation then back to the list (D2, D10), credential id when APPROVED (D18) |
| `/onboarding/management/onboarding-requests` | NOTARY | list with filters organisation name, Applicant email, status (five values), columns Request date and Last update date (D34) |
| `/onboarding/management/onboarding-requests/:id` | NOTARY | approve, reject with cause (1 to 255), request revision, retry failed rules, request additional document, identity attributes, expiration timeframe, delete when APPROVED or REJECTED |
| `/onboarding/administration/templates` (and `/new`, `/:id`, `/:id/rules`) | T2IAA_M | onboarding procedure templates, document templates, identity attributes, instructions, expiration timeframe; validation rules (presence check, content check, eIDAS) list, create, delete |
| `/onboarding/administration/mime-types` | T2IAA_M | MIME types list, create, edit description, delete |
| `/access-denied` | anyone | shown when a user without NOTARY or T2IAA_M opens an admin page |

`/` sends NOTARY users to the request management list, T2IAA_M users to the templates, everyone else to their own list. The API enforces the same roles (D26).

Status labels are the fixed labels of D28. Comments, instructions and eIDAS values are shown as text, never as HTML (D25). There is no CSR link, no credential download (D18) and no 'decided by' field (D35). Errors show the problem `detail` of the API (D4). Main controls carry `data-testid` attributes.

Not in the UI: composite rule creation (the API supports it), editing an existing validation rule (delete and create instead).
