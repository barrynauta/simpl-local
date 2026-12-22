# DOME Marketplace Bridge: shared patterns (step 4)

Status: draft. Approver: designer. Used by [SCREENS.md](SCREENS.md), written once here.

Traces to: DOME-8, DOME-20, DOME-21, DOME-22, DOME-23

Baseline entries applied: STD-02 (the screens extend existing Simpl-Open capabilities), STD-03 (reuse, do not rebuild), STD-04 (RFC 9457 problem details, If-Match), STD-10 (degraded answer), STD-11 (NFR11 and NFR14: no internal detail on screen), STD-16 (WCAG 2.1 AA and participant-fe-components, [ADR 0002](../adr/0002-ui-accessibility-and-components.md), U17). STD-04 and STD-10 are still proposed; they apply by the approver's decision until the Simpl-Open architect adopts them (V5).

## P1 Confirmation of a destructive action

- Used for removing the discovery configuration (D2), withdrawing the request (D3) and deactivating the onboarding (D4).
- The dialog names the action in its title, says what it does, and has two buttons: `common.action.cancel` and a button named after the action.
- Focus starts on Cancel. Escape cancels. On Cancel or Escape, focus returns to the button that opened the dialog; after the action, focus moves as P6 says.
- Cancel closes the dialog, sends nothing and changes nothing.

## P2 Disabled with reason

- An action of another stage is not shown. An action is shown disabled only where [SCREENS.md](SCREENS.md) says so (withdraw in Approved, the SC4 change form, save unchanged, paging, enable and request without a declared environment), with the reason as visible text next to it (not only a tooltip), linked to the control for screen readers.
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
- A reading that fails shows the notice with `common.action.retry` in place of the content. A failed poll is different (P4).

## P4 Long-running work

- While a request is in progress the button is disabled and a progress indicator with `common.loading` (or a more exact text) is shown, so it cannot be sent twice.
- Deactivation continues in the Bridge after the answer (202). The screen shows the state `onboarding.state.deactivating`, the text `onboarding.deactivating.info`, no actions, and reads getOnboarding every 10 seconds until the state changes (U13). The user may leave the screen.
- When a poll fails, the content stays, the notice is shown above it and the screen polls again. Polling stops on 401 or 403.

## P5 Concurrent change

- Every change of an existing version that the contract guards sends the version that was read, as If-Match (STD-04). Enabling discovery (the first putDiscoveryConfiguration), requestOnboarding and prepareOnboardingCorrection send no If-Match.
- On 412 the screen shows `error.versionMismatch`, reads again and shows the current data; the user repeats the change (DOME-20/AC5).

## P6 Accessibility (WCAG 2.1 AA)

- Every control is reachable and usable with the keyboard only; focus is visible. A checkbox is selected with the space key (DOME-8/AC6).
- Meaning is never given by colour only: origin, states and notices are text (DOME-8/AC5).
- Notices that appear after an action are announced (status for success and information, alert for errors). Also announced as status: the SC1 loading, count, empty and page status texts, and state changes found by polling. `onboarding.deactivation.failed` is announced as an alert.
- Text, control and focus indicator contrast meet AA (1.4.3, 1.4.11), disabled reasons and the origin label included; the designer checks against the component library.
- Every field has a visible label; its error text is linked to it.
- An accessible name (`.aria` key) starts with or contains the visible label of its control (WCAG 2.5.3, label in name).
- A link that opens a new tab says so in its accessible name, and opens without access to the opening page (`rel="noopener noreferrer"`).
- A dialog traps focus.
- Focus after closing or acting: Cancel or Close returns focus to the control that opened the dialog. After a successful action, with or without a dialog, focus moves to the success notice; when there is none, to the screen heading.
