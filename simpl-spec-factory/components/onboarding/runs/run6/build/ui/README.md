# Onboarding UI (Simpl-Open, run 6)

The web front end of the Onboarding component: applicants create and follow onboarding requests, NOTARY users review them, and T2IAA_M users manage onboarding procedure templates, validation rules, identity attributes and MIME types.

Built with Angular 21.2 and EUI 21.5 (standalone components, signals). Logins use keycloak-js 26 (authorization code flow with PKCE S256); tokens are kept in memory only. The image is served by unprivileged nginx on port 8080, with no proxy to other services.

## Build and run

```
npm ci
npm run build                 # dist/onboarding-ui/browser
npm test                      # unit tests (Vitest + jsdom), coverage in coverage/onboarding-ui
docker build -t ob-factory-run6-ui:dev .
docker run --rm -p 4699:8080 -e API_URL=http://localhost:8396 ob-factory-run6-ui:dev
```

The API clients are generated at dev time with openapi-generator 7.28.0 (`npm run generate:api`, specs in `openapi/`) and committed in `src/app/api/generated/`. The Docker build does not run the generator.

## Environment variables (runtime config, D68)

`docker/40-onboarding-config.sh` writes `/usr/share/nginx/html/assets/config.json` at container start, and the nginx server block with the security headers.

| Variable | Default | Meaning |
|---|---|---|
| `EIDAS_ENABLED` | `false` | eIDAS features (eIDAS document, eIDAS rules, Retrieve My eIDAS Data) |
| `KEYCLOAK_URL` | `http://localhost:8396/auth` | Keycloak base URL |
| `KEYCLOAK_REALM` | `onboarding` | applicant realm |
| `KEYCLOAK_MANAGEMENT_REALM` | `authority` | NOTARY and T2IAA_M realm |
| `KEYCLOAK_CLIENT_ID` | `frontend-cli` | public client |
| `API_URL` | `http://localhost:8396` | gateway (or backend) base URL |
| `APPLICANT_API_PREFIX` | `/onboardingApplicantApi` | applicant calls, onboarding realm token |
| `MANAGEMENT_API_PREFIX` | `/onboardingManagementApi` | management calls, authority realm token |
| `IDENTITY_API_PREFIX` | `/identityApplicantApi` | D78 Identity Provider calls, applicant token |
| `SAP_API_PREFIX` | `/sapApi` | identity attribute catalogue, authority token |
| `REQUEST_TIMEOUT_MS` | `30000` | request timeout |
| `CSP_EXTRA_CONNECT_SRC` | empty | extra origins for the CSP `connect-src` |

A prefix set to an empty string stays empty (URLs are plain concatenation, for the eIDAS-off stack on `http://localhost:8394`); only an unset prefix takes the default.

Headers: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, a CSP whose `connect-src`, `frame-src` and `form-action` allow the Keycloak and API origins, `Cache-Control: no-store` on `config.json`.

## Routes

| Path | Who | Page |
|---|---|---|
| `/`, `/onboarding/application/info` | public | start page, "Access the onboarding portal" |
| `/onboarding/application/onboarding-requests` | applicant | my requests (landing after login) |
| `/onboarding/application/onboarding-requests/:id` | applicant | request detail, documents, comments, credentials (D78) |
| `/onboarding/application/create-onboarding-request` | applicant | creation form (`request` redirects here) |
| `/onboarding/administration`, `/onboarding/administration/onboarding-requests` | NOTARY | request list |
| `/onboarding/administration/:id`, `/onboarding/administration/onboarding-requests/:id` | NOTARY | request review |
| `/onboarding/administration/management/onboarding-procedures` | T2IAA_M | templates per participant type |
| `/onboarding/administration/management/onboarding-procedures/new/:participantTypeId` | T2IAA_M | define a template |
| `/onboarding/administration/management/onboarding-procedures/:templateId` | T2IAA_M | template: details, Documents, Rules, Identity Attributes |
| `/onboarding/administration/management/mime-types` | T2IAA_M | MIME types |

Users without the role see "Access denied" on the same URL (no redirect).

## Errors

RFC 9457 problems: the type is parsed by splitting a URN on ":" (URL types by their last path segment). The UI shows `detail`, else `title`, else the default text:

| Type | Default text |
|---|---|
| badRequest | The request is not valid. Please check the data and try again. |
| unauthorized | Your session has expired or you are not logged in. Please log in again. |
| forbidden | You do not have permission to perform this operation. |
| notFound | The requested resource was not found. |
| conflict | The operation conflicts with the current state of the resource. |
| payloadTooLarge | The file is too large to be uploaded. |
| unprocessableEntity | The request could not be processed. |
| mimeTypeNotSupported | Mime type not supported |
| internalServerError | An unexpected error occurred on the server. Please try again later. |
| serviceUnavailable | The service is temporarily unavailable. Please try again later. |
| gatewayTimeout | The service did not answer in time. Please try again later. |
| about:blank 405 / 406 / 415 | This operation is not allowed. / The requested format is not available. / The content type of the request is not supported. |
| network error | The service cannot be reached. Please check your connection and try again later. |
| timeout | The request timed out. Please try again later. |

Gateway 401 and 403 bodies that are not problem+json get the unauthorized and forbidden texts.

## End-to-end tests

```
npx playwright install chromium     # once
UI_URL=http://localhost:4633 GATEWAY_URL=http://localhost:8396 npm run e2e
UI_URL=http://localhost:4634 npm run e2e     # eIDAS-off UI
```

Specs in `e2e/*.e2e.ts`: access denied (other1, manager1, notary1), applicant flows, NOTARY and template pages with axe, every problem type (route interception), a dependency down, the template load failure. Test users have the password `<user>-Pass1!` (override the suffix with `E2E_PASSWORD_SUFFIX`).
