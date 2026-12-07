# User guide: off-boarding a participant

This guide describes what the build of run 1 does. Screen texts are quoted exactly from the text catalogue (`specs/ux/texts.json`, which the UI uses unchanged). Placeholders such as `{organization}` are filled in by the UI. Where the build has a known limit, it is named as such.

Contents:

1. [Roles](#1-roles)
2. [Getting in](#2-getting-in)
3. [Tasks of the GA operator in the UI](#3-tasks-of-the-ga-operator-in-the-ui)
4. [Tasks of a read-only user](#4-tasks-of-a-read-only-user)
5. [Tasks through the API](#5-tasks-through-the-api)
6. [What the participant receives](#6-what-the-participant-receives)
7. [Known limits for users](#7-known-limits-for-users)

## 1. Roles

| Role | Who | What they can do |
|---|---|---|
| GA operator | A governance authority user with role IATTR_M | Everything in this guide: off-board, repeat, request, confirm and cancel a forced off-boarding, read attempts through the API |
| Read-only user | Any other logged-in user, for example a NOTARY | See the participant list and detail with the status column, status field and filter. No action is shown |
| Participant | The organisation that is off-boarded | No screen. Receives the e-mail of section 6 at its registered contact address |

Two GA operators are needed for a forced off-boarding: one requests it, another confirms it. The requester can never confirm their own request.

Difference from the specification: the specification gives the read-only view to read-only roles such as NOTARY and keeps other users out. The build gives the read-only view to every logged-in user without IATTR_M (see DOC-CHECK.md, difference X3).

## 2. Getting in

1. Open the UI at http://localhost:4733. The page header shows "Identity Provider".
2. You are sent to the login page of the realm `simpl`. Log in with your user.
3. After login you land on the participant list (`/identity-provider/participants`). The header shows your name and role as "{userName} ({role})".

In the test stack the users are operator1, operator2 and operator3 (IATTR_M), notary1 (NOTARY), usermgr1, other1 and noroles1. Demo participants: `5a0e0000-0000-4000-8000-000000000001` (Active), `...0002` (Offboarding), `...0003` (Offboarded) and `...0004` (the governance authority).

## 3. Tasks of the GA operator in the UI

### 3.1 Find a participant and filter on status

Stories: OFFB-20 (status in the list), OFFB-18.

1. The list page is titled "Participants". While it loads, it shows "Loading participants...".
2. The columns are "Organisation", "Participant id", "Created on", "Status" and "Actions". The count above the list reads "{count} participants" or "1 participant".
3. The Status column shows "Active", "Offboarding" or "Offboarded". An Offboarding row shows a second line "Not finished".
4. To filter, use the field "Status" (accessible name "Filter participants by status"). With nothing chosen it reads "All statuses". You can choose several statuses. Each chosen status shows as a chip with a remove button ("Remove filter {status}").
5. To remove every status, choose "Clear filter".
6. The filter is kept in the page address. It survives a visit to the detail page, a dialog and a reload. A status in the address that is not known is dropped and the page shows "A status in the page address was not known and has been ignored."
7. If no participant has the chosen status, the page shows "No participants have the selected status." and "Clear filter". With no participants at all it shows "There are no participants."
8. If the list cannot be loaded, the page shows "The participant list could not be loaded." and the button "Try again".

Known limit: the list has no paging control. It asks for one page only (OFFB-20/AC10 fails, section 7).

### 3.2 Open a participant

Story: OFFB-20.

1. Choose the organisation name in the list.
2. The detail page shows "Organisation", "Participant id", "Status", "Status since", "Contact e-mail" and "Created on", and the section "Credentials".
3. Under the status:
   - Offboarding: "The off-boarding is not finished. The participant gets no new credentials. Repeat the off-boarding to complete it."
   - Offboarded: "Final. The participant has left the data space and cannot be reactivated."
   - A forced request waits: "A forced off-boarding waits for a second operator to confirm it."
4. To go back with the same filter, choose "Back to participants".

### 3.3 Off-board an Active participant

Stories: OFFB-18 (start from the list), OFFB-19 (result), OFFB-1 to OFFB-12 (what the service does).

The action "Off-board" (accessible name "Off-board {organization}") shows only when the participant is Active and is not the governance authority. It shows in the list row and on the detail page.

1. Choose "Off-board". The dialog "Off-board {organization}?" opens (state D1.1). It says:
   - "This removes {organization} from the data space for good."
   - "First the system checks that the participant has no active contracts or negotiations in progress and, if it is a provider, no published resource descriptions. If a check fails or cannot be performed, the off-boarding stops and nothing changes."
   - "If every check passes, all valid credentials of the participant are suspended at once and then revoked, its accounts on the governance authority agent are disabled, its status becomes Offboarded and it is told by e-mail."
   - "This cannot be undone. To return, the participant must be onboarded again as a new participant."
   - "Participant id: {participantId}". Check that the id is the right one.
2. Fill in "Reason or case reference (required)". The help says: "Say why the participant is off-boarded, or give a case reference. 20 to 2000 characters. It is kept with the attempt." If you leave the field too short, it shows "Give a reason of at least 20 characters."
3. "Off-board" stays disabled until the reason is valid. Choose "Off-board". It is sent once. To stop instead, choose "Cancel" or press Escape: nothing is sent.
4. The dialog shows "Off-boarding {organization}" with a progress bar (state D1.3) and the texts "Checking contracts and resource descriptions, then suspending and revoking credentials and disabling accounts. This can take up to one minute." and "Keep this page open until the result is shown." The dialog cannot be closed while it runs. If you try to leave the page, the UI asks first ("An off-boarding is running. If you leave this page, you will not see its result. Leave anyway?" for in-app navigation; the browser's own text on reload or close).
5. The result opens under the title "Off-boarding of {organization}". For a completed off-boarding (state D1.4):
   - "{organization} is offboarded"
   - "No credential of {organization} is valid any longer and its recorded accounts on the governance authority agent are disabled. It stays in the participant list with status Offboarded."
   - "Status now: Offboarded"
   - "Checks", with each check and its outcome: "Active contracts and negotiations" and "Published resource descriptions", each "Passed: none found", "Failed: {activeCount} still active", "Could not be performed" or "Not applicable".
   - "Credentials revoked in this attempt: {revokedCredentials}" and "Accounts disabled in this attempt: {disabledAccounts}"
   - "E-mail to the participant": "Queued for sending", "Handed over for sending", or "Not sent: the participant has no registered contact address. Inform it another way."
   - "Attempt reference: {offboardingId}"
6. Choose "Close" (or press Escape). The list or detail page is read again.

Known limit: in this test stack the Identity Provider stub keeps no state, so after Close the row still shows the status the stub always answers, not Offboarded. The result dialog shows the real outcome.

### 3.4 Read a stopped result

Story: OFFB-19.

When a check failed or could not be performed, the result reads (state D1.5):

- "Off-boarding stopped: nothing has changed"
- "{organization} is still Active. Its credentials and accounts are untouched."
- "Status now: {status}" and the list of checks with their outcomes. A check that could not be performed has help text:
  - Contracts: "An agent of the participant did not answer, gave no valid answer in time, or could not be trusted; an agent is recorded whose latest credential is suspended, revoked or expired; or the participant holds a credential for which no agent is recorded. This counts as failed. If no agent is recorded for a credential, ask the participant to install a new credential. If it stays so, you can request a forced off-boarding."
  - Resource descriptions: "The catalogue could not be asked, did not give a valid answer in time, or cannot link the participant to its resource descriptions. This counts as failed."
  - Not applicable, contracts: "The participant never held a credential, so it cannot have contracts."
  - Not applicable, resource descriptions: "The participant is not a provider, or it never held a credential and so cannot have published anything."
- What next:
  - A check failed: "Tell the participant what the failed checks found; its contact e-mail is on its detail page. Try again once it has ended them."
  - A check could not be performed: "Where a check could not be performed, wait a few minutes and try again. If it stays so, read the help of that check."
- If at least one check could not be performed and none failed: "A check could not be performed and none found anything active. If the participant cannot answer any more, you can request a forced off-boarding; a second operator must confirm it." and the button "Request forced off-boarding" (task 3.7).

There is no "try again" button. Choose "Close"; "Off-board" stays on the list and the detail page.

### 3.5 Repeat an off-boarding that did not finish

Stories: OFFB-9 (repeat), OFFB-18, OFFB-19.

An attempt that passed its checks but could not revoke every credential or disable every account ends INTERRUPTED. The result reads (state D1.6):

- "Off-boarding not finished"
- "The checks passed and {organization} is now in status Offboarding: it gets no new credentials and its valid credentials are suspended. Not every credential or account could be handled. Repeat the off-boarding to finish it."
- "Status now: Offboarding", the checks, the counts, and when above 0: "Credentials that could not be revoked: {failedRevocations}" and "Accounts that could not be disabled: {failedAccounts}".

To repeat:

1. Choose "Repeat off-boarding" in the result, or "Repeat off-boarding" (accessible name "Repeat the off-boarding of {organization}") in the list row or on the detail page of an Offboarding participant.
2. The dialog "Repeat the off-boarding of {organization}?" opens (state D1.2): "An earlier off-boarding of {organization} did not finish. Its checks passed and are not run again." and "The credentials that are still valid or suspended are revoked, the remaining accounts are disabled, the status becomes Offboarded and the participant is told by e-mail."
3. Fill in the reason again. It is required on every repeat and is not pre-filled.
4. Choose "Repeat off-boarding". While it runs: "Suspending and revoking the remaining credentials and disabling the remaining accounts. The checks are not run again. This can take up to one minute."
5. The result shows "Not run again: the checks passed in an earlier attempt." in place of the checks.

### 3.6 When the off-boarding cannot be carried out

Story: OFFB-19.

Any answer other than a recorded attempt opens the error state (D1.7) with the heading "The off-boarding could not be carried out", a text, "Status now: {status}" read again from the Identity Provider (or "The current status of {organization} could not be read. Refresh the page to see it.") and "Reference: {instance}". The UI never sends the call again by itself.

| Answer | Text shown by the build |
|---|---|
| 400 | Reason refused: back to the form with "Give a reason of at least 20 characters."; otherwise "The request was not valid. Reload the page and try again." |
| 401 | "Your session has ended. Log in again, then check the participant's status." |
| 403 | "You are not allowed to off-board participants. Only the role that may revoke credentials may do this." |
| 404 | "This participant no longer exists. It is removed from the list when you close this message." |
| 406 | "The request could not be answered in a supported format. Reload the page and try again." |
| 409 (any type) | Known limit: "The off-boarding gave an unexpected answer. Check the participant's status before you try again." The specific texts for already offboarded, governance authority, another off-boarding running and the forced cases are in the catalogue but not shown (section 7) |
| 413 | "The request was too large. Shorten the reason and try again." |
| 415 | "The request was sent in a format that is not supported. Reload the page and try again." |
| 500 | "Something went wrong before anything was changed. Try again later." |
| 503 | "A service the off-boarding needs is not available. The status shown is the participant's current status. Try again later." If the status read again is Offboarding, "Repeat off-boarding" is offered |
| No answer within 75 seconds, or the connection fails | "No answer was received. The off-boarding may still be running or may have run. Wait a minute, then check the participant's status before you try again." |
| Any other answer | "The off-boarding gave an unexpected answer. Check the participant's status before you try again." |

### 3.7 Request a forced off-boarding

Stories: OFFB-27 (UI), OFFB-25 (API).

Only possible from a stopped result where at least one check could not be performed and none failed.

1. In the stopped result, choose "Request forced off-boarding".
2. The dialog "Request a forced off-boarding of {organization}?" opens (state D2.1):
   - "The last off-boarding stopped because a check could not be performed. A forced off-boarding goes on without that check."
   - The checks that could not be performed.
   - "Another operator must confirm the request before anything happens. The request expires after 3 working days."
   - "A check that found active contracts or published resource descriptions can never be forced."
   - "Participant id: {participantId}"
3. Fill in "Reason (required)". Help: "Say why the participant can be removed although the check could not be performed. 20 to 2000 characters. The reason is kept with the attempt and shown to the operator who confirms."
4. Choose "Send request" (disabled until the reason is valid), or "Cancel" to go back to the result.
5. The dialog shows "Forced off-boarding requested" and "The request waits for a second operator until {expiresAt}. Ask another operator with the same role to review it on the participant's page. Nothing has changed yet.", with "Reason: {reason}" and "Request reference: {requestId}" (state D2.2).
6. Choose "Close".

The request expires after 3 working days, Monday to Friday, in the time zone Europe/Brussels. Public holidays are not taken into account.

### 3.8 Review and confirm a forced off-boarding (second operator)

Stories: OFFB-27, OFFB-26.

1. Open the detail page of the participant. It shows "A forced off-boarding waits for a second operator to confirm it." and the action "Review forced off-boarding" in place of "Off-board".
2. Choose "Review forced off-boarding". The dialog "Forced off-boarding of {organization}" opens (state D2.3):
   - "{requestedBy} asked for a forced off-boarding on {requestedAt}. Read the reason before you confirm."
   - "Reason: {reason}"
   - "The request expires on {expiresAt}."
   - "If you confirm, the checks are run again. If none finds anything active, all credentials are revoked, the accounts are disabled, the status becomes Offboarded and the participant is told by e-mail."
   - "This cannot be undone. To return, the participant must be onboarded again as a new participant."
   - "Request reference: {requestId}"
3. Choose "Confirm forced off-boarding". It is sent once. The running state follows (task 3.3, step 4).
4. If no check now finds anything active, the result reads (state D1.8): "{organization} is offboarded (forced)", "A second operator confirmed the forced off-boarding. No credential of the participant is valid any longer and its recorded accounts are disabled. Not every check could be performed; the reason is kept with the attempt.", "Requested by: {requestedBy}", "Confirmed by: {confirmedBy}", "Reason: {reason}", the status, checks, counts, e-mail line and reference. If a check now fails, the stopped result of task 3.4 shows; if a later step fails, the interrupted result of task 3.5.
5. Choose "Close" to leave without acting.

Known limit: the review dialog does not list the checks that could not be performed in the stopped attempt (OFFB-27/AC4 fails). Read them in the stopped result or through the API (`getOffboarding` with the request's `basedOnOffboardingId`).

### 3.9 Cancel a forced request

Stories: OFFB-27, OFFB-25.

Any GA operator, the requester included, can cancel a pending request.

1. Open "Review forced off-boarding" on the detail page. The requester sees "You asked for this forced off-boarding. Another operator must confirm it." and no confirm button (state D2.4).
2. Choose "Cancel request".
3. The dialog shows "The forced off-boarding request is cancelled. Nothing has changed." (state D2.5). Choose "Close".

### 3.10 Credential actions on Offboarding and Offboarded participants

Story: OFFB-20.

The existing credential actions are "Revoke", "Suspend" and "Re-activate" (and "Renew" in the credentials section). For an Offboarding participant, "Suspend" and "Re-activate" are disabled with "Not available while the off-boarding is not finished."; "Revoke" stays available. For an Offboarded participant all are disabled with "Not available: the participant is offboarded." The reason shows on hover and on keyboard focus.

Difference: the field label "Reason" in these existing flows and the text "Renew" are not in the catalogue; the build writes them in the UI.

## 4. Tasks of a read-only user

Story: OFFB-20.

1. Log in as in section 2.
2. Find and filter participants as in task 3.1, and open a participant as in task 3.2.
3. No "Off-board", "Repeat off-boarding", "Review forced off-boarding" or credential action is shown.

## 5. Tasks through the API

Every task of section 3 can also be done through the API with a token that carries role IATTR_M. The details, with worked examples, are in [api-guide.md](api-guide.md).

| Task | Operation | Stories |
|---|---|---|
| Off-board or repeat | `POST /v1/participants/{participantId}/offboardings` with `{"reason": "..."}` | OFFB-1 to OFFB-12 |
| Read a recorded attempt | `GET /v1/participants/{participantId}/offboardings/{offboardingId}`. Only possible through the API; the UI shows the attempt only once, from the answer | OFFB-11 |
| Request a forced off-boarding | `POST /v1/participants/{participantId}/forcedOffboardingRequests` | OFFB-25 |
| List forced requests | `GET /v1/participants/{participantId}/forcedOffboardingRequests?states=PENDING` | OFFB-25 |
| Confirm a forced request (second operator) | `POST .../forcedOffboardingRequests/{requestId}/confirmation` | OFFB-26 |
| Cancel a forced request | `POST .../forcedOffboardingRequests/{requestId}/cancellation` | OFFB-25 |

## 6. What the participant receives

Story: OFFB-12.

After a COMPLETED or FORCED off-boarding, the service queues an e-mail to the participant's registered contact address (`applicantEmail`). In this stack it is published on the Kafka topic `notifications`; there is no mail server. The texts:

- Subject: "{organization} has been offboarded from the data space {dataSpaceName}"
- "Dear representative of {organization},"
- "On {offboardedAt}, the governance authority {governanceAuthorityName} offboarded {organization} (participant id {participantId}) from the data space {dataSpaceName}."
- "No credential of {organization} is valid any longer. It can no longer obtain credentials or publish resource descriptions, and other agents of the data space stop accepting its earlier credentials within a short time. Any accounts it had on the governance authority agent have been disabled."
- "Off-boarding is final and cannot be undone. To take part in the data space again, {organization} must be onboarded again as a new participant."
- "If you have questions, contact the governance authority at {governanceAuthorityContact}."
- "Reference: {offboardingId}. This message was sent automatically; please do not reply to it."

When the participant has no registered address, no e-mail is written and the operator sees "Not sent: the participant has no registered contact address. Inform it another way."

## 7. Known limits for users

From the test report of run 1. These do not work as the specification says.

| Limit | Effect | Criteria |
|---|---|---|
| Every 409 answer shows the unexpected-answer text | You do not see "already offboarded", "governance authority", "another off-boarding is running", "request no longer waiting", "already waiting" or "you asked for this yourself". Read the status line and the reference | OFFB-19/AC8, AC9, AC16; OFFB-27/AC7 |
| The review dialog does not list the checks that could not be performed | The second operator must look them up elsewhere | OFFB-27/AC4 |
| No paging in the participant list | Only the first page of participants is shown | OFFB-20/AC10 |
| Keyboard focus may not reach the "Off-board" button in the list | Keyboard-only users may need the detail page. Cause not confirmed | OFFB-18/AC11 |
| The visible label and the accessible name of "Repeat off-boarding" and "Review forced off-boarding" differ | Voice control users may not be able to activate them by their visible name (WCAG 2.5.3). The texts come from the catalogue | NFR-10, D111 |
| A 400 with an unknown problem type shows "The request was not valid. Reload the page and try again." | The specification is not clear which text wins | OFFB-19/AC14 |
| Status after Close stays as the stub answers | Test stack only: the Identity Provider stub keeps no state | E102 |
