# UI notes: assumptions, spec gaps, not done

## Assumptions (decided without questions)

1. The Keycloak redirect URI is the site root (`<origin>/`); the client `offboarding-ui` must allow it (a wildcard such as `http://localhost:4733/*` works). Scope `openid`, PKCE S256 (library default), session kept in sessionStorage, no silent renew: an expired token sends the user to the login on the next call.
2. `texts.json` is copied into `src/texts.json` (the input folder is read-only and outside the build context). Re-copy it when the texts change.
3. Own-request detection (D2.4) compares `requestedBy` of the forced request with the token `sub`, and also with `preferred_username`, because the contract does not say which one is stored.
4. A problem answer gets its text from the type only together with its own status (for example 400 with type internalError gives the unexpected-answer text). `methodNotAllowed` and `sameOperator` outside the forced decision also give the unexpected-answer text. A 401 always ends with Close leading to the login, also when its type is unknown (the text then is the unexpected-answer text).
5. 400 invalidInput always shows `offb.error.invalidInput` in the error state. The "go back to the field with the reason kept" variant of D1.7 is not built, because the reason is validated in the browser with the same rule as the contract (20 to 2000 characters, not only spaces), and the problem detail may not be used to tell which field was refused.
6. The reason is sent as typed (not trimmed). Valid means 20 or more characters after trimming and at most 2000.
7. Status filter control: three checkboxes in a group named by `participants.filter.status.aria`, plus removable chips and Clear filter. It is not a combobox. In the address, `statuses` is repeated; a comma list is also read.
8. Credential per row: taken from `agents` of the participant (first credential that is VALID or SUSPENDED, else the first). The list shows one padlock (Suspend, or Re-activate when the credential is SUSPENDED, U20). The detail page shows both Suspend and Re-activate when the participant is not Active, so both disabled reasons can be read. An Active participant without any credential shows no Revoke, Suspend or Renew.
9. The existing credential actions have no texts in `texts.json`. "Renew" is a literal label, Revoke asks with a native browser confirm in English, and the reasons sent to the Identity Provider are fixed English strings ("revoke by an operator"). Errors of these calls use the `offb.error.*` texts. These need real texts from the frontend owners (U1).
10. The pending forced request is read only for IATTR_M on the detail page of an Active participant (as SCREENS.md). The list shows no marker (U18). If that read fails, the page behaves as if nothing is pending.
11. Review dialog checks: read with getOffboarding(basedOnOffboardingId) and filtered to NOT_POSSIBLE. If that read fails, no check is listed.
12. Close of a result or error asks the parent to read the screen again; Cancel and Escape in a confirmation, and Close of a review without action, do not.
13. Date format: `en-GB`, medium date and short time, in the browser time zone (U16).
14. "Current LTS" node is 24 (node:24-slim); base images are pinned by digest of the multi-arch index.

## Spec gaps found

- SCREENS.md does not say where the list gets the credential state per row; the `agents` array of the participant is used.
- `participants.status.forcedPending` and the review checks need a read the list does not make, so SC1 cannot show it (U18, known).
- "Renew" and the text of the existing actions are missing from the catalogue (see assumption 9).
- The type of `requestedBy` of a forced request is not defined (assumption 3).
- D1.7 says a refused reason returns to the field, but nothing in the answer says which field was refused (assumption 5).
- OFFB-18 AC10 says clicking a link inside the application asks first. The dialog is modal, so only programmatic or Back navigation reaches the router guard; the guard and `beforeunload` are both in place.
- The wireframes were not opened; layout follows SCREENS.md tables.

## Not done

- No browser-driven tests (Playwright route-mocked e2e): not written, to keep the run within budget. The step 60 tests run against the real stack. The unit and component tests mount the real components with a mocked API client.
- `auth.ts` login flow (redirect, callback, token refresh) is not unit tested (about 43 percent covered); it needs a Keycloak.
- Not verified against the compose stack (not started by this agent). The container image builds and was run alone: `/config.json`, SPA fallback and the proxy paths answer as expected (502 without backend and stubs).
- No translations, no dark mode, no narrow-screen visual check of the 320 px reflow rule.
