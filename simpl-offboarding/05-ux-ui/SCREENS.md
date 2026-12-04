# Off-boarding a participant: screens and dialogs (step 5)

Status: **draft for the designer** (4 Dec 2026). Written from the approved steps 1 to 4 (`01-requirements/` to `04-acceptance-criteria/`, the UI stories OFFB-18, OFFB-19 and OFFB-20 with their criteria, and OFFB-12 for the e-mail) and the public notes on the Identity Provider frontend and SA03 (credential actions by the governance authority). Nothing here is decided until the designer approves it; open points are in [QUESTIONS.md](QUESTIONS.md) (U1 to U17). U2 to U17 were accepted as proposed on 4 Dec 2026 and carried into steps 2 to 4 (see the journal); U1 stays open, so the texts and layout marked "existing (assumed)" are still to be checked against the frontend. The validation decisions of 4 Dec 2026 (`validation/DECISIONS.md`) added the forced off-boarding with four eyes (decision 3: D1.5 action, D1.8 result, dialog D2, S2 pending state), the exact counts of an interrupted attempt (decision 8, D1.6) and texts for decisions 4 and 9; U18 (how the second operator finds a request) is proposed in QUESTIONS.md.

The process changes one existing screen pair, the participant list and the participant detail of the Identity Provider frontend (route `/identity-provider/participants`, step 2 §2), and adds one dialog and one e-mail. Nothing is redesigned: the new parts sit in the existing layout, next to the existing revoke and suspend actions (A24).

Texts are named by their key in [texts.json](texts.json) (catalogue: [TEXTS.md](TEXTS.md)). Shared behaviour is named by its pattern in [PATTERNS.md](PATTERNS.md) (P1 to P8). Wireframes: [wireframes/README.md](wireframes/README.md). Navigation: [NAVIGATION.md](NAVIGATION.md).

Marks: **new** (does not exist today), **changed** (exists, gains something), **existing** (shown for context, unchanged; its text is assumed, U1).

| Id | Screen or dialog | Kind | Stories |
|---|---|---|---|
| S1 | Participant list | changed | OFFB-18, OFFB-19, OFFB-20 |
| S2 | Participant detail | changed | OFFB-18, OFFB-19, OFFB-20, OFFB-27 |
| D1 | Off-boarding dialog: confirmation, running, result, error | new | OFFB-18, OFFB-19, OFFB-27 |
| D2 | Forced off-boarding dialog: request, request sent, review, cancelled | new | OFFB-27 |
| E1 | E-mail to the participant | new | OFFB-12 |

There is no separate result page: the result of the attempt just made is shown in D1, and only that attempt (S7 of step 3). There is no screen for the migration report of C17 (step 4 README, "Not checked").

## S1 Participant list (changed)

**Purpose.** Find a participant, see its life-cycle status, and start or repeat its off-boarding.

**Who sees it.** Users who can read the list today: role IATTR_M (all actions) and read-only roles such as NOTARY (no off-boarding action, C20; the status column and filter, U13, OFFB-20 AC1). Other users do not reach it (unchanged).

**Reached from.** The Identity Provider frontend's navigation (existing); "Back to participants" on S2; closing D1 when D1 was opened from S1.

**Data.** `listParticipants` (`GET /tier1/v2/participants`), with `statuses` when the filter is set (C15). Each item carries `status` and `isAuthority`.

### Elements

| Element | Kind | Text key | Notes |
|---|---|---|---|
| Page title | existing | `participants.list.title` | |
| Status filter, label | new | `participants.filter.status.label` | |
| Status filter, multi-select of the three statuses | new | `participants.filter.status.all` (nothing selected), options `participants.status.ACTIVE`, `participants.status.OFFBOARDING`, `participants.status.OFFBOARDED`; accessible name `participants.filter.status.aria` | Several values allowed (C15). Each chosen status shows as a removable chip. Sends `statuses` once per chosen value. Kept in the page address so it survives D1 and the way back from S2 (U9). |
| Clear filter | new | `participants.filter.clear` | Shown when a status is chosen; removes every chosen status (OFFB-20 AC6). |
| Result count | existing (assumed) | `participants.list.count`, `participants.list.countOne` | |
| Column Organisation | existing (assumed) | `participants.list.column.organisation` | Links to S2. |
| Column Participant id | existing (assumed) | `participants.list.column.id` | |
| Column Created on | existing (assumed) | `participants.list.column.created` | |
| Column Status | new | `participants.list.column.status`; cell: `participants.status.ACTIVE`, `participants.status.OFFBOARDING` with the second line `participants.status.OFFBOARDING.note`, `participants.status.OFFBOARDED` | P7. Offboarding is never shown as final (OFFB-20 AC5). |
| Column Actions | existing (assumed) | `participants.list.column.actions` | |
| Revoke, Suspend | existing | `participants.action.revoke`, `participants.action.suspend` | Unchanged for an Active participant. Offboarding: Revoke stays available, Suspend disabled with reason `participants.action.disabled.offboarding`. Offboarded: both disabled with reason `participants.action.disabled.offboarded` (P2, U8, step 2 AD-06, OFFB-20 AC8, AC9). |
| Off-board | new | `participants.action.offboard`; accessible name `participants.action.offboard.aria` | Only for role IATTR_M, status ACTIVE and `isAuthority` false (OFFB-18 AC1, AC6, C20). Not shown otherwise (P2, exception decided by C20). Opens D1 confirmation. |
| Repeat off-boarding | new | `participants.action.repeatOffboard`; accessible name `participants.action.repeatOffboard.aria` | Only for role IATTR_M and status OFFBOARDING, instead of Off-board (OFFB-18 AC7, OFFB-20 AC5). Opens D1 repeat confirmation. |

### States

| State | What is shown |
|---|---|
| Loading | existing loader with `participants.list.loading` |
| Loaded | rows as above |
| Empty, no filter | `participants.list.empty` |
| Empty, filter set | `participants.list.emptyFiltered` and `participants.filter.clear` (wireframe S1-list-empty) |
| List cannot be loaded | `participants.list.error` and the button `participants.list.retry` (repeats the same `listParticipants` call) |
| Read-only role | no Off-board, no Repeat off-boarding (wireframe S1-list-readonly) |
| Disabled actions | existing actions disabled with their reason, shown on hover and keyboard focus (P2, U8) |
| After D1 closes | the list is read again with the same filter, so every row shows its current status (OFFB-19 AC11, P6) |

### Actions

| Action | API operation | Next |
|---|---|---|
| Choose or remove a status, Clear filter | `listParticipants` with `statuses` | S1, filtered |
| Organisation name | `getParticipant` | S2 |
| Off-board | none (OFFB-18 AC3) | D1 confirmation |
| Repeat off-boarding | none (OFFB-19 AC6) | D1 repeat confirmation |
| Revoke, Suspend | existing operations, unchanged | existing flows |

## S2 Participant detail (changed)

**Purpose.** See one participant, its status and since when, and act on it.

**Who sees it.** As S1.

**Reached from.** The organisation name in S1; closing D1 when D1 was opened from S2.

**Data.** `getParticipant` (`GET /tier1/v2/participants/{participantId}`): `status`, `statusChangeTimestamp`, `applicantEmail`, `isAuthority`. For role IATTR_M and an ACTIVE participant also `listForcedOffboardingRequests` with `states` PENDING (one call per page, OFFB-27).

### Elements

| Element | Kind | Text key | Notes |
|---|---|---|---|
| Back link | existing (assumed) | `participants.detail.back` | To S1 with the filter kept. |
| Title | existing | (the organisation name, data) | |
| Organisation, Participant id, Contact e-mail, Created on | existing (assumed) | `participants.detail.field.organisation`, `participants.detail.field.id`, `participants.detail.field.contactEmail`, `participants.detail.field.created` | Contact e-mail is `applicantEmail`, the address of E1 (A13). |
| Status | new | `participants.detail.field.status`; value as in S1; explanation `participants.status.OFFBOARDING.detail` or `participants.status.OFFBOARDED.detail` | P7 (OFFB-20 AC2, AC5). |
| Status since | new | `participants.detail.field.statusSince` | `statusChangeTimestamp`, in the frontend's existing date and time format and the user's time zone (U16). |
| Revoke, Suspend | existing | as S1 | as S1 (U8). |
| Re-activate, Renew | existing (assumed, in the credentials section; their texts are not in the catalogue) | existing texts; reasons `participants.action.disabled.offboarding`, `participants.action.disabled.offboarded` | Disabled with the matching reason for an Offboarding or Offboarded participant; the Identity Provider would refuse them with 409 (AD-06, U8, OFFB-20 AC8, AC9). |
| Off-board | new | as S1 | Same rule as S1 (OFFB-18 AC2, AC6). |
| Repeat off-boarding | new | as S1 | Same rule as S1 (OFFB-18 AC7). |
| Forced request waiting | new | `participants.status.forcedPending` under the status | Only when a forced request for the participant is PENDING (OFFB-27 AC3). |
| Review forced off-boarding | new | `participants.action.reviewForced`; accessible name `participants.action.reviewForced.aria` | Only for role IATTR_M and a PENDING forced request; replaces Off-board. Opens D2.3 for another operator, D2.4 for the requester. |
| Credentials section | existing | `participants.detail.credentials` | Unchanged. |

### States

| State | What is shown |
|---|---|
| Loading, cannot be loaded | existing behaviour |
| ACTIVE | Off-board shown (role IATTR_M, not the authority); wireframe S2-detail-active |
| OFFBOARDING | Repeat off-boarding shown, status explained as not finished; wireframe S2-detail-offboarding |
| OFFBOARDED | no off-boarding action, status explained as final; wireframe S2-detail-offboarded |
| ACTIVE with a pending forced request | `participants.status.forcedPending`, Review forced off-boarding instead of Off-board; wireframe S2-detail-forced-pending |
| Governance authority (`isAuthority` true) | no off-boarding action (C20) |
| After D1 closes | the participant is read again (P6) |

### Actions

As S1, except that the organisation link is replaced by the back link.

## D1 Off-boarding dialog (new)

**Purpose.** Ask for confirmation (OB-R01), show that the off-boarding runs, and show its result or the error. One modal dialog that moves through its states; it opens over S1 or S2 and returns there.

**Who sees it.** Role IATTR_M only (it can only be opened from the off-boarding actions).

**Reached from.** Off-board or Repeat off-boarding on S1 or S2; Repeat off-boarding inside D1 (interrupted result).

The dialog title is `offb.confirm.title` or `offb.confirmRepeat.title` in the confirmation states, `offb.running.title` while running, and `offb.result.title` in every result and error state.

### D1.1 Confirmation (P1)

| Element | Text key | Notes |
|---|---|---|
| Title | `offb.confirm.title` | |
| What it does | `offb.confirm.intro`, `offb.confirm.checks`, `offb.confirm.effects` | |
| That it is final | `offb.confirm.final` | |
| Which participant | `offb.confirm.participantId` | So the operator can check the id (OB-R01 "chosen by its participant id"). |
| Cancel | `offb.confirm.cancel` | Initial focus. Closes D1, no call (OFFB-18 AC5). Escape does the same. |
| Off-board | `offb.confirm.submit` | Sends `offboardParticipant` once; disabled from the first activation (OFFB-18 AC4); moves to D1.3. |

Wireframe: D1-confirm.

### D1.2 Repeat confirmation (P1)

Shown for a participant in OFFBOARDING, from S1, S2 or the interrupted result (OFFB-19 AC6, C20).

| Element | Text key | Notes |
|---|---|---|
| Title | `offb.confirmRepeat.title` | |
| What it does | `offb.confirmRepeat.intro`, `offb.confirmRepeat.effects` | The checks are not run again (AD-04). |
| That it is final | `offb.confirm.final` | |
| Which participant | `offb.confirm.participantId` | |
| Cancel | `offb.confirm.cancel` | As D1.1. |
| Repeat off-boarding | `offb.confirmRepeat.submit` | Sends `offboardParticipant` once; moves to D1.3. |

Wireframe: D1-confirm-repeat.

### D1.3 Running (P4)

| Element | Text key | Notes |
|---|---|---|
| Title | `offb.running.title` | |
| Progress | indeterminate bar; status region with `offb.running.aria` | No percentage: the call is one synchronous request (AD-10). |
| What happens | `offb.running.body` | Up to 60 seconds (A22, OFFB-18 AC8). The UI waits at most 75 seconds, then D1.7 `offb.error.noAnswer`; the Tier 1 gateway's limit is above 60 seconds (step 2 AD-10, U4). |
| Keep open | `offb.running.keepOpen` | |
| Leaving the page | `offb.running.leaveWarning` | Browser leave confirmation while the call runs (U3). |

No close button; Escape does nothing (U3). Moves to D1.4 to D1.6 on a 201 answer (D1.8 for FORCED, after D2.3), to D1.7 otherwise. Wireframe: D1-running.

### D1.4 Result: completed (P3)

Answer 201 with `result` COMPLETED (OFFB-19 AC1).

| Element | Text key | Notes |
|---|---|---|
| Heading | `offb.result.completed.heading` | |
| Body | `offb.result.completed.body` | |
| Status now | `offb.result.statusNow` with `participants.status.OFFBOARDED` | From `participant.status` of the answer. |
| Checks | `offb.result.checks.heading`; per check `offb.result.check.ACTIVE_CONTRACTS` or `offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS` with its outcome text (P3) | Empty `checks` after a repeat: `offb.result.checks.notRun` (AD-04). |
| Counts | `offb.result.revokedCredentials`, `offb.result.disabledAccounts` | From `revokedCredentials`, `disabledAccounts` (C10). |
| E-mail | `offb.result.notification.label` with `offb.result.notification.QUEUED`, `offb.result.notification.SENT` or `offb.result.notification.NO_ADDRESS` | C12: NO_ADDRESS is shown to the operator (U7). |
| Reference | `offb.result.reference` | The attempt id. |
| Close | `offb.result.close` | Closes D1; S1 or S2 is read again (P6). |

Wireframes: D1-result-completed, D1-result-completed-repeat.

### D1.5 Result: stopped (P3)

Answer 201 with `result` STOPPED (OFFB-19 AC2, AC3, AC4, AC7).

| Element | Text key | Notes |
|---|---|---|
| Heading | `offb.result.stopped.heading` | |
| Body | `offb.result.stopped.body` | |
| Status now | `offb.result.statusNow` with `participants.status.ACTIVE` | |
| Checks | `offb.result.checks.heading`; every check of the answer, each with its outcome (the contract help names both kinds of cause, an agent that does not answer and a credential without a recorded agent, U10): `offb.result.outcome.PASSED`, `offb.result.outcome.FAILED` (with `activeCount`), `offb.result.outcome.NOT_POSSIBLE` with `offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS` or `offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_RESOURCE_DESCRIPTIONS`, `offb.result.outcome.NOT_APPLICABLE` with `offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_CONTRACTS` or `offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_RESOURCE_DESCRIPTIONS` | All failed checks at once (AD-03). FAILED and NOT_POSSIBLE look different in text and mark, not only colour (P3, P8). |
| What next | `offb.result.stopped.next` | |
| Forced off-boarding hint | `offb.result.stopped.forcedHint` | Only when at least one check is NOT_POSSIBLE and none is FAILED (F2, OFFB-27 AC1). |
| Reference | `offb.result.reference` | |
| Close | `offb.result.close` | No "try again" button: the participant must act first (BP-OB.04); Off-board stays on S1 and S2. |
| Request forced off-boarding | `offb.result.requestForced` | Same condition as the hint; opens D2.1 (OFFB-27 AC1). Not shown when a check FAILED. |

Wireframes: D1-result-stopped-failed, D1-result-stopped-not-possible.

### D1.6 Result: interrupted (P3)

Answer 201 with `result` INTERRUPTED (OFFB-19 AC5).

| Element | Text key | Notes |
|---|---|---|
| Heading | `offb.result.interrupted.heading` | |
| Body | `offb.result.interrupted.body` | Says credentials or accounts (S1 of step 3; U12). |
| Status now | `offb.result.statusNow` with `participants.status.OFFBOARDING` | |
| Checks | as D1.4 | Empty after a repeat: `offb.result.checks.notRun`. |
| Counts | `offb.result.revokedCredentials`, `offb.result.disabledAccounts`, `offb.result.failedRevocations`, `offb.result.failedAccounts` | Exact counts of the attempt (decision 8); the two failed counts are shown only when above 0. |
| Reference | `offb.result.reference` | |
| Close | `offb.result.close` | |
| Repeat off-boarding | `offb.result.repeat` | Moves to D1.2 (OFFB-19 AC6). |

Wireframe: D1-result-interrupted.

### D1.8 Result: forced (P3, P9)

Answer 201 with `result` FORCED, after a second operator confirmed a forced request in D2.3 (OFFB-27 AC6).

| Element | Text key | Notes |
|---|---|---|
| Heading | `offb.result.forced.heading` | |
| Body | `offb.result.forced.body` | |
| Who and why | `offb.forced.requestedBy`, `offb.forced.confirmedBy`, `offb.forced.reason` | From `forcedRequest`; user names as the frontend shows them, else the user id. The reason is shown as typed. |
| Status now | `offb.result.statusNow` with `participants.status.OFFBOARDED` | |
| Checks | as D1.5, with the outcome texts and help (P3) | Shows which checks could not be performed. |
| Counts | `offb.result.revokedCredentials`, `offb.result.disabledAccounts` | |
| E-mail | as D1.4 | The same e-mail as a completed off-boarding (F4). |
| Reference | `offb.result.reference` | |
| Close | `offb.result.close` | |

Wireframe: D1-result-forced. A forced attempt that ends INTERRUPTED or STOPPED uses D1.6 or D1.5.

### D1.7 Error (P5)

Any answer other than 201, or no answer. The status line is read again from the Identity Provider (`getParticipant`) before it is shown (OFFB-19 AC8, AC10; P6). The UI never sends the call again by itself (OFFB-19 AC9).

| Answer | Problem type | Text key | Status line |
|---|---|---|---|
| 400 | `invalidInput` | `offb.error.invalidInput` | re-read |
| 401 | `authenticationRequired` | `offb.error.authenticationRequired` | none (the session has ended); the frontend's existing login flow follows |
| 403 | `accessDenied` | `offb.error.accessDenied` | re-read |
| 404 | `resourceNotFound` | `offb.error.resourceNotFound` | none: the re-read gives 404 too, the row is removed from S1 and S2 goes back to S1 (U14) |
| 406 | `notAcceptable` | `offb.error.notAcceptable` | re-read |
| 409 | `invalidState`, re-read status OFFBOARDED | `offb.error.invalidState.offboarded` | re-read |
| 409 | `invalidState`, re-read `isAuthority` true | `offb.error.invalidState.authority` | re-read |
| 409 | `invalidState`, otherwise | `offb.error.invalidState` | re-read |
| 409 | `resourceInUse` | `offb.error.resourceInUse` | re-read |
| 500 | `internalError` | `offb.error.internalError` | re-read |
| 503 | `dependencyUnavailable` | `offb.error.dependencyUnavailable` | re-read (can be OFFBOARDING after C9; then Repeat off-boarding is on S1 and S2) |
| any other answer or type | | `offb.error.unknown` | re-read |
| no answer within 75 seconds, or the connection fails | | `offb.error.noAnswer` | re-read (U4, OFFB-19 AC15) |

Every error state shows the heading `offb.error.heading`, the text, the status line `offb.result.statusNow` (or `participants.status.unreadable` when the re-read fails), the reference `offb.error.reference` with the problem's `instance` when there is one, and `offb.result.close`.

Wireframes: D1-error-in-use, D1-error-invalid-state.

### D1 actions

| Action | API operation | Next |
|---|---|---|
| Off-board (D1.1), Repeat off-boarding (D1.2) | `offboardParticipant` (`POST /v1/participants/{participantId}/offboardings`), operator token | D1.3, then D1.4 to D1.7 |
| Cancel (D1.1, D1.2), Escape | none | back to S1 or S2, nothing changed |
| Close (D1.4 to D1.7) | `listParticipants` (S1) or `getParticipant` (S2) | back to S1 or S2 with the current status |
| Repeat off-boarding (D1.6) | none | D1.2 |
| Request forced off-boarding (D1.5) | none | D2.1 |
| Status line in D1.7 | `getParticipant` | stays in D1.7 |

The UI does not call `getOffboarding`: the 201 answer already holds the attempt. Reading the attempt again (for example to see notification SENT) is not offered in the minimum scope (S7; U7).

While D1.3 runs the dialog cannot be closed and leaving the page asks first (U3); the call goes on if the page is left anyway, and the status column then shows the outcome.

## D2 Forced off-boarding dialog (new)

**Purpose.** Let one operator request a forced off-boarding with a reason, and a second operator confirm it (four eyes, OB-R16, AD-20, decision 3). One modal dialog with its states; it opens over D1.5 (request) or S2 (review) and returns there.

**Who sees it.** Role IATTR_M only. D2.3 for any operator who did not make the request, D2.4 for the requester (F1).

**Reached from.** Request forced off-boarding in D1.5; Review forced off-boarding on S2.

The dialog title is `offb.forced.request.title` in D2.1 and `offb.forced.review.title` in D2.2 to D2.5.

### D2.1 Request (P1, P9)

| Element | Text key | Notes |
|---|---|---|
| Title | `offb.forced.request.title` | |
| Why | `offb.forced.request.intro` | |
| Checks that could not be performed | `offb.result.check.*` with `offb.result.outcome.NOT_POSSIBLE` | From the stopped attempt just shown. |
| Four eyes | `offb.forced.request.fourEyes` | Says that nothing happens before a second operator confirms, and that the request expires after 3 working days (F3). |
| Never for active items | `offb.forced.request.notFailed` | |
| Reason | label `offb.forced.request.reason.label`, help `offb.forced.request.reason.help`, error `offb.forced.request.reason.error` | Multi-line field, required, 20 to 2000 characters, not only spaces. The error shows when the field is left too short. |
| Which participant | `offb.confirm.participantId` | |
| Cancel | `offb.confirm.cancel` | Initial focus. Closes D2, no call. |
| Send request | `offb.forced.request.submit` | Disabled until the reason is valid; sends `createForcedOffboardingRequest` once; moves to D2.2. |

Wireframe: D2-request.

### D2.2 Request sent (P9)

| Element | Text key | Notes |
|---|---|---|
| Heading | `offb.forced.pending.heading` | |
| Body | `offb.forced.pending.body` | `{expiresAt}` from the answer, in the frontend's date and time format and the user's time zone (U16). |
| Reason | `offb.forced.reason` | As sent. |
| Reference | `offb.forced.reference` | The request id. |
| Close | `offb.result.close` | Back to S1 or S2, read again (P6). |

Wireframe: D2-request-sent.

### D2.3 Review, another operator (P1, P9)

| Element | Text key | Notes |
|---|---|---|
| Title | `offb.forced.review.title` | |
| Who and when | `offb.forced.review.intro` | `{requestedBy}`, `{requestedAt}`. |
| Reason | `offb.forced.reason` | Shown as typed by the requester. |
| Expiry | `offb.forced.review.expires` | |
| What happens | `offb.forced.review.effects`, `offb.confirm.final` | |
| Reference | `offb.forced.reference` | |
| Close | `offb.result.close` | Initial focus. No call. |
| Cancel request | `offb.forced.review.cancelRequest` | Sends `cancelForcedOffboardingRequest`; moves to D2.5. |
| Confirm forced off-boarding | `offb.forced.review.confirm` | Destructive style. Sends `confirmForcedOffboardingRequest` once, disabled from the first activation; moves to D1.3 running, then D1.8 (FORCED), D1.5 (a check now FAILED), D1.6 or D1.7. |

Wireframe: D2-review.

### D2.4 Review, the requester (P9)

As D2.3, but with `offb.forced.review.ownRequest` in the place of the effects and **no** confirm button: only Close and Cancel request (OFFB-27 AC5). The server refuses the requester anyway (409 sameOperator, OFFB-26 AC2).

Wireframe: D2-review-own.

### D2.5 Cancelled

`offb.forced.cancelled` and Close. No wireframe: the layout of D2.2 with this text.

### D2 errors (P5)

As D1.7, with these answers of the forced request operations; the status line is read again.

| Answer | Problem type | Text key |
|---|---|---|
| 409 | `sameOperator` | `offb.error.sameOperator` |
| 409 | `invalidState`, on the request (D2.1) | `offb.error.invalidState.notForceable` |
| 409 | `invalidState`, on the confirmation or cancellation (D2.3) | `offb.error.invalidState.forcedNotPending` |
| 409 | `resourceInUse` | `offb.error.resourceInUse.forced` |
| 400 | `invalidInput` | `offb.forced.request.reason.error` next to the field (D2.1), else `offb.error.invalidInput` |
| 415 | `unsupportedMediaType` | `offb.error.unsupportedMediaType` |
| any other | | as D1.7 |

### D2 actions

| Action | API operation | Next |
|---|---|---|
| Send request (D2.1) | `createForcedOffboardingRequest` (`POST /v1/participants/{participantId}/forcedOffboardingRequests`), operator token | D2.2 or D2 error |
| Review forced off-boarding (S2) | `listForcedOffboardingRequests` with `states` PENDING (already read for S2) | D2.3 or D2.4 |
| Confirm forced off-boarding (D2.3) | `confirmForcedOffboardingRequest` | D1.3, then D1.5, D1.6, D1.8 or D1.7 |
| Cancel request (D2.3, D2.4) | `cancelForcedOffboardingRequest` | D2.5 or D2 error |
| Cancel (D2.1), Close | none | back to D1.5, S1 or S2, read again |

## E1 E-mail to the participant (new)

**Purpose.** Tell the participant that it has been offboarded (OB-R12, BP-OB.06), after a completed or a forced off-boarding alike (F4).

**Who receives it.** The participant's registered contact address, `applicantEmail` (A13). Not written when there is none (C12).

**Sent by.** The Offboarding service, as an `EmailNotification` on the Kafka topic `notifications`, through the Notification Service (AD-13). Plain text, English only (U11).

| Part | Text key | Placeholders |
|---|---|---|
| Subject | `offb.email.subject` | `{organization}`, `{dataSpaceName}` |
| Greeting | `offb.email.body.greeting` | `{organization}` |
| What happened | `offb.email.body.what` | `{offboardedAt}`, `{governanceAuthorityName}`, `{organization}`, `{participantId}`, `{dataSpaceName}` |
| What it means | `offb.email.body.effects` | `{organization}` |
| Final | `offb.email.body.final` | `{organization}` |
| Contact | `offb.email.body.contact` | `{governanceAuthorityContact}` |
| Reference | `offb.email.body.reference` | `{offboardingId}` (C13: a duplicate can be traced) |

The Offboarding service renders subject and body from these texts and sends them in the `EmailNotification` (step 2 AD-13, I12, U6). Placeholder sources: `organization` and `participantId` from the participant record (I3); `offboardedAt` from `finishedAt` of the attempt, the date only, written out in English ("4 December 2026") in the governance authority's time zone (U16); `offboardingId` is the attempt id; `governanceAuthorityName` is the organisation of the participant with `isAuthority` true; `dataSpaceName` and `governanceAuthorityContact` are two configuration values of the Offboarding service (U6). Wireframe: E1-email.

## UI criteria mapped to the design

Every acceptance criterion of the UI stories (OFFB-18, OFFB-19, OFFB-20), and the e-mail parts of OFFB-12 that need text.

| Criterion | Screen and element | Satisfiable |
|---|---|---|
| OFFB-18 AC1 | S1, Actions column: Off-board next to Revoke and Suspend for an ACTIVE row, role IATTR_M | yes, if the list has Revoke and Suspend per row today (U1) |
| OFFB-18 AC2 | S2, action bar: Off-board next to Revoke and Suspend | yes (U1) |
| OFFB-18 AC3 | S1 or S2 Off-board opens D1.1; no call before confirmation | yes |
| OFFB-18 AC4 | D1.1 Off-board sends one `offboardParticipant`, disabled after the first activation; result in D1.4 to D1.7 | yes |
| OFFB-18 AC5 | D1.1 Cancel or Escape: no call; S1 or S2 unchanged | yes |
| OFFB-18 AC6 | S1 and S2: Off-board not shown for OFFBOARDED, for `isAuthority` true, or without role IATTR_M | yes (hidden, as C20 decided and U2 kept) |
| OFFB-18 AC7 | S1 and S2: Repeat off-boarding instead of Off-board for OFFBOARDING | yes |
| OFFB-18 AC8 | D1.3 running state, up to 60 seconds | yes |
| OFFB-19 AC1 | D1.4 heading and Status now Offboarded; S1 or S2 after Close | yes |
| OFFB-19 AC2 | D1.5, check row ACTIVE_CONTRACTS "Failed: 2 still active"; Status now Active | yes |
| OFFB-19 AC3 | D1.5, NOT_POSSIBLE row: own text, mark and help, distinct from FAILED | yes |
| OFFB-19 AC4 | D1.5, both check rows with their counts in one view | yes |
| OFFB-19 AC5 | D1.6 heading, Status now Offboarding, Repeat off-boarding | yes |
| OFFB-19 AC6 | D1.6 or S1/S2 Repeat off-boarding opens D1.2; call only after confirmation; result in D1.4 to D1.7 | yes |
| OFFB-19 AC7 | D1.5, NOT_APPLICABLE row: "Not applicable" with its reason, neither failed nor not possible | yes |
| OFFB-19 AC8 | D1.7, 409 invalidState texts; status line re-read | yes |
| OFFB-19 AC9 | D1.7, 409 resourceInUse text; no automatic retry | yes |
| OFFB-19 AC10 | D1.7, texts for 403, 404, 500, 503; status line re-read for 403, 500, 503; for 404 the row is removed from S1 and S2 goes back to S1 (reworded, U14) | yes |
| OFFB-19 AC11 | Close of D1 reads S1 or S2 again (P6) | yes |
| OFFB-19 AC12 | D1.4, e-mail line `offb.result.notification.NO_ADDRESS` and the counts `offb.result.revokedCredentials`, `offb.result.disabledAccounts` (U7) | yes |
| OFFB-19 AC13 | D1.7, 401: `offb.error.authenticationRequired`, no status line, Close leads to the existing login (U17) | yes |
| OFFB-19 AC14 | D1.7, 400, 406, unknown answer: `offb.error.invalidInput`, `offb.error.notAcceptable`, `offb.error.unknown`; status line re-read (U17) | yes |
| OFFB-19 AC15 | D1.7, no answer within 75 seconds: `offb.error.noAnswer`; status line re-read (U4, U17) | yes |
| OFFB-20 AC1 | S1, Status column, for IATTR_M and read-only roles (U13) | yes |
| OFFB-20 AC2 | S2, Status field | yes |
| OFFB-20 AC3 | S1 without filter lists OFFBOARDED rows | yes |
| OFFB-20 AC4 | S1 status filter on Offboarded | yes |
| OFFB-20 AC5 | S1 and S2: Offboarding with "Not finished" and Repeat off-boarding | yes |
| OFFB-20 AC6 | S1 Clear filter | yes |
| OFFB-20 AC7 | S1 status filter with two values | yes |
| OFFB-20 AC8 | S1 and S2, OFFBOARDING: Revoke available; Suspend, Re-activate, Renew disabled with `participants.action.disabled.offboarding` (U8) | yes (U1: Re-activate and Renew are assumed in the credentials section) |
| OFFB-20 AC9 | S1 and S2, OFFBOARDED: Revoke, Suspend, Re-activate, Renew disabled with `participants.action.disabled.offboarded` (U8) | yes (U1, as AC8) |
| OFFB-12 AC1 (text) | E1 subject and body, reference carries the attempt id | yes; every placeholder has a source (U6) |
| OFFB-12 AC3 (NO_ADDRESS shown) | D1.4 e-mail line `offb.result.notification.NO_ADDRESS` | yes; checked in the UI by OFFB-19 AC12 (U7) |
| OFFB-27 AC1 | D1.5, `offb.result.stopped.forcedHint` and Request forced off-boarding, only without a FAILED check | yes |
| OFFB-27 AC2 | D2.1 reason field with its rule, Send request disabled until valid, Cancel; D2.2 pending with expiry | yes |
| OFFB-27 AC3 | S2, `participants.status.forcedPending` and Review forced off-boarding (detail page only, U18) | yes |
| OFFB-27 AC4 | D2.3, requester, time, reason, expiry; Confirm, Cancel request, Close | yes |
| OFFB-27 AC5 | D2.4, `offb.forced.review.ownRequest`, no confirm button | yes |
| OFFB-27 AC6 | D1.8 forced result with reason, both operators, checks, counts, e-mail | yes |
| OFFB-27 AC7 | D2 errors: sameOperator, invalidState, resourceInUse; status re-read | yes |

39 UI criteria mapped: the 26 of step 4 for OFFB-18 to OFFB-20, the six that step 5 added (OFFB-19 AC12 to AC15, OFFB-20 AC8, AC9), and the seven of OFFB-27 added after the validation (forced off-boarding). All are satisfiable as designed, OFFB-19 AC10 since its rewording for 404 (U14); OFFB-18 AC1, AC2 and OFFB-20 AC8, AC9 rest on the assumed layout of the existing frontend (U1, open). Two OFFB-12 criteria give the e-mail and NO_ADDRESS their text.
