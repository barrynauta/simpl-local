# UI notes: offboarding-fe (run 8)

Built headless on 12 Dec 2026. Angular 21 (through @eui/deps-base 21.4.4) micro-frontend, module federation remote
that also runs standalone, served by unprivileged nginx on port 8080 inside the container.

Status: `yarn test --coverage` green (100 tests, 6 suites), `yarn lint` green, `yarn build` green,
`docker build -t offb-run8-ui-check work/offboarding-fe` green. The image was also run once on host port 4733 and
driven in a headless Chromium with a faked Keycloak and faked APIs (login with PKCE, list, tooltips on hover and
focus, D1 confirm, running, leave warning on an in-app link, Escape ignored while running, result, focus back on
the row link, detail and browser Back); the container was removed afterwards.

## 1. Compose snippet

```yaml
  ui:
    build: ./offboarding-fe
    image: offboarding-fe:run8
    ports:
      - "4733:8080"
    environment:
      KEYCLOAK_URL: http://localhost:8483      # as the browser reaches Keycloak; also goes into the CSP
      KEYCLOAK_REALM: simpl
      KEYCLOAK_CLIENT_ID: offboarding-ui
      API_BASE: /v1
      IDP_BASE: /tier1/v2
      BACKEND_UPSTREAM: http://backend:8080   # nginx proxies /v1/ here (URI kept)
      IDP_UPSTREAM: http://stubs:8080         # nginx proxies /tier1/v2/ to /idp/tier1/v2/ here
      NGINX_RESOLVER: 127.0.0.11              # Docker DNS; upstreams re-resolved every 10 s (E119)
    depends_on:
      - backend
      - stubs
    healthcheck:
      test: ["CMD", "wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8080/healthz"]
      interval: 10s
      timeout: 3s
      retries: 5
      start_period: 5s
    restart: unless-stopped
    stop_grace_period: 10s
    mem_limit: 128m
    cpus: 0.5
```

Needs a user-defined network shared with `backend` and `stubs` (127.0.0.11 exists only there). The container writes
`/usr/share/nginx/html/config.json` and `/etc/nginx/conf.d/default.conf` at start, so do not mount the root file
system read-only without tmpfs for those paths and `/tmp`.

What the stack must give the UI:
- Keycloak client `offboarding-ui`: public, standard flow, PKCE S256, valid redirect URI `http://localhost:4733/*`,
  web origin `http://localhost:4733` (keycloak-js calls the token endpoint from the browser; without the web origin
  the CORS check fails and the app stays logged out).
- Tokens with roles in `realm_access.roles` or IATTR_M in `resource_access['offboarding-be'].roles` (both read), and
  `sub` and `preferred_username` (the requester of a forced request is recognised when `requestedBy` equals either).
- The backend answers on `/v1/...` and the IdP stub on `/idp/tier1/v2/...`; nginx passes `Authorization` and
  `X-Correlation-Id` (the UI sets a fresh `X-Correlation-Id` on every call), `proxy_read_timeout 90s`.

## 2. Criteria and the tests that cover them

Test files: DLG = `src/app/offboarding/offboarding-dialog.component.spec.ts`,
LIST = `src/app/participants/participant-list.component.spec.ts`,
DET = `src/app/participants/participant-detail.component.spec.ts`, CORE = `src/app/core/core.spec.ts`,
PROB = `src/app/core/problem.spec.ts`. Test names are quoted in short.

### OFFB-18

| AC | Built | Test |
|---|---|---|
| AC1 | SC1 row: Off-board (aria "Off-board {organization}") next to Revoke and Suspend, only IATTR_M, ACTIVE, isAuthority false | LIST "offers Off-board only for an Active participant with isAuthority false" |
| AC2 | SC2 action bar: Revoke, Suspend, Off-board | DET "shows an Active participant ... Off-board next to Revoke and Suspend" |
| AC3 | Off-board opens D1.1, no call | DLG "opens without any call, focus on Cancel"; LIST "opens D1 without a call" |
| AC4 | One POST /v1/participants/{id}/offboardings with `reason`, button disabled after first activation | DLG "sends one POST with the reason and shows the running state" |
| AC5 | Cancel and Escape close without a call; page read again with the same filter and page | DLG "Cancel and Escape close without a call"; LIST "Cancel reads the list again with the same filter and page"; DET "Cancel of D1 reads the participant again" |
| AC6 | Off-board hidden for OFFBOARDED, isAuthority true or missing, users without IATTR_M | LIST "offers Off-board only ...", "gives a user without IATTR_M the read-only view"; DET "Offboarded ...", "the governance authority gets no Off-board", "a read-only user sees the status and no action" |
| AC7 | Repeat off-boarding instead of Off-board for OFFBOARDING | LIST "offers Off-board only ... Repeat for Offboarding"; DET "Offboarding: ... Repeat offered" |
| AC8 | D1.3 running (indeterminate bar, texts) until the answer or 75 s | DLG "sends one POST ...", "no answer within 75 seconds" |
| AC9 | Reason 20 to 2000 characters, not only spaces; confirm disabled; error on leaving the field, linked by aria-describedby; repeat starts empty | DLG "keeps confirm disabled for an empty, short or blank reason", "interrupted ... leads to the repeat confirmation" |
| AC10 | Running: no close, Escape and outside click do nothing; router guard (runGuardsAndResolvers always, also for query changes and Back) asks with `offb.running.leaveWarning` via window.confirm; beforeunload for reload and close | DLG "sends one POST ..." (Escape, Tab); CORE "asks with the leave warning while an off-boarding runs", "makes the browser ask before reload while running"; browser probe (header link) |
| AC11 | Focus: Cancel, dialog container while running, heading of result or error, then the row's organisation link or the list heading; focus trap | DLG focus assertions, "Tab from the last control goes to the first", "focus that leaves the dialog is brought back"; LIST "Cancel ... focuses the row link", "after a 404 focus goes to the list heading" |

### OFFB-19

| AC | Built | Test |
|---|---|---|
| AC1 | D1.4 completed, Status now Offboarded | DLG "completed: text, status Offboarded, counts and e-mail state" |
| AC2 | D1.5 stopped, "Failed: 2 still active", Status now Active | DLG "stopped with a failed contract check shows the count" |
| AC3 | NOT_POSSIBLE row with its own mark `[?]`, text and help | DLG "stopped with not possible and not applicable" |
| AC4 | All check rows at once | DLG "stopped with both checks failed shows both counts" |
| AC5 | D1.6 interrupted, Status now Offboarding, Repeat off-boarding | DLG "interrupted shows Offboarding ..." |
| AC6 | Repeat opens D1.2 (no call), confirm sends the POST, new result shown | DLG "interrupted ... leads to the repeat confirmation"; DET "Offboarding: ... Repeat offered" |
| AC7 | NOT_APPLICABLE shown as "Not applicable" with its reason | DLG "stopped with not possible and not applicable" |
| AC8 | 409 invalidState text, status line read again | DLG it.each "invalidState (409) shows its text and the status read again" |
| AC9 | 409 resourceInUse text, no automatic retry | DLG it.each "resourceInUse (409) ..." (expectNone on the POST) |
| AC10 | 403, 500, 503 texts with status re-read; 404 text, no status line, row gone after Close, from SC2 Close goes to SC1 | DLG it.each accessDenied, internalError, dependencyUnavailable; DLG "resourceNotFound (404) ..."; LIST "after a 404 focus goes to the list heading"; DET "closing a 404 error goes to the participant list with its filter" |
| AC11 | Close reads SC1 (same filter and page) or SC2 again | LIST "Cancel reads the list again ...", "after a result the list is read again"; DET "a pending forced request ..." (re-read after Close) |
| AC12 | NO_ADDRESS text and both counts | DLG "completed with NO_ADDRESS tells to inform the participant another way" |
| AC13 | 401: session text, no status line, no re-read; Close calls the Keycloak login | DLG "authenticationRequired (401) ... Close goes to the login" |
| AC14 | invalidInput only for 400, notAcceptable only for 406; any other type, status or no body: unexpected-answer text (C29) | DLG it.each invalidInput, notAcceptable, methodNotAllowed; DLG it.each "an answer the UI does not know"; PROB "knows a type only with the status the contract gives it" |
| AC15 | No answer within 75 s, or a failed connection: no-answer text, status re-read, no retry | DLG "no answer within 75 seconds ...", "a failed connection shows that no answer came" |
| AC16 | invalidState text chosen from the re-read (offboarded, authority, general), never from `detail` | DLG "invalidState names an offboarded participant", "... the governance authority"; PROB "chooses the invalidState text from the participant read again" |
| AC17 | Error with re-read OFFBOARDING offers Repeat, which opens D1.2 without a call | DLG "a 503 whose re-read gives Offboarding offers repeat off-boarding" |
| AC18 | What-next texts by outcome (failed only, not possible only, both) | DLG the three "stopped ..." tests |

### OFFB-20

| AC | Built | Test |
|---|---|---|
| AC1 | Status column for every user who can read the list | LIST "reads page 0 with 10 items and shows a status column", "gives a user without IATTR_M the read-only view" |
| AC2 | Status on SC2 for IATTR_M and read-only users | DET "shows an Active participant ...", "a read-only user sees the status and no action" |
| AC3 | No filter lists OFFBOARDED rows | LIST "reads page 0 ..." |
| AC4 | Filter on Offboarded sends `statuses=OFFBOARDED` | LIST "filters with the multi-select, chips and Clear filter" |
| AC5 | Offboarding with "Not finished", Repeat for IATTR_M only | LIST "reads page 0 ...", "offers Off-board only ...", "read-only view" |
| AC6 | Clear filter removes every status | LIST "filters with the multi-select ..." |
| AC7 | Several statuses at once (one `statuses` per value) | LIST "filters with the multi-select ..." (two statuses), "reads the filter and page from the page address" |
| AC8 | OFFBOARDING: Revoke enabled; Suspend, Re-activate (list padlock) and Renew (SC2) aria-disabled with the reason as tooltip on hover and focus | LIST "disables actions of Offboarding and Offboarded rows with a reason shown on focus and hover"; DET "Offboarding: ..." |
| AC9 | OFFBOARDED: all four disabled with the offboarded reason | LIST same test; DET "Offboarded: final ..." |
| AC10 | `statuses=` and `page=` (from 1) in the page address; read again after SC2 Back, D1 close and reload; pager "Page n of m" with Previous and Next; filter change goes to page 1 | LIST "reads the filter and page from the page address and shows the pager", "Cancel reads the list again with the same filter and page", "filters ... back to page 1"; DET back link test |
| AC11 | Unknown status dropped before the call, URL rewritten, note shown | LIST "drops an unknown status from the page address before reading, with a note" |

### OFFB-27

| AC | Built | Test |
|---|---|---|
| AC1 | Request forced off-boarding and the hint only with NOT_POSSIBLE and no FAILED | DLG "stopped with not possible ...", "stopped with a failed contract check ...", "one failed and one not possible" |
| AC2 | D2.1: unperformed checks, four eyes, reason rule, Send request disabled until valid, Cancel back to D1.5 without a call; one POST; D2.2 with expiry | DLG "request dialog lists the checks ...", "Send request sends once ..." |
| AC3 | SC2: `participants.status.forcedPending` and Review forced off-boarding instead of Off-board; list unchanged | DET "a pending forced request shows its note and Review replaces Off-board" |
| AC4 | D2.3: requester, time, reason, expiry, unperformed checks; Confirm sends once and runs; Cancel request; Close sends nothing | DLG "review by another operator shows ...", "Confirm sends once, runs and shows the forced result" |
| AC5 | D2.4: own-request text, no confirm button, Cancel request and Close | DLG "the requester sees that another operator must confirm ..." |
| AC6 | D1.8: forced text, reason, requested by, confirmed by, checks, counts, e-mail state, Status now Offboarded | DLG "Confirm sends once, runs and shows the forced result" |
| AC7 | sameOperator, invalidState (not pending), resourceInUse texts with re-read status, no retry | DLG it.each "confirmation/cancellation answered 409 ..." |

### Problem types (one own test each) and REG-003

- One test per problem type of the contract in DLG `D1.7 errors`: invalidInput, authenticationRequired,
  accessDenied, resourceNotFound, notAcceptable, methodNotAllowed (unexpected-answer text), invalidState,
  resourceInUse, sameOperator, payloadTooLarge, unsupportedMediaType, internalError, dependencyUnavailable.
  Plus the 75 s limit, a failed connection and a 503 dependency-down path.
- REG-003 / WCAG 2.5.3: every axe run enables `label-content-name-mismatch` (it is off by default in axe); axe runs
  on the list (operator, read-only, filtered), SC2, D1 confirmation, results, 401 error, D2 request and D2 review.
  `#status-filter-toggle` has the name "Filter participants by status: All statuses" while its visible text is "All
  statuses"; with chips it shows only a chevron, which is CSS and `aria-hidden`. Chip remove marks are `aria-hidden`.

## 3. Spec gaps decided (assumptions)

1. 400 invalidInput: SCREENS D1.7 wants the reason error next to the field "when the reason was refused", but the UI
   may not read `detail`, so it cannot tell. The UI validates the reason itself, so every 400 invalidInput shows
   `offb.error.invalidInput` in the error state.
2. A known problem type counts only with the status the contract gives it (AC14 "only for a 400 with type
   invalidInput"); otherwise the unexpected-answer text. methodNotAllowed always gives the unexpected-answer text (P5).
3. Only a failed connection (status 0) or the 75 s limit is "no answer"; a 502 or 504 from the proxy is an answer the
   UI does not know (unexpected-answer text).
4. The error state is shown only after `getParticipant` has answered (P6), except for 401 and 404 (no re-read).
5. Renew has no catalogue text; the label "Renew" (the stories' name) is the one word added
   (`participants.action.renew` in `texts.service.ts`).
6. Existing credential actions (Revoke, Suspend, Re-activate, Renew) call the published IdP operations directly with
   the fixed reason "Changed by the governance authority operator." and no confirmation; their real flows are not part
   of this build (D111). On an Active row the padlock shows Suspend or Re-activate by the credential state; on an
   Offboarding or Offboarded row both are shown, disabled.
7. SC2 load failure has no text of its own: it shows `participants.status.unreadable` with the participant id and
   `participants.list.retry`; a 401 there starts the Keycloak login.
8. The review dialog lists the checks that could not be performed (D129) by reading `getOffboarding` of
   `basedOnOffboardingId`; SCREENS says the UI does not call getOffboarding, but the request carries no checks.
9. The requester is recognised when `requestedBy` equals the token `sub` or `preferred_username`.
10. In-app leave confirmation is `window.confirm(offb.running.leaveWarning)`; reload and close use the browser's
    beforeunload dialog. The header title is a link to SC1 above the dialog backdrop, so an in-app link can be
    followed while the dialog runs (and is then held by the guard).
11. `statuses=` accepts repeated values and comma-separated values, case-insensitive; the address is rewritten with
    the known values only (replaceUrl). A `page` beyond the last page moves to the last page.
12. Pager buttons and disabled actions use `aria-disabled` (focusable) with a description, not the `disabled`
    attribute (P2, U24). The tooltip element exists only while open (one per action), so the reason text is never in
    the page several times.
13. Live regions wrap the real heading and error text (`role="status"` containers), not copies, so no text appears
    twice in the dialog. Running state announces `offb.running.aria`.
14. Dates: `yyyy-MM-dd HH:mm` in the browser's time zone (the frontend's existing format is unknown, U16).
15. Errors of D2 operations use the D2 title `offb.forced.review.title`.
16. Header `app.user`: name or preferred_username, and IATTR_M or else the first upper-case role (e.g. NOTARY).
17. The detail page Back link returns to the list address last shown (kept in sessionStorage).

## 4. Deviations from the technology stack

- Angular framework packages resolved to 21.2.25 (deps-base 21.4.4 pins 21.2.22) through yarn `resolutions`, to fix
  three HIGH @angular/router advisories; module federation shares them as 21.2.25.
- Other yarn resolutions for build-time tooling with HIGH or CRITICAL findings: @modelcontextprotocol/sdk 1.32.0,
  cross-spawn 7.1.1, deepmerge-ts 8.0.0, figlet 1.11.3, http-proxy-middleware 3.0.11, picomatch 4.0.4 (two
  @angular-devkit paths), piscina 5.3.2, tar 8.0.2, undici 7.30.1 (@angular/build path), vite 7.3.7,
  webpack-dev-middleware 7.4.6, websocket-driver 0.8.3. Tests, lint and build pass with them.
- ngx-build-plus 20.0.0 added: the webpack builder that @angular-architects/module-federation 21.2.2 itself installs
  for webpack federation (its schematic asks for ^20; no 21 exists).
- Test tools added: jest-environment-jsdom 30.4.1 (30.4.2 is not published), jest-axe 11.0.0, axe-core 4.12.1,
  @types/jest 30.0.0.
- eUI: the eUI base styles (@eui/styles eui-base.css) are used, not eUI components. The disabled-with-reason pattern
  (focusable `aria-disabled` buttons with a tooltip on hover and focus), the label-in-name rule and the exact
  catalogue wording need full control of the markup, and eUI components need the eUI application shell and core
  configuration that a federated remote should not bring. This is a deviation from "eUI components where they fit".
- Prettier 2.8.8 does not understand Angular control flow (`@if`, `@for`), so HTML templates are excluded from
  prettier and embedded template formatting is off.
- Change detection with zone.js (deps-base ships it) rather than zoneless.
- Helm chart in `charts/offboarding-fe/` (Chart.yaml, values.yaml, deployment and service templates).

## 5. Coverage

`yarn test --coverage` (report in `coverage/`, lcov, cobertura and json-summary; threshold 80 % lines):
statements 97.43 %, branches 87.57 %, functions 98.24 %, lines 97.39 % (635 of 652).
Excluded: `src/app/testing/**` (test helpers), `src/app/remote-routes.ts` is covered through the route tests but
excluded from the count as configuration; `main.ts` and `bootstrap.ts` are outside `src/app`.

## 6. Trivy

| Scan | Before | After | Left |
|---|---|---|---|
| `trivy fs --severity HIGH,CRITICAL work/offboarding-fe` | 57 (yarn.lock 52: 47 HIGH, 5 CRITICAL; Maven pom files 5) | 5 | 5 |
| `trivy image --severity HIGH,CRITICAL offb-run8-ui-check` (alpine 3.24.2, nginx 1.31.7) | 0 | 0 | 0 |

The fs scan needs `--offline-scan`: without it Trivy tries Maven Central for the pom files below and stops on a 429.

Left (5, no fix possible here): `node_modules/@eui/cli/lib/skeletons/web-maven/pom.xml` (spring-webmvc 6.0.10:
CVE-2026-47884 CRITICAL, CVE-2023-34053, CVE-2024-38816, CVE-2024-38819 HIGH) and
`node_modules/@eui/cli/lib/skeletons/web-spring-boot/myapp-web-rest/pom.xml` (spring-security-web 6.4.4:
CVE-2026-22732 CRITICAL). These are project templates inside the eUI CLI package, never built, run or shipped
(not in the image, which scans clean). Fixed upstream only by an @eui/cli release.

## 7. Not done

- No run against the real stack (Keycloak, backend, stubs): only unit tests and a browser probe with faked
  Keycloak and API answers.
- The module federation remote was built (`remoteEntry.js`, `./Routes`) but not loaded into a Simpl shell.
