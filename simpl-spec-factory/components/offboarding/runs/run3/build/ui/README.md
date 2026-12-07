# Offboarding UI (Identity Provider frontend: participant list and detail)

Vue 3 + Vite + TypeScript, PrimeVue (unstyled mode, used for the reason field and the progress bar), TailwindCSS 4, vue-router and oidc-client-ts (authorization code with PKCE). It builds the screens SC1 (list), SC2 (detail) and the dialogs D1 (off-boarding) and D2 (forced off-boarding) of the off-boarding specs (stories OFFB-18, OFFB-19, OFFB-20, OFFB-27).

## How it works

- Routes: `/identity-provider/participants` (SC1), `/identity-provider/participants/:participantId` (SC2). `/` redirects to the list.
- At start `main.ts` reads `/config.json` (issuer, clientId, apiBase `/v1`, idpBase `/tier1/v2`), logs in through Keycloak when there is no valid session (redirect URI is the site root, state remembers the page), then mounts the app. The access token goes as `Authorization: Bearer` with an `X-Correlation-Id` to both bases.
- Roles come from the access token (`realm_access.roles` and `resource_access['offboarding-be'].roles`). `IATTR_M` may off-board; any other user who can read the list gets the read-only view.
- All wording comes from `src/texts.json` (a copy of `input/specs/ux/texts.json`) through `t(key, params)` in `src/texts.ts`.
- `src/problem.ts` maps a problem answer to a text key: last segment of the type (split on `:` and `/`), only together with its own status, else the unexpected-answer text.
- `src/api.ts` is the only place that calls the network. The off-boarding call and the confirmation of a forced request stop waiting after 75 s (`NoAnswerError`).
- `src/components/OffboardDialog.vue` is one dialog with phases (confirm, running, result, error, forced request, request sent, review, cancelled). `DialogShell.vue` holds the dialog role, focus trap and Escape. `ActionButton.vue` is a focusable `aria-disabled` button whose reason shows on hover and keyboard focus.
- The list keeps `statuses=` (repeated) and `page=` (from 1) in the page address; unknown statuses are dropped before the call with a note.

Test hooks (`data-testid`): rows `participant-row-<id>`, links `org-link-<id>`, actions `action-offboard`, `action-repeat-offboard`, `action-review-forced`, `action-revoke`, `action-suspend`, `action-reactivate`, `action-renew` (reason: `<id>-reason`), dialog `dialog`, `reason-input`, `reason-error`, `dialog-cancel`, `dialog-submit`, `result-panel`, `result-heading`, `result-close`, `result-repeat`, `request-forced`, `forced-send`, `forced-confirm`, `forced-cancel-request`, `problem-message`, `status-now`, `check-<CHECK>`, `pager-*`, `filter-*`.

## Run

```
npm ci
npm run dev            # port 4733, proxies /v1 and /tier1/v2 to localhost:8080 and :8081 (edit vite.config.ts)
npm run build
docker build -t offboarding-ui .
docker run -p 4733:8080 -e OFFBOARDING_UI_ISSUER=http://localhost:8483/realms/simpl -e OFFBOARDING_UI_CLIENT_ID=offboarding-ui offboarding-ui
```

The container (nginx-unprivileged, port 8080) writes `/config.json` at start from `OFFBOARDING_UI_ISSUER` and `OFFBOARDING_UI_CLIENT_ID`, falls back to `index.html` for routes, proxies `/v1/` to `backend:8080` (read timeout 90 s) and `/tier1/v2/` to `stubs:8080/idp/tier1/v2/`. Host names are resolved per request, so the UI starts before backend and stubs. Both base images are pinned by digest.

## Tests

`npm test` runs vitest with coverage (report in `coverage/`, open `coverage/index.html`). Tests are in `tests/`: problem parser and one test per problem type, status filter parsing, action rules, API client (headers, 75 s timeout, network error), dialog states (all results, errors, forced flow), views (list, detail, pager, filter, disabled reasons on focus, leave guard).
