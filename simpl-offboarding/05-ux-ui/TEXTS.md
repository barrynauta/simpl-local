# Off-boarding a participant: text catalogue (step 5)

Status: **draft for the designer** (4 Dec 2026); U2 to U17 of [QUESTIONS.md](QUESTIONS.md) accepted 4 Dec 2026 and carried into steps 2 to 4, U1 open. Every visible text of the new and changed screens, and the e-mail to the participant. One key per text, English only (U11). The machine-readable catalogue is [texts.json](texts.json); this file is generated from it and from the screen sections of [SCREENS.md](SCREENS.md), so the two never differ.

Placeholders are written `{name}` and filled by the UI or the Offboarding service: `{organization}`, `{participantId}`, `{status}` (a status label), `{activeCount}`, `{revokedCredentials}`, `{disabledAccounts}`, `{offboardingId}`, `{instance}` (problem instance), `{count}`, `{userName}`; for the e-mail also `{dataSpaceName}`, `{offboardedAt}`, `{governanceAuthorityName}` and `{governanceAuthorityContact}` (sources in SCREENS.md E1; the Offboarding service fills them, U6).

Kind: **new** text, or **existing** text of the Identity Provider frontend, shown for context and assumed until checked against the frontend (U1). Problem-type texts are chosen from the `type` of the problem answer (P5).

## Application frame

| Key | Text | Kind | Used in |
|---|---|---|---|
| `app.title` | Identity Provider | existing | wireframe frame |
| `app.user` | {userName} (IATTR_M) | existing | wireframe frame |

## Participant list

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.list.title` | Participants | existing | S1 |
| `participants.list.column.organisation` | Organisation | existing | S1 |
| `participants.list.column.id` | Participant id | existing | S1 |
| `participants.list.column.created` | Created on | existing | S1 |
| `participants.list.column.status` | Status | new | S1 |
| `participants.list.column.actions` | Actions | existing | S1 |
| `participants.list.loading` | Loading participants... | existing | S1 |
| `participants.list.empty` | There are no participants. | existing | S1 |
| `participants.list.emptyFiltered` | No participants have the selected status. | new | S1 |
| `participants.list.error` | The participant list could not be loaded. | existing | S1 |
| `participants.list.retry` | Try again | existing | S1 |
| `participants.list.count` | {count} participants | existing | S1 |
| `participants.list.countOne` | 1 participant | existing | S1 |

## Status filter

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.filter.status.label` | Status | new | S1 |
| `participants.filter.status.all` | All statuses | new | S1 |
| `participants.filter.status.aria` | Filter participants by status | new | S1 |
| `participants.filter.clear` | Clear filter | new | S1 |

## Status labels

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.status.ACTIVE` | Active | new | S1, D1.5 |
| `participants.status.OFFBOARDING` | Offboarding | new | S1, D1.6 |
| `participants.status.OFFBOARDED` | Offboarded | new | S1, D1.4 |
| `participants.status.OFFBOARDING.note` | Not finished | new | S1 |
| `participants.status.OFFBOARDING.detail` | The off-boarding is not finished. The participant gets no new credentials. Repeat the off-boarding to complete it. | new | S2 |
| `participants.status.OFFBOARDED.detail` | Final. The participant has left the data space and cannot be reactivated. | new | S2 |
| `participants.status.unreadable` | The current status of {organization} could not be read. Refresh the page to see it. | new | D1.7 |

## Actions on a participant

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.action.revoke` | Revoke | existing | S1 |
| `participants.action.suspend` | Suspend | existing | S1 |
| `participants.action.offboard` | Off-board | new | S1 |
| `participants.action.offboard.aria` | Off-board {organization} | new | S1 |
| `participants.action.repeatOffboard` | Repeat off-boarding | new | S1 |
| `participants.action.repeatOffboard.aria` | Repeat the off-boarding of {organization} | new | S1 |
| `participants.action.disabled.offboarded` | Not available: the participant is offboarded. | new | S1 |
| `participants.action.disabled.offboarding` | Not available while the off-boarding is not finished. | new | S1 |

## Participant detail

| Key | Text | Kind | Used in |
|---|---|---|---|
| `participants.detail.back` | Back to participants | existing | S2 |
| `participants.detail.field.organisation` | Organisation | existing | S2 |
| `participants.detail.field.id` | Participant id | existing | S2 |
| `participants.detail.field.status` | Status | new | S2 |
| `participants.detail.field.statusSince` | Status since | new | S2 |
| `participants.detail.field.contactEmail` | Contact e-mail | existing | S2 |
| `participants.detail.field.created` | Created on | existing | S2 |
| `participants.detail.credentials` | Credentials | existing | S2 |

## Confirmation

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.confirm.title` | Off-board {organization}? | new | D1, D1.1 |
| `offb.confirm.intro` | This removes {organization} from the data space for good. | new | D1.1 |
| `offb.confirm.checks` | First the system checks that the participant has no active contracts and, if it is a provider, no published resource descriptions. If a check fails or cannot be performed, the off-boarding stops and nothing changes. | new | D1.1 |
| `offb.confirm.effects` | If every check passes, all credentials of the participant are revoked, its accounts on the governance authority agent are disabled, its status becomes Offboarded and it is told by e-mail. | new | D1.1 |
| `offb.confirm.final` | This cannot be undone. To return, the participant must be onboarded again as a new participant. | new | D1.1, D1.2 |
| `offb.confirm.participantId` | Participant id: {participantId} | new | D1.1, D1.2 |
| `offb.confirm.cancel` | Cancel | new | D1.1, D1.2 |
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
| `offb.running.body` | Checking contracts and resource descriptions, then revoking credentials. This can take up to one minute. | new | D1.3 |
| `offb.running.keepOpen` | Keep this page open until the result is shown. | new | D1.3 |
| `offb.running.aria` | Off-boarding in progress | new | D1.3 |
| `offb.running.leaveWarning` | An off-boarding is running. If you leave this page, you will not see its result. | new | D1.3 |

## Result

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.result.title` | Off-boarding of {organization} | new | D1 |
| `offb.result.close` | Close | new | D1.4, D1.5, D1.6, D1.7 |
| `offb.result.statusNow` | Status now: {status} | new | D1.4, D1.5, D1.6, D1.7 |
| `offb.result.reference` | Attempt reference: {offboardingId} | new | D1.4, D1.5, D1.6 |
| `offb.result.checks.heading` | Checks | new | D1.4, D1.5 |
| `offb.result.checks.notRun` | Not run again: the checks passed in an earlier attempt. | new | D1.4, D1.6 |
| `offb.result.check.ACTIVE_CONTRACTS` | Active contracts and negotiations | new | D1.4 |
| `offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS` | Published resource descriptions | new | D1.4 |
| `offb.result.outcome.PASSED` | Passed: none found | new | D1.5 |
| `offb.result.outcome.FAILED` | Failed: {activeCount} still active | new | D1.5 |
| `offb.result.outcome.NOT_POSSIBLE` | Could not be performed | new | D1.5 |
| `offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS` | An agent of the participant could not be asked or gave no valid answer in time, or the participant holds a credential for which no agent is recorded. This counts as failed. If a later try gives the same result, ask the participant to install a new credential. | new | D1.5 |
| `offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_RESOURCE_DESCRIPTIONS` | The catalogue could not be asked, or did not give a valid answer in time. This counts as failed. | new | D1.5 |
| `offb.result.outcome.NOT_APPLICABLE` | Not applicable | new | D1.5 |
| `offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_CONTRACTS` | The participant never held a credential, so it cannot have contracts. | new | D1.5 |
| `offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_RESOURCE_DESCRIPTIONS` | The participant is not a provider. | new | D1.5 |
| `offb.result.completed.heading` | {organization} is offboarded | new | D1.4 |
| `offb.result.completed.body` | All credentials are revoked and the participant can no longer act in the data space. It stays in the participant list with status Offboarded. | new | D1.4 |
| `offb.result.revokedCredentials` | Credentials revoked in this attempt: {revokedCredentials} | new | D1.4, D1.6 |
| `offb.result.disabledAccounts` | Accounts disabled in this attempt: {disabledAccounts} | new | D1.4, D1.6 |
| `offb.result.notification.label` | E-mail to the participant | new | D1.4 |
| `offb.result.notification.QUEUED` | Queued for sending | new | D1.4 |
| `offb.result.notification.SENT` | Sent | new | D1.4 |
| `offb.result.notification.NO_ADDRESS` | Not sent: the participant has no registered contact address. Inform it another way. | new | D1.4 |
| `offb.result.stopped.heading` | Off-boarding stopped: nothing has changed | new | D1.5 |
| `offb.result.stopped.body` | {organization} is still Active. Its credentials and accounts are untouched. | new | D1.5 |
| `offb.result.stopped.next` | Before you try again, the participant must end what the failed checks found. Where a check could not be performed, try again later. | new | D1.5 |
| `offb.result.interrupted.heading` | Off-boarding not finished | new | D1.6 |
| `offb.result.interrupted.body` | The checks passed and {organization} is now in status Offboarding: it gets no new credentials. Not every credential or account could be handled. Repeat the off-boarding to finish it. | new | D1.6 |
| `offb.result.repeat` | Repeat off-boarding | new | D1.6 |

## Errors

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.error.heading` | The off-boarding could not be carried out | new | D1.7 |
| `offb.error.invalidState.offboarded` | {organization} is already offboarded. Off-boarding it again is not allowed. | new | D1.7 |
| `offb.error.invalidState.authority` | {organization} is the governance authority of this data space and cannot be off-boarded. | new | D1.7 |
| `offb.error.invalidState` | The off-boarding is not allowed for {organization} in its current status. | new | D1.7 |
| `offb.error.resourceInUse` | Another off-boarding of {organization} is running. Wait for it to end, then check the participant's status. | new | D1.7 |
| `offb.error.accessDenied` | You are not allowed to off-board participants. Only the role that may revoke credentials may do this. | new | D1.7 |
| `offb.error.resourceNotFound` | This participant does not exist. The list has been refreshed. | new | D1.7 |
| `offb.error.internalError` | Something went wrong before anything was changed. Try again later. | new | D1.7 |
| `offb.error.dependencyUnavailable` | A service the off-boarding needs is not available. The status shown is the participant's current status. Try again later. | new | D1.7 |
| `offb.error.authenticationRequired` | Your session has ended. Log in again, then check the participant's status. | new | D1.7 |
| `offb.error.invalidInput` | The request was not valid. Reload the page and try again. | new | D1.7 |
| `offb.error.notAcceptable` | The request could not be answered in a supported format. Reload the page and try again. | new | D1.7 |
| `offb.error.noAnswer` | No answer was received. The off-boarding may still have run: check the participant's status before you try again. | new | D1.7 |
| `offb.error.unknown` | The off-boarding gave an unexpected answer. Check the participant's status before you try again. | new | D1.7 |
| `offb.error.reference` | Reference: {instance} | new | D1.7 |

## E-mail to the participant

| Key | Text | Kind | Used in |
|---|---|---|---|
| `offb.email.subject` | {organization} has been offboarded from the data space {dataSpaceName} | new | E1 |
| `offb.email.body.greeting` | Dear representative of {organization}, | new | E1 |
| `offb.email.body.what` | On {offboardedAt}, the governance authority {governanceAuthorityName} offboarded {organization} (participant id {participantId}) from the data space {dataSpaceName}. | new | E1 |
| `offb.email.body.effects` | All credentials of {organization} have been revoked, so its agents can no longer act in the data space. Its accounts on the governance authority agent have been disabled. It can no longer receive new credentials or publish resource descriptions. | new | E1 |
| `offb.email.body.final` | Off-boarding is final and cannot be undone. To take part in the data space again, {organization} must be onboarded again as a new participant. | new | E1 |
| `offb.email.body.contact` | If you have questions, contact the governance authority at {governanceAuthorityContact}. | new | E1 |
| `offb.email.body.reference` | Reference: {offboardingId}. This message was sent automatically; please do not reply to it. | new | E1 |

## Count

111 texts: 90 new, 21 existing (assumed). Of the new texts, 7 are the e-mail (subject and six body paragraphs) and 15 are error texts (one per problem type of the Offboarding API, the 409 invalidState split in three, no answer, unknown answer, heading and reference).
