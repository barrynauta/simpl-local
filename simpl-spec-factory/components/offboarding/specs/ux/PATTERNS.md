# Off-boarding a participant: shared patterns (step 5)

Status: **draft for the designer** (4 Dec 2026); U2 to U17 of [QUESTIONS.md](QUESTIONS.md) accepted 4 Dec 2026, U1 open; P9 added after the validation (decision 3, U18 accepted); refined in round 2 of the validation (M20, m28, m32, m33; U19 and U20 proposed); the answers to factory run 1 (5 Dec 2026) added the label-in-name rule (U21), P10 for the pager (U22) and the type rule of P5 (C29). Each pattern is written once; screens in [SCREENS.md](SCREENS.md) and stories name it by its id instead of repeating it. Where a pattern bends for this process, the reason and the decision are named.

## P1 Confirmation of a destructive action

Used by: D1.1, D1.2, D2.1, D2.3 (OB-R01, OFFB-18 AC3 to AC5, OFFB-19 AC6, OFFB-27 AC2, AC4). In D2.3 the initial focus is on Close, and the dialog has a third button, Cancel request.

- A destructive action never runs on the first click. It opens a modal confirmation dialog; the call is made only when the user confirms.
- The title is a question that names the action and the object (`offb.confirm.title`).
- The body says what happens, what is checked first, and that it cannot be undone, in that order. The object's id is shown so it can be checked.
- Two buttons: Cancel (secondary, left) and the action's own verb (destructive style, right). Never "OK" or "Yes".
- Initial focus is on Cancel. Escape and Cancel close the dialog without a call.
- The confirm button sends exactly one request and is disabled from its first activation until the dialog changes state, so a double click cannot send two calls (OFFB-18 AC4).
- Every repeat of the action asks again (C20).
- No typing of the name to confirm (U15).
- An irreversible action that changes another party asks for a reason or case reference (m28, V1 of step 2 proposed): a required field with its rule shown next to it (20 to 2000 characters); the action button stays disabled until it holds. A repeat asks again, not pre-filled (U19 proposed).
- The dialog's `aria-describedby` points to the paragraph that says what happens and to the sentence that says it is final, so a screen reader user hears both while focus is on Cancel (m32, WCAG 1.3.1).
- Click outside the dialog does nothing in any state; Escape acts as Cancel in a confirmation and as Close in a result or error state (m32).

## P2 Actions the user cannot use: disabled with a reason, or not shown

Used by: SC1, SC2.

- House rule: an action that exists for the object but cannot be used now is shown **disabled**, and its reason is given in a tooltip that opens on hover and on keyboard focus (the button stays focusable, with `aria-disabled="true"` and `aria-describedby` pointing to the reason). Reasons are texts in the catalogue (`participants.action.disabled.*`). The tooltip can be dismissed with Escape without moving focus, stays open while the pointer is over it, and stays until dismissed or focus leaves (WCAG 1.4.13); on touch a tap on the disabled action opens it (m32).
- Exception decided for this process (C20, OFFB-18 AC6): the Off-board action is **not shown** to users without role IATTR_M, for the governance authority itself, and for an Offboarded participant. The status column already explains the last two. U2 kept it hidden (accepted 4 Dec 2026): a read-only user cannot off-board at all.
- Repeat off-boarding replaces Off-board for a participant in Offboarding; the two are never shown together.
- The existing actions on a participant that is not Active follow the house rule (U8, accepted; step 2 AD-06, step 4 OFFB-20 AC8, AC9): Offboarding keeps Revoke and disables Suspend, Re-activate and Renew with `participants.action.disabled.offboarding`; Offboarded disables all four with `participants.action.disabled.offboarded`. This holds wherever the actions appear, the padlock of the list included (U20, CF19).
- The Off-board action is shown only when `isAuthority` is present and false; an answer without it shows no Off-board (m10).

## P3 Showing the result of checks

Used by: D1.4, D1.5, D1.6, D1.8 (OB-R04, OB-R08, OB-R14, OFFB-19 AC2 to AC4, AC7, OFFB-27 AC6).

- Every check in the answer gets one row: the check's name and its outcome. All rows are shown at once, failed or not (AD-03: all checks run and all results are collected).
- Each outcome has its own text and its own text mark, so it can be told apart without colour:
  - PASSED: `[ok]` and `offb.result.outcome.PASSED`.
  - FAILED: `[x]` and `offb.result.outcome.FAILED` with the number found (`activeCount`).
  - NOT_POSSIBLE: `[?]` and `offb.result.outcome.NOT_POSSIBLE`, with a help line that says it counts as failed.
  - NOT_APPLICABLE: `[-]` and `offb.result.outcome.NOT_APPLICABLE`, with a help line giving the reason. Never shown as failed or not possible.
- The marks in the wireframes stand for icons; an icon always comes with its text, and its accessible name is the outcome text.
- An empty check list (a repeat, AD-04) shows `offb.result.checks.notRun`, never an empty table.
- The result says plainly whether anything changed (`offb.result.stopped.heading`) and what the status is now (`offb.result.statusNow`).

## P4 Long-running action

Used by: D1.3 (AD-10, A22, OFFB-18 AC8).

- A synchronous call that can take more than a few seconds (here up to 60) moves its dialog to a running state at once. The running text says what is done; a repeat has its own text, because its checks are not run (`offb.running.bodyRepeat`, m33).
- The running state shows an indeterminate progress bar (no invented percentage), what is being done, and how long it can take.
- The dialog cannot be closed while the call runs: no close button, Escape and a click outside do nothing (U3).
- Reloading or closing the page triggers the browser's own leave confirmation; current browsers ignore a custom text there. In-app navigation (links, the Back button of the single-page app) does not fire that event, so a router guard holds it and asks with `offb.running.leaveWarning` (m32).
- The UI has its own time limit for the call, 75 seconds, above the service's 60 seconds and the Tier 1 gateway's 70 seconds (step 2 AD-10, M6). When the UI's limit passes, the dialog shows `offb.error.noAnswer`, which asks to wait a minute before checking, and the status is read again (U4, OFFB-19 AC15, m20).
- A `role="status"` live region announces `offb.running.aria` when the state starts, and the result heading when it ends.

## P5 Errors from the API

Used by: D1.7, SC1 load error (OFFB-19 AC8 to AC10).

- Errors are RFC 9457 problem details (step 2 D4). The UI chooses its text from the problem `type` (the last part of the URN), never from `title` or `detail`, which are not written for operators and are English only.
- One text key per problem type (`offb.error.<type>`). An unknown type or an answer without a problem body uses `offb.error.unknown`. The type decides, not the status: a 400 or 406 whose type is not `invalidInput` or `notAcceptable` also uses `offb.error.unknown` (C29). `methodNotAllowed` (405, A31) has no text of its own and uses `offb.error.unknown`, because the UI never sends a method a path does not declare.
- The text says what happened and what the user can do next. It does not show HTTP codes.
- When the problem has an `instance`, it is shown as `offb.error.reference`, so the operator can quote it and the log line can be found (A19).
- The UI never repeats a failed call by itself (OFFB-19 AC9).
- The error is shown in the same dialog, in the place of the result, with Close.

## P6 Read the current state after an action

Used by: D1.7, closing D1 (OFFB-19 AC8, AC10, AC11).

- A result state (201) shows the status from the answer itself (`participant.status`), never a status assumed in the browser (m33). An error state, and every screen after the dialog closes, shows the state as read again from its owner (here the Identity Provider), not a state kept in the browser from before the action.
- In an error state the status line is read with `getParticipant` before it is shown; when it reads OFFBOARDING, Repeat off-boarding is offered in the error state too (m33). When that read fails, `participants.status.unreadable` is shown instead.
- When the dialog closes, the list (with its filter) or the detail page is read again.

## P7 Life-cycle status

Used by: SC1, SC2, D1 (OB-R07, OB-R15, OFFB-20).

- Status is a badge with its text (`participants.status.*`); the badge's look may differ per status, but the text always carries the meaning.
- Offboarded is shown as final; Offboarding is never shown as final: in the list a second line `participants.status.OFFBOARDING.note`, on the detail page the explanation `participants.status.OFFBOARDING.detail`, and always the Repeat off-boarding action for role IATTR_M (OFFB-20 AC5).

## P10 Paged list (U22)

Used by: SC1 (OFFB-20 AC10, A32).

- A pager under the table: Previous and Next buttons with the text `participants.pager.status` ("Page n of m") between them; 10 items per page, as the credential list.
- The page number lives in the page address next to the status filter (U9), so it survives SC2, D1 and a reload; it is counted from 1 there and on screen, and the call sends the published `page`, counted from 0 (A32).
- Changing the filter returns to page 1. Previous is disabled on the first page and Next on the last; the page text says where the user is. No pager is shown on an empty list (U24).
- The buttons are reachable and usable with the keyboard alone (P8).

## P9 Four eyes on an override

Used by: D1.5, D1.8, D2, SC2 (OB-R16, AD-20, decision 3, OFFB-27).

- An override of a safety check is never one person's act: one operator asks, a second one confirms. Both hold the same role; no new role.
- The request needs a reason; the field is required, with its rule shown next to it (20 to 2000 characters), and the send button stays disabled until it holds.
- The reason is shown to the second operator exactly as typed, with who asked, when, and when the request expires (3 working days, F3).
- The requester sees their own request without a confirm button and with the text that someone else must confirm; the server refuses them too (409 sameOperator), so the UI is not the only guard.
- The override is offered only where it is allowed: after a stop with at least one check not possible and none failed (F2). It is never offered for a check that found something active.
- The result of an override says plainly that it was forced, and by whom (D1.8).
- Where the second operator finds the request: on the participant's detail page only (U18, proposed); the request dialog tells the requester to ask a colleague.

## P8 Accessibility (WCAG 2.1 AA)

Applies to every new and changed part.

- **Dialog** (2.1.1, 2.1.2, 2.4.3): `role="dialog"`, `aria-modal="true"`, `aria-labelledby` on the title, `aria-describedby` on the confirmation's body (P1); focus moves into the dialog when it opens and is kept there. Focus at every change of state (M20, refines the first wording):
  - confirmation (D1.1, D1.2, D2.1): on Cancel;
  - running (D1.3): on the dialog container itself (`tabindex="-1"`, named by the running title), since the state has no control;
  - result or error (D1.4 to D1.8, D2.2, D2.5, D2 errors): on the result or error heading (`tabindex="-1"`), so it is read first; Tab then reaches the buttons;
  - after Close, once the screen is read again (P6): on SC1 to the organisation link of the participant's row, which stays focusable whatever its status; on SC2 to the status field heading; when the row is gone (404) to the list heading (`tabindex="-1"`). Never to `body`.
- **Keyboard** (2.1.1): every action, the filter and its chips can be used with the keyboard alone; Escape closes the confirmation and the result and error states, not the running state.
- **Names** (4.1.2, 2.4.6): row actions have an accessible name that includes the organisation (`participants.action.offboard.aria`), because the visible text repeats on every row.
- **Label in name** (2.5.3, U21): the accessible name contains the visible label, so a user who says the visible words reaches the control: "Off-board {organization}" for Off-board, "Repeat off-boarding of {organization}" for Repeat off-boarding, "Review forced off-boarding of {organization}" for Review forced off-boarding.
- **Status messages** (4.1.3): the running state, the result heading and error texts are announced through a live region; focus stays inside the dialog as above. The list's result count is a polite live region, so a change after filtering is announced (m32).
- **Names of chips** (4.1.2): the remove button of a filter chip is named `participants.filter.chip.remove.aria`, for example "Remove filter Offboarded" (m32).
- **Colour** (1.4.1, 1.4.3, 1.4.11): outcome and status never rely on colour alone (P3, P7); text contrast at least 4.5:1, badge and button borders at least 3:1 against their background.
- **Disabled actions** (P2): focusable, with the reason as their description.
- **Reflow and text size** (1.4.4, 1.4.10): the dialog fits 320 CSS pixels wide and 200 % text without loss; the check table stacks name above outcome on narrow screens.
- **Language** (3.1.1): the page and the e-mail are marked as English.
- **Time** (2.2.1): the running state has no time limit the user must beat; the service's own limit (60 seconds), or at the latest the UI's 75 seconds (U4), ends it.
