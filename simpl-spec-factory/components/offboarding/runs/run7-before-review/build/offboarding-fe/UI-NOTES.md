# UI notes (run 7)

What was built, which assumptions were taken, and what is open. Stories OFFB-18, OFFB-19, OFFB-20, OFFB-27; specs/ux SCREENS, PATTERNS, NAVIGATION, TEXTS; decisions D102, D111, D116, D129, D146, D156, D160, E109; REG-003.

## Structure

- `src/app/offboard-flow.ts`: the state machine of D1 and D2 (confirm, running, result, error, forced request, sent, review, cancelled). `offboard-dialog.component.ts` renders it.
- `problem.ts`: the problem type is the last part of the URN; the text comes from texts.json by type (C29: a 400 or 406 with another type, an unknown type and methodNotAllowed give `offb.error.unknown`; no answer or 75 s gives `offb.error.noAnswer`). 409 invalidState is refined from the participant read again (offboarded, authority, general), in D2 it is `notForceable` (request) or `forcedNotPending` (confirm, cancel); resourceInUse in D2 is `resourceInUse.forced`.
- After every error except 401 the participant is read again (15 s limit) before the text is shown; a failed read gives `participants.status.unreadable`, a 404 read gives no status line and Close leads to the list. After a 401 Close calls `keycloak.login` and comes back to the page.
- The UI limit of 75 s is `UI_TIMEOUT_MS` (rxjs timeout on the POSTs); nginx waits 80 s.
- Disabled actions use `aria-disabled` on a focusable button, a tooltip element linked by `aria-describedby`, shown on hover and focus, closed with Escape.
- The filter toggle has no aria-label (its name is its visible text, REG-003); the chevron is an aria-hidden svg. The group of options carries `participants.filter.status.aria`; chips have `participants.filter.chip.remove.aria`.
- While a dialog is open the page behind it is `inert`, so only the dialog is reachable.
- Module federation: `webpack.config.js` exposes `./Routes`; the standalone build uses the Angular application builder.

## Assumptions

1. The filter is written as `statuses=A,B` (comma) and read comma or repeated; the page as `page=n` only above 1. Values must be exactly the upper case statuses.
2. A 400 invalidInput from the off-boarding call shows `offb.error.invalidInput` in the error state (OFFB-19 AC14), not a return to the reason field (SCREENS D1.7 allows both); the UI checks the reason with the API rule, so the API cannot refuse a reason the UI let through.
3. The reason rule is on the raw text: 20 to 2000 characters and at least one non-space character (as the contract). The error shows after the field was left.
4. The read-only view is every user without IATTR_M; a user that cannot read the list at all gets the list error text (the UI does not know before the call). IATTR_M is read from `realm_access.roles` or `resource_access['offboarding-be'].roles`.
5. List credential actions: Revoke always; the padlock is Suspend, or Re-activate when the credential in use is SUSPENDED; for Offboarding and Offboarded rows Suspend and Re-activate are both shown, disabled with the reason. Detail page: Revoke, Suspend, Re-activate and Renew. Revoke, Suspend, Re-activate call `PATCH /credentials/{credentialId}` with a fixed reason text, Renew calls `POST /participants/{id}/credentials`; no confirmation dialog for them (existing actions, E109). A failed credential action only reads the list or participant again; the catalogue has no text for it.
6. The review dialog (D2.3, D2.4) reads the stopped attempt (`getOffboarding` with `basedOnOffboardingId`) to list the checks that could not be performed; when that read fails the list is left out.
7. Dates use `Intl` with en-GB, date and time, in the user's time zone. The detail page shows the pending request by `listForcedOffboardingRequests?states=PENDING` for an operator and an ACTIVE participant (first page, maximum 100).
8. Names of users (requester, confirmer) are the user ids of the contract; no user directory is read.
9. Header: `app.title` and `app.user` with user name and role (IATTR_M first).
10. No eUI component is used: the eUI components need the eUI app shell, translation and theme providers that the shell-less standalone app does not carry, and the dialog and the tooltip need exact focus and aria control (P8). The EU UI library is the declared base (`@eui/deps-base`) for Angular and its tooling. The UI uses its own small CSS.
11. Colour contrast was not measured (axe in jsdom has no layout); colours are dark text on white and white on #004494 or #b3261e.

## Checks

- axe-core runs in the Jest suite on the list (also with the filter open and read-only), the detail page, and the dialog states confirm, repeat confirm, running, completed, stopped, interrupted, error, forced request and review, with the rule `label-content-name-mismatch` switched on: no violations. Colour contrast and landmark rules are off in jsdom.
- The Docker build runs the Jest suite (coverage in the build log) and the production build.

## Not done or not verified

- The login against a real Keycloak was not run here (no stack up): `provideKeycloak` with `onLoad: 'login-required'` and PKCE S256 follows the keycloak-angular 21 API; the Jest tests use a fake session.
- The module federation remote is not built (no builder for it with Angular 21 in the pinned package set); only the configuration and the exposed routes exist.
- No browser run of the Playwright suite.
