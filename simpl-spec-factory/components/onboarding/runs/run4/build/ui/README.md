# Onboarding UI (Simpl-Open)

Web UI of the Onboarding component: Angular 21 with EUI 21 (`@eui/core`, `@eui/components`), served by unprivileged nginx. Every call goes from the browser straight to the gateway (`http://localhost:8396`) or, for the second instance, to the backend. nginx serves static files only: there is no proxy and no `proxy_pass`.

## Build and run

```
npm ci
npm test                 # unit tests (Vitest through the Angular unit-test builder, jsdom)
npx ng build             # production build in dist/ui/browser
npm run e2e:typecheck    # type-check the Playwright suite
npm run e2e:list         # list the Playwright tests
UI_URL=http://localhost:4633 npm run e2e   # run e2e against a running stack (not run in this build)

docker build -t ob-factory-run4-ui:local .
docker run --rm -p 4633:8080 ob-factory-run4-ui:local
# second instance (backend called directly, no eIDAS):
docker run --rm -p 4634:8080 -e EIDAS_ENABLED=false -e API_URL=http://localhost:8394 \
  -e API_APPLICANT_PREFIX= -e API_MANAGEMENT_PREFIX= ob-factory-run4-ui:local
```

The image has two stages:
- build: `node:24-alpine`, pinned by digest, running `npm ci` and `ng build`;
- runtime: `nginxinc/nginx-unprivileged:1.29-alpine`, pinned by digest, listening on 8080 as uid 101.

npm versions are exact (`.npmrc` has `save-exact=true`) and `package-lock.json` is part of the source.

### API clients

The clients are generated from the published OpenAPI files with openapi-generator (typescript-angular, generator jar 7.28.0 pinned in `openapitools.json`, CLI `@openapitools/openapi-generator-cli` 2.44.1):

```
npm run generate:api     # scripts/generate-api.mjs
```

The script copies the specs from `../../input/specs` to `openapi/`, then generates into `src/app/api/generated/` with these options: `onboarding-v1`, `onboarding-tier1-v2`, `applicationinfo-v1`, `identityprovider-tier1-v2`, `ngVersion=21.0.0`, `providedIn=root`, `fileNaming=kebab-case`, `stringEnums=true`, plus `--skip-validate-spec`. The generated code is committed, so the Docker build does not need Java.

Each client gets a placeholder base path (`/__onboarding__`, `/__identityprovider__`). `core/api.interceptor.ts` rewrites it at call time:
- onboarding calls go to `API_URL` plus the prefix of the token's issuer realm: realm `onboarding` uses `API_APPLICANT_PREFIX`, realm `authority` uses `API_MANAGEMENT_PREFIX`;
- Identity Provider calls (D78) go to `IDP_API_URL`.

The interceptor adds the bearer token only to these calls and applies the request time limit.

## Environment variables (D68)

At start, `/docker-entrypoint.d/40-onboarding-ui-config.sh` writes `/usr/share/nginx/html/runtime-config.json` (served with `Cache-Control: no-store`) and the nginx server config.

| Variable | Default | runtime-config.json key |
|---|---|---|
| EIDAS_ENABLED | true | eidasEnabled |
| KEYCLOAK_URL | http://localhost:8396/auth | keycloakUrl |
| KEYCLOAK_REALM | onboarding | keycloakRealm |
| KEYCLOAK_MANAGEMENT_REALM | authority | keycloakManagementRealm |
| KEYCLOAK_CLIENT_ID | frontend-cli | keycloakClientId |
| API_URL | http://localhost:8396 | apiUrl |
| API_APPLICANT_PREFIX | /onboardingApplicantApi (may be empty) | apiApplicantPrefix |
| API_MANAGEMENT_PREFIX | /onboardingManagementApi (may be empty) | apiManagementPrefix |
| IDP_API_URL | http://localhost:8396/identityApplicantApi | idpApiUrl |
| REQUEST_TIMEOUT_MS | 30000 | requestTimeoutMs (extra, not in the brief) |

Security headers on every answer:
- `Content-Security-Policy`:
  - `connect-src` is limited to `'self'` plus the origins of API_URL, KEYCLOAK_URL and IDP_API_URL;
  - `script-src 'self'`;
  - `frame-src 'none'`;
  - `frame-ancestors 'none'`;
  - `form-action 'self'` plus the Keycloak origin.
- `X-Content-Type-Options: nosniff`
- `X-Frame-Options: DENY`
- `Referrer-Policy: no-referrer`

The SPA fallback is `try_files $uri $uri/ /index.html`. Critical CSS inlining is off, so the page has no inline event handler.

## Login

keycloak-js 26.2.5 uses Authorization Code with PKCE (S256), `checkLoginIframe: false` and no silent check-sso.
- Tokens stay in memory only.
- keycloak-js keeps its short-lived callback state (`kc-callback-*`) in localStorage until the callback, and the app removes any leftover `kc-` keys.
- The realm used for a login travels on the redirect URI as `kc_realm=applicant|management`.
- Roles come from the `client-roles` claim.
- An eIDAS login is `idp == 'eidas'`.

## Routes

| Route | Who | Page |
|---|---|---|
| `/`, `/onboarding/application/info` | public | Start page (D66): "Access the onboarding portal" (realm onboarding), "Governance authority login" (realm authority). With a session: forwards to the landing page |
| `/landing` | logged in | Landing by role (D67, D27): APPLICANT to the request list, NOTARY to `/onboarding/administration`, T2IAA_M to the template pages, otherwise Access denied |
| `/access-denied` | any | "Access denied" |
| `/onboarding/application/onboarding-requests` | APPLICANT | Request list |
| `/onboarding/application/onboarding-requests/:id`, `/onboarding/onboarding-requests/:id` | APPLICANT | Request detail |
| `/onboarding/application/create-onboarding-request` | APPLICANT | Create request |
| `/onboarding/application/request` | APPLICANT | Legacy, redirects to the creation page (D67) |
| `/onboarding/application/additional-request` | APPLICANT | Legacy, redirects to the list |
| `/onboarding/administration` | NOTARY | Request list with filters |
| `/onboarding/administration/onboarding-requests/:id`, `/onboarding/administration/:id`, `/identity-provider/onboarding-requests/:id` | NOTARY | Request detail and review |
| `/onboarding/administration/management/onboarding-procedures` | T2IAA_M | Templates, one tab per participant type |
| `.../onboarding-procedures/new?participantType=<id>`, `.../onboarding-procedures/:id` | T2IAA_M | Template create/edit: documents, identity attributes, timeframe, instructions, validation rules |
| `/onboarding/administration/management/mime-types` | T2IAA_M | MIME types CRUD |
| `**` | any | Not found |

Login realm for each route:
- Applicant routes start a login in realm `onboarding`.
- Management routes start a login in realm `authority`.
- A session that lacks the role gets Access denied.

## Error handling (D4, D62)

The problem name comes from the problem+json `type`:
- a URN `urn:problem-type:simpl:<name>` gives the last segment after `:`;
- a URL gives the last segment after `/`;
- `about:blank` (Spring 405/406), an unknown type or a missing body fall back to the HTTP status.

`detail` is shown when present. Otherwise the decided text:

| Type | Status | Text |
|---|---|---|
| badRequest | 400 | The request is not valid. Check the data you entered and try again. |
| unauthorized | 401 | Your session has expired or you are not logged in. Please log in again. |
| forbidden | 403 | You do not have the necessary permissions to perform this operation. |
| notFound | 404 | The requested item was not found. It may have been deleted. |
| methodNotAllowed | 405 | This operation is not allowed. |
| notAcceptable | 406 | The server cannot answer in a format this page understands. |
| conflict | 409 | The operation conflicts with the current state of the item. Reload the page and try again. |
| payloadTooLarge | 413 | The file or data you sent is too large. |
| unsupportedMediaType | 415 | The file type or data format is not supported. |
| unprocessableEntity | 422 | The data could not be processed. Check the values you entered. |
| internalServerError | 500 | An unexpected error occurred on the server. Please try again later. |
| serviceUnavailable | 502, 503 | The service is currently unavailable. Please try again later. |
| gatewayTimeout | 504 | The service did not answer in time. Please try again later. |
| network error (status 0) | | The service is currently unavailable. Please try again later. |
| time limit (REQUEST_TIMEOUT_MS) | | The service did not answer in time. Please try again later. |
| anything else | | An unexpected error occurred. Please try again later. |

Messages appear in a banner under the header (`data-testid=message-danger`). The page itself stays rendered.

## Other decided texts

- Access denied: "Access denied" / "You do not have the necessary permissions to access this page."
- D75 badge: "Additional documents requested", shown next to the unchanged status in the applicant list and detail.
- Create:
  - "The onboarding application has not been configured yet. Please try again later" (no template)
  - "The onboarding request has been successfully created."
- Applicant detail:
  - "The onboarding request has been submitted for review."
  - "The onboarding request has been deleted."
- Documents:
  - "Error uploading file, try again"
  - "Only users authenticated via eIDAS can upload this document."
  - "The eIDAS login is not enabled in this deployment."
  - "You will be able to upload this document only after the review has completed."
  - "The applicant has not uploaded this document yet."
- Credentials (D78):
  - "The Certificate Signing Request has been successfully processed."
  - "The Certificate Signing Request could not be processed." + problem text
  - "The credential is already installed: a new Certificate Signing Request cannot be uploaded."
  - "The credential has been downloaded."
  - "The credential could not be downloaded." + problem text
- Notary:
  - "There are no onboarding requests available."
  - "The participant will be onboarded without identity attributes."
- Templates:
  - "No onboarding procedure is defined for this participant type."
  - "The document cannot be deleted because it is linked to one or more validation rules."
  - "Only one eIDAS document is allowed for each onboarding procedure template"
  - "Please create an eIDAS document template to enable eIDAS rules"
  - "No rules have been created"
  - "No rules can be created if there are no documents."

## Story and AC coverage per screen

- **Start page:** D66, SIMPL-22684/AC1, SIMPL-23304/AC1.
- **Applicant list:** SIMPL-22676 (AC1 list, empty text, status filter, organisation filter, sorting by organisation, creation date and update date, pages of 10) and D75 badge.
- **Create:** SIMPL-22684/AC7 contact email tooltip, participant type from the configured templates, and the not-configured text. Uses tier1 v2 `createOnboardingRequest`.
- **Applicant detail:**
  - Request summary: SIMPL-263 (status, organisation, contact email, participant type, dates, expiration date SIMPL-6284/AC6, rejection cause, application instructions as plain text).
  - Submit: enabled only for IN_PROGRESS with no missing mandatory document (SIMPL-6284/AC5).
  - Delete, with confirmation (SIMPL-22676/AC5, SIMPL-31018/AC4).
  - Documents: upload, download, delete content (SIMPL-4650).
  - eIDAS retrieve and view.
  - Comments (SIMPL-4655, SIMPL-4690, D77 newest first).
  - D78 credentials: CSR upload, download hidden until a CSR is installed, issue once and link the credential id, re-download with GET `/credentials/{id}` (SIMPL-17944, SIMPL-22408, SIMPL-15726).
- **Notary list:** SIMPL-272 (status, organisation and email filters, sorting, clickable rows).
- **Notary detail:**
  - Recap, documents, identity attributes and comments tabs (SIMPL-277).
  - Approve, Reject with cause, Request Revision (only IN_REVIEW), and request an additional document with a MIME type.
  - Delete (APPROVED/REJECTED, SIMPL-31019/AC5).
  - Retry Failed Rules (SIMPL-8226).
  - Identity attributes edit; empty attributes warning.
- **Templates:** SIMPL-4746 (one tab per participant type) and SIMPL-4747 (documents, identity attributes, timeframe, instructions).
  - Validation rules: presence, content, composite and eIDAS (SIMPL-7923, SIMPL-8227, SIMPL-8500, SIMPL-18911).
  - One eIDAS document per template; a document linked to a rule cannot be deleted.
- **MIME types:** list, create (suggestions from available MIME types), edit, delete with confirmation.
- **Rich text (D25):** not built. Comments and instructions are plain textareas and are rendered with interpolation (`white-space: pre-wrap`), never as HTML.

## Tests

- **Unit tests (`npm test`):** 79 tests in 5 files, all passing:
  - problem parsing: one test per type, plus the URN, URL, about:blank, missing body, network and time limit cases;
  - landing and role guards (D27, D67);
  - API prefix by realm;
  - runtime config;
  - D75 badge (pure function and rendered);
  - D78 rules and CredentialService: download hidden without a CSR, re-download uses `getCredential` and never `createCredential`, failures save no file, and the panel shows an error;
  - plain-text rendering of comments, instructions and rejection cause.
- **e2e (`e2e/`, Playwright 1.65.2):** 37 tests:
  - main flows of the start page, applicant, notary and T2IAA_M;
  - route interception for each problem type, detail, the URL form and a missing body;
  - a network error, a 503 and a slow response.

  The suite type-checks and lists. It was NOT run against the live stack, per the brief. It logs in through the Keycloak form with the slice users (password = user name + `-Pass1!`).

## Assumptions about the backend and stack

1. Tokens of client `frontend-cli` carry the roles in the `client-roles` claim and `idp` for eIDAS. The issuer contains `/realms/onboarding` or `/realms/authority`.
2. The gateway allows CORS from the UI origin (`http://localhost:4633`). The backend at 8394 must allow `http://localhost:4634` for the second instance. Keycloak client `frontend-cli` must accept both redirect URIs and web origins.
3. The gateway routes under `/onboardingApplicantApi` every v1 and tier1 v2 operation the applicant uses: list, get, delete, submit, documents, comments, eIDAS, templates, and PATCH of `credentialId`. NOTARY and T2IAA_M use `/onboardingManagementApi`.
4. Document slots created from the template keep `documentTemplate.id` equal to the template's document template id. Slots requested by the NOTARY have no document template or a different one. The D75 badge depends on this.
5. List items include their `documents`, so the list can show the D75 badge.
6. The Identity Provider exposes `/identityApplicantApi/tier1/v2/...`: participant credentials with `installedCSR`, CSR upload, createCredential and getCredential, all returning PEM `content`.
7. Search parameters are flat (`status`, `organization`, `email`) and sort is `field,DIR`, as generated from the OpenAPI (form, explode).

## Gaps and what does not work

- Not run against the live stack. Login, CORS and the gateway routes are untested end to end.
- No identity attribute catalogue API exists in the specs, so identity attribute codes are typed as free text (template and notary pages). D73 checks them on the backend.
- The D75 badge reads the template's document template ids through getOnboardingTemplates. If that call fails, it falls back to "slot without document template" detection.
- Rich text (D25) is not built.
- The CSP allows `style-src 'unsafe-inline'`, because EUI and Angular set inline styles.
- `npm audit --omit=dev`: 0 vulnerabilities. Full `npm audit` reports 11 dev-only findings: glob, minimatch and tar under `@angular/cli` (pacote, cacache). These are not in the image runtime. `npm audit fix` changes nothing, and the remaining fixes need a breaking `@angular/cli` change.
- euiBadge rendered projected text as empty in one unit-test setup, so the D75 badge is a plain styled span.
- `.vscode/` from the Angular scaffold is still in the folder (removing it was not permitted). It is not used.
