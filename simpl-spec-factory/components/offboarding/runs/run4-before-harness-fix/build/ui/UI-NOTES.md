# Offboarding UI: build notes

Vue 3 + Vite + TypeScript, PrimeVue (unstyled) and TailwindCSS, served by nginx. All wording comes from `src/texts.json` (a copy of `input/specs/ux/texts.json`) by key through `t(key, params)` in `src/texts.ts`. The only text not in the catalogue is the label "Renew" (U1/U20 say its text is not in the catalogue).

## What was built

| Part | File |
|---|---|
| Boot, Keycloak login (`login-required`, PKCE S256, `checkLoginIframe: false`), token refresh before each call (`updateToken(30)`) | `src/main.ts`, `src/auth.ts`, `src/api/http.ts` |
| Runtime config from `/config.json` (defaults as decided) | `src/config.ts`, `entrypoint.sh` |
| Routes: `/` redirects to the list, `/identity-provider/participants` (SC1), `/identity-provider/participants/:participantId` (SC2); router guard that asks `offb.running.leaveWarning` while an off-boarding runs; `beforeunload` guard | `src/router.ts`, `src/main.ts`, `src/state.ts` |
| SC1 list: status column and note, status filter (listbox with chips), clear filter, pager, row actions | `src/views/ListView.vue` |
| SC2 detail: fields, status explanation, status since, action bar, pending forced request marker, credential list | `src/views/DetailView.vue` |
| D1 and D2 as one state machine (confirm, repeat confirm, running, result, error, forced request, request sent, review, cancelled) | `src/components/OffboardFlow.vue` |
| Disabled action with visible tooltip (hover, focus, tap, Escape dismisses) | `src/components/ActionButton.vue` |
| Check rows with text marks `[ok] [x] [?] [-]` | `src/components/ChecksTable.vue` |
| Problem type parser, type to text mapping | `src/api/http.ts` (`parseProblemType`), `src/api/errors.ts` (`errorTextKey`) |
| Existing credential action rules (U8, AD-06) | `src/rules.ts` |
| Status filter and page parsing | `src/filter.ts` |
| nginx (SPA fallback, `/healthz`, proxies with `resolver 127.0.0.11 valid=10s`, variables in `proxy_pass`, security headers), entrypoint, Dockerfile | `default.conf.template`, `nginx.conf`, `entrypoint.sh`, `Dockerfile` |

### Decisions taken
- Filter URL form: the UI writes `statuses=A,B` (comma separated) and accepts both comma separated and repeated `statuses=A&statuses=B`. The page is `page=n` counted from 1; the API call sends `page=n-1`, `pageSize=10`, and `statuses` once per value.
- Problem type: part after the last `:` of a URN; for a URL (scheme `://`) or a plain path, the part after the last `/`. Variants after a dot (`invalidState.offboarded`, `resourceInUse.forced`) are honoured if the server sends them; otherwise the text is chosen from the context (U5): participant read again for the offboard call (OFFBOARDED, `isAuthority` true, else general); `notForceable` for creating a forced request; `forcedNotPending` for confirm and cancel; `resourceInUse.forced` for every forced operation.
- C29: the problem type decides the text; a 400 with a type other than `invalidInput` and a 406 other than `notAcceptable` give `offb.error.unknown`; `methodNotAllowed`, an unknown type and an answer without a problem body also give `offb.error.unknown`. After any 401 the Close action calls the Keycloak login (also when the 401 has an unknown type).
- 400 `invalidInput` shows `offb.error.invalidInput` in the error state (OFFB-19 AC14). SCREENS D1.7 would instead return to the form with the reason error; the story criterion was followed because it is the tested one. The client validates the reason (20 to 2000 characters, not only spaces) before sending, so a 400 is rare.
- Error state re-reads the participant with the Identity Provider `getParticipant` (not for 401 and 404). `participants.status.unreadable` is shown if that fails. Repeat off-boarding is offered when the re-read status is OFFBOARDING and the user holds IATTR_M.
- 404: Close removes the row from SC1 and focuses the list heading; on SC2 it goes to the list.
- The off-boarding call has its own 75 second timer (AbortController). Any connection failure gives the same text as a timeout (`offb.error.noAnswer`). Nothing is ever retried automatically.
- Review dialog D2.3/D2.4 reads the stopped attempt (`getOffboarding` with `basedOnOffboardingId`) to list the checks that could not be performed (D129; SCREENS says the UI does not call `getOffboarding`, D129 wins). If that read fails the list is left out.
- "Own request" is decided by comparing `requestedBy` with the token's `sub`, `preferred_username`, `email` and `name`. The server refuses the requester anyway (409 `sameOperator`, text mapped).
- Roles: `realm_access.roles`. IATTR_M may off-board and use credential actions. Any other user who reaches the list gets the read-only view (no action buttons at all, U23). Header shows `app.user` with the user name (`preferred_username`) and role (`IATTR_M`, else `NOTARY`, else the first non-technical role).
- Credential actions: PATCH `/credentials/{credentialId}` with `{status, reason}` (reason is a fixed English technical string, not UI text). In the list the credential comes from the participant item `credential` (credentialId, status); on SC2 the "current" credential is the first VALID or SUSPENDED one of `GET /participants/{id}/credentials` (page 0, size 10). No confirmation dialog exists in the catalogue for Revoke, so none is shown. Renew sends `POST /participants/{id}/credentials` with `{}` (assumption; the operation is not specified in the inputs I was allowed to read). After any credential action the page is read again.
- Rules shown: ACTIVE: Revoke, and Suspend (or Re-activate when the credential is SUSPENDED); OFFBOARDING and OFFBOARDED rows show Revoke, Suspend, Re-activate (and Renew on SC2); in OFFBOARDING only Revoke is enabled; in OFFBOARDED all are disabled with `participants.action.disabled.offboarded`. Disabled actions are `aria-disabled` and focusable.
- Check list for FORCED and others shows every check of the answer; the NOT_POSSIBLE help and NOT_APPLICABLE help are shown per check.
- Tooltip: a real `role="tooltip"` element referenced by `aria-describedby`, toggled with `display: none`, so it is visible in the DOM on hover and on focus, closes on Escape and on blur.
- Dialog: `role="dialog"`, `aria-modal`, Tab trap, click outside does nothing, Escape = Cancel (confirm), Close (result and error), ignored while running, backs out to the stopped result in the forced request form. Focus: Cancel (confirm, request), the dialog container (running), the result or error heading (`tabindex="-1"`), the Close button (review). After Close: organisation link on SC1 (list heading after 404), status field heading on SC2.
- PrimeVue pinned to 4.5.5. Version 5.0.6 prints "PrimeUI license is not configured" in the console, so 4.x was used. PrimeVue is used for `Button` (dialog submit buttons) and `ProgressBar`; the rest is plain accessible HTML with Tailwind classes.
- The image runs as the `nginx` user on port 8080; `entrypoint.sh` runs from `/docker-entrypoint.d/` and writes `config.json` and the nginx server block (the CSP `connect-src` and `frame-src` carry `KEYCLOAK_URL`). Environment: `KEYCLOAK_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `API_BASE`, `IDP_BASE`. The image was built but not started (rule: no containers), so the non-root start and the proxies are untested.

## data-testid reference

Visible texts are the catalogue texts, so a black-box test can also use `getByText`, `getByRole('button', { name })` and the aria names of texts.json.

Header: `app-title`, `app-user`.

SC1: `list-heading`, `filter-status` (container), `filter-toggle`, `filter-options`, `filter-option-{ACTIVE|OFFBOARDING|OFFBOARDED}` (role option, `aria-selected`), `filter-chips`, `chip-{STATUS}`, `chip-remove-{STATUS}`, `filter-clear`, `filter-clear-empty`, `filter-dropped`, `list-loading`, `list-error`, `list-retry`, `list-count`, `list-empty`, `participant-table`, `participant-row-{id}` (`data-status`), `org-link-{id}`, `actions-{id}`, `action-revoke-{id}`, `action-suspend-{id}`, `action-reactivate-{id}`, `action-offboard-{id}`, `action-repeat-{id}`, `tooltip-action-*` (the reason), `status-badge` (`data-status`), `status-note`, `pager`, `pager-prev`, `pager-next`, `pager-status`.

SC2: `back`, `detail-loading`, `detail-error`, `detail-retry`, `detail-title`, `field-organisation`, `field-id`, `field-email`, `status-heading`, `field-status`, `status-detail`, `forced-pending`, `field-status-since`, `action-bar`, `action-revoke`, `action-suspend`, `action-reactivate`, `action-renew`, `action-offboard`, `action-repeat`, `action-review-forced`, `tooltip-action-*`, `credentials-heading`, `credential-list`.

Dialog D1 container `dialog-offboard` (`data-view` = confirm, running, result, error), D2 container `dialog-forced` (`data-view` = forcedRequest, forcedSent, review, cancelled), `dialog-title`, `participant-id`, `reason-input`, `reason-error`, `submit` (Off-board, Repeat off-boarding, Send request), `cancel`, `running`, `running-status`, `running-progress`, `result` (`data-result`), `result-heading` (result and error heading, focused), `result-body`, `status-now`, `status-unreadable`, `checks`, `check-{ACTIVE_CONTRACTS|ACTIVE_RESOURCE_DESCRIPTIONS}` (`data-outcome`), `check-outcome-*`, `check-help-*`, `checks-not-run`, `revoked-count`, `disabled-count`, `failed-revocations`, `failed-accounts`, `notification`, `next-failed`, `next-not-possible`, `forced-hint`, `request-forced`, `repeat`, `reference`, `close`, `error`, `error-text` (`data-error-key`), `error-reference`, `forced-who`, `forced-sent`, `forced-reason`, `forced-cancelled`, `review` (`data-own`), `forced-expires`, `own-request`, `cancel-request`, `confirm-forced`.

## Criteria coverage

Components: L = ListView, D = DetailView, F = OffboardFlow, A = ActionButton, C = ChecksTable. Tests: `tests/flow.test.ts` (F), `tests/views.test.ts` (L, D, router), `tests/problem.test.ts` (mapping, parser, filter), `tests/misc.test.ts` (auth, config, rules, http).

| Story | Criteria | Where | Tests |
|---|---|---|---|
| OFFB-18 | AC1 Off-board in the list | L | views: "shows rows ... per rule" |
| | AC2 Off-board on detail | D | views: "shows the fields ... Off-board next to Revoke and Suspend" |
| | AC3, AC4, AC5 confirm, one POST with reason, cancel | F | flow: "confirmation", "Cancel and Escape", "sends exactly one POST" |
| | AC6 not offered (OFFBOARDED, authority, no `isAuthority`, no IATTR_M) | L, D | views: rule rows, "no Off-board without isAuthority", read-only, authority |
| | AC7 repeat instead of Off-board | L, D | views |
| | AC8 running up to 75 s | F | flow: running state, 75 s test |
| | AC9 reason rule, error linked, repeat not pre-filled | F | flow: confirmation, repeat |
| | AC10 no close while running, leave guards | F, router, main | flow: running; views: "holds in-app navigation" (the `beforeunload` handler is in `main.ts`, not unit tested) |
| | AC11 focus | F, L, D | flow: focus asserts; views: Close focus on org link, list heading, status heading |
| OFFB-19 | AC1 to AC7 results | F, C | flow: result screens |
| | AC8, AC16 invalidState, text from the re-read participant | F | flow: "409 invalidState picks its text ..." |
| | AC9 resourceInUse, no retry | F | flow: table and POST count |
| | AC10 403, 404, 500, 503 | F, L, D | flow: table; views: 404 removes row, 404 on detail |
| | AC11 list read again after Close | L | views: "Off-board from the list" |
| | AC12 NO_ADDRESS and counts | F | flow: NO_ADDRESS |
| | AC13 401 | F, L | flow, views: login called once |
| | AC14 400, 406, unknown | F | flow, problem tests |
| | AC15 no answer | F | flow: fake timers, connection failure |
| | AC17 repeat from an error state | F | flow: 503 reading Offboarding |
| | AC18 what-next texts | F | flow: three STOPPED cases |
| OFFB-20 | AC1 to AC5 status column, detail status, Offboarding not final | L, D | views |
| | AC6, AC7 clear filter, two values | L | views: "choosing and clearing" |
| | AC8, AC9 disabled with reason on hover and focus | L, D, A | views: tooltip tests, detail rules |
| | AC10 filter and page in the address, pager | L | views: "reads the filter ...", pager test, back link |
| | AC11 unknown status dropped with note | L | views, problem tests |
| OFFB-27 | AC1 forced offer only without FAILED | F | flow: STOPPED cases |
| | AC2 request dialog and pending confirmation | F | flow: forced request |
| | AC3 pending marker, Review replaces Off-board | D | views |
| | AC4 review shows requester, time, reason, expiry, checks; confirm, cancel, close | F, D | flow, views |
| | AC5 own request, no confirm | F | flow |
| | AC6 FORCED result | F | flow |
| | AC7 409 sameOperator, invalidState, resourceInUse | F | flow: forced errors |

## Not done, gaps and spec observations
- Not run in a real browser or container (rules): no Playwright pass, nginx proxies, non-root startup and Keycloak login (`src/auth.ts` `initAuth`) are untested. `src/main.ts` is excluded from coverage.
- OFFB-18 AC10 "browser's Back button": covered by the router guard; confirmed only through `router.push` in a unit test.
- Renew has no catalogue text and no specified API call (assumption above). Revoke has no confirmation text.
- SCREENS D1.7 (400 returns to the form) conflicts with OFFB-19 AC14; AC14 followed.
- SCREENS says the list shows no pager on an empty list; a one-page list shows "Page 1 of 1" with both buttons disabled.
- The forced result text `offb.forced.confirmedBy` falls back to the current user name if the answer has no `forcedRequest`.
- The `notification` line is shown for COMPLETED and FORCED only, and not for state NOT_APPLICABLE.
- `getParticipant` of the Identity Provider is assumed to answer `isAuthority`; without it Off-board is hidden (m10).
- Page-address time format uses the browser's `toLocaleString` (U16 says "the frontend's existing format", which does not exist here).
- "Created on" in the list shows the date only; SC2 shows date and time.
