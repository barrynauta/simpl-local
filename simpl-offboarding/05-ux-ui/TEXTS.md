# Off-boarding a participant: text catalogue (step 5)

Status: **draft for the designer** (4 Dec 2026); U2 to U17 of [QUESTIONS.md](QUESTIONS.md) accepted 4 Dec 2026 and carried into steps 2 to 4, U1 open; texts for the validation decisions added the same day (U18 accepted); round 2 of the validation changed texts and regenerated the Used-in column (m13, m25, m28, m32, m33, m35). Every visible text of the new and changed screens, and the e-mail to the participant. One key per text, English only (U11). The machine-readable catalogue is [texts.json](texts.json); this file is generated from it and from the screen sections of [SCREENS.md](SCREENS.md) (Used in: the screen or dialog state whose section names the key, else the pattern), so the two never differ.

Placeholders are written `{name}` and filled by the UI or the Offboarding service: `{organization}`, `{participantId}`, `{status}` (a status label), `{activeCount}`, `{revokedCredentials}`, `{disabledAccounts}`, `{offboardingId}`, `{instance}` (problem instance), `{count}`, `{userName}`, `{role}` (the role of the logged-in user, m13), `{page}` and `{pageCount}` (the pager, U22); for the forced off-boarding (added after the validation, decision 3) also `{failedRevocations}`, `{failedAccounts}`, `{requestId}`, `{requestedBy}`, `{confirmedBy}` (user names as the frontend shows them, else the user id), `{requestedAt}`, `{expiresAt}` and `{reason}`; for the e-mail also `{dataSpaceName}`, `{offboardedAt}`, `{governanceAuthorityName}` and `{governanceAuthorityContact}` (sources in SCREENS.md E1; the Offboarding service fills them, U6).

Kind: **new** text, or **existing** text of the Identity Provider frontend, shown for context and assumed until checked against the frontend (U1). Problem-type texts are chosen from the `type` of the problem answer (P5).

## Application frame

| Key | Text | Kind | Used in |
|---|---|---|---|
| `app.title` | Identity Provider | existing | wireframe frame |
| `app.user` | {userName} ({role}) | existing | wireframe frame |

## Participant list

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.list.title` | Participants | existing | SC1 |
| `participants.list.column.organisation` | Organisation | existing | SC1 |
| `participants.list.column.id` | Participant id | existing | SC1 |
| `participants.list.column.created` | Created on | existing | SC1 |
| `participants.list.column.status` | Status | new | SC1 |
| `participants.list.column.actions` | Actions | existing | SC1 |
| `participants.list.loading` | Loading participants... | existing | SC1 |
| `participants.list.empty` | There are no participants. | existing | SC1 |
| `participants.list.emptyFiltered` | No participants have the selected status. | new | SC1 |
| `participants.list.error` | The participant list could not be loaded. | existing | SC1 |
| `participants.list.retry` | Try again | existing | SC1 |
| `participants.list.count` | {count} participants | existing | SC1 |
| `participants.list.countOne` | 1 participant | existing | SC1 |

## Pager

Added by U22 (factory run 1, 5 Dec 2026).

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.pager.previous` | Previous | new | SC1 |
| `participants.pager.next` | Next | new | SC1 |
| `participants.pager.status` | Page {page} of {pageCount} | new | SC1 |

## Status filter

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.filter.status.label` | Status | new | SC1 |
| `participants.filter.status.all` | All statuses | new | SC1 |
| `participants.filter.status.aria` | Filter participants by status | new | SC1 |
| `participants.filter.clear` | Clear filter | new | SC1 |
| `participants.filter.chip.remove.aria` | Remove filter {status} | new | SC1 |
| `participants.filter.invalidDropped` | A status in the page address was not known and has been ignored. | new | SC1 |

## Status labels

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.status.ACTIVE` | Active | new | SC1 |
| `participants.status.OFFBOARDING` | Offboarding | new | SC1, D1.6 |
| `participants.status.OFFBOARDED` | Offboarded | new | SC1, D1.4, D1.8 |
| `participants.status.OFFBOARDING.note` | Not finished | new | SC1 |
| `participants.status.OFFBOARDING.detail` | The off-boarding is not finished. The participant gets no new credentials. Repeat the off-boarding to complete it. | new | SC2 |
| `participants.status.OFFBOARDED.detail` | Final. The participant has left the data space and cannot be reactivated. | new | SC2 |
| `participants.status.unreadable` | The current status of {organization} could not be read. Refresh the page to see it. | new | D1.7 |
| `participants.status.forcedPending` | A forced off-boarding waits for a second operator to confirm it. | new | SC2 |

## Actions on a participant

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.action.revoke` | Revoke | existing | SC1 |
| `participants.action.suspend` | Suspend | existing | SC1 |
| `participants.action.reactivate` | Re-activate | existing | SC1, SC2 |
| `participants.action.offboard` | Off-board | new | SC1 |
| `participants.action.offboard.aria` | Off-board {organization} | new | SC1 |
| `participants.action.repeatOffboard` | Repeat off-boarding | new | SC1 |
| `participants.action.repeatOffboard.aria` | Repeat off-boarding of {organization} | new | SC1 |
| `participants.action.reviewForced` | Review forced off-boarding | new | SC2 |
| `participants.action.reviewForced.aria` | Review forced off-boarding of {organization} | new | SC2 |
| `participants.action.disabled.offboarded` | Not available: the participant is offboarded. | new | SC1, SC2 |
| `participants.action.disabled.offboarding` | Not available while the off-boarding is not finished. | new | SC1, SC2 |

## Participant detail

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.detail.back` | Back to participants | existing | SC2 |
| `participants.detail.field.organisation` | Organisation | existing | SC2 |
| `participants.detail.field.id` | Participant id | existing | SC2 |
| `participants.detail.field.status` | Status | new | SC2 |
| `participants.detail.field.statusSince` | Status since | new | SC2 |
| `participants.detail.field.contactEmail` | Contact e-mail | existing | SC2 |
| `participants.detail.field.created` | Created on | existing | SC2 |
| `participants.detail.credentials` | Credentials | existing | SC2 |

## Confirmation

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.confirm.title` | Off-board {organization}? | new | D1, D1.1 |
| `offb.confirm.intro` | This removes {organization} from the data space for good. | new | D1.1 |
| `offb.confirm.checks` | First the system checks that the participant has no active contracts or negotiations in progress and, if it is a provider, no published resource descriptions. If a check fails or cannot be performed, the off-boarding stops and nothing changes. | new | D1.1 |
| `offb.confirm.effects` | If every check passes, all valid credentials of the participant are suspended at once and then revoked, its accounts on the governance authority agent are disabled, its status becomes Offboarded and it is told by e-mail. | new | D1.1 |
| `offb.confirm.final` | This cannot be undone. To return, the participant must be onboarded again as a new participant. | new | D1.1, D1.2, D2.3 |
| `offb.confirm.participantId` | Participant id: {participantId} | new | D1.1, D1.2, D2.1 |
| `offb.confirm.reason.label` | Reason or case reference (required) | new | D1.1 |
| `offb.confirm.reason.help` | Say why the participant is off-boarded, or give a case reference. 20 to 2000 characters. It is kept with the attempt. | new | D1.1 |
| `offb.confirm.reason.error` | Give a reason of at least 20 characters. | new | D1.1, D1.7 |
| `offb.confirm.cancel` | Cancel | new | D1.1, D1.2, D2.1 |
| `offb.confirm.submit` | Off-board | new | D1.1 |

## Repeat confirmation

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.confirmRepeat.title` | Repeat the off-boarding of {organization}? | new | D1, D1.2 |
| `offb.confirmRepeat.intro` | An earlier off-boarding of {organization} did not finish. Its checks passed and are not run again. | new | D1.2 |
| `offb.confirmRepeat.effects` | The credentials that are still valid or suspended are revoked, the remaining accounts are disabled, the status becomes Offboarded and the participant is told by e-mail. | new | D1.2 |
| `offb.confirmRepeat.submit` | Repeat off-boarding | new | D1.2 |

## Running

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.running.title` | Off-boarding {organization} | new | D1, D1.3 |
| `offb.running.body` | Checking contracts and resource descriptions, then suspending and revoking credentials and disabling accounts. This can take up to one minute. | new | D1.3 |
| `offb.running.bodyRepeat` | Suspending and revoking the remaining credentials and disabling the remaining accounts. The checks are not run again. This can take up to one minute. | new | D1.3 |
| `offb.running.keepOpen` | Keep this page open until the result is shown. | new | D1.3 |
| `offb.running.aria` | Off-boarding in progress | new | D1.3 |
| `offb.running.leaveWarning` | An off-boarding is running. If you leave this page, you will not see its result. Leave anyway? | new | D1.3 |

## Result

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.result.title` | Off-boarding of {organization} | new | D1 |
| `offb.result.close` | Close | new | D1.4, D1.5, D1.6, D1.7, D1.8, D2.2, D2.3 |
| `offb.result.statusNow` | Status now: {status} | new | D1.4, D1.5, D1.6, D1.7, D1.8 |
| `offb.result.reference` | Attempt reference: {offboardingId} | new | D1.4, D1.5, D1.6, D1.8 |
| `offb.result.checks.heading` | Checks | new | D1.4, D1.5 |
| `offb.result.checks.notRun` | Not run again: the checks passed in an earlier attempt. | new | D1.4, D1.6 |
| `offb.result.check.ACTIVE_CONTRACTS` | Active contracts and negotiations | new | D1.4 |
| `offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS` | Published resource descriptions | new | D1.4 |
| `offb.result.outcome.PASSED` | Passed: none found | new | D1.5 |
| `offb.result.outcome.FAILED` | Failed: {activeCount} still active | new | D1.5 |
| `offb.result.outcome.NOT_POSSIBLE` | Could not be performed | new | D1.5, D2.1 |
| `offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS` | An agent of the participant did not answer, gave no valid answer in time, or could not be trusted; an agent is recorded whose latest credential is suspended, revoked or expired; or the participant holds a credential for which no agent is recorded. This counts as failed. If no agent is recorded for a credential, ask the participant to install a new credential. If it stays so, you can request a forced off-boarding. | new | D1.5 |
| `offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_RESOURCE_DESCRIPTIONS` | The catalogue could not be asked, did not give a valid answer in time, or cannot link the participant to its resource descriptions. This counts as failed. | new | D1.5 |
| `offb.result.outcome.NOT_APPLICABLE` | Not applicable | new | D1.5 |
| `offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_CONTRACTS` | The participant never held a credential, so it cannot have contracts. | new | D1.5 |
| `offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_RESOURCE_DESCRIPTIONS` | The participant is not a provider, or it never held a credential and so cannot have published anything. | new | D1.5 |
| `offb.result.completed.heading` | {organization} is offboarded | new | D1.4 |
| `offb.result.completed.body` | No credential of {organization} is valid any longer and its recorded accounts on the governance authority agent are disabled. It stays in the participant list with status Offboarded. | new | D1.4 |
| `offb.result.revokedCredentials` | Credentials revoked in this attempt: {revokedCredentials} | new | D1.4, D1.6, D1.8 |
| `offb.result.disabledAccounts` | Accounts disabled in this attempt: {disabledAccounts} | new | D1.4, D1.6, D1.8 |
| `offb.result.failedRevocations` | Credentials that could not be revoked: {failedRevocations} | new | D1.6 |
| `offb.result.failedAccounts` | Accounts that could not be disabled: {failedAccounts} | new | D1.6 |
| `offb.result.notification.label` | E-mail to the participant | new | D1.4 |
| `offb.result.notification.QUEUED` | Queued for sending | new | D1.4 |
| `offb.result.notification.SENT` | Handed over for sending | new | D1.4 |
| `offb.result.notification.NO_ADDRESS` | Not sent: the participant has no registered contact address. Inform it another way. | new | D1.4 |
| `offb.result.stopped.heading` | Off-boarding stopped: nothing has changed | new | D1.5 |
| `offb.result.stopped.body` | {organization} is still Active. Its credentials and accounts are untouched. | new | D1.5 |
| `offb.result.stopped.next.failed` | Tell the participant what the failed checks found; its contact e-mail is on its detail page. Try again once it has ended them. | new | D1.5 |
| `offb.result.stopped.next.notPossible` | Where a check could not be performed, wait a few minutes and try again. If it stays so, read the help of that check. | new | D1.5 |
| `offb.result.stopped.forcedHint` | A check could not be performed and none found anything active. If the participant cannot answer any more, you can request a forced off-boarding; a second operator must confirm it. | new | D1.5 |
| `offb.result.requestForced` | Request forced off-boarding | new | D1.5 |
| `offb.result.interrupted.heading` | Off-boarding not finished | new | D1.6 |
| `offb.result.interrupted.body` | The checks passed and {organization} is now in status Offboarding: it gets no new credentials and its valid credentials are suspended. Not every credential or account could be handled. Repeat the off-boarding to finish it. | new | D1.6 |
| `offb.result.repeat` | Repeat off-boarding | new | D1.6, D1.7 |
| `offb.result.forced.heading` | {organization} is offboarded (forced) | new | D1.8 |
| `offb.result.forced.body` | A second operator confirmed the forced off-boarding. No credential of the participant is valid any longer and its recorded accounts are disabled. Not every check could be performed; the reason is kept with the attempt. | new | D1.8 |

## Forced off-boarding

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.forced.requestedBy` | Requested by: {requestedBy} | new | D1.8 |
| `offb.forced.confirmedBy` | Confirmed by: {confirmedBy} | new | D1.8 |
| `offb.forced.reason` | Reason: {reason} | new | D1.8, D2.2, D2.3 |
| `offb.forced.request.title` | Request a forced off-boarding of {organization}? | new | D2, D2.1 |
| `offb.forced.request.intro` | The last off-boarding stopped because a check could not be performed. A forced off-boarding goes on without that check. | new | D2.1 |
| `offb.forced.request.fourEyes` | Another operator must confirm the request before anything happens. The request expires after 3 working days. | new | D2.1 |
| `offb.forced.request.notFailed` | A check that found active contracts or published resource descriptions can never be forced. | new | D2.1 |
| `offb.forced.request.reason.label` | Reason (required) | new | D2.1 |
| `offb.forced.request.reason.help` | Say why the participant can be removed although the check could not be performed. 20 to 2000 characters. The reason is kept with the attempt and shown to the operator who confirms. | new | D2.1 |
| `offb.forced.request.reason.error` | Give a reason of at least 20 characters. | new | D2, D2.1 |
| `offb.forced.request.submit` | Send request | new | D2.1 |
| `offb.forced.pending.heading` | Forced off-boarding requested | new | D2.2 |
| `offb.forced.pending.body` | The request waits for a second operator until {expiresAt}. Ask another operator with the same role to review it on the participant's page. Nothing has changed yet. | new | D2.2 |
| `offb.forced.reference` | Request reference: {requestId} | new | D2.2, D2.3 |
| `offb.forced.review.title` | Forced off-boarding of {organization} | new | D2, D2.3 |
| `offb.forced.review.intro` | {requestedBy} asked for a forced off-boarding on {requestedAt}. Read the reason before you confirm. | new | D2.3 |
| `offb.forced.review.expires` | The request expires on {expiresAt}. | new | D2.3 |
| `offb.forced.review.effects` | If you confirm, the checks are run again. If none finds anything active, all credentials are revoked, the accounts are disabled, the status becomes Offboarded and the participant is told by e-mail. | new | D2.3 |
| `offb.forced.review.ownRequest` | You asked for this forced off-boarding. Another operator must confirm it. | new | D2.4 |
| `offb.forced.review.cancelRequest` | Cancel request | new | D2.3 |
| `offb.forced.review.confirm` | Confirm forced off-boarding | new | D2.3 |
| `offb.forced.cancelled` | The forced off-boarding request is cancelled. Nothing has changed. | new | D2.5 |

## Errors

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.error.heading` | The off-boarding could not be carried out | new | D1.7 |
| `offb.error.invalidState.offboarded` | {organization} is already offboarded. Off-boarding it again is not allowed. | new | D1.7 |
| `offb.error.invalidState.authority` | {organization} is the governance authority of this data space and cannot be off-boarded. | new | D1.7 |
| `offb.error.invalidState` | The off-boarding is not allowed for {organization} in its current status. | new | D1.7 |
| `offb.error.invalidState.forcedNotPending` | This forced off-boarding request is no longer waiting: it was confirmed, cancelled or has expired. | new | D2 |
| `offb.error.invalidState.notForceable` | A forced off-boarding is only possible after an off-boarding stopped because a check could not be performed, and none found anything active. | new | D2 |
| `offb.error.resourceInUse` | Another off-boarding of {organization} is running. It ends within about a minute; then check the participant's status. | new | D1.7 |
| `offb.error.resourceInUse.forced` | A forced off-boarding request for {organization} is already waiting, or an off-boarding is running. | new | D2 |
| `offb.error.accessDenied` | You are not allowed to off-board participants. Only the role that may revoke credentials may do this. | new | D1.7 |
| `offb.error.resourceNotFound` | This participant no longer exists. It is removed from the list when you close this message. | new | D1.7 |
| `offb.error.internalError` | Something went wrong before anything was changed. Try again later. | new | D1.7 |
| `offb.error.dependencyUnavailable` | A service the off-boarding needs is not available. The status shown is the participant's current status. Try again later. | new | D1.7 |
| `offb.error.authenticationRequired` | Your session has ended. Log in again, then check the participant's status. | new | D1.7 |
| `offb.error.invalidInput` | The request was not valid. Reload the page and try again. | new | D1.7, D2 |
| `offb.error.notAcceptable` | The request could not be answered in a supported format. Reload the page and try again. | new | D1.7 |
| `offb.error.noAnswer` | No answer was received. The off-boarding may still be running or may have run. Wait a minute, then check the participant's status before you try again. | new | D1.3, D1.7 |
| `offb.error.unknown` | The off-boarding gave an unexpected answer. Check the participant's status before you try again. | new | D1.7 |
| `offb.error.sameOperator` | You asked for this forced off-boarding yourself. Another operator must confirm it. | new | D2 |
| `offb.error.unsupportedMediaType` | The request was sent in a format that is not supported. Reload the page and try again. | new | D1.7, D2 |
| `offb.error.payloadTooLarge` | The request was too large. Shorten the reason and try again. | new | D1.7 |
| `offb.error.reference` | Reference: {instance} | new | D1.7 |

## E-mail to the participant

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.email.subject` | {organization} has been offboarded from the data space {dataSpaceName} | new | E1 |
| `offb.email.body.greeting` | Dear representative of {organization}, | new | E1 |
| `offb.email.body.what` | On {offboardedAt}, the governance authority {governanceAuthorityName} offboarded {organization} (participant id {participantId}) from the data space {dataSpaceName}. | new | E1 |
| `offb.email.body.effects` | No credential of {organization} is valid any longer. It can no longer obtain credentials or publish resource descriptions, and other agents of the data space stop accepting its earlier credentials within a short time. Any accounts it had on the governance authority agent have been disabled. | new | E1 |
| `offb.email.body.final` | Off-boarding is final and cannot be undone. To take part in the data space again, {organization} must be onboarded again as a new participant. | new | E1 |
| `offb.email.body.contact` | If you have questions, contact the governance authority at {governanceAuthorityContact}. | new | E1 |
| `offb.email.body.reference` | Reference: {offboardingId}. This message was sent automatically; please do not reply to it. | new | E1 |

## Count

159 texts: 137 new, 22 existing (assumed). Of the new texts, 7 are the e-mail (subject and six body paragraphs), 21 are error texts (one per problem type of the Offboarding API, sameOperator, unsupportedMediaType and payloadTooLarge included, the 409 invalidState split in five, resourceInUse in two, no answer, unknown answer, heading and reference) and 22 belong to the forced off-boarding dialog D2. The validation decisions (4 Dec 2026) added 36 texts and changed five (the confirmation effects, the interrupted body and three help texts of the check outcomes). Round 2 of the validation (4 Dec 2026) added ten texts (the reason field, three; the repeat running text; the two what-next texts that replace `offb.result.stopped.next`; the filter chip name and the dropped-status note; Re-activate; payloadTooLarge), removed one, and changed twelve (`app.user`, the confirmation checks, the running body and leave warning, the contract NOT_POSSIBLE help, the completed and forced bodies, SENT, three error texts and the e-mail effects). The Used-in column was generated again from SCREENS.md, falling back to PATTERNS.md (m13). The answers to factory run 1 (5 Dec 2026) changed two accessible names so that each contains its visible label (U21) and added the three pager texts (U22). The problem type methodNotAllowed (A31) has no text of its own: the UI never sends a method a path does not declare, so it shows `offb.error.unknown` (P5).
