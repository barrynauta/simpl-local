# DOME Marketplace Bridge: shared patterns (step 4)

Status: draft. Approver: designer. Used by [SCREENS.md](SCREENS.md), written once here.

Traces to: DOME-8, DOME-20, DOME-21, DOME-22, DOME-23

Baseline entries applied: STD-02 (the screens extend existing Simpl-Open capabilities), STD-03 (reuse, do not rebuild), STD-04 (RFC 9457 problem details, If-Match), STD-10 (degraded answer), STD-11 (NFR11 and NFR14: no internal detail on screen). The baseline holds no user interface or accessibility standard; see U17 in [QUESTIONS.md](QUESTIONS.md).

## P1 Confirmation of a destructive action

- Used for removing the discovery configuration (D2), withdrawing the request (D3) and deactivating the onboarding (D4).
- The dialog names the action in its title, says what it does, and has two buttons: `common.action.cancel` and a button named after the action.
- Focus starts on Cancel. Escape cancels. Focus returns to the button that opened the dialog.
- Cancel closes the dialog, sends nothing and changes nothing.

## P2 Disabled with reason

- An action that the current state does not allow is shown disabled, with the reason as visible text next to it (not only a tooltip), linked to the control for screen readers.
- Read-only forms keep their values readable.
- Exception: the DOME scope control is not shown when DOME is not available (DOME-8/AC2), and the DOME menu entries are not shown to users without the Federation Manager role (U8).

## P3 Errors and failed checks

- A refused action shows a notice above the form with the text of the problem type (`error.*`). The typed values stay.
- 400 `badRequest`: the notice `error.badRequest`, and at every field named in `invalidParams` its `check.*` text. The screen checks required fields (`common.field.required`), lengths and formats before sending, with the same texts.
- 401: `error.unauthorized`, then the existing sign-in of the application. 403: `error.forbidden`, no data shown.
- 404 on a change, 409 `invalidState` and 412 `versionMismatch`: the screen reads the resource again, shows the current data and keeps the notice.
- 428 `versionRequired`: `error.versionRequired`.
- 500 `internalError`: `error.internalError` with the correlation id of the problem body.
- A problem type that is not in the catalogue, or no answer: `error.unavailable`.
- The `title`, `detail` and any DOME body of a problem are never shown (DOME-R11).
- A reading that fails shows the notice with `common.action.retry` in place of the content.

## P4 Long-running work

- While a request is in progress the button is disabled and a progress indicator with `common.loading` (or a more exact text) is shown, so it cannot be sent twice.
- Deactivation continues in the Bridge after the answer (202). The screen shows the state `onboarding.state.deactivating`, the text `onboarding.deactivating.info`, no actions, and reads getOnboarding every 10 seconds until the state changes (U13). The user may leave the screen.

## P5 Concurrent change

- Every change of the discovery configuration or the onboarding sends the version that was read, as If-Match (STD-04).
- On 412 the screen shows `error.versionMismatch`, reads again and shows the current data; the user repeats the change (DOME-20/AC5).

## P6 Accessibility (WCAG 2.1 AA)

- Every control is reachable and usable with the keyboard only; focus is visible. A checkbox is selected with the space key (DOME-8/AC6).
- Meaning is never given by colour only: origin, states and notices are text (DOME-8/AC5).
- Notices that appear after an action are announced (status for success and information, alert for errors).
- Every field has a visible label; its error text is linked to it.
- An accessible name (`.aria` key) starts with or contains the visible label of its control (WCAG 2.5.3, label in name).
- A link that opens a new tab says so in its accessible name, and opens without access to the opening page (`rel="noopener noreferrer"`).
- A dialog traps focus and returns it to the control that opened it.
