# Offboarding UI (stand-in for the Identity Provider frontend)

Decision E109: a standalone Vue 3 + Vite + TypeScript app, PrimeVue 4 in unstyled mode and TailwindCSS 4, served by nginx. It builds the participant list SC1, the participant detail SC2, the off-boarding dialog D1 and the forced off-boarding dialog D2 of `specs/ux` (stories OFFB-18, OFFB-19, OFFB-20, OFFB-27).

Source: `work/ui/`. Build: `npm run build`. Tests: `npm test` (vitest with v8 coverage, report in `work/ui/coverage/`).

## What it does

- **SC1** `/identity-provider/participants`: the list from `listParticipants` (`GET /tier1/v2/participants?page=<n-1>&pageSize=10&statuses=...`), columns Organisation, Participant id, Created on, Status, Actions; the status filter (multi-select with removable chips and Clear filter); the result count in a polite live region; the pager (Previous, "Page n of m", Next; none on an empty list). Operators (IATTR_M) get Revoke, the padlock (Suspend or Re-activate by the credential state), Off-board (only ACTIVE with `isAuthority` present and false) or Repeat off-boarding (OFFBOARDING). Every other user gets the read-only view (U23): status and filter, no actions.
- **SC2** `/identity-provider/participants/{participantId}`: `getParticipant`; Status with its explanation, Status since, Contact e-mail, Created on; for an operator and an ACTIVE participant also `listForcedOffboardingRequests?states=PENDING`; a pending request (not past `expiresAt`, D146) shows `participants.status.forcedPending` and Review forced off-boarding in the place of Off-board. Suspend, Revoke, and in the credentials section Re-activate and Renew, follow AD-06 and U8.
- **D1**: confirmation (and repeat confirmation) with the required reason; running state (indeterminate bar, cannot be closed, router guard and `beforeunload` warning, 75 second limit); result views COMPLETED (with or without address), STOPPED (every check, what-next texts, forced hint and Request forced off-boarding only with NOT_POSSIBLE and no FAILED), INTERRUPTED (exact counts, Repeat off-boarding), FORCED (who asked, who confirmed, reason); error view with the re-read status line.
- **D2**: request with reason (D2.1), request sent with expiry (D2.2), review by another operator with requester, time, reason, expiry and the checks that could not be performed (read with `getOffboarding` of `basedOnOffboardingId`) (D2.3), review by the requester without a confirm button (D2.4), cancelled (D2.5), and the D2 errors.
- **Login**: keycloak-js 26.2.5, `onLoad: login-required`, authorization code with PKCE S256, public client from `/config.json`. Every API call carries `Authorization: Bearer <token>` (refreshed when it has less than 30 seconds left). Roles from `realm_access.roles` and `resource_access['offboarding-be'].roles`; IATTR_M makes an operator. The user line uses `app.user`.
- **Focus (P8, M20)**: Cancel in confirmations, the dialog container in running, the result or error heading in results, Close in the review; Tab is kept inside the dialog; after Close the organisation link of the row (SC1), the list heading if the row is gone, or the Status field heading (SC2).

## Texts

All wording is read by key from `src/texts.json`, a copy of `specs/ux/texts.json`, through `t(key, params)` (`src/lib/texts.ts`), which fills `{placeholder}`s. Three keys that the catalogue marks as existing but does not list are in `src/texts.extra.json`: `participants.action.renew` ("Renew"), `participants.detail.loading` and `participants.detail.error`. The catalogue always wins over the extra file. The only literal characters in templates are the text marks of P3 (`[ok]`, `[x]`, `[?]`, `[-]`, hidden from screen readers), the chip remove glyph `x` (hidden, the button is named by `participants.filter.chip.remove.aria`), the dropdown glyph `v` (hidden), and the colon between `offb.result.notification.label` and its value (as in the wireframes).

## Routes and configuration

| Route | Screen |
|---|---|
| `/identity-provider/participants?statuses=...&page=n` | SC1 (page counted from 1, omitted for page 1) |
| `/identity-provider/participants/{participantId}` | SC2 (the list query is carried along so Back keeps filter and page) |
| `/` and anything else | redirect to SC1 |

nginx (`work/ui/nginx.conf`) listens on 8080, serves `index.html` for every unknown path (history mode), `/healthz` (200), `/config.json` (written at start by `/docker-entrypoint.d/40-ui-config.sh` from `UI_ISSUER`, `UI_CLIENT_ID`, `UI_API_BASE`, `UI_IDP_BASE`), proxies `/v1/` to `http://backend:8080` (path kept, `proxy_read_timeout 90s`) and `/tier1/v2/` to `http://stubs:8080/idp/tier1/v2/` (rewrite), both through variables with `resolver 127.0.0.11 valid=10s` (E119), passing the Authorization header.

## How errors are mapped (P5, C29)

`src/lib/api.ts` parses every non-2xx body as JSON; `parseProblemType` (`src/lib/problems.ts`) takes the last part after `:` for a URN (`urn:problem-type:simpl:offboarding:<name>`) and the last path segment for a URL. `errorTextKey(type, status, context, reread)` then chooses the text: the type must be one of the 13 decided types and arrive with its decided status (400 invalidInput, 401 authenticationRequired, 403 accessDenied, 404 resourceNotFound, 405 methodNotAllowed, 406 notAcceptable, 409 invalidState, resourceInUse, sameOperator, 413 payloadTooLarge, 415 unsupportedMediaType, 500 internalError, 503 dependencyUnavailable); otherwise, or without a problem body, `offb.error.unknown`. methodNotAllowed has no text of its own and uses `offb.error.unknown` (P5). Context decides the 409 texts: D1 invalidState uses the re-read participant (OFFBOARDED, `isAuthority` true, else general), D2.1 invalidState uses `notForceable`, D2.3 confirm or cancel uses `forcedNotPending`; resourceInUse in D2 uses `resourceInUse.forced`. Title and detail are never shown; `instance` is shown with `offb.error.reference`. No answer within 75 seconds (AbortController) or a failed connection gives `offb.error.noAnswer`. Every error except 401 and a D1 404 reads the participant again (`getParticipant`) and shows `offb.result.statusNow` or `participants.status.unreadable`, plus Repeat off-boarding when the status is OFFBOARDING. After 401 there is no status line and Close calls the Keycloak login (`prompt=login`). After a D1 404 the participant is marked gone for the session, so it is no longer listed, and SC2 returns to SC1. The UI never repeats a call by itself.

## Acceptance criteria to component and own test

Test files are in `work/ui/tests/`: `dialog.test.ts` (D), `screens.test.ts` (S), `problems.test.ts` (P), `filter.test.ts` (F), `auth.test.ts` (A).

| Criterion | Component | Own test |
|---|---|---|
| OFFB-18 AC1 | ParticipantList (row actions) | S "shows the operator actions by status and isAuthority" |
| OFFB-18 AC2 | ParticipantDetail (action bar) | S detail tests (Off-board absence or presence by state); not a dedicated ACTIVE test |
| OFFB-18 AC3 | ParticipantList, OffboardingDialog confirm | S "opens the confirmation from Off-board without a call" |
| OFFB-18 AC4 | OffboardingDialog `runCall` | D "sends one POST with the reason and shows the completed result" |
| OFFB-18 AC5 | OffboardingDialog `cancel`, Escape | D "Cancel and Escape close without a call" |
| OFFB-18 AC6 | ParticipantList, ParticipantDetail | S operator actions (authority, missing isAuthority, OFFBOARDED), read-only NOTARY, OFFBOARDED detail |
| OFFB-18 AC7 | ParticipantList, ParticipantDetail | S operator actions (OFFBOARDING row), OFFBOARDING detail |
| OFFB-18 AC8 | OffboardingDialog running, `OFFBOARDING_TIME_LIMIT_MS` | D "stays running ... after 75 seconds shows no answer" |
| OFFB-18 AC9 | ReasonField, `isValidReason` | D confirmation test (disabled, error on blur, aria-describedby), D INTERRUPTED test (repeat field empty), F reason rule |
| OFFB-18 AC10 | OffboardingDialog (Escape ignored, no outside click, beforeunload), router `leaveGuard` | D 75 second test (Escape ignored), S "leave guard" |
| OFFB-18 AC11 | OffboardingDialog `focusForPhase`, list `onDialogClosed` | D (focus on Cancel, container, result heading, Close); focus after Close on the row link is not unit-tested |
| OFFB-19 AC1 | OffboardingDialog result COMPLETED | D "sends one POST ... completed result" |
| OFFB-19 AC2 | CheckList, STOPPED view | D "STOPPED shows every check ..." |
| OFFB-19 AC3 | CheckList (own text and mark) | D STOPPED tests |
| OFFB-19 AC4 | CheckList (all rows at once) | D STOPPED test (FAILED with NOT_POSSIBLE; both-FAILED rendering is the same path) |
| OFFB-19 AC5 | INTERRUPTED view | D "INTERRUPTED shows the counts and Repeat off-boarding" |
| OFFB-19 AC6 | `toRepeat`, repeat confirmation | D INTERRUPTED test |
| OFFB-19 AC7 | CheckList NOT_APPLICABLE | D "STOPPED with only NOT_POSSIBLE and NOT_APPLICABLE" |
| OFFB-19 AC8 | `showError`, `errorTextKey` | D invalidState type test, P invalidState |
| OFFB-19 AC9 | resourceInUse text, single POST | D per-type test resourceInUse (one POST) |
| OFFB-19 AC10 | error view, re-read, goneIds | D per-type tests accessDenied, resourceNotFound, internalError, dependencyUnavailable; D "after 404 Close marks the participant gone" |
| OFFB-19 AC11 | list and detail `onDialogClosed` re-read | indirectly (S list tests); not a dedicated test |
| OFFB-19 AC12 | COMPLETED view notification and counts | D "COMPLETED without address" |
| OFFB-19 AC13 | 401 view, `session().login()` | D per-type authenticationRequired (no status line), D "after 401 Close leads to the login" |
| OFFB-19 AC14 | `errorTextKey` strict type and status | D per-type invalidInput, notAcceptable; D "a known status with an unknown type ..."; P C29 cases |
| OFFB-19 AC15 | `call` time limit, NoAnswerError | D 75 second test, D "a failed connection shows no answer" |
| OFFB-19 AC16 | `errorTextKey` with re-read | D "409 invalidState takes its text from the participant read again" |
| OFFB-19 AC17 | error view Repeat | D "an error whose re-read status is OFFBOARDING offers Repeat" |
| OFFB-19 AC18 | STOPPED what-next texts | D both STOPPED tests (both texts; only notPossible) |
| OFFB-20 AC1 | StatusBadge in list | S operator and NOTARY tests |
| OFFB-20 AC2 | ParticipantDetail status field | S detail tests |
| OFFB-20 AC3 | list without filter | S operator actions test (OFFBOARDED row listed) |
| OFFB-20 AC4 | StatusFilter, `listParticipantsUrl` | S dropped-status test (OFFBOARDED call), F url |
| OFFB-20 AC5 | StatusBadge note, Repeat for IATTR_M only | S operator and NOTARY tests |
| OFFB-20 AC6 | Clear filter | S page test (Clear filter empties the query) |
| OFFB-20 AC7 | StatusFilter multi-select | S page test (three statuses), F repeated statuses |
| OFFB-20 AC8 | ActionButton disabled with reason | S "OFFBOARDING participant ...", S operator actions (padlock), S disabled-action tests |
| OFFB-20 AC9 | ActionButton disabled with reason | S "OFFBOARDED participant ..." |
| OFFB-20 AC10 | page in the address, PagerBar | S "keeps the page in the address, shows Page 2 of 3" |
| OFFB-20 AC11 | `parseStatuses`, dropped note | S "drops an unknown status", F |
| OFFB-27 AC1 | STOPPED forced hint and action | D both STOPPED tests |
| OFFB-27 AC2 | D2.1 request, D2.2 sent | D "STOPPED with only NOT_POSSIBLE ..." (disabled until valid, one call, pending heading) |
| OFFB-27 AC3 | ParticipantDetail pending | S "shows the pending forced request" |
| OFFB-27 AC4 | D2.3 review | D "another operator sees requester, reason, expiry, the checks ..." |
| OFFB-27 AC5 | D2.4 own request | D "the requester sees the own-request text and no confirm button" |
| OFFB-27 AC6 | FORCED view | D "FORCED shows who asked, who confirmed and the reason" |
| OFFB-27 AC7 | D2 errors | D "cancel request ... a 409 sameOperator on confirm", P forced texts |

axe-core 4.14.1 runs (in jsdom, colour contrast disabled because jsdom has no layout) on the list (operator and read-only), the detail, the D1 confirmation, running, result and error states, the D2 request and review, and the disabled-action button: no violations.

## Not implemented, assumptions, gaps

- **Own request (D2.4)**: the brief mentioned "confirm disabled with reason"; OFFB-27 AC5, SCREENS D2.4 and the wireframe say there is **no** confirm button. The UI follows the criterion: no confirm button, the `offb.forced.review.ownRequest` text, Cancel request and Close. Own is decided by `requestedBy` equal to the token `sub` (or the user name).
- **Expired request (D146)**: there is no text for a request state; a PENDING request past `expiresAt` is not offered on SC2, and an open review shows `offb.error.invalidState.forcedNotPending` without Confirm or Cancel request.
- **Credential actions** (Revoke, Suspend, Re-activate, Renew) call the published operations directly without a confirmation and send the action's own text as `reason`, since the catalogue has no texts for the existing frontend's flows (U1). Their errors are not shown; the list or detail is read again.
- **Detail loading and error** and **Renew** use the three keys in `texts.extra.json` (not in the decided catalogue).
- **User names**: requester and confirmer are shown as the ids the API gives (no user directory).
- **Dates** use `en-GB` medium format in the browser's time zone (U16 says the frontend's existing format, which is not known).
- **Status line after a D1 404** is not re-read and the participant is hidden for the rest of the session, as U14 says, even if the Identity Provider stub still lists it.
- **PrimeVue** is used in unstyled mode for the indeterminate progress bar only; the dialog, filter and tooltip are own components so the focus rules of P8 can be met exactly. PrimeVue 4.5.5 (MIT) was chosen over 5.x, whose licence is not MIT.
- No end-to-end browser test here (the hidden Playwright suite does that); the type check `vue-tsc` is not part of the build.
